package fr.enssat.kanaquiz.agrosboi_eclugery.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface QuizResultDao {
    @Insert
    suspend fun insertAll(results: List<QuizResult>)
    @Query("SELECT * FROM quiz_result ORDER BY timestamp ASC") fun observeAll(): Flow<List<QuizResult>>
    @Query("SELECT * FROM quiz_result ORDER BY timestamp ASC") suspend fun getAll(): List<QuizResult>
    @Query("DELETE FROM quiz_result WHERE isFake = 1") suspend fun deleteFake()
}