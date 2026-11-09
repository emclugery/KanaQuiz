package fr.enssat.kanaquiz.agrosboi_eclugery.data.repository

import android.content.Context
import fr.enssat.kanaquiz.agrosboi_eclugery.R
import fr.enssat.kanaquiz.agrosboi_eclugery.data.model.Kana
import fr.enssat.kanaquiz.agrosboi_eclugery.data.model.Kanji
import fr.enssat.kanaquiz.agrosboi_eclugery.data.model.KanjiDto
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json

@Serializable
private data class KanaDto(val char: String, val romaji: String)

class KanaRepository(context: Context) {

    private val appContext = context.applicationContext

    private val json = Json { ignoreUnknownKeys = true }

    private fun readJson(resourceId: Int): String =
        appContext.resources
            .openRawResource(resourceId)
            .bufferedReader()
            .use { it.readText() }

    // Chargement des kanji (inchangé)
    fun loadKanji(): List<Kanji> {
        val entries: Map<String, KanjiDto> = json.decodeFromString(readJson(R.raw.kanji_jouyou))

        return entries.map { (character, dto) ->
            Kanji(
                character = character,
                grade = dto.grade,
                meanings = dto.meanings.orEmpty(),
                readings = dto.readingsOn.orEmpty() + dto.readingsKun.orEmpty()
            )
        }
    }

    // Chargement des hiragana ou katakana
    // Structure : script -> groupe -> ligne -> liste de {char, romaji}
    fun loadKana(script: String): List<Kana> {
        require(script == "hiragana" || script == "katakana") {
            "Type de kana inconnu : $script"
        }

        val root: Map<String, Map<String, Map<String, List<KanaDto>>>> =
            json.decodeFromString(readJson(R.raw.kana_data))

        val groups = root[script]
            ?: error("Section « $script » absente de kana_data.json")

        return groups.values
            .flatMap { lines -> lines.values.flatten() }
            .map { Kana(character = it.char, romaji = it.romaji) }
            .distinctBy { it.character }
    }
}