package fr.enssat.kanaquiz.agrosboi_eclugery.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

@Composable
fun ProgressChart(points: List<Double>, modifier: Modifier = Modifier) {
    val lineColor = MaterialTheme.colorScheme.primary
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    Canvas(
        modifier
            .fillMaxWidth()
            .height(220.dp)
            .testTag("progress_chart")
            .semantics { contentDescription = "Graphique de progression : ${points.size} points" }
    ) {
        val w = size.width
        val h = size.height

        // repères à 0, 50 et 100
        listOf(0f, 50f, 100f).forEach { v ->
            val y = h - h * v / 100f
            drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 2f)
        }

        if (points.isNotEmpty()) {
            val stepX = if (points.size > 1) w / (points.size - 1) else 0f
            fun pos(i: Int) = Offset(i * stepX, (h - h * (points[i] / 100.0)).toFloat())

            val path = Path()
            points.indices.forEach { i ->
                val p = pos(i)
                if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
            }
            drawPath(path, lineColor, style = Stroke(width = 6f, cap = StrokeCap.Round))
            points.indices.forEach { i -> drawCircle(lineColor, radius = 8f, center = pos(i)) }
        }
    }
}