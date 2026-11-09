package fr.enssat.kanaquiz.agrosboi_eclugery.domain.quiz

object QuizGenerator {

    private fun prompt(e: QuizEntry, t: QuestionType) = when (t) {
        QuestionType.CHAR_TO_ROMAJI, QuestionType.CHAR_TO_MEANING,
        QuestionType.CHAR_TO_READING -> e.character
        QuestionType.ROMAJI_TO_CHAR -> e.romaji
        QuestionType.MEANING_TO_CHAR -> e.meaning
        QuestionType.READING_TO_CHAR -> e.reading
    }

    private fun answer(e: QuizEntry, t: QuestionType) = when (t) {
        QuestionType.CHAR_TO_ROMAJI -> e.romaji
        QuestionType.CHAR_TO_MEANING -> e.meaning
        QuestionType.CHAR_TO_READING -> e.reading
        QuestionType.ROMAJI_TO_CHAR, QuestionType.MEANING_TO_CHAR,
        QuestionType.READING_TO_CHAR -> e.character
    }

    fun generate(
        pool: List<QuizEntry>,      // déjà filtré : grade >= g pour les kanji
        type: QuestionType,
        withHelp: Boolean,
        size: Int = 10,
        choiceCount: Int = 4,
    ): List<Question> {
        val usable = pool.filter { prompt(it, type) != null && answer(it, type) != null }
        return usable.shuffled().take(size).map { entry ->
            val good = answer(entry, type)!!
            val distractors = usable
                .filter { prompt(it, type) != prompt(entry, type) }   // ← nouvelle ligne
                .mapNotNull { answer(it, type) }
                .filter { it != good }
                .distinct()
                .shuffled()
                .take(choiceCount - 1)
            val choices = (distractors + good).shuffled()
            Question(
                prompt = prompt(entry, type)!!,
                choices = choices,
                correctIndex = choices.indexOf(good),
                // aide : donner la signification quand on demande la prononciation
                hint = if (withHelp && type == QuestionType.CHAR_TO_READING) entry.meaning else null,
            )
        }
    }
}