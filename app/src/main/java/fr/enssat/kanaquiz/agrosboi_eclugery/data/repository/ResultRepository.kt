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

    val results: Flow<List<QuizResult>> = dao.observeAll()

    val currentGrade: Flow<Double?> = results
        .map { GradeCalculator.grade(it) }
        .flowOn(Dispatchers.Default)

    val progression: Flow<List<Double>> = results
        .map { GradeCalculator.progression(it) }
        .flowOn(Dispatchers.Default)

    suspend fun save(result: QuizResult) = dao.insertAll(listOf(result))

    suspend fun saveAll(results: List<QuizResult>) = dao.insertAll(results)

    suspend fun deleteFakeResults() = dao.deleteFake()

    companion object {
        fun get(context: Context) =
            ResultRepository(AppDatabase.get(context).quizResultDao())
    }
}