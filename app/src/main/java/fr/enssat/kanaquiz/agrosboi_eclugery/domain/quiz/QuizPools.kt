package fr.enssat.kanaquiz.agrosboi_eclugery.domain.quiz

import fr.enssat.kanaquiz.agrosboi_eclugery.data.model.Kana
import fr.enssat.kanaquiz.agrosboi_eclugery.data.model.Kanji

fun kanaPool(kanas: List<Kana>) =
    kanas.map { QuizEntry(character = it.character, romaji = it.romaji, grade = 1) }

fun kanjiPool(kanjis: List<Kanji>, minGrade: Int) =
    kanjis
        .filter { (it.grade ?: 9) <= minGrade }
        .map {
            QuizEntry(
                character = it.character,
                meaning = it.meanings.firstOrNull(),
                // on retire les marqueurs d'okurigana ("か.つ", "-が.ち")
                reading = it.readings.firstOrNull()?.replace(".", "")?.removePrefix("-"),
                grade = it.grade ?: 9,
            )
        }