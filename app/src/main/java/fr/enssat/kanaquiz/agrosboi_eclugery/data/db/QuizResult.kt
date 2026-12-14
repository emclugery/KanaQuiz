package fr.enssat.kanaquiz.agrosboi_eclugery.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "quiz_result")
data class QuizResult(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val quizId: Long,
    val timestamp: Long,
    val characterType: String,
    val questionType: String,
    val difficulty: Int,
    val correct: Boolean,
    val isFake: Boolean = false,
)