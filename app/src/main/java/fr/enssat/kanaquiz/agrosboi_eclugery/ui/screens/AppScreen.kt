package fr.enssat.kanaquiz.agrosboi_eclugery.ui.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import fr.enssat.kanaquiz.agrosboi_eclugery.data.repository.KanaRepository
import fr.enssat.kanaquiz.agrosboi_eclugery.utils.TtsManager

@Composable
fun AppScreen(modifier: Modifier = Modifier) {

    val context = LocalContext.current

    val repository = remember {
        KanaRepository(context)
    }

    val tts = remember {
        TtsManager(context)
    }

    DisposableEffect(tts) {
        onDispose {
            tts.shutdown()
        }
    }

    var selectedTab by rememberSaveable {
        mutableIntStateOf(0)
    }

    val titles = listOf(
        "Hiragana",
        "Katakana",
        "Kanji"
    )

    Column(
        modifier = modifier.fillMaxSize()
    ) {

        TabRow(selectedTabIndex = selectedTab) {

            titles.forEachIndexed { index, title ->

                Tab(
                    selected = selectedTab == index,

                    onClick = {
                        selectedTab = index
                    },

                    text = {
                        Text(title)
                    }
                )
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxSize()
        ) {

            when (selectedTab) {

                0 -> KanaScreen(
                    script = "hiragana",
                    repository = repository,
                    tts = tts
                )

                1 -> KanaScreen(
                    script = "katakana",
                    repository = repository,
                    tts = tts
                )

                2 -> KanjiScreen(
                    repository = repository,
                    tts = tts
                )
            }
        }
    }
}