package com.example.quantumquest.duel

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.*

private val gold = Color(0xFFFFD58A)
private val panel = Color(0xFF192843)
private val accents = listOf(0xFFFF8967, 0xFF67DAFF, 0xFF9ADD91, 0xFFCFADFF, 0xFFED8DCF, 0xFF63F2D9)
private fun tint(card: Duel.Card) = Color(accents[card.element.ordinal])

// Element emblems and a separate constellation for each card.
@Composable
private fun Emblem(card: Duel.Card, modifier: Modifier) {
    val color = tint(card)
    Canvas(modifier.background(Brush.radialGradient(listOf(color.copy(alpha = .28f), Color.Transparent)))) {
        val u = size.minDimension / 100f
        fun point(x: Float, y: Float) = center + Offset((x - 50) * u, (y - 50) * u)
        fun polygon(vararg coords: Int) {
            val path = Path()
            for (i in coords.indices step 2) {
                val p = point(coords[i].toFloat(), coords[i+1].toFloat())
                if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
            }
            path.close()
            drawPath(path, color)
        }
        drawCircle(color.copy(alpha = .4f), 43*u, style = Stroke(1.4f*u))
        repeat(7) { i ->
            rotate((card.ordinal * 19 + i * (31 + card.ordinal)) % 360f) {
                drawCircle(color, (1+i%3)*u, point(50f, 9f + (i*card.ordinal)%10))
            }
        }
        when (card.element) {
            Duel.Element.FIRE -> {
                polygon(48,12,71,45,74,34,81,63,64,82,36,82,20,63,30,35,38,49)
                polygon(51,41,60,61,50,74,39,62)
                drawCircle(panel, 9*u, point(50f,65f))
            }
            Duel.Element.WATER -> {
                polygon(50,14,75,54,25,54)
                drawCircle(color, 25*u, point(50f,54f))
                drawArc(panel, 30f, 110f, false, point(34f,38f),
                    androidx.compose.ui.geometry.Size(32*u,32*u), style = Stroke(4*u))
            }
            Duel.Element.EARTH -> {
                polygon(12,68,41,23,54,45,65,32,88,68)
                drawLine(panel, point(34f,53f), point(46f,40f), 4*u)
                drawLine(color, point(28f,76f), point(72f,76f), 3*u)
            }
            Duel.Element.ARCANE -> repeat(2) { i ->
                rotate(45f*i) { polygon(50,13,57,43,87,50,57,57,50,87,43,57,13,50,43,43) }
            }
            Duel.Element.SHADOW -> {
                drawCircle(color, 29*u)
                drawCircle(panel, 25*u, point(61f,41f))
                drawCircle(color, 5*u, point(66f,38f))
            }
            Duel.Element.QUANTUM -> {
                repeat(3) { i -> rotate(60f*i) {
                    drawOval(color, point(15f,37f), androidx.compose.ui.geometry.Size(70*u,26*u),
                        style = Stroke(3*u))
                } }
                drawCircle(Color.White, 5*u)
            }
        }
    }
}

@Composable
internal fun BattleCard(card: Duel.Card, cost: Int, damage: Int, shield: Int,
                        modifier: Modifier = Modifier, controls: @Composable () -> Unit) {
    val color = tint(card)
    val shape = RoundedCornerShape(14.dp)
    Column(modifier.border(1.dp, color.copy(alpha = .58f), shape)
        .background(Brush.verticalGradient(listOf(color.copy(alpha = .16f), panel)), shape)
        .padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(card.element.name, color = color, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            Text("◆ $cost", color = gold, fontWeight = FontWeight.Bold)
        }
        Emblem(card, Modifier.fillMaxWidth().height(76.dp))
        Text(card.title, fontWeight = FontWeight.Bold, color = Color.White)
        Text(listOfNotNull("$damage hit".takeIf { damage > 0 }, "+$shield shield".takeIf { shield > 0 },
            "+${card.heal} HP".takeIf { card.heal > 0 }).joinToString(" · "),
            fontSize = 12.sp, color = Color(0xFFD7E3FA))
        controls()
    }
}

