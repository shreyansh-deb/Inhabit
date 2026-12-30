package com.inhabit.app.core.designsystem.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.inhabit.app.core.designsystem.LocalInhabitColors
import com.inhabit.app.core.designsystem.motion.LocalReducedMotion
import com.inhabit.app.core.designsystem.shape.G2RoundedCornerShape
import com.inhabit.app.core.easteregg.PresencePosture
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Living architectural framed `i` mark reacting to routine posture, direct pokes,
 * Night Owl hours, indecisive toggles, and Clean Sweep double-ripple celebrations.
 */
@Composable
fun InhabitPresenceMark(
    posture: PresencePosture,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    wobbleNonce: Int = 0,
    pokeNonce: Int = 0,
    stubbornUprightNonce: Int = 0,
    orbitNonce: Int = 0,
    quietPulseNonce: Int = 0,
    rippleNonce: Int = 0,
    nightOwlGlow: Boolean = false,
    onPoke: (() -> Unit)? = null,
) {
    val colors = LocalInhabitColors.current
    val primary = MaterialTheme.colorScheme.primary
    val reducedMotion = LocalReducedMotion.current

    val baseWilt = when (posture) {
        PresencePosture.THRIVING -> 0.0f
        PresencePosture.STEADY -> 0.08f
        PresencePosture.SLIPPING -> 0.28f
        PresencePosture.WILTING -> 0.52f
        PresencePosture.RESTING -> 0.0f
    }

    val wobbleAnim = remember { Animatable(0f) }
    val pokeScaleYAnim = remember { Animatable(1f) }
    val dotPopAnim = remember { Animatable(0f) }
    val stubbornAnim = remember { Animatable(0f) }
    val orbitAnim = remember { Animatable(0f) }
    val pulseAnim = remember { Animatable(0f) }
    val rippleAnim = remember { Animatable(0f) }

    LaunchedEffect(wobbleNonce) {
        if (wobbleNonce == 0 || reducedMotion) return@LaunchedEffect
        wobbleAnim.animateTo(-10f, tween(90, easing = FastOutSlowInEasing))
        wobbleAnim.animateTo(10f, tween(130, easing = FastOutSlowInEasing))
        wobbleAnim.animateTo(0f, spring(dampingRatio = 0.55f, stiffness = 420f))
    }

    LaunchedEffect(pokeNonce) {
        if (pokeNonce == 0 || reducedMotion) return@LaunchedEffect
        pokeScaleYAnim.snapTo(0.84f)
        dotPopAnim.snapTo(-0.18f)
        pokeScaleYAnim.animateTo(1.12f, tween(95, easing = FastOutSlowInEasing))
        pokeScaleYAnim.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 480f))
        dotPopAnim.animateTo(0f, spring(dampingRatio = 0.50f, stiffness = 420f))
    }

    LaunchedEffect(stubbornUprightNonce) {
        if (stubbornUprightNonce == 0 || reducedMotion) return@LaunchedEffect
        stubbornAnim.animateTo(1f, spring(dampingRatio = 0.58f, stiffness = 450f))
        kotlinx.coroutines.delay(1_200L)
        stubbornAnim.animateTo(0f, spring(dampingRatio = 0.46f, stiffness = 260f))
    }

    LaunchedEffect(orbitNonce) {
        if (orbitNonce == 0 || reducedMotion) return@LaunchedEffect
        orbitAnim.snapTo(0f)
        orbitAnim.animateTo(360f, tween(650, easing = FastOutSlowInEasing))
        orbitAnim.snapTo(0f)
    }

    LaunchedEffect(quietPulseNonce) {
        if (quietPulseNonce == 0 || reducedMotion) return@LaunchedEffect
        pulseAnim.snapTo(0f)
        pulseAnim.animateTo(1f, tween(450, easing = FastOutSlowInEasing))
        pulseAnim.animateTo(0f, tween(450, easing = FastOutSlowInEasing))
    }

    LaunchedEffect(rippleNonce) {
        if (rippleNonce == 0 || reducedMotion) return@LaunchedEffect
        rippleAnim.snapTo(0f)
        rippleAnim.animateTo(1f, tween(950, easing = FastOutSlowInEasing))
        rippleAnim.snapTo(0f)
    }

    val effectiveWiltState = animateFloatAsState(
        targetValue = baseWilt,
        animationSpec = if (reducedMotion) tween(0) else spring(dampingRatio = 0.68f, stiffness = 300f),
        label = "presence_wilt",
    )

    val frameBgTop = when {
        nightOwlGlow -> MaterialTheme.colorScheme.primaryContainer
        colors.isDark -> colors.elevated
        else -> MaterialTheme.colorScheme.primaryContainer
    }
    val frameBgBot = when {
        nightOwlGlow -> MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
        colors.isDark -> colors.card
        else -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.80f)
    }
    val frameStroke = if (posture == PresencePosture.RESTING) {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
    } else {
        MaterialTheme.colorScheme.onSurface
    }
    val dotTint = when {
        nightOwlGlow -> lerp(primary, colors.lime, 0.25f)
        posture == PresencePosture.THRIVING -> if (colors.isDark) colors.lime else primary
        posture == PresencePosture.RESTING -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> primary
    }

    val clickMod = if (onPoke != null) {
        Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = onPoke,
        )
    } else {
        Modifier
    }

    val outerShape = remember { G2RoundedCornerShape(12.dp) }
    val innerShape = remember { G2RoundedCornerShape(8.dp) }
    val stemShape = remember { G2RoundedCornerShape(4.dp) }

    Canvas(
        modifier = modifier
            .size(size)
            .graphicsLayer {
                scaleY = pokeScaleYAnim.value
                scaleX = 1f + (1f - pokeScaleYAnim.value) * 0.45f
                rotationZ = wobbleAnim.value
                alpha = if (posture == PresencePosture.RESTING) {
                    0.78f + pulseAnim.value * 0.22f
                } else {
                    1f
                }
            }
            .then(clickMod),
    ) {
        val w = this.size.width
        val h = this.size.height

        // Clean Sweep double concentric G2 wave ripples
        val rip = rippleAnim.value
        if (rip > 0.01f) {
            listOf(rip, (rip - 0.25f).coerceAtLeast(0f)).forEach { wave ->
                if (wave > 0.01f) {
                    val pad = wave * w * 0.45f
                    val outline = outerShape.createOutline(
                        Size(w + pad * 2f, h + pad * 2f),
                        layoutDirection,
                        this,
                    )
                    translate(left = -pad, top = -pad) {
                        drawOutline(
                            outline = outline,
                            color = primary.copy(alpha = (1f - wave) * 0.55f),
                            style = Stroke(width = 2.dp.toPx()),
                        )
                    }
                }
            }
        }

        // Outer G2 tile background
        val bgOutline = outerShape.createOutline(Size(w, h), layoutDirection, this)
        drawOutline(
            outline = bgOutline,
            brush = Brush.verticalGradient(listOf(frameBgTop, frameBgBot)),
        )

        // Subtle architectural inner frame
        val inset = w * 0.16f
        val innerOutline = innerShape.createOutline(
            Size(w - inset * 2f, h - inset * 2f),
            layoutDirection,
            this,
        )
        translate(left = inset, top = inset) {
            drawOutline(
                outline = innerOutline,
                color = frameStroke.copy(alpha = 0.72f),
                style = Stroke(width = (w * 0.055f).coerceAtLeast(1.4f)),
            )
        }

        // Living stem + elevated dot reacting to posture & easter eggs
        val activeWilt = effectiveWiltState.value * (1f - stubbornAnim.value)
        val leanDeg = activeWilt * 18f
        val stemW = w * 0.13f
        val stemH = h * (0.31f - activeWilt * 0.04f)
        val stemBottom = h * 0.76f
        val stemLeft = (w - stemW) / 2f
        val pivot = Offset(w / 2f, stemBottom)
        val dotR = w * 0.075f
        val baseDotY = stemBottom - stemH - h * (0.11f - activeWilt * 0.025f) + dotPopAnim.value * h

        rotate(degrees = leanDeg, pivot = pivot) {
            val stemOutline = stemShape.createOutline(Size(stemW, stemH), layoutDirection, this)
            translate(left = stemLeft, top = stemBottom - stemH) {
                drawOutline(outline = stemOutline, color = frameStroke)
            }
            val orbitDeg = orbitAnim.value
            val orbitOffset = if (orbitDeg > 0.1f) {
                val rad = (orbitDeg * PI / 180.0)
                val rOrb = w * 0.12f
                Offset(sin(rad).toFloat() * rOrb, (1f - cos(rad).toFloat()) * (-rOrb * 0.4f))
            } else {
                Offset.Zero
            }
            drawCircle(
                color = dotTint,
                radius = dotR,
                center = Offset(w / 2f + activeWilt * w * 0.04f + orbitOffset.x, baseDotY + orbitOffset.y),
            )
        }
    }
}
