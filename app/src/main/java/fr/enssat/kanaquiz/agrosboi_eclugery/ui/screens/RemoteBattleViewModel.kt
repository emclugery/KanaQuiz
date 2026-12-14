package fr.enssat.kanaquiz.agrosboi_eclugery.ui.screens

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import fr.enssat.kanaquiz.agrosboi_eclugery.BuildConfig
import fr.enssat.kanaquiz.agrosboi_eclugery.data.remote.BattleProtocol
import fr.enssat.kanaquiz.agrosboi_eclugery.data.remote.BattleProtocol.Kind
import fr.enssat.kanaquiz.agrosboi_eclugery.data.remote.BattleProtocol.payloadAs
import fr.enssat.kanaquiz.agrosboi_eclugery.data.remote.BattleSocket
import fr.enssat.kanaquiz.agrosboi_eclugery.data.remote.EndGamePayload
import fr.enssat.kanaquiz.agrosboi_eclugery.data.remote.EndQuestionPayload
import fr.enssat.kanaquiz.agrosboi_eclugery.data.remote.Envelope
import fr.enssat.kanaquiz.agrosboi_eclugery.data.remote.JoinPayload
import fr.enssat.kanaquiz.agrosboi_eclugery.data.remote.SendQuestionPayload
import fr.enssat.kanaquiz.agrosboi_eclugery.data.remote.StartGamePayload
import fr.enssat.kanaquiz.agrosboi_eclugery.data.remote.SubmitAnswerPayload
import fr.enssat.kanaquiz.agrosboi_eclugery.data.remote.WireQuestion
import fr.enssat.kanaquiz.agrosboi_eclugery.domain.quiz.QuestionType
import fr.enssat.kanaquiz.agrosboi_eclugery.domain.quiz.QuizEntry
import fr.enssat.kanaquiz.agrosboi_eclugery.domain.quiz.QuizGenerator
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.KSerializer

enum class RemoteRole { HOST, CLIENT }

enum class RemotePhase {
    LOGIN,      // saisie du pseudo / identifiants
    LOBBY,      // liste des rooms, création ou jonction
    WAITING,    // dans la room, en attente de l'adversaire / du lancement
    PLAYING,
    FINISHED,
}

/**
 * Battle à distance selon WEBSOCKET_PROTOCOL_v3.md.
 * Le host génère les questions, arbitre les réponses et diffuse les scores ;
 * le client se contente d'afficher et d'envoyer ses réponses.
 * Les résultats ne sont pas enregistrés en base.
 */
class RemoteBattleViewModel : ViewModel() {

    private var socket: BattleSocket? = null

    // --- État exposé à l'UI ---
    var phase by mutableStateOf(RemotePhase.LOGIN); private set
    var busy by mutableStateOf(false); private set
    var error by mutableStateOf<String?>(null); private set
    var info by mutableStateOf<String?>(null); private set

    var clientId by mutableStateOf(BuildConfig.BATTLE_CLIENT_ID)
    var clientSecret by mutableStateOf(BuildConfig.BATTLE_CLIENT_SECRET)
    var pseudo by mutableStateOf("")

    var rooms by mutableStateOf<List<String>>(emptyList()); private set
    var role by mutableStateOf<RemoteRole?>(null); private set
    var room by mutableStateOf(""); private set
    var opponent by mutableStateOf<String?>(null); private set

    var grade by mutableStateOf(1)            // niveau du joueur (join) / de la partie (host)
    var amount by mutableStateOf(10)          // nombre de questions (host)

    var questionNumber by mutableStateOf(0); private set
    var question by mutableStateOf<WireQuestion?>(null); private set
    var myAnswer by mutableStateOf<String?>(null); private set
    var correctAnswer by mutableStateOf<String?>(null); private set   // révélée à end_question
    var results by mutableStateOf<List<Boolean?>>(emptyList()); private set
    var myScore by mutableStateOf(0); private set
    var opponentScore by mutableStateOf(0); private set

    // --- État interne du host ---
    private var poolProvider: ((Int) -> List<QuizEntry>)? = null
    private var hostQuestions: List<Pair<WireQuestion, String>> = emptyList()
    private var started = false
    private var hostAnswer: String? = null
    private var clientAnswer: String? = null
    private var questionClosed = false

    fun setPool(provider: (Int) -> List<QuizEntry>) { poolProvider = provider }

    // ------------------------------------------------------------------ Connexion

    fun connect() {
        if (pseudo.isBlank()) { error = "Choisis un pseudo"; return }
        if (clientId.isBlank() || clientSecret.isBlank()) { error = "clientId / clientSecret manquants"; return }
        runBusy {
            val s = BattleSocket()
            val token = s.login(clientId.trim(), clientSecret)
            s.onMessage = { text -> viewModelScope.launch { onText(text) } }
            s.onDisconnect = { reason ->
                viewModelScope.launch { if (phase != RemotePhase.LOGIN) info = "Déconnecté du serveur ($reason)…" }
            }
            s.connect(token)
            socket = s
            phase = RemotePhase.LOBBY
            rooms = s.getRooms()
        }
    }

