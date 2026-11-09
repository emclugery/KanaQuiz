package fr.enssat.kanaquiz.agrosboi_eclugery.ui.screens

import android.app.Application
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import fr.enssat.kanaquiz.agrosboi_eclugery.data.db.AppDatabase
import fr.enssat.kanaquiz.agrosboi_eclugery.data.db.QuizResult
import fr.enssat.kanaquiz.agrosboi_eclugery.domain.quiz.CharacterType
import fr.enssat.kanaquiz.agrosboi_eclugery.domain.quiz.Question
import fr.enssat.kanaquiz.agrosboi_eclugery.domain.quiz.QuizConfig
import fr.enssat.kanaquiz.agrosboi_eclugery.domain.quiz.QuizEntry
import fr.enssat.kanaquiz.agrosboi_eclugery.domain.quiz.QuizGenerator
import kotlinx.coroutines.launch


class QuizViewModel(application: Application) : AndroidViewModel(application) {
    private val dao = AppDatabase.get(application).quizResultDao()

    var config by mutableStateOf<QuizConfig?>(null); private set
    var questions by mutableStateOf<List<Question>>(emptyList()); private set
    var answers by mutableStateOf<List<Boolean?>>(emptyList()); private set   // null = pas encore répondu
    var current by mutableIntStateOf(0); private set

    private var quizId = 0L
    val finished get() = questions.isNotEmpty() && current >= questions.size
    val score get() = answers.count { it == true }

    /** Renvoie false s'il n'y a pas assez de caractères pour faire un quiz. */
    fun start(pool: List<QuizEntry>, config: QuizConfig): Boolean {
        val qs = QuizGenerator.generate(pool, config.questionType, config.withHelp)
        if (qs.size < 4) return false
        this.config = config
        questions = qs
        answers = List(qs.size) { null }
        current = 0
        quizId = System.currentTimeMillis()
        return true
    }

    fun answer(choiceIndex: Int) {
        val cfg = config ?: return
        if (finished) return
        val correct = choiceIndex == questions[current].correctIndex
        answers = answers.toMutableList().also { it[current] = correct }
        val result = QuizResult(
            quizId = quizId,
            timestamp = System.currentTimeMillis(),
            characterType = cfg.characterType.name,
            questionType = cfg.questionType.name,
            difficulty = if (cfg.characterType == CharacterType.KANJI) cfg.grade else 1,
            correct = correct,
        )
        viewModelScope.launch { dao.insertAll(listOf(result)) }
        current++
    }
}