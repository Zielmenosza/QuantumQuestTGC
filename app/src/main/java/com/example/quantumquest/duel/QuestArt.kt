package com.example.quantumquest.duel

import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.*
import com.example.quantumquest.R

private val Atlas = staticCompositionLocalOf<ImageBitmap> { error("Missing quest atlas") }

@Composable
internal fun WithQuestArt(content: @Composable () -> Unit) {
    val atlas = ImageBitmap.imageResource(R.drawable.quest_atlas)
    CompositionLocalProvider(Atlas provides atlas, content = content)
}

@Composable
internal fun Art(tile: Int, label: String, modifier: Modifier) {
    val atlas = Atlas.current
    val row = tile / 6
    val x = tile % 6 * 209
    // The last two rows of the original sheet have different heights.
    val top = if (row == 5) 1018 else row * 209
    val bottom = when (row) { 4 -> 1017; 5 -> 1254; else -> top + 209 }
    val side = minOf(209, bottom - top) - 8
    val source = IntOffset(x + (209 - side) / 2, top + (bottom - top - side) / 2)
    Canvas(modifier.clip(RoundedCornerShape(10.dp)).semantics { contentDescription = label }) {
        val edge = size.minDimension.toInt()
        drawImage(atlas, srcOffset = source, srcSize = IntSize(side, side),
            dstOffset = IntOffset((size.width.toInt() - edge) / 2, (size.height.toInt() - edge) / 2),
            dstSize = IntSize(edge, edge))
    }
}

@Composable
internal fun HeroPanel(hero: Duel.Hero, caption: String) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Art(30 + hero.ordinal, hero.title, Modifier.size(62.dp))
        Column(Modifier.weight(1f)) {
            Text(caption, style = MaterialTheme.typography.titleMedium)
            Text(hero.power, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
internal fun PowerBurst(hero: Duel.Hero, fraction: Float) {
    val k = kotlin.math.sin(fraction * kotlin.math.PI).toFloat()
    Art(30 + hero.ordinal, hero.title, Modifier.size(124.dp).graphicsLayer {
        alpha = k
        scaleX = .6f + .6f * k
        scaleY = scaleX
        rotationZ = when (hero) {
            Duel.Hero.REX -> kotlin.math.sin(fraction * 40f) * 6f
            Duel.Hero.LUNA -> 30f * (1f - fraction)
            Duel.Hero.NYX -> -35f * (1f - fraction)
            Duel.Hero.THORNE -> 0f
        }
        translationY = -size.height * (.5f + fraction)
    })
}

@Composable
internal fun rememberCue(enabled: Boolean): (Int) -> Unit {
    val tone = remember(enabled) {
        if (enabled) runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, 38) }.getOrNull() else null
    }
    DisposableEffect(tone) { onDispose { tone?.release() } }
    return { code -> tone?.startTone(code, 160) }
}