    fun refreshRooms() = runBusy { rooms = socket!!.getRooms() }

    fun createRoom(name: String) {
        val r = name.trim()
        if (r.isEmpty()) { error = "Nom de room vide"; return }
        runBusy {
            socket!!.signin(pseudo.trim(), r)
            enterRoom(RemoteRole.HOST, r)
            info = "Room « $r » créée. En attente d'un adversaire…"
        }
    }

    fun joinRoom(r: String) = runBusy {
        socket!!.signin(pseudo.trim(), r)
        enterRoom(RemoteRole.CLIENT, r)
        info = "Connexion à l'hôte…"
        send(Kind.JOIN, JoinPayload.serializer(), JoinPayload(me, grade))
    }

    private fun enterRoom(r: RemoteRole, name: String) {
        role = r
        room = name
        opponent = null
        started = false
        phase = RemotePhase.WAITING
    }

    private val me get() = pseudo.trim()

    // ------------------------------------------------------------------ Réception

    private fun onText(text: String) {
        val env = BattleProtocol.decode(text) ?: return   // message hors protocole : ignoré
        if (env.kind == Kind.LEAVE) { onOpponentLeft(env); return }
        when (role) {
            RemoteRole.HOST -> onHostMessage(env)
            RemoteRole.CLIENT -> onClientMessage(env)
            null -> Unit
        }
    }

    private fun onOpponentLeft(env: Envelope) {
        val who = opponent ?: env.user
        if (phase == RemotePhase.FINISHED) { info = "$who a quitté la room."; return }
        if (phase == RemotePhase.PLAYING) {
            info = "$who a quitté la partie."
            phase = RemotePhase.FINISHED
        } else {
            info = "$who est parti. En attente d'un autre adversaire…"
            opponent = null
            started = false
        }
    }

    // ---- Host
    private fun onHostMessage(env: Envelope) {
        when (env.kind) {
            Kind.JOIN -> {
                val p = env.payloadAs(JoinPayload.serializer()) ?: JoinPayload()
                opponent = p.user.ifBlank { env.user }
                info = "$opponent a rejoint (niveau ${p.grade})."
                send(Kind.JOIN_ACK, JoinPayload.serializer(), JoinPayload(me, grade))
            }
            Kind.READY -> {
                if (opponent == null) opponent = env.user   // client n'ayant pas envoyé join
                if (!started) startGame()
            }
            Kind.SUBMIT_ANSWER -> {
                val p = env.payloadAs(SubmitAnswerPayload.serializer()) ?: return
                // Seule la première réponse compte ; réponse à une question close ignorée
                if (!started || questionClosed || p.questionNumber != questionNumber || clientAnswer != null) return
                clientAnswer = p.answer
                tryCloseQuestion()
            }
        }
    }

    private fun startGame() {
        val pool = poolProvider?.invoke(grade).orEmpty()
        hostQuestions = generateQuestions(pool, amount)
        if (hostQuestions.isEmpty()) { error = "Pas assez de kanji pour ce niveau"; return }
        started = true
        amount = hostQuestions.size
        results = List(amount) { null }
        myScore = 0; opponentScore = 0
        send(Kind.START_GAME, StartGamePayload.serializer(), StartGamePayload(amount, grade))
        phase = RemotePhase.PLAYING
        info = null
        sendQuestion(0)
    }

    private fun sendQuestion(n: Int) {
        questionNumber = n
        question = hostQuestions[n].first
        myAnswer = null; correctAnswer = null
        hostAnswer = null; clientAnswer = null
        questionClosed = false
        send(Kind.SEND_QUESTION, SendQuestionPayload.serializer(), SendQuestionPayload(question!!, n))
    }

    private fun tryCloseQuestion() {
        val h = hostAnswer ?: return
        val c = clientAnswer ?: return
        questionClosed = true
        val good = hostQuestions[questionNumber].second
        if (h == good) myScore++
        if (c == good) opponentScore++
        correctAnswer = good
        results = results.toMutableList().also { it[questionNumber] = h == good }
        send(
            Kind.END_QUESTION, EndQuestionPayload.serializer(),
            EndQuestionPayload(questionNumber, good, scoreHost = myScore, scoreClient = opponentScore),
        )
        val n = questionNumber
        viewModelScope.launch {
            delay(1500)   // laisse le temps de voir la correction
            if (phase != RemotePhase.PLAYING) return@launch
            if (n + 1 < hostQuestions.size) sendQuestion(n + 1) else endGame()
        }
    }

    private fun endGame() {
        val winner = when {
            myScore > opponentScore -> me
            myScore < opponentScore -> opponent ?: ""
            else -> BattleProtocol.DRAW
        }
        send(Kind.END_GAME, EndGamePayload.serializer(), EndGamePayload(winner, myScore, opponentScore))
        phase = RemotePhase.FINISHED
    }

