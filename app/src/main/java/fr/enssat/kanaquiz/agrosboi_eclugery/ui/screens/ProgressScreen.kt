package fr.enssat.kanaquiz.agrosboi_eclugery.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import fr.enssat.kanaquiz.agrosboi_eclugery.ui.components.ProgressChart

@Composable
fun ProgressScreen(points: List<Double>, grade: Double?) {
    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Ta progression", style = MaterialTheme.typography.headlineMedium)
        Text(grade?.let { "Grade actuel : ${it.toInt()} / 100" } ?: "Pas encore de grade")
        if (points.isEmpty()) {
            Text("Fais quelques quiz pour voir ta progression.")
        } else {
            ProgressChart(points)
            Text("Un point par quiz terminé.", style = MaterialTheme.typography.bodySmall)
        }
    }
}