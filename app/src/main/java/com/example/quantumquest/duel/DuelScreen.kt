package com.example.quantumquest.duel

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import android.media.ToneGenerator

@Composable
fun DuelScreen(catalogueView: (@Composable () -> Unit)? = null) {
    WithQuestArt { DuelContent(catalogueView) }
}

@Composable
private fun DuelContent(catalogueView: (@Composable () -> Unit)?) {
    var duel by rememberSaveable {
        mutableStateOf(Duel(System.nanoTime()), neverEqualPolicy())
    }
    var setup by rememberSaveable { mutableStateOf(true) }
    var mode by rememberSaveable { mutableStateOf(2) }
    var first by rememberSaveable { mutableStateOf(0) }
    var second by rememberSaveable { mutableStateOf(2) }
    val heroes = Duel.Hero.values()
    val modes = listOf("Pass and play", "Easy", "Normal", "Hard", "Campaign")
    var catalogue by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val prefs = remember(context) { context.getSharedPreferences("duel-decks", 0) }
    var cleared by remember { mutableStateOf(Campaign.clamp(prefs.getInt("cleared", 0))) }
    var stage by rememberSaveable { mutableStateOf(minOf(cleared, 3)) }
    val campaign = mode == 4
    val encounter = Campaign.Stage.values()[stage]
    var sound by remember { mutableStateOf(prefs.getBoolean("cues", true)) }
    val cue = rememberCue(sound)
    var effectHero by remember { mutableStateOf<Duel.Hero?>(null) }
    fun readDeck(key: String): IntArray {
        val list = DeckList.decode(prefs.getString(key, null))
        return if (Campaign.legal(list, cleared)) list else DeckList.starter()
    }
    var edit by rememberSaveable { mutableStateOf(-1) }
    var deckOne by rememberSaveable { mutableStateOf(readDeck("p0")) }
    var deckTwo by rememberSaveable { mutableStateOf(readDeck("p1")) }
    var lane by rememberSaveable { mutableStateOf(Duel.Lane.NEXUS) }
    var event by remember { mutableStateOf(0) }
    var effectCard by remember { mutableStateOf<Duel.Card?>(null) }
    var effectLane by remember { mutableStateOf(Duel.Lane.NEXUS) }
    var effectText by remember { mutableStateOf("") }
    val mint = Color(0xFF78E6C6)
    val ink = Color(0xFF0D1426)
    Surface(color = ink, contentColor = Color.White, modifier = Modifier.fillMaxSize()) {
        val game = duel
        val player = game.active() + 1
        Column(
            modifier = Modifier.safeDrawingPadding().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("QUANTUM QUEST   /   DUEL   /   0.5", color = mint, style = MaterialTheme.typography.labelLarge)
            if (edit >= 0) {
                CollectionEditor(if (edit == 0) deckOne else deckTwo, cleared, save = { cards ->
                    prefs.edit().putString("p$edit", DeckList.encode(cards)).apply()
                    if (edit == 0) deckOne = cards else deckTwo = cards
                    edit = -1
                }, cancel = { edit = -1 })
            } else if (catalogue) {
                Button(onClick = { catalogue = false }) { Text("Back to duel") }
                catalogueView?.invoke()
            } else if (setup) {
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Choose your duel", style = MaterialTheme.typography.headlineMedium)
                    Text("Tap a selection to cycle through the options.")
                    Button(onClick = { mode = (mode + 1) % modes.size }) {
                        Text(if (campaign) "Campaign · $cleared/4 cleared" else if (mode == 0) modes[0] else "Solo · ${modes[mode]} AI")
                    }
                    Button(onClick = { first = (first + 1) % heroes.size }) {
                        Text("Player 1 · ${heroes[first].title}")
                    }
                    HeroPanel(heroes[first], "Your hero")
                    if (campaign) {
                        Button(onClick = { stage = (stage + 1) % minOf(4, cleared + 1) }) {
                            Text("Stage ${stage + 1} · ${encounter.title}")
                        }
                        HeroPanel(encounter.rival, "${encounter.rival.title} · ${encounter.level}")
                        Text("Boss shield bonus +${encounter.armor} · Reward: ${encounter.reward.title}")
                        Text("Campaign opponents bring fixed decks. Win to unlock the next stage.")
                    } else {
                        Button(onClick = { second = (second + 1) % heroes.size }) {
                            Text("Opponent · ${heroes[second].title}")
                        }
                        HeroPanel(heroes[second], "Rival")
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Combat sounds   ")
                        Switch(checked = sound, onCheckedChange = {
                            sound = it
                            prefs.edit().putBoolean("cues", it).apply()
                        })
                    }
                    Text("Collection & decks", color = mint, style = MaterialTheme.typography.titleMedium)
                    Text("Remove a card to make room for another. Tap Save to keep the deck on this device.")
                    Row {
                        TextButton(onClick = { edit = 0 }) { Text("Player 1 · ${deckOne.count { it > 0 }} types", color = mint) }
                        if (!campaign) TextButton(onClick = { edit = 1 }) { Text("Rival · ${deckTwo.count { it > 0 }} types", color = mint) }
                    }
                    Text("Each hero has one free power per duel. Player 2 starts with 8 shield. Win by reducing the rival to 0 HP or defending a portal.")
                    if (catalogueView != null) TextButton(onClick = { catalogue = true }) { Text("Original card catalogue", color = mint) }
                }
                Button(modifier = Modifier.fillMaxWidth(), onClick = {
                    duel = (if (campaign) Campaign.start(System.nanoTime(), cleared, stage, heroes[first], deckOne)
                        else Duel(System.nanoTime(), heroes[first], heroes[second], deckOne, deckTwo)).also {
                        if (mode != 0) it.reveal()
                    }
                    event = 0
                    lane = Duel.Lane.NEXUS
                    setup = false
                }) { Text("Start duel") }
            } else if (game.winner() >= 0) {
                LaunchedEffect(game) {
                    cue(if (game.winner() == 0) ToneGenerator.TONE_PROP_ACK else ToneGenerator.TONE_PROP_NACK)
                    if (campaign) {
                        val next = Campaign.after(cleared, stage, game.winner())
                        if (next > cleared) {
                            prefs.edit().putInt("cleared", next).apply()
                            cleared = next
                        }
                    }
                }
                val victor = if (mode == 0) "Player ${game.winner() + 1}" else if (game.winner() == 0) "You" else "AI"
                Text("$victor · ${if (game.questWin()) "Portal victory" else "Combat victory"}",
                    style = MaterialTheme.typography.headlineMedium)
                Text("Round ${game.round()} · ${game.hero(game.winner()).title}")
                Text(game.message())
                if (campaign && game.winner() == 0) {
                    Art(35, "Reward chest", Modifier.size(72.dp))
                    Text("Collection · ${encounter.reward.title} available", color = mint)
                }
                Button(onClick = {
                    if (campaign) stage = minOf(3, cleared)
                    setup = true
                }) { Text("Return to setup") }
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
                    if (catalogueView != null) TextButton(onClick = { catalogue = true }) { Text("Original card catalogue", color = mint) }
                }
            } else {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Player $player  /  Turn ${game.turn()}", style = MaterialTheme.typography.titleMedium)
                    Text("${game.energy()} / ${game.capacity()} energy", color = mint)
                }
                key(game.turn()) {
                    var tactics by rememberSaveable(game.turn()) { mutableStateOf(false) }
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
                        Lanes(game, lane, event) { lane = it }
                        TextButton(onClick = { tactics = !tactics }) {
                            Text(if (tactics) "Show cards" else "Sentinels · Hero power · Portal", color = mint)
                        }
                        if (tactics) {
                            if (!game.used(game.active())) {
                                Text(game.hero(game.active()).power + " · once per duel")
                                Button(enabled = game.canPower(),
                                    colors = ButtonDefaults.buttonColors(disabledContentColor = Color.LightGray),
                                    onClick = { if (game.power()) {
                                        effectCard = null
                                        effectHero = game.hero(game.active())
                                        effectText = game.message()
                                        cue(ToneGenerator.TONE_PROP_ACK)
                                        event++
                                        duel = game
                                    } }) { Text("Use hero power") }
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
                                                onClick = {
                                                    if (quantum.observe()) {
                                                        effectHero = null
                                                        cue(ToneGenerator.TONE_PROP_BEEP2)
                                                        effectCard = null
                                                        effectText = quantum.lastObservation()
                                                        event++
                                                        duel = quantum
                                                    }
                                                }) { Text("Observe · 1") }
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
                        } else {
                            if (game.hand().indices.none { game.canPlay(it) }) {
                                Text("No playable cards. Check abilities or end your turn.")
                            }
                            Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                game.hand().forEachIndexed { slot, card ->
                                    BattleCard(card, game.cost(card), game.damage(card, lane),
                                        game.protection(card, lane), Modifier.width(164.dp)) {
                                        Button(
                                            enabled = game.canPlay(slot),
                                            onClick = {
                                                if (game.play(slot, lane)) {
                                                    effectHero = null
                                                    cue(if (card.damage > 0) ToneGenerator.TONE_PROP_BEEP else ToneGenerator.TONE_PROP_ACK)
                                                    effectCard = card
                                                    effectLane = lane
                                                    effectText = card.title + " → " + lane.name
                                                    event++
                                                    duel = game
                                                }
                                            },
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
                        Text(game.message(), color = mint)
                    }
                }
                Button(
                    onClick = {
                        if (game.endTurn()) {
                            event = 0
                            lane = Duel.Lane.NEXUS
                            if (mode != 0 && game.winner() < 0) {
                                val hpBefore = game.hp(0)
                                val usedBefore = game.used(1)
                                DuelBot.takeTurn(game, if (campaign) encounter.level else DuelBot.Level.values()[mode - 1])
                                if (game.hp(0) < hpBefore) cue(ToneGenerator.TONE_PROP_NACK)
                                if (!usedBefore && game.used(1)) {
                                    effectHero = game.hero(1)
                                    effectCard = null
                                    effectText = "${game.hero(1).title} · ${game.hero(1).power}"
                                    event = game.turn() * 100
                                }
                                if (game.winner() < 0) game.reveal()
                            }
                            duel = game
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) { Text("End turn") }
            }
        }
        if (event != 0 && !game.covered() && !setup) {
            Pulse(event, effectCard, effectLane, effectText, effectHero)
        }
    }
}