    // ---- Client
    private fun onClientMessage(env: Envelope) {
        when (env.kind) {
            Kind.JOIN_ACK -> {
                val p = env.payloadAs(JoinPayload.serializer()) ?: JoinPayload()
                opponent = p.user.ifBlank { env.user }
                info = "Connecté à $opponent. En attente du lancement…"
                send(Kind.READY)
            }
            Kind.START_GAME -> {
                val p = env.payloadAs(StartGamePayload.serializer()) ?: return
                amount = p.amount
                grade = p.grade
                results = List(p.amount) { null }
                myScore = 0; opponentScore = 0
                question = null
                phase = RemotePhase.PLAYING
                info = null
            }
            Kind.SEND_QUESTION -> {
                val p = env.payloadAs(SendQuestionPayload.serializer()) ?: return
                if (question != null && p.questionNumber < questionNumber) return   // message périmé
                if (phase != RemotePhase.PLAYING) phase = RemotePhase.PLAYING
                if (p.questionNumber >= results.size) {
                    results = results + List(p.questionNumber + 1 - results.size) { null }
                }
                questionNumber = p.questionNumber
                question = p.question
                myAnswer = null; correctAnswer = null
            }
            Kind.END_QUESTION -> {
                val p = env.payloadAs(EndQuestionPayload.serializer()) ?: return
                if (p.questionNumber == questionNumber) correctAnswer = p.answer
                if (p.questionNumber in results.indices) {
                    results = results.toMutableList().also {
                        it[p.questionNumber] = myAnswer != null && myAnswer == p.answer &&
                                p.questionNumber == questionNumber
                    }
                }
                myScore = p.scoreClient
                opponentScore = p.scoreHost
            }
            Kind.END_GAME -> {
                val p = env.payloadAs(EndGamePayload.serializer()) ?: return
                myScore = p.scoreClient
                opponentScore = p.scoreHost
                phase = RemotePhase.FINISHED
            }
        }
    }

    // ------------------------------------------------------------------ Actions joueur

    fun answer(choice: String) {
        if (phase != RemotePhase.PLAYING || question == null || myAnswer != null || correctAnswer != null) return
        myAnswer = choice
        when (role) {
            RemoteRole.HOST -> { hostAnswer = choice; tryCloseQuestion() }
            RemoteRole.CLIENT -> send(
                Kind.SUBMIT_ANSWER, SubmitAnswerPayload.serializer(),
                SubmitAnswerPayload(questionNumber, choice),
            )
            null -> Unit
        }
    }

    /** Quitte la room (envoie `leave`) et revient au lobby. */
    fun leaveRoom() {
        if (role != null) send(Kind.LEAVE)
        // Le serveur ne propose pas de quitter une room : on se reconnecte pour en sortir
        socket?.close()
        socket = null
        resetGame()
        phase = RemotePhase.LOGIN
    }

    fun clearMessages() { error = null }

    private fun resetGame() {
        role = null; room = ""; opponent = null
        started = false; hostQuestions = emptyList()
        question = null; myAnswer = null; correctAnswer = null
        results = emptyList(); myScore = 0; opponentScore = 0
        info = null
    }

    override fun onCleared() {
        if (role != null) send(Kind.LEAVE)
        socket?.close()
    }

    // ------------------------------------------------------------------ Utilitaires

    private fun send(kind: String) {
        socket?.send(BattleProtocol.encode(kind, me))
    }

    private fun <T> send(kind: String, serializer: KSerializer<T>, payload: T) {
        socket?.send(BattleProtocol.encode(kind, me, serializer, payload))
    }

    private fun runBusy(block: suspend () -> Unit) {
        if (busy) return
        error = null
        busy = true
        viewModelScope.launch {
            try { block() } catch (e: Exception) { error = e.message ?: e.toString() } finally { busy = false }
        }
    }

    /**
     * Questions mélangées : « kanji » (kanji -> signification) et « word » (signification -> kanji).
     * Retourne les questions avec leur bonne réponse (conservée par le host jusqu'à end_question).
     */
    private fun generateQuestions(pool: List<QuizEntry>, count: Int): List<Pair<WireQuestion, String>> {
        val toWord = QuizGenerator.generate(pool, QuestionType.CHAR_TO_MEANING, withHelp = false, size = count)
        val toKanji = QuizGenerator.generate(pool, QuestionType.MEANING_TO_CHAR, withHelp = false, size = count)
        return (0 until minOf(count, toWord.size, toKanji.size)).mapNotNull { i ->
            val (q, kind) = if (i % 2 == 0) toWord[i] to BattleProtocol.QUESTION_KANJI
            else toKanji[i] to BattleProtocol.QUESTION_WORD
            if (q.choices.size < 2) null
            else WireQuestion(kind, q.choices, q.prompt) to q.choices[q.correctIndex]
        }.shuffled()
    }
}
