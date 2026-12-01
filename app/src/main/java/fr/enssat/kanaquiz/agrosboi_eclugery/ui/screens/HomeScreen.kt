package fr.enssat.kanaquiz.agrosboi_eclugery.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    grade: Double?,
    onGradeClick: () -> Unit,
    onLearn: () -> Unit,
    onQuiz: () -> Unit,
    onBattle: () -> Unit,
    onRemoteBattle: () -> Unit,
) {
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text("KanaQuiz", style = MaterialTheme.typography.displaySmall)

        Card(onClick = onGradeClick, modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp)) {
                Text("Ton grade", style = MaterialTheme.typography.titleMedium)
                Text(
                    grade?.let { "${it.toInt()} / 100" } ?: "Pas encore de grade",
                    style = MaterialTheme.typography.displayMedium,
                )
                if (grade == null) Text("Réponds à 10 questions pour obtenir ton grade.")
                else Text("Touche pour voir ta progression")
            }
        }

        Button(onClick = onQuiz, modifier = Modifier.fillMaxWidth()) { Text("Faire un quiz") }
        Button(onClick = onBattle, modifier = Modifier.fillMaxWidth()) { Text("Mode battle (2 joueurs)") }
        Button(onClick = onRemoteBattle, modifier = Modifier.fillMaxWidth()) { Text("Battle en ligne") }
        OutlinedButton(onClick = onLearn, modifier = Modifier.fillMaxWidth()) { Text("Apprendre les caractères") }
    }
}