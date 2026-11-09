package fr.enssat.kanaquiz.agrosboi_eclugery.domain.quiz

enum class CharacterType { HIRAGANA, KATAKANA, KANJI }

enum class QuestionType {
    CHAR_TO_ROMAJI, ROMAJI_TO_CHAR,
    CHAR_TO_MEANING, MEANING_TO_CHAR,
    CHAR_TO_READING, READING_TO_CHAR
}

// Entrée générique : remplie depuis Kana ou Kanji
data class QuizEntry(
    val character: String,
    val romaji: String? = null,
    val meaning: String? = null,
    val reading: String? = null,
    val grade: Int = 1,
)

data class Question(
    val prompt: String,
    val choices: List<String>,
    val correctIndex: Int,
    val hint: String?,
)

data class QuizConfig(
    val characterType: CharacterType,
    val questionType: QuestionType,
    val withHelp: Boolean,
    val withTts: Boolean,
    val grade: Int = 1,        // utilisé seulement pour les kanji
)

fun questionTypesFor(type: CharacterType): List<QuestionType> = when (type) {
    CharacterType.HIRAGANA, CharacterType.KATAKANA ->
        listOf(QuestionType.CHAR_TO_ROMAJI, QuestionType.ROMAJI_TO_CHAR)
    CharacterType.KANJI -> listOf(
        QuestionType.CHAR_TO_MEANING, QuestionType.MEANING_TO_CHAR,
        QuestionType.CHAR_TO_READING, QuestionType.READING_TO_CHAR,
    )
}

fun QuestionType.label() = when (this) {
    QuestionType.CHAR_TO_ROMAJI -> "Caractère → romaji"
    QuestionType.ROMAJI_TO_CHAR -> "Romaji → caractère"
    QuestionType.CHAR_TO_MEANING -> "Caractère → signification"
    QuestionType.MEANING_TO_CHAR -> "Signification → caractère"
    QuestionType.CHAR_TO_READING -> "Caractère → prononciation"
    QuestionType.READING_TO_CHAR -> "Prononciation → caractère"
}