package fr.enssat.kanaquiz.agrosboi_eclugery.domain.stats

import fr.enssat.kanaquiz.agrosboi_eclugery.data.db.QuizResult

object GradeCalculator {
    const val WINDOW = 50
    const val MIN_ANSWERS = 10

    /** results triés du plus ancien au plus récent. Renvoie null si pas assez de données. */
    fun grade(results: List<QuizResult>): Double? {
        val window = results.takeLast(WINDOW)
        if (window.size < MIN_ANSWERS) return null
        var total = 0.0
        var good = 0.0
        window.forEachIndexed { i, r ->
            val recency = if (window.size == 1) 1.0 else 0.5 + 0.5 * i / (window.size - 1)
            val weight = (1 + 0.25 * (r.difficulty - 1)) * recency
            total += weight
            if (r.correct) good += weight
        }
        return 100 * good / total
    }

    /** Un point par quiz : le grade juste après ce quiz (pour le graphique). */
    fun progression(results: List<QuizResult>): List<Double> {
        val quizEnds = results.indices.filter { i ->
            i == results.lastIndex || results[i + 1].quizId != results[i].quizId
        }
        return quizEnds.mapNotNull { end -> grade(results.subList(0, end + 1)) }
    }
}