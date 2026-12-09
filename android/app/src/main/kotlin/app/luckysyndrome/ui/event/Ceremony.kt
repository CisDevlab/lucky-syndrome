package app.luckysyndrome.ui.event

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import app.luckysyndrome.data.settings.MotionLevel
import app.luckysyndrome.engine.Rarity
import app.luckysyndrome.ui.theme.CeremonyStyle
import app.luckysyndrome.ui.theme.LocalTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/** How the scene should play when it (re)starts. */
enum class RevealMode {
    /** First reveal or "ชมพิธีอีกครั้ง": full ceremony for the rarity. */
    CEREMONY,
    /** Reading history: a 120ms crossfade, no grant, no fanfare. */
    CROSSFADE,
}

/**
 * Durations follow design/motion-spec.md: common/uncommon 480ms; epic/legendary use the theme's
 * legendary timing (imperial 1600 / jade 1800 / harbour 1400); balanced trims 25%; reduced motion is a
 * ≤150ms fade with no particles, doors, petals or traces. The reward text below the scene is readable
 * from the first frame, so motion is never the only signal.
 */
fun ceremonyDurationMs(mode: RevealMode, rarity: Rarity, motion: MotionLevel, legendaryMs: Int): Int = when {
    mode == RevealMode.CROSSFADE -> 120
    motion == MotionLevel.REDUCED -> 150
    rarity.isCeremonial -> if (motion == MotionLevel.BALANCED) (legendaryMs * 0.75f).toInt() else legendaryMs
    else -> 480
}

@Composable
fun CeremonyScene(
    @DrawableRes background: Int,
    @DrawableRes asset: Int,
    rarity: Rarity,
    mode: RevealMode,
    motion: MotionLevel,
    playKey: Int,
    skipKey: Int,
    onStart: () -> Unit,
    onFinished: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val theme = LocalTheme.current
    val p = theme.palette
    val progress = remember { Animatable(0f) }
    val full = mode == RevealMode.CEREMONY && motion != MotionLevel.REDUCED
    val ceremonial = full && rarity.isCeremonial
    val particles = when {
        !full -> 0
        motion == MotionLevel.BALANCED -> 8
        else -> 16 // tokens.json previewParticleCap
    }

    LaunchedEffect(playKey) {
        progress.snapTo(0f)
        if (mode == RevealMode.CEREMONY) onStart()
        progress.animateTo(1f, tween(ceremonyDurationMs(mode, rarity, motion, theme.legendaryMs), easing = LinearEasing))
        onFinished()
    }
    LaunchedEffect(skipKey) { if (skipKey > 0) progress.snapTo(1f) }

    Box(modifier) {
        Image(
            painterResource(background),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alignment = Alignment.Center,
            modifier = Modifier.fillMaxSize().graphicsLayer { alpha = 0.42f },
        )
        Canvas(Modifier.fillMaxSize()) {
            val t = progress.value
            drawRect(Brush.verticalGradient(listOf(Color.Transparent, p.background)))
            if (!full) {
                drawStaticHalo(t, p.accent)
                return@Canvas
            }
            when {
                !ceremonial -> drawCompactReveal(t, p.accent)
                theme.ceremony == CeremonyStyle.DOORS -> drawDoors(t, p.accent)
                theme.ceremony == CeremonyStyle.LOTUS -> drawLotus(t, p.accent, p.cardStart)
                else -> drawTrace(t, p.accent, p.highlight)
            }
            drawParticles(t, particles, p.number)
        }
        // The reward object lands after the doors/petals/trace open. Progress is read only in the draw/layer
        // phases so the ceremony never recomposes per frame.
        Image(
            painterResource(asset),
            contentDescription = null,
            modifier = Modifier
                .align(Alignment.Center)
                .size(112.dp)
                .graphicsLayer {
                    val t = progress.value
                    val assetPhase = if (ceremonial) phase(t, 0.45f, 1f) else t
                    val s = if (full) 0.6f + 0.4f * easeOutBack(assetPhase) else 1f
                    scaleX = s
                    scaleY = s
                    alpha = if (full) assetPhase.coerceIn(0f, 1f) else t
                },
        )
    }
}

private fun easeOut(t: Float) = 1f - (1f - t).pow(3)
private fun easeOutBack(t: Float): Float {
    val c1 = 1.70158f
    val c3 = c1 + 1f
    return 1f + c3 * (t - 1f).pow(3) + c1 * (t - 1f).pow(2)
}
private fun phase(t: Float, start: Float, end: Float) = ((t - start) / (end - start)).coerceIn(0f, 1f)

private fun DrawScope.ringRadius() = min(size.width, size.height) * 0.34f

private fun DrawScope.drawStaticHalo(t: Float, accent: Color) {
    drawCircle(Brush.radialGradient(listOf(accent.copy(alpha = 0.30f * t), Color.Transparent), center, ringRadius() * 1.4f))
    drawCircle(accent.copy(alpha = 0.8f * t), ringRadius(), style = Stroke(1.5f))
}

private fun DrawScope.drawRing(t: Float, accent: Color) {
    val r = ringRadius() * (0.7f + 0.3f * easeOut(t))
    drawCircle(Brush.radialGradient(listOf(accent.copy(alpha = 0.35f * t), Color.Transparent), center, r * 1.5f))
    drawCircle(accent.copy(alpha = 0.9f * t), r, style = Stroke(2f))
    drawCircle(accent.copy(alpha = 0.35f * t), r * 0.86f, style = Stroke(1f))
    drawCircle(accent.copy(alpha = 0.25f * t), r * 1.12f, style = Stroke(1f))
}

