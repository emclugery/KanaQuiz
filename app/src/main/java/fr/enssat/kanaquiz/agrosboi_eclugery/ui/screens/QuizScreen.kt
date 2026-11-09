package fr.enssat.kanaquiz.agrosboi_eclugery.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp


@Composable
fun QuizScreen(
    vm: QuizViewModel,
    onSpeak: (String) -> Unit,      // branche ton TtsManager ici
    onFinish: () -> Unit,
) {
    val cfg = vm.config ?: return

    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Barre de résultats : correcte / incorrecte / pas encore répondu
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            vm.answers.forEach { a ->
                Box(
                    Modifier.size(20.dp).clip(CircleShape).background(
                        when (a) {
                            true -> Color(0xFF4CAF50)
                            false -> Color(0xFFF44336)
                            null -> Color.LightGray
                        }
                    )
                )
            }
        }

        if (vm.finished) {
            Text("Score : ${vm.score} / ${vm.questions.size}", style = MaterialTheme.typography.headlineMedium)
            Button(onClick = onFinish) { Text("Terminer") }
        } else {
            val q = vm.questions[vm.current]
            Text("Question ${vm.current + 1} / ${vm.questions.size}")
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(q.prompt, style = MaterialTheme.typography.displayMedium)
                if (cfg.withTts) {
                    IconButton(onClick = { onSpeak(q.prompt) }) {
                        Icon(
                            imageVector = Icons.Filled.VolumeUp,
                            contentDescription = "Écouter"
                        )
                    }
                }
            }
            q.hint?.let { Text("Aide : $it", style = MaterialTheme.typography.bodyLarge) }
            q.choices.forEachIndexed { i, choice ->
                Button(onClick = { vm.answer(i) }, modifier = Modifier.fillMaxWidth()) { Text(choice) }
            }
        }
    }
}