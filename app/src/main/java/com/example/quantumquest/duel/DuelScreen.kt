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
    var setup by rememberSaveable { mutableStateOf(true) }
    var mode by rememberSaveable { mutableStateOf(2) }
    var first by rememberSaveable { mutableStateOf(0) }
    var second by rememberSaveable { mutableStateOf(2) }
    val heroes = Duel.Hero.values()
    val modes = listOf("Pass and play", "Easy", "Normal", "Hard")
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
            Text("QUANTUM QUEST   /   DUEL   /   0.3", color = mint, style = MaterialTheme.typography.labelLarge)
            if (catalogue) {
                Button(onClick = { catalogue = false }) { Text("Back to duel") }
                AssetBackedCardHand()
            } else if (setup) {
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Choose your duel", style = MaterialTheme.typography.headlineMedium)
                    Text("Tap a selection to cycle through the options.")
                    Button(onClick = { mode = (mode + 1) % modes.size }) {
                        Text(if (mode == 0) modes[0] else "Solo · ${modes[mode]} AI")
                    }
                    Button(onClick = { first = (first + 1) % heroes.size }) {
                        Text("Player 1 · ${heroes[first].title}")
                    }
                    Text(heroes[first].power)
                    Button(onClick = { second = (second + 1) % heroes.size }) {
                        Text("Opponent · ${heroes[second].title}")
                    }
                    Text(heroes[second].power)
                    Text("Each hero has one free power per duel. Player 2 starts with 8 shield. Win by reducing the rival to 0 HP or defending a portal.")
                    TextButton(onClick = { catalogue = true }) { Text("Original card catalogue", color = mint) }
                }
                Button(modifier = Modifier.fillMaxWidth(), onClick = {
                    duel = Duel(System.nanoTime(), heroes[first], heroes[second]).also {
                        if (mode != 0) it.reveal()
                    }
                    setup = false
                }) { Text("Start duel") }
            } else if (game.winner() >= 0) {
                val victor = if (mode == 0) "Player ${game.winner() + 1}" else if (game.winner() == 0) "You" else "AI"
                Text("$victor · ${if (game.questWin()) "Portal victory" else "Combat victory"}",
                    style = MaterialTheme.typography.headlineMedium)
                Text("Round ${game.round()} · ${game.hero(game.winner()).title}")
                Text(game.message())
                Button(onClick = { setup = true }) { Text("New duel") }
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
                            Text("$label · ${game.hero(seat).title}   ${game.hp(seat)} HP   •   ${game.shield(seat)} shield   •   ${game.remaining(seat)} left in deck")
                            val quest = if (game.gate(seat) > 0)
                                "Portal: ${game.gate(seat)} enemy turns left · ${game.damageTaken(seat)}/${Duel.BREAK_DAMAGE} HP lost"
                            else "Charge: ${minOf(3, game.charges(seat))}/3 · ${Duel.Element.values().filter { game.charged(seat, it) }.joinToString { it.name.lowercase() }}"
                            Text(quest, color = mint, style = MaterialTheme.typography.bodySmall)
                        }
                        if (game.previous().isNotEmpty()) Text("Rival: ${game.previous()}")
                        if (game.gateEvent().isNotEmpty()) Text(game.gateEvent())
                        if (!game.used(game.active())) {
                            Text(game.hero(game.active()).power + " · once per duel")
                            Button(enabled = game.canPower(),
                                colors = ButtonDefaults.buttonColors(disabledContentColor = Color.LightGray),
                                onClick = { if (game.power()) duel = game }) { Text("Use hero power") }
                        }
                        Text("Play 3 different elements and spend ${Duel.GATE_COST} energy. Defend for 2 enemy turns. Losing ${Duel.BREAK_DAMAGE} HP in one enemy turn breaks the portal and clears charges.",
                            style = MaterialTheme.typography.bodySmall)
                        if (game.canOpen()) {
                            Button(onClick = { if (game.openGate()) duel = game }) {
                                Text("Open portal · ${Duel.GATE_COST}")
                            }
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
                    onClick = {
                        if (game.endTurn()) {
                            if (mode != 0 && game.winner() < 0) {
                                DuelBot.takeTurn(game, DuelBot.Level.values()[mode - 1])
                                if (game.winner() < 0) game.reveal()
                            }
                            duel = game
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("End turn") }
            }
        }
    }
}