/** Common/uncommon: ring settles and one light sweep crosses the scene (≈480ms). */
private fun DrawScope.drawCompactReveal(t: Float, accent: Color) {
    drawRing(easeOut(t), accent)
    val x = size.width * (-0.2f + 1.4f * t)
    drawRect(
        Brush.horizontalGradient(listOf(Color.Transparent, accent.copy(alpha = 0.22f * (1f - t)), Color.Transparent), x - 60f, x + 60f),
        topLeft = Offset(x - 60f, 0f),
        size = Size(120f, size.height),
    )
}

/** Imperial: seal 220 → doors 650 → receipt 350 → hold 380 (of 1600ms). */
private fun DrawScope.drawDoors(t: Float, accent: Color) {
    drawRing(phase(t, 0.35f, 0.8f), accent)
    val open = easeOut(phase(t, 0.14f, 0.55f))
    val half = size.width / 2f
    val lacquer = Brush.verticalGradient(listOf(Color(0xFF5A231E), Color(0xFF2A120F)))
    val leftX = -half * open
    val rightX = half + half * open
    drawRect(lacquer, topLeft = Offset(leftX, 0f), size = Size(half, size.height))
    drawRect(lacquer, topLeft = Offset(rightX, 0f), size = Size(half, size.height))
    val trim = accent.copy(alpha = 0.85f)
    drawLine(trim, Offset(leftX + half - 3f, 0f), Offset(leftX + half - 3f, size.height), 3f)
    drawLine(trim, Offset(rightX + 3f, 0f), Offset(rightX + 3f, size.height), 3f)
    for (i in 1..3) {
        val y = size.height * i / 4f
        drawCircle(trim, 5f, Offset(leftX + half - 24f, y))
        drawCircle(trim, 5f, Offset(rightX + 24f, y))
    }
    val seal = 1f - phase(t, 0.1f, 0.2f)
    if (seal > 0f) {
        drawCircle(Color(0xFFAE302B).copy(alpha = seal), 30f, center)
        drawCircle(accent.copy(alpha = seal), 30f, center, style = Stroke(2f))
    }
}

/** Jade: petals 220 → light 430 → jade 450 → dust 700 (of 1800ms). */
private fun DrawScope.drawLotus(t: Float, accent: Color, jade: Color) {
    val aura = phase(t, 0.1f, 0.45f)
    drawCircle(
        Brush.radialGradient(listOf(Color(0xFF79B99C).copy(alpha = 0.45f * aura), Color.Transparent), center, ringRadius() * 1.8f),
        ringRadius() * 1.8f,
    )
    val bloom = easeOut(phase(t, 0f, 0.5f))
    val petalLength = ringRadius() * (0.3f + 0.9f * bloom)
    for (i in 0 until 8) {
        rotate(degrees = i * 45f + 20f * bloom, pivot = center) {
            val path = Path().apply {
                moveTo(center.x, center.y)
                quadraticTo(center.x - petalLength * 0.32f, center.y - petalLength * 0.55f, center.x, center.y - petalLength)
                quadraticTo(center.x + petalLength * 0.32f, center.y - petalLength * 0.55f, center.x, center.y)
                close()
            }
            drawPath(path, Brush.verticalGradient(listOf(Color(0xFFE6F0D2).copy(alpha = 0.55f), jade.copy(alpha = 0.7f)), center.y - petalLength, center.y))
            drawPath(path, accent.copy(alpha = 0.6f), style = Stroke(1.2f))
        }
    }
    drawRing(phase(t, 0.35f, 0.85f), accent)
}

/** Harbour: golden trace 500 → spotlight 450 → letter 450 (of 1400ms). */
private fun DrawScope.drawTrace(t: Float, accent: Color, ember: Color) {
    val path = Path().apply {
        moveTo(-20f, size.height * 0.78f)
        cubicTo(size.width * 0.25f, size.height * 0.2f, size.width * 0.6f, size.height * 1.0f, size.width + 20f, size.height * 0.25f)
    }
    val measure = PathMeasure().apply { setPath(path, false) }
    val drawn = Path()
    measure.getSegment(0f, measure.length * easeOut(phase(t, 0f, 0.36f)), drawn, true)
    drawPath(drawn, ember.copy(alpha = 0.6f), style = Stroke(9f, cap = StrokeCap.Round))
    drawPath(drawn, accent, style = Stroke(3f, cap = StrokeCap.Round))
    val spot = phase(t, 0.36f, 0.68f)
    drawCircle(Brush.radialGradient(listOf(accent.copy(alpha = 0.4f * spot), Color.Transparent), center, ringRadius() * 1.6f))
    drawRing(phase(t, 0.5f, 1f), accent)
}

/** One-shot burst; fixed angles so replays look identical. */
private fun DrawScope.drawParticles(t: Float, count: Int, color: Color) {
    if (count == 0) return
    val burst = phase(t, 0.4f, 1f)
    if (burst <= 0f) return
    val maxR = ringRadius() * 1.5f
    for (i in 0 until count) {
        val angle = (i * (2 * PI / count) + i * 0.37).toFloat()
        val r = maxR * easeOut(burst) * (0.6f + 0.4f * ((i * 7) % 5) / 4f)
        val alpha = (1f - burst).coerceIn(0f, 1f)
        drawCircle(color.copy(alpha = alpha), 3.5f, Offset(center.x + cos(angle) * r, center.y + sin(angle) * r))
    }
}
