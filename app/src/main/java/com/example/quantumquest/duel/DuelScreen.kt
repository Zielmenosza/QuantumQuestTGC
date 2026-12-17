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
    val game = duel
    val player = game.active() + 1
    val mint = Color(0xFF78E6C6)
    val ink = Color(0xFF0D1426)
    Surface(color = ink, contentColor = Color.White, modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.safeDrawingPadding().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("QUANTUM QUEST   /   LOCAL DUEL", color = mint, style = MaterialTheme.typography.labelLarge)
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
                        for (seat in listOf(1 - game.active(), game.active())) {
                            val label = if (seat == game.active()) "You" else "Rival"
                            Text("$label   ${game.hp(seat)} HP   •   ${game.shield(seat)} shield   •   ${game.remaining(seat)} left in deck")
                        }
                        Text(game.message(), color = mint)
                        if (game.hand().indices.none { game.canPlay(it) }) {
                            Text("No playable cards. End your turn.")
                        }
                        game.hand().forEachIndexed { slot, card ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(card.title, style = MaterialTheme.typography.titleMedium)
                                    Text(listOfNotNull(
                                        "${card.damage} damage".takeIf { card.damage > 0 },
                                        "+${card.shield} shield".takeIf { card.shield > 0 },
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
                                ) { Text("Play · ${card.cost}") }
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
