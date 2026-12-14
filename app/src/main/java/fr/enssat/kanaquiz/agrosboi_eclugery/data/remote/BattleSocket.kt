package fr.enssat.kanaquiz.agrosboi_eclugery.data.remote

import io.socket.client.Ack
import io.socket.client.IO
import io.socket.client.Socket
import io.socket.engineio.client.transports.WebSocket
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Collections
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/**
 * Accès au serveur Socket.IO du TP :
 *  - POST /auth/login {username, password} -> {token}
 *  - socket.io avec auth {token}
 *  - events : getRooms (ack -> liste), signin {user, room} (ack -> error, history),
 *    sendMessage (texte), message {user, text} reçu de la room.
 */
class BattleSocket(private val baseUrl: String = SERVER_URL) {

    companion object {
        const val SERVER_URL = "https://websockets-481512577946.europe-west9.run.app"
    }

    private var socket: Socket? = null
    private var user: String? = null
    private var room: String? = null

    // Le serveur renvoie nos propres messages à toute la room : on les filtre
    private val sentTexts = Collections.synchronizedSet(mutableSetOf<String>())

    /** Appelé (sur un thread réseau) pour chaque message texte reçu d'un autre joueur. */
    var onMessage: ((String) -> Unit)? = null
    var onDisconnect: ((String) -> Unit)? = null

    suspend fun login(clientId: String, clientSecret: String): String = withContext(Dispatchers.IO) {
        val conn = URL("$baseUrl/auth/login").openConnection() as HttpURLConnection
        try {
            conn.requestMethod = "POST"
            conn.doOutput = true
            conn.connectTimeout = 15_000
            conn.readTimeout = 15_000
            conn.setRequestProperty("content-type", "application/json")
            conn.setRequestProperty("accept", "application/json")
            val body = JSONObject().put("username", clientId).put("password", clientSecret)
            conn.outputStream.use { it.write(body.toString().toByteArray()) }
            if (conn.responseCode !in 200..299) error("Authentification refusée (${conn.responseCode})")
            val text = conn.inputStream.bufferedReader().use { it.readText() }
            JSONObject(text).getString("token")
        } finally {
            conn.disconnect()
        }
    }

    suspend fun connect(token: String) = suspendCancellableCoroutine { cont ->
        val opts = IO.Options.builder()
            .setTransports(arrayOf(WebSocket.NAME))
            .setAuth(mapOf("token" to token))
            .build()
        val s = IO.socket(baseUrl, opts)
        socket = s

        s.once(Socket.EVENT_CONNECT) { if (cont.isActive) cont.resume(Unit) }
        s.once(Socket.EVENT_CONNECT_ERROR) { args ->
            if (cont.isActive) cont.resumeWithException(IllegalStateException("Connexion impossible : ${args.firstOrNull()}"))
        }
        s.on("message") { args ->
            val msg = args.firstOrNull() as? JSONObject ?: return@on
            val text = msg.optString("text")
            if (sentTexts.remove(text)) return@on
            onMessage?.invoke(text)
        }
        s.on(Socket.EVENT_DISCONNECT) { args -> onDisconnect?.invoke(args.firstOrNull()?.toString() ?: "") }
        // Après une reconnexion, le serveur doit réassocier le socket à l'utilisateur / la room
        s.io().on(io.socket.client.Manager.EVENT_RECONNECT) {
            val u = user; val r = room
            if (u != null && r != null) s.emit("updateSocketId", JSONObject().put("user", u).put("room", r))
        }
        cont.invokeOnCancellation { s.close() }
        s.connect()
    }

    suspend fun getRooms(): List<String> = suspendCancellableCoroutine { cont ->
        val s = socket ?: return@suspendCancellableCoroutine cont.resumeWithException(IllegalStateException("Non connecté"))
        s.emit("getRooms", Ack { args ->
            val arr = args.firstOrNull() as? JSONArray
            val rooms = (0 until (arr?.length() ?: 0)).map { arr!!.get(it).toString() }
            if (cont.isActive) cont.resume(rooms)
        })
    }

    /** Rejoint (ou crée si elle n'existe pas) la room. L'historique est ignoré. */
    suspend fun signin(user: String, room: String) = suspendCancellableCoroutine { cont ->
        val s = socket ?: return@suspendCancellableCoroutine cont.resumeWithException(IllegalStateException("Non connecté"))
        s.emit("signin", JSONObject().put("user", user).put("room", room), Ack { args ->
            val err = args.firstOrNull()
            if (err != null && err != JSONObject.NULL && err != false) {
                if (cont.isActive) cont.resumeWithException(IllegalStateException(err.toString()))
            } else {
                this.user = user
                this.room = room
                if (cont.isActive) cont.resume(Unit)
            }
        })
    }

    fun send(text: String) {
        sentTexts += text
        socket?.emit("sendMessage", text)
    }

    fun close() {
        socket?.off()
        socket?.close()
        socket = null
        user = null
        room = null
    }
}