@Composable
internal fun CollectionEditor(initial: IntArray, save: (IntArray) -> Unit, cancel: () -> Unit) {
    var counts by rememberSaveable { mutableStateOf(initial.copyOf()) }
    val size = counts.sum()
    val error = DeckList.error(counts)
    Column(Modifier.fillMaxSize()) {
        Text("Collection   ·   $size / 30", style = MaterialTheme.typography.headlineSmall)
        Text(error.ifEmpty { "Ready to play" }, color = gold)
        Row {
            TextButton(onClick = cancel) { Text("Cancel", color = Color.White) }
            TextButton(onClick = { counts = DeckList.starter() }) { Text("Reset", color = gold) }
            Button(enabled = error.isEmpty(), onClick = { save(counts.copyOf()) }) { Text("Save") }
        }
        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(Duel.Card.values().toList().chunked(2)) { pair ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    for (card in pair) {
                        val i = card.ordinal
                        BattleCard(card, card.cost, card.damage, card.shield, Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(enabled = counts[i] > 0, onClick = {
                                    counts = counts.copyOf().also { it[i]-- }
                                }) { Text("−", fontSize = 22.sp) }
                                Text(counts[i].toString())
                                IconButton(enabled = counts[i] < DeckList.LIMIT && size < DeckList.SIZE,
                                    onClick = { counts = counts.copyOf().also { it[i]++ } }) {
                                    Text("+", fontSize = 22.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun Lanes(game: Duel, selected: Duel.Lane, revision: Int, select: (Duel.Lane) -> Unit) {
    Text("BATTLEFIELD   /   Hold two for +3 shield next turn", fontSize = 12.sp, color = gold)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        for (lane in Duel.Lane.values()) {
            val own = game.owner(lane)
            val card = game.deployed(lane)
            val shape = RoundedCornerShape(10.dp)
            val accent = when (own) {
                -1 -> Color(0xFF90A3C6)
                game.active() -> Color(0xFF78E6C6)
                else -> Color(0xFFFF948A)
            }
            Column(Modifier.weight(1f).border(if (selected == lane) 2.dp else 1.dp,
                if (selected == lane) gold else accent.copy(alpha = .35f), shape)
                .background(if (selected == lane) Color(0xFF303249) else panel, shape)
                .clickable { select(lane) }.padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally) {
                Text(lane.name, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                if (card == null) Box(Modifier.height(46.dp), contentAlignment = Alignment.Center) {
                    Text("◇", color = accent, fontSize = 24.sp)
                } else Emblem(card, Modifier.size(46.dp))
                Text(if (own < 0) "Open" else if (own == game.active()) "Yours" else "Rival",
                    color = accent, fontSize = 12.sp)
                Text(when (lane) {
                    Duel.Lane.FORGE -> "+2 hit"
                    Duel.Lane.NEXUS -> "+2 HP"
                    Duel.Lane.BASTION -> "+2 shield"
                }, fontSize = 11.sp)
            }
        }
    }
    Text(when (selected) {
        Duel.Lane.FORGE -> "Forge adds 2 damage to attacks."
        Duel.Lane.NEXUS -> "Hold Nexus until your next turn to heal 2 HP."
        Duel.Lane.BASTION -> "Bastion adds 2 shield to shield cards."
    }, fontSize = 12.sp)
}

@Composable
internal fun Pulse(event: Int, card: Duel.Card?, lane: Duel.Lane, label: String) {
    val phase = remember { Animatable(1f) }
    LaunchedEffect(event) {
        if (event > 0) {
            phase.snapTo(0f)
            phase.animateTo(1f, tween(850))
        }
    }
    val t = phase.value
    if (t >= 1f) return
    val color = card?.let { tint(it) } ?: gold
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val target = Offset(size.width * (lane.ordinal + .5f) / 3f, size.height * .26f)
            val start = Offset(center.x, size.height * .78f)
            val end = if (card == null) center else target
            val k = min(1f, t * 1.6f)
            val at = if (card == null) center else start + (end - start) * k
            if (card != null) drawLine(color.copy(alpha = 1f-t), start, at, 4.dp.toPx())
            repeat(14) { i ->
                val angle = (i * PI / 7 + t * 3).toFloat()
                val radius = if (card == null) abs(.65f-t) * size.minDimension * .6f
                    else max(0f, t-.6f) * size.minDimension * .48f
                drawCircle(color.copy(alpha = 1f-t), 5.dp.toPx(),
                    at + Offset(cos(angle), sin(angle)) * radius)
            }
            drawCircle(Color.White.copy(alpha = 1f-t), 10.dp.toPx(), at)
        }
        Text(label, Modifier.background(panel, RoundedCornerShape(12.dp)).padding(12.dp), color = color)
    }
}
