package com.example.quantumquest.duel

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.quantumquest.Model.AssetBackedCardHand

@Composable
fun DuelScreen() {
    var duel by rememberSaveable {
        mutableStateOf(Duel(System.nanoTime()), neverEqualPolicy())
    }
    var catalogue by rememberSaveable { mutableStateOf(false) }
    val mint = Color(0xFF78E6C6)
    val ink = Color(0xFF0D1426)
    Surface(color = ink, contentColor = Color.White, modifier = Modifier.fillMaxSize()) {
        val game = duel
        val player = game.active() + 1
        Column(
            modifier = Modifier.safeDrawingPadding().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("QUANTUM QUEST   /   LOCAL DUEL   /   0.2", color = mint, style = MaterialTheme.typography.labelLarge)
            if (catalogue) {
                Button(onClick = { catalogue = false }) { Text("Back to duel") }
                AssetBackedCardHand()
            } else if (game.winner() >= 0) {
                Text("Player ${game.winner() + 1} wins", style = MaterialTheme.typography.headlineMedium)
                Text(game.message())
                Button(onClick = { duel = Duel(System.nanoTime()) }) { Text("New duel") }
            } else if (game.covered()) {
                Column(
                    Modifier.weight(1f).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
                ) {
                    Text("Pass to Player $player", style = MaterialTheme.typography.headlineMedium)
                    Text("Turn ${game.turn()}  •  ${game.energy()} energy")
                    Text("${game.room().title} · ${game.room().rule}", color = mint)
                    Text("Reduce your opponent to 0 HP. Shields absorb damage first. Energy refills and grows each round. Empty decks cause increasing HP loss.")
                    Button(onClick = { if (game.reveal()) duel = game }) { Text("Reveal my hand") }
                    TextButton(onClick = { catalogue = true }) { Text("Original card catalogue", color = mint) }
                }
            } else {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Player $player  /  Turn ${game.turn()}", style = MaterialTheme.typography.titleMedium)
                    Text("${game.energy()} / ${game.capacity()} energy", color = mint)
                }
                key(game.turn()) {
                    Column(
                        Modifier.weight(1f).verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text("${game.room().title}   /   Round ${game.round()}", color = mint)
                        Text(game.room().rule)
                        Text("Next room: ${game.nextRoom().title} · Rounds left: ${game.roundsLeft()}",
                            style = MaterialTheme.typography.bodySmall)
                        for (seat in listOf(1 - game.active(), game.active())) {
                            val label = if (seat == game.active()) "You" else "Rival"
                            Text("$label   ${game.hp(seat)} HP   •   ${game.shield(seat)} shield   •   ${game.remaining(seat)} left in deck")
                        }
                        Surface(color = Color(0xFF1C2A45), contentColor = Color.White,
                            shape = MaterialTheme.shapes.medium) {
                            val quantum = duel
                            Column(Modifier.fillMaxWidth().padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(if (quantum.linked()) "Entangled Sentinels" else "Quantum Sentinels",
                                    style = MaterialTheme.typography.titleMedium, color = mint)
                                for (seat in listOf(quantum.active(), 1 - quantum.active())) {
                                    val label = if (seat == quantum.active()) "You" else "Rival"
                                    val odds = quantum.strikeChance(seat)
                                    val status = when (quantum.state(seat)) {
                                        Duel.State.PENDING -> "$odds% strike · ${100 - odds}% guard"
                                        Duel.State.STRIKE -> "Strike resolved"
                                        Duel.State.GUARD -> "Guard resolved"
                                    }
                                    Text("$label   $status")
                                }
                                if (quantum.state(quantum.active()) == Duel.State.PENDING) {
                                    Text("Strike deals ${quantum.strike()} damage. Guard adds ${quantum.guard()} shield. Fire adds 20 points to strike odds. Water subtracts 20. Odds stay between 10% and 90%.",
                                        style = MaterialTheme.typography.bodySmall)
                                    if (quantum.canEntangle() || quantum.linked()) {
                                        Text("Entangle for free. Your rival’s Fire lowers your strike odds and their Water raises them. Either player can observe. One guards before the other strikes.",
                                            style = MaterialTheme.typography.bodySmall)
                                    }
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(enabled = quantum.canObserve(),
                                            colors = ButtonDefaults.buttonColors(containerColor = mint, contentColor = ink,
                                                disabledContainerColor = ink, disabledContentColor = Color.LightGray),
                                            onClick = { if (quantum.observe()) duel = quantum }) { Text("Observe · 1") }
                                        if (quantum.canEntangle()) {
                                            TextButton(onClick = { if (quantum.entangle()) duel = quantum }) {
                                                Text("Entangle", color = mint)
                                            }
                                        }
                                    }
                                } else {
                                    Text("New Sentinel next room.", style = MaterialTheme.typography.bodySmall)
                                }
                                if (quantum.lastObservation().isNotEmpty()) {
                                    Text(quantum.lastObservation(), style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                        Text(game.message(), color = mint)
                        if (game.hand().indices.none { game.canPlay(it) }) {
                            Text(if (game.canObserve()) "Observe or end your turn." else "No playable cards.")
                        }
                        game.hand().forEachIndexed { slot, card ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text("${card.title} · ${card.element.name.lowercase()}", style = MaterialTheme.typography.titleMedium)
                                    Text(listOfNotNull(
                                        "${game.damage(card)} damage".takeIf { game.damage(card) > 0 },
                                        "+${game.protection(card)} shield".takeIf { game.protection(card) > 0 },
                                        "+${card.heal} HP".takeIf { card.heal > 0 }
                                    ).joinToString("  •  "), style = MaterialTheme.typography.bodySmall)
                                }
                                Button(
                                    enabled = game.canPlay(slot),
                                    onClick = { if (game.play(slot)) duel = game },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = mint, contentColor = ink,
                                        disabledContainerColor = Color(0xFF273450),
                                        disabledContentColor = Color(0xFFBAC7E2),
                                    ),
                                ) { Text("Play · ${game.cost(card)}") }
                            }
                        }
                    }
                }
                Button(
                    onClick = { if (game.endTurn()) duel = game },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("End turn") }
            }
        }
    }
}
