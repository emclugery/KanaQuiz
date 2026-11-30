package fr.enssat.kanaquiz.agrosboi_eclugery.ui.screens

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.unit.dp
import fr.enssat.kanaquiz.agrosboi_eclugery.ui.components.QuizContent

private fun resultText(mine: Int, other: Int) = when {
    mine > other -> "Victoire ! $mine – $other"
    mine < other -> "Défaite… $mine – $other"
    else -> "Égalité $mine – $other"
}

@Composable
fun BattleScreen(
    vm: BattleViewModel,
    onSpeak: (String) -> Unit,
    onFinish: () -> Unit,
) {
    val cfg = vm.config ?: return

    @Composable
    fun Panel(state: PlayerState, other: PlayerState, onAnswer: (Int) -> Unit) {
        if (vm.finished) {
            Column(
                Modifier.fillMaxSize().padding(16.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(resultText(state.score, other.score), style = MaterialTheme.typography.headlineMedium)
                Spacer(Modifier.height(12.dp))
                Button(onClick = onFinish) { Text("Retour") }
            }
        } else {
            QuizContent(
                questions = vm.questions,
                current = state.current,
                answers = state.answers,
                withTts = cfg.withTts,
                onAnswer = onAnswer,
                onSpeak = onSpeak,
            )
        }
    }

    Column(Modifier.fillMaxSize()) {
        Box(Modifier.weight(1f).fillMaxWidth().rotate(180f)) {
            Panel(vm.top, vm.bottom, vm::answerTop)
        }
        HorizontalDivider(thickness = 4.dp)
        Box(Modifier.weight(1f).fillMaxWidth()) {
            Panel(vm.bottom, vm.top, vm::answerBottom)
        }
    }
}