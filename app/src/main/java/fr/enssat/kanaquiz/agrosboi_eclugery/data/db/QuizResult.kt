package fr.enssat.kanaquiz.agrosboi_eclugery.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "quiz_result")
data class QuizResult(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val quizId: Long,            // identifie le quiz (ex. timestamp de début)
    val timestamp: Long,
    val characterType: String,
    val questionType: String,
    val difficulty: Int,         // grade du quiz (1 pour les kana)
    val correct: Boolean,
    val isFake: Boolean = false, // pour nettoyer uniquement les données de test
)