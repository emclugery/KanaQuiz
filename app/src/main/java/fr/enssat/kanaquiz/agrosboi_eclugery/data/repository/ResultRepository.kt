package fr.enssat.kanaquiz.agrosboi_eclugery.data.repository

import android.content.Context
import fr.enssat.kanaquiz.agrosboi_eclugery.data.db.AppDatabase
import fr.enssat.kanaquiz.agrosboi_eclugery.data.db.QuizResult
import fr.enssat.kanaquiz.agrosboi_eclugery.data.db.QuizResultDao
import fr.enssat.kanaquiz.agrosboi_eclugery.domain.stats.GradeCalculator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map

class ResultRepository(private val dao: QuizResultDao) {

    /** Tous les résultats, du plus ancien au plus récent, mis à jour automatiquement. */
    val results: Flow<List<QuizResult>> = dao.observeAll()

    /** Grade actuel (0 à 100), ou null s'il n'y a pas encore assez de réponses. */
    val currentGrade: Flow<Double?> = results
        .map { GradeCalculator.grade(it) }
        .flowOn(Dispatchers.Default)

    /** Un point par quiz, pour le graphique de progression. */
    val progression: Flow<List<Double>> = results
        .map { GradeCalculator.progression(it) }
        .flowOn(Dispatchers.Default)

    suspend fun save(result: QuizResult) = dao.insertAll(listOf(result))

    suspend fun saveAll(results: List<QuizResult>) = dao.insertAll(results)

    /** Utilisé par le test de nettoyage : ne supprime que les résultats factices. */
    suspend fun deleteFakeResults() = dao.deleteFake()

    companion object {
        fun get(context: Context) =
            ResultRepository(AppDatabase.get(context).quizResultDao())
    }
}