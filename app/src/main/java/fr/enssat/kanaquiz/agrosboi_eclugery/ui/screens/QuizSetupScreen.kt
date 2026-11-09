package fr.enssat.kanaquiz.agrosboi_eclugery.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import fr.enssat.kanaquiz.agrosboi_eclugery.domain.quiz.CharacterType
import fr.enssat.kanaquiz.agrosboi_eclugery.domain.quiz.QuizConfig
import fr.enssat.kanaquiz.agrosboi_eclugery.domain.quiz.label
import fr.enssat.kanaquiz.agrosboi_eclugery.domain.quiz.questionTypesFor

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuizSetupScreen(
    maxKanjiGrade: Int,                 // ex. kanjis.maxOf { it.grade ?: 1 }
    onStart: (QuizConfig) -> Unit,
) {
    var charType by remember { mutableStateOf(CharacterType.HIRAGANA) }
    var qType by remember { mutableStateOf(questionTypesFor(charType).first()) }
    var help by remember { mutableStateOf(false) }
    var tts by remember { mutableStateOf(false) }
    var grade by remember { mutableFloatStateOf(1f) }

    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Type de caractère", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CharacterType.entries.forEach { t ->
                FilterChip(
                    selected = charType == t,
                    onClick = { charType = t; qType = questionTypesFor(t).first() },
                    label = { Text(t.name.lowercase().replaceFirstChar { it.uppercase() }) },
                )
            }
        }

        Text("Type de question", style = MaterialTheme.typography.titleMedium)
        questionTypesFor(charType).forEach { q ->
            Row(verticalAlignment = Alignment.CenterVertically) {
                RadioButton(selected = qType == q, onClick = { qType = q })
                Text(q.label())
            }
        }

        if (charType == CharacterType.KANJI) {
            Text("Grade : ${grade.toInt()}", style = MaterialTheme.typography.titleMedium)
            Slider(
                value = grade, onValueChange = { grade = it },
                valueRange = 1f..maxKanjiGrade.toFloat(), steps = (maxKanjiGrade - 2).coerceAtLeast(0),
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            Switch(checked = help, onCheckedChange = { help = it }); Text("  Aide")
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Switch(checked = tts, onCheckedChange = { tts = it }); Text("  Text-to-speech")
        }

        Button(onClick = { onStart(QuizConfig(charType, qType, help, tts, grade.toInt())) }) {
            Text("Commencer le quiz")
        }
    }
}