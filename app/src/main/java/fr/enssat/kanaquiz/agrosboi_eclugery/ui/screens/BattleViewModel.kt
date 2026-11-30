package fr.enssat.kanaquiz.agrosboi_eclugery.ui.screens

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import fr.enssat.kanaquiz.agrosboi_eclugery.domain.quiz.Question
import fr.enssat.kanaquiz.agrosboi_eclugery.domain.quiz.QuizConfig
import fr.enssat.kanaquiz.agrosboi_eclugery.domain.quiz.QuizEntry
import fr.enssat.kanaquiz.agrosboi_eclugery.domain.quiz.QuizGenerator

data class PlayerState(
    val answers: List<Boolean?> = emptyList(),
    val current: Int = 0,
) {
    val score: Int get() = answers.count { it == true }
}

class BattleViewModel : ViewModel() {

    var config by mutableStateOf<QuizConfig?>(null); private set
    var questions by mutableStateOf<List<Question>>(emptyList()); private set
    var top by mutableStateOf(PlayerState()); private set      // joueur du haut (écran pivoté)
    var bottom by mutableStateOf(PlayerState()); private set   // joueur du bas

    val finished: Boolean
        get() = questions.isNotEmpty() &&
                top.current >= questions.size && bottom.current >= questions.size

    fun start(pool: List<QuizEntry>, config: QuizConfig): Boolean {
        val generated = QuizGenerator.generate(pool, config.questionType, config.withHelp)
        if (generated.isEmpty() || generated.any { it.choices.size < 4 }) return false
        this.config = config
        questions = generated
        val fresh = PlayerState(answers = List(generated.size) { null })
        top = fresh
        bottom = fresh
        return true
    }

    private fun PlayerState.after(choice: Int): PlayerState {
        val correct = choice == questions[current].correctIndex
        return copy(
            answers = answers.toMutableList().also { it[current] = correct },
            current = current + 1,
        )
    }

    fun answerTop(choice: Int) { if (top.current < questions.size) top = top.after(choice) }
    fun answerBottom(choice: Int) { if (bottom.current < questions.size) bottom = bottom.after(choice) }

    fun reset() {
        config = null
        questions = emptyList()
        top = PlayerState()
        bottom = PlayerState()
    }
}