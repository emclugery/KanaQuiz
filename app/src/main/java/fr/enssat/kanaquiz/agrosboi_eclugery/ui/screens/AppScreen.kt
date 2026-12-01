package fr.enssat.kanaquiz.agrosboi_eclugery.ui.screens

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import fr.enssat.kanaquiz.agrosboi_eclugery.data.repository.KanaRepository
import fr.enssat.kanaquiz.agrosboi_eclugery.domain.quiz.CharacterType
import fr.enssat.kanaquiz.agrosboi_eclugery.domain.quiz.QuizConfig
import fr.enssat.kanaquiz.agrosboi_eclugery.domain.quiz.kanaPool
import fr.enssat.kanaquiz.agrosboi_eclugery.domain.quiz.kanjiPool
import fr.enssat.kanaquiz.agrosboi_eclugery.utils.TtsManager

enum class Dest { HOME, LEARN, SETUP, QUIZ, PROGRESS, BATTLE_SETUP, BATTLE, REMOTE_BATTLE }

@Composable
fun AppScreen(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val repository = remember { KanaRepository(context) }
    val tts = remember { TtsManager(context) }
    DisposableEffect(tts) { onDispose { tts.shutdown() } }

    // ViewModels partagés entre les écrans
    val quizVm: QuizViewModel = viewModel()
    val homeVm: HomeViewModel = viewModel()
    val battleVm: BattleViewModel = viewModel()
    val remoteVm: RemoteBattleViewModel = viewModel()
    val grade by homeVm.grade.collectAsState()
    val progression by homeVm.progression.collectAsState()

    var dest by rememberSaveable { mutableStateOf(Dest.HOME) }

    // Si le processus a été tué pendant un quiz ou un battle, on revient à l'accueil
    LaunchedEffect(dest) {
        if (dest == Dest.QUIZ && quizVm.config == null) dest = Dest.HOME
        if (dest == Dest.BATTLE && battleVm.config == null) dest = Dest.HOME
    }

    BackHandler(enabled = dest != Dest.HOME) {
        if (dest == Dest.QUIZ) quizVm.reset()
        if (dest == Dest.BATTLE) battleVm.reset()
        if (dest == Dest.REMOTE_BATTLE) remoteVm.leaveRoom()
        dest = Dest.HOME
    }

    // Chargement des données (affiche l'erreur à l'écran au lieu de planter)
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
        Text(
            "Erreur de chargement : ${e::class.simpleName}\n${e.message}",
            modifier = modifier.padding(16.dp),
        )
        return
    }
    val (hiragana, katakana, kanjis) = loaded.getOrThrow()
    val maxGrade = remember { kanjis.maxOfOrNull { it.grade ?: 1 } ?: 1 }

    // Pool de caractères selon la configuration (quiz et battle)
    fun buildPool(cfg: QuizConfig) = when (cfg.characterType) {
        CharacterType.HIRAGANA -> kanaPool(hiragana)
        CharacterType.KATAKANA -> kanaPool(katakana)
        CharacterType.KANJI -> kanjiPool(kanjis, maxGrade = cfg.grade)
    }

    remoteVm.setPool { g -> kanjiPool(kanjis, maxGrade = g) }

    Box(modifier.fillMaxSize()) {
        when (dest) {
            Dest.HOME -> HomeScreen(
                grade = grade,
                onGradeClick = { dest = Dest.PROGRESS },
                onLearn = { dest = Dest.LEARN },
                onQuiz = { dest = Dest.SETUP },
                onBattle = { dest = Dest.BATTLE_SETUP },
                onRemoteBattle = { dest = Dest.REMOTE_BATTLE },
            )

            Dest.LEARN -> LearnScreen(repository, tts)

            Dest.SETUP -> QuizSetupScreen(
                maxKanjiGrade = maxGrade,
                onStart = { cfg ->
                    if (quizVm.start(buildPool(cfg), cfg)) {
                        dest = Dest.QUIZ
                    } else {
                        Toast.makeText(context, "Pas assez de caractères pour ce quiz", Toast.LENGTH_SHORT).show()
                    }
                },
            )

            Dest.QUIZ -> QuizScreen(
                vm = quizVm,
                onSpeak = { text -> tts.speak(text) },
                onFinish = { quizVm.reset(); dest = Dest.HOME },
            )

            Dest.PROGRESS -> ProgressScreen(points = progression, grade = grade)

            Dest.BATTLE_SETUP -> QuizSetupScreen(
                maxKanjiGrade = maxGrade,
                onStart = { cfg ->
                    if (battleVm.start(buildPool(cfg), cfg)) {
                        dest = Dest.BATTLE
                    } else {
                        Toast.makeText(context, "Pas assez de caractères pour ce quiz", Toast.LENGTH_SHORT).show()
                    }
                },
            )

            Dest.BATTLE -> BattleScreen(
                vm = battleVm,
                onSpeak = { text -> tts.speak(text) },
                onFinish = { battleVm.reset(); dest = Dest.HOME },
            )

            Dest.REMOTE_BATTLE -> RemoteBattleScreen(
                vm = remoteVm,
                maxKanjiGrade = maxGrade,
                onExit = { dest = Dest.HOME },
            )
        }
    }
}

/** Écran d'apprentissage : les trois onglets du TP 1. */
@Composable
private fun LearnScreen(repository: KanaRepository, tts: TtsManager) {
    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    val titles = listOf("Hiragana", "Katakana", "Kanji")

    Column(Modifier.fillMaxSize()) {
        TabRow(selectedTabIndex = selectedTab) {
            titles.forEachIndexed { index, title ->
                Tab(
                    selected = selectedTab == index,
                    onClick = { selectedTab = index },
                    text = { Text(title) },
                )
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