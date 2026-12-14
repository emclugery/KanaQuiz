package fr.enssat.kanaquiz.agrosboi_eclugery.data.remote

import kotlinx.serialization.KSerializer
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Messages applicatifs du protocole « Kanji Battle » (WEBSOCKET_PROTOCOL_v3.md).
 * Chaque message est un objet JSON envoyé comme texte via l'event Socket.IO `sendMessage`.
 */
object BattleProtocol {
    const val VERSION = 1

    object Kind {
        const val JOIN = "join"
        const val JOIN_ACK = "joinACK"
        const val READY = "ready"
        const val START_GAME = "start_game"
        const val SEND_QUESTION = "send_question"
        const val SUBMIT_ANSWER = "submit_answer"
        const val END_QUESTION = "end_question"
        const val END_GAME = "end_game"
        const val LEAVE = "leave"
    }

    /** Valeurs de `Question.kind` : nature de l'énoncé. */
    const val QUESTION_KANJI = "kanji"   // énoncé = kanji, réponses = mots
    const val QUESTION_WORD = "word"     // énoncé = mot, réponses = kanji

    const val DRAW = "draw"

    // Tolérant : les autres groupes peuvent ajouter des champs ou varier légèrement le format
    val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
        encodeDefaults = true
    }

    private fun now(): String =
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
            .apply { timeZone = TimeZone.getTimeZone("UTC") }
            .format(Date())

    fun <T> encode(kind: String, user: String, serializer: KSerializer<T>, payload: T): String =
        encode(kind, user, json.encodeToJsonElement(serializer, payload).jsonObject)

    fun encode(kind: String, user: String, payload: JsonObject = JsonObject(emptyMap())): String =
        json.encodeToString(
            Envelope.serializer(),
            Envelope(VERSION, kind, payload, json.parseToJsonElement("\"${now()}\""), user),
        )

    /** Retourne null si le texte n'est pas un message du protocole. */
    fun decode(text: String): Envelope? =
        runCatching { json.decodeFromString(Envelope.serializer(), text) }.getOrNull()
            ?.let { it.copy(kind = normalizeKind(it.kind)) }

    private val knownKinds = listOf(
        Kind.JOIN, Kind.JOIN_ACK, Kind.READY, Kind.START_GAME, Kind.SEND_QUESTION,
        Kind.SUBMIT_ANSWER, Kind.END_QUESTION, Kind.END_GAME, Kind.LEAVE,
    )

    private fun simplify(s: String) = s.lowercase().replace("_", "").replace("-", "")

    /** Tolère les variantes de casse / séparateurs (« joinAck », « JOIN_ACK », « startGame »…). */
    fun normalizeKind(kind: String): String =
        knownKinds.firstOrNull { simplify(it) == simplify(kind) } ?: kind

    fun <T> Envelope.payloadAs(serializer: KSerializer<T>): T? =
        runCatching { json.decodeFromJsonElement(serializer, payload) }.getOrNull()
}

@Serializable
data class Envelope(
    val version: Int = BattleProtocol.VERSION,
    val kind: String,
    val payload: JsonObject = JsonObject(emptyMap()),
    val timestamp: JsonElement? = null,   // ISO 8601 attendu, mais on accepte aussi un nombre
    val user: String = "",
)

@Serializable
data class JoinPayload(val user: String = "", val grade: Int = 1)

@Serializable
data class StartGamePayload(val amount: Int = 0, val grade: Int = 1)

@Serializable
data class WireQuestion(
    val kind: String = BattleProtocol.QUESTION_KANJI,
    val answers: List<String> = emptyList(),
    val enonce: String = "",
)

@Serializable
data class SendQuestionPayload(
    val question: WireQuestion = WireQuestion(),
    @SerialName("question_number") val questionNumber: Int = 0,
)

@Serializable
data class SubmitAnswerPayload(
    @SerialName("question_number") val questionNumber: Int = 0,
    val answer: String = "",
)

@Serializable
data class EndQuestionPayload(
    @SerialName("question_number") val questionNumber: Int = 0,
    val answer: String = "",
    @SerialName("score_host") val scoreHost: Int = 0,
    @SerialName("score_client") val scoreClient: Int = 0,
)

@Serializable
data class EndGamePayload(
    val winner: String = "",
    @SerialName("score_host") val scoreHost: Int = 0,
    @SerialName("score_client") val scoreClient: Int = 0,
)
