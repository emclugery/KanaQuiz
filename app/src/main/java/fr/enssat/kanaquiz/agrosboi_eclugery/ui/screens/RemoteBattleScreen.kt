package fr.enssat.kanaquiz.agrosboi_eclugery.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import fr.enssat.kanaquiz.agrosboi_eclugery.data.remote.BattleProtocol

private val Good = Color(0xFF4CAF50)
private val Bad = Color(0xFFF44336)

@Composable
fun RemoteBattleScreen(
    vm: RemoteBattleViewModel,
    maxKanjiGrade: Int,
    onExit: () -> Unit,
) {
    Column(Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text("Battle en ligne", style = MaterialTheme.typography.headlineSmall)
        vm.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
        vm.info?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
        if (vm.busy) LinearProgressIndicator(Modifier.fillMaxWidth())

        when (vm.phase) {
            RemotePhase.LOGIN -> LoginPane(vm, maxKanjiGrade)
            RemotePhase.LOBBY -> LobbyPane(vm, maxKanjiGrade)
            RemotePhase.WAITING -> WaitingPane(vm)
            RemotePhase.PLAYING -> PlayingPane(vm)
            RemotePhase.FINISHED -> FinishedPane(vm, onExit)
        }
    }
}

@Composable
private fun GradeSlider(vm: RemoteBattleViewModel, maxKanjiGrade: Int, label: String) {
    Text("$label : ${vm.grade}", style = MaterialTheme.typography.titleMedium)
    Slider(
        value = vm.grade.toFloat(),
        onValueChange = { vm.grade = it.toInt() },
        valueRange = 1f..maxKanjiGrade.toFloat(),
        steps = (maxKanjiGrade - 2).coerceAtLeast(0),
    )
}

@Composable
private fun LoginPane(vm: RemoteBattleViewModel, maxKanjiGrade: Int) {
    OutlinedTextField(
        value = vm.pseudo, onValueChange = { vm.pseudo = it },
        label = { Text("Pseudo") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
    )
    OutlinedTextField(
        value = vm.clientId, onValueChange = { vm.clientId = it },
        label = { Text("clientId") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
    )
    OutlinedTextField(
        value = vm.clientSecret, onValueChange = { vm.clientSecret = it },
        label = { Text("clientSecret") }, singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        modifier = Modifier.fillMaxWidth(),
    )
    GradeSlider(vm, maxKanjiGrade, "Mon niveau (grade kanji)")
    Button(onClick = vm::connect, enabled = !vm.busy, modifier = Modifier.fillMaxWidth()) {
        Text("Se connecter")
    }
}

@Composable
private fun LobbyPane(vm: RemoteBattleViewModel, maxKanjiGrade: Int) {
    var roomName by remember { mutableStateOf("kanji-${vm.pseudo.trim()}") }

    Text("Créer une room (tu seras l'hôte)", style = MaterialTheme.typography.titleMedium)
    OutlinedTextField(
        value = roomName, onValueChange = { roomName = it },
        label = { Text("Nom de la room") }, singleLine = true, modifier = Modifier.fillMaxWidth(),
    )
    GradeSlider(vm, maxKanjiGrade, "Grade de la partie")
    Text("Nombre de questions : ${vm.amount}")
    Slider(
        value = vm.amount.toFloat(), onValueChange = { vm.amount = it.toInt() },
        valueRange = 3f..20f, steps = 16,
    )
    Button(onClick = { vm.createRoom(roomName) }, enabled = !vm.busy, modifier = Modifier.fillMaxWidth()) {
        Text("Créer et attendre un adversaire")
    }

    HorizontalDivider()
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text("Rooms disponibles", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        TextButton(onClick = vm::refreshRooms, enabled = !vm.busy) { Text("Rafraîchir") }
    }
    if (vm.rooms.isEmpty()) Text("Aucune room ouverte.")
    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        items(vm.rooms) { r ->
            OutlinedButton(onClick = { vm.joinRoom(r) }, enabled = !vm.busy, modifier = Modifier.fillMaxWidth()) {
                Text("Rejoindre « $r »")
            }
        }
    }
}

@Composable
private fun WaitingPane(vm: RemoteBattleViewModel) {
    val roleText = if (vm.role == RemoteRole.HOST) "hôte" else "invité"
    Text("Room « ${vm.room} » — tu es $roleText")
    Text("Adversaire : ${vm.opponent ?: "en attente…"}")
    CircularProgressIndicator()
    OutlinedButton(onClick = vm::leaveRoom) { Text("Quitter la room") }
}

@Composable
private fun PlayingPane(vm: RemoteBattleViewModel) {
    Text("${vm.pseudo.trim()} ${vm.myScore}  –  ${vm.opponentScore} ${vm.opponent ?: "?"}",
        style = MaterialTheme.typography.titleMedium)
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        vm.results.forEach { r ->
            Box(Modifier.size(16.dp).clip(CircleShape).background(
                when (r) { true -> Good; false -> Bad; null -> Color.LightGray }
            ))
        }
    }

    val q = vm.question
    if (q == null) {
        Text("En attente de la première question…")
        return
    }
    Text("Question ${vm.questionNumber + 1} / ${vm.results.size}")
    Text(
        if (q.kind == BattleProtocol.QUESTION_WORD) "Quel kanji signifie :" else "Que signifie ce kanji ?",
        style = MaterialTheme.typography.bodyMedium,
    )
    Text(q.enonce, style = MaterialTheme.typography.displaySmall)

    q.answers.forEach { a ->
        val color = when {
            vm.correctAnswer == a -> Good
            vm.correctAnswer != null && vm.myAnswer == a -> Bad
            vm.myAnswer == a -> MaterialTheme.colorScheme.tertiary
            else -> MaterialTheme.colorScheme.primary
        }
        Button(
            onClick = { vm.answer(a) },
            colors = ButtonDefaults.buttonColors(containerColor = color, disabledContainerColor = color),
            enabled = vm.myAnswer == null && vm.correctAnswer == null,
            modifier = Modifier.fillMaxWidth(),
        ) { Text(a, color = Color.White) }
    }
    if (vm.myAnswer != null && vm.correctAnswer == null) Text("En attente de l'adversaire…")
}

@Composable
private fun FinishedPane(vm: RemoteBattleViewModel, onExit: () -> Unit) {
    val (me, other) = vm.myScore to vm.opponentScore
    Text(
        when {
            me > other -> "Victoire ! $me – $other"
            me < other -> "Défaite… $me – $other"
            else -> "Égalité $me – $other"
        },
        style = MaterialTheme.typography.headlineMedium,
    )
    Button(onClick = { vm.leaveRoom() }, modifier = Modifier.fillMaxWidth()) { Text("Nouvelle battle") }
    OutlinedButton(onClick = { vm.leaveRoom(); onExit() }, modifier = Modifier.fillMaxWidth()) { Text("Accueil") }
}
