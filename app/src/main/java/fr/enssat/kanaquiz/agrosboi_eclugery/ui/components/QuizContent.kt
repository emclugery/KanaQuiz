package fr.enssat.kanaquiz.agrosboi_eclugery.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import fr.enssat.kanaquiz.agrosboi_eclugery.domain.quiz.Question

@Composable
fun QuizContent(
    questions: List<Question>,
    current: Int,
    answers: List<Boolean?>,
    withTts: Boolean,
    onAnswer: (Int) -> Unit,
    onSpeak: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            answers.forEach { a ->
                Box(
                    Modifier.size(16.dp).clip(CircleShape).background(
                        when (a) {
                            true -> Color(0xFF4CAF50)
                            false -> Color(0xFFF44336)
                            null -> Color.LightGray
                        }
                    )
                )
            }
        }

        if (current >= questions.size) {
            Text("Terminé ! En attente de l'adversaire…", style = MaterialTheme.typography.titleMedium)
        } else {
            val q = questions[current]
            Text("Question ${current + 1} / ${questions.size}")
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(q.prompt, style = MaterialTheme.typography.displaySmall)
                if (withTts) {
                    IconButton(onClick = { onSpeak(q.prompt) }) {
                        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = "Écouter")
                    }
                }
            }
            q.hint?.let { Text("Aide : $it") }
            q.choices.forEachIndexed { i, choice ->
                Button(onClick = { onAnswer(i) }, modifier = Modifier.fillMaxWidth()) { Text(choice) }
            }
        }
    }
}