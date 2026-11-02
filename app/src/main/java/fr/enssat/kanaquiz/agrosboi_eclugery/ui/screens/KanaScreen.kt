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
fun KanaScreen(
    script: String,
    repository: KanaRepository,
    tts: TtsManager,
    modifier: Modifier = Modifier
) {

    val loadResult = remember(script, repository) {
        runCatching {
            repository.loadKana(script)
        }
    }

    val kanas = loadResult.getOrNull()

    if (kanas == null) {

        Text(
            "Impossible de charger les $script : " +
                    "${loadResult.exceptionOrNull()?.message}"
        )

        return
    }

    if (kanas.isEmpty()) {
        Text("Aucun caractère disponible.")
        return
    }

    var index by rememberSaveable(script) {
        mutableIntStateOf(0)
    }

    val current = kanas[index.coerceIn(kanas.indices)]

    CharacterCard(
        symbol = current.character,

        lines = listOf(current.romaji),

        onSpeak = {
            tts.speak(current.character)
        },

        onPrevious = {
            index = (index - 1 + kanas.size) % kanas.size
        },

        onNext = {
            index = (index + 1) % kanas.size
        },

        modifier = modifier
    )
}