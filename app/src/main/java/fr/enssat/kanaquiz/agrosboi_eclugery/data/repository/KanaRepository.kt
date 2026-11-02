package fr.enssat.kanaquiz.agrosboi_eclugery.data.repository

import android.content.Context
import fr.enssat.kanaquiz.agrosboi_eclugery.R
import fr.enssat.kanaquiz.agrosboi_eclugery.data.model.Kana
import fr.enssat.kanaquiz.agrosboi_eclugery.data.model.Kanji
import fr.enssat.kanaquiz.agrosboi_eclugery.data.model.KanjiDto
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull

class KanaRepository(context: Context) {

    private val appContext = context.applicationContext

    private val json = Json {
        ignoreUnknownKeys = true
    }

    private fun readJson(resourceId: Int): String {
        return appContext.resources
            .openRawResource(resourceId)
            .bufferedReader()
            .use { it.readText() }
    }

    // Chargement des kanji
    fun loadKanji(): List<Kanji> {

        val content = readJson(R.raw.kanji_jouyou)

        val entries: Map<String, KanjiDto> =
            json.decodeFromString(content)

        return entries.map { (character, dto) ->

            Kanji(
                character = character,
                grade = dto.grade,
                meanings = dto.meanings.orEmpty(),
                readings = dto.readingsOn.orEmpty() +
                        dto.readingsKun.orEmpty()
            )
        }
    }

    // Chargement des hiragana ou katakana
    fun loadKana(script: String): List<Kana> {

        require(script == "hiragana" || script == "katakana") {
            "Type de kana inconnu : $script"
        }

        val root = json.parseToJsonElement(
            readJson(R.raw.kana_data)
        )

        val selected = selectKanaSection(root, script)

        val result = when (selected) {

            is JsonArray -> {
                selected.mapNotNull {
                    it.toKana(script)
                }
            }

            is JsonObject -> {
                selected.mapNotNull { (key, value) ->
                    value.toKana(script, key)
                }
            }

            else -> emptyList()
        }.distinctBy { it.character }

        check(result.isNotEmpty()) {
            "Aucun caractère $script trouvé dans kana_data.json"
        }

        return result
    }

    private fun selectKanaSection(
        root: JsonElement,
        script: String
    ): JsonElement {

        if (root !is JsonObject) {
            return root
        }

        root[script]?.let {
            return it
        }

        for (key in listOf("characters", "data", "kana")) {

            val nested = root[key] ?: continue

            if (nested is JsonArray) {
                return nested
            }

            if (nested is JsonObject) {
                nested[script]?.let {
                    return it
                }
            }
        }

        return root
    }

    private fun JsonElement.toKana(
        script: String,
        fallbackCharacter: String? = null
    ): Kana? {

        if (this is JsonObject) {

            val character = (
                    this["character"]
                        ?: this["kana"]
                        ?: this["symbol"]
                    ).asText() ?: fallbackCharacter ?: return null

            val itemScript = (
                    this["script"]
                        ?: this["type"]
                        ?: this["category"]
                    ).asText()

            if (itemScript != null && itemScript.lowercase() != script) {
                return null
            }

            if (itemScript == null && !belongsToScript(character, script)) {
                return null
            }

            val romaji = (
                    this["romaji"]
                        ?: this["romanji"]
                        ?: this["reading"]
                    ).asTextList().joinToString(", ")

            if (romaji.isBlank()) {
                return null
            }

            return Kana(character, romaji)
        }

        if (fallbackCharacter != null &&
            belongsToScript(fallbackCharacter, script)
        ) {

            val romaji = asTextList().joinToString(", ")

            if (romaji.isNotBlank()) {
                return Kana(fallbackCharacter, romaji)
            }
        }

        return null
    }

    private fun belongsToScript(
        character: String,
        script: String
    ): Boolean {

        val codePoint = character.firstOrNull()?.code ?: return false

        return when (script) {
            "hiragana" -> codePoint in 0x3040..0x309F

            "katakana" -> codePoint in 0x30A0..0x30FF ||
                    codePoint in 0xFF66..0xFF9D

            else -> false
        }
    }

    private fun JsonElement?.asText(): String? {
        return (this as? JsonPrimitive)?.contentOrNull
    }

    private fun JsonElement?.asTextList(): List<String> {

        return when (this) {

            null, JsonNull -> emptyList()

            is JsonArray -> mapNotNull {
                it.asText()
            }

            else -> listOfNotNull(asText())
        }
    }
}