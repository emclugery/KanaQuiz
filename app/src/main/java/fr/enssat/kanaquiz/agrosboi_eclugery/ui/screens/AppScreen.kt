package fr.enssat.kanaquiz.agrosboi_eclugery.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import fr.enssat.kanaquiz.agrosboi_eclugery.data.repository.KanaRepository
import fr.enssat.kanaquiz.agrosboi_eclugery.domain.quiz.*
import fr.enssat.kanaquiz.agrosboi_eclugery.utils.TtsManager

enum class Dest { HOME, LEARN, SETUP, QUIZ, PROGRESS }

@Composable
fun AppScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val repository = remember { KanaRepository(context) }
    val tts = remember { TtsManager(context) }
    DisposableEffect(tts) { onDispose { tts.shutdown() } }

    // Instances partagées : l'écran de paramétrage et le quiz utilisent le même ViewModel
    val quizVm: QuizViewModel = viewModel()
    val homeVm: HomeViewModel = viewModel()
    val grade by homeVm.grade.collectAsState()
    val progression by homeVm.progression.collectAsState()

    var dest by rememberSaveable { mutableStateOf(Dest.HOME) }

    // Si le processus a été tué pendant un quiz, on revient à l'accueil
    LaunchedEffect(dest) {
        if (dest == Dest.QUIZ && quizVm.config == null) dest = Dest.HOME
    }

    BackHandler(enabled = dest != Dest.HOME) {
        if (dest == Dest.QUIZ) quizVm.reset()
        dest = Dest.HOME
    }

    // ⚠️ À adapter à ton KanaRepository (voir plus bas)
    val loaded = remember {
        runCatching {
            Triple(
                repository.loadKana("hiragana"),
                repository.loadKana("katakana"),
                repository.loadKanji(),
            )
        }
    }
    loaded.exceptionOrNull()?.let { e ->
        Text("Erreur de chargement : ${e::class.simpleName}\n${e.message}", modifier = modifier.padding(16.dp))
        return
    }
    val (hiragana, katakana, kanjis) = loaded.getOrThrow()
    val maxGrade = remember { kanjis.maxOfOrNull { it.grade ?: 1 } ?: 1 }

    Box(modifier.fillMaxSize()) {
        when (dest) {
            Dest.HOME -> HomeScreen(
                grade = grade,
                onGradeClick = { dest = Dest.PROGRESS },
                onLearn = { dest = Dest.LEARN },
                onQuiz = { dest = Dest.SETUP },
            )

            Dest.LEARN -> LearnScreen(repository, tts)

            Dest.SETUP -> QuizSetupScreen(
                maxKanjiGrade = maxGrade,
                onStart = { cfg ->
                    val pool = when (cfg.characterType) {
                        CharacterType.HIRAGANA -> kanaPool(hiragana)
                        CharacterType.KATAKANA -> kanaPool(katakana)
                        CharacterType.KANJI -> kanjiPool(kanjis, maxGrade = cfg.grade)
                    }
                    if (quizVm.start(pool, cfg)) {
                        dest = Dest.QUIZ
                    } else {
                        Toast.makeText(context, "Pas assez de caractères pour ce quiz", Toast.LENGTH_SHORT).show()
                    }
                },
            )

            Dest.QUIZ -> QuizScreen(
                vm = quizVm,
                onSpeak = { text -> tts.speak(text) },   // ⚠️ adapte au nom de ta méthode
                onFinish = { quizVm.reset(); dest = Dest.HOME },
            )

            Dest.PROGRESS -> ProgressScreen(points = progression, grade = grade)
        }
    }
}

/** Tes anciens onglets du TP 1, déplacés ici sans changement. */
@Composable
private fun LearnScreen(repository: KanaRepository, tts: TtsManager) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val titles = listOf("Hiragana", "Katakana", "Kanji")

    Column(Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTab) {
            titles.forEachIndexed { index, title ->
                Tab(selected = selectedTab == index, onClick = { selectedTab = index }, text = { Text(title) })
            }
        }
        Box(Modifier.weight(1f).fillMaxSize()) {
            when (selectedTab) {
                0 -> KanaScreen(script = "hiragana", repository = repository, tts = tts)
                1 -> KanaScreen(script = "katakana", repository = repository, tts = tts)
                2 -> KanjiScreen(repository = repository, tts = tts)
            }
        }
    }
}