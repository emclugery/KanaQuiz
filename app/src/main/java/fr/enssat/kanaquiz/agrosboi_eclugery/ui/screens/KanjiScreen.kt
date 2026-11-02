package fr.enssat.kanaquiz.agrosboi_eclugery.ui.screens

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import fr.enssat.kanaquiz.agrosboi_eclugery.data.repository.KanaRepository
import fr.enssat.kanaquiz.agrosboi_eclugery.ui.components.CharacterCard
import fr.enssat.kanaquiz.agrosboi_eclugery.utils.TtsManager

@Composable
fun KanjiScreen(
    repository: KanaRepository,
    tts: TtsManager,
    modifier: Modifier = Modifier
) {

    val loadResult = remember(repository) {
        runCatching {
            repository.loadKanji()
        }
    }

    val kanjis = loadResult.getOrNull()

    if (kanjis == null) {

        Text(
            "Impossible de charger les kanji : " +
                    "${loadResult.exceptionOrNull()?.message}"
        )

        return
    }

    if (kanjis.isEmpty()) {
        Text("Aucun kanji disponible.")
        return
    }

    var index by rememberSaveable {
        mutableIntStateOf(0)
    }

    val current = kanjis[index.coerceIn(kanjis.indices)]

    val displayReadings = current.readings.joinToString("  ")

    CharacterCard(
        symbol = current.character,

        lines = listOf(
            current.meanings.joinToString(", "),
            displayReadings,
            "Grade : ${current.grade ?: "-"}"
        ),

        onSpeak = {

            val reading = current.readings.firstOrNull()
                ?.replace(Regex("[.!-]"), "")
                ?: current.character

            tts.speak(reading)
        },

        onPrevious = {
            index = (index - 1 + kanjis.size) % kanjis.size
        },

        onNext = {
            index = (index + 1) % kanjis.size
        },

        modifier = modifier
    )
}