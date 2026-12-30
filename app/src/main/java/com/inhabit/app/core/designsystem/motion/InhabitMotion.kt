package com.inhabit.app.core.designsystem.motion

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import com.inhabit.app.data.preferences.PerformanceMode
import kotlin.math.abs

/**
 * Global reduced-motion flag combining `disableAnimations`, `PerformanceMode.LITE`,
 * and Android's `Settings.Global.ANIMATOR_DURATION_SCALE == 0f`.
 */
val LocalReducedMotion = staticCompositionLocalOf { false }

/**
 * Pure JVM math utilities backing velocity-coupled drag tilt, stacking banner depth
 * compression, and reduced-motion evaluation (directly unit-testable).
 */
object MotionMath {
    const val MAX_TILT_DEG = 14f
    const val TILT_VELOCITY_FACTOR = 0.018f
    const val MAX_VISIBLE_BANNERS = 3

    fun isReducedMotion(
        disableAnimations: Boolean,
        performanceMode: PerformanceMode,
        systemAnimatorScale: Float,
    ): Boolean {
        if (disableAnimations) return true
        if (performanceMode == PerformanceMode.LITE) return true
        if (!systemAnimatorScale.isFinite()) return false
        return systemAnimatorScale <= 0f
    }

    fun readSystemAnimatorScale(context: Context): Float = runCatching {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1.0f,
        )
    }.getOrDefault(1.0f)

    /**
     * Converts horizontal drag velocity (px/s) into clamped tilt angle in `[-14f, 14f]`.
     * Safe against NaN/Infinity and collapses to `0f` under reduced motion.
     */
    fun velocityToTiltDegrees(
        velocityXPxPerSec: Float,
        reducedMotion: Boolean = false,
    ): Float {
        if (reducedMotion || !velocityXPxPerSec.isFinite()) return 0f
        val raw = velocityXPxPerSec * TILT_VELOCITY_FACTOR
        if (!raw.isFinite()) return 0f
        return raw.coerceIn(-MAX_TILT_DEG, MAX_TILT_DEG)
    }

    @Immutable
    data class BannerStackTransform(
        val depth: Int,
        val scale: Float,
        val translationYDp: Float,
        val alpha: Float,
    )

    /**
     * Keeps at most [MAX_VISIBLE_BANNERS] newest items visible and returns depth transforms
     * from newest (`depth = 0`) to oldest (`depth = 2`).
     */
    fun <T> capVisibleBanners(items: List<T>, maxCount: Int = MAX_VISIBLE_BANNERS): List<T> {
        val safeMax = maxCount.coerceAtLeast(1)
        return if (items.size <= safeMax) items else items.takeLast(safeMax)
    }

    fun bannerTransformForIndex(
        index: Int,
        totalCount: Int,
        reducedMotion: Boolean = false,
    ): BannerStackTransform {
        val safeTotal = totalCount.coerceAtLeast(1)
        val depth = (safeTotal - 1 - index).coerceIn(0, MAX_VISIBLE_BANNERS - 1)
        val scale = when {
            reducedMotion -> 1.0f
            depth == 0 -> 1.0f
            depth == 1 -> 0.92f
            else -> 0.84f
        }
        val translationYDp = when (depth) {
            0 -> 0f
            1 -> -14f
            else -> -26f
        }
        val alpha = when (depth) {
            0 -> 1.0f
            1 -> 0.78f
            else -> 0.52f
        }
        return BannerStackTransform(
            depth = depth,
            scale = scale,
            translationYDp = translationYDp,
            alpha = alpha,
        )
    }

    fun safeSwitchStretch(
        progress: Float,
        reducedMotion: Boolean = false,
    ): Float {
        if (reducedMotion || !progress.isFinite()) return 1.0f
        val p = progress.coerceIn(0f, 1f)
        // Peaks cleanly at 1.18x mid-travel (p = 0.5), settles to 1.0x at rest
        val bulge = 4f * p * (1f - p)
        return 1.0f + 0.18f * bulge
    }

    fun safeSwitchSquashY(
        progress: Float,
        reducedMotion: Boolean = false,
    ): Float {
        if (reducedMotion || !progress.isFinite()) return 1.0f
        val p = progress.coerceIn(0f, 1f)
        // Pairs 1.18x horizontal stretch with 0.90x vertical compression mid-travel
        val bulge = 4f * p * (1f - p)
        return 1.0f - 0.10f * bulge
    }

    fun shouldRunContinuousLoop(reducedMotion: Boolean): Boolean = !reducedMotion

    fun isZeroTilt(tilt: Float): Boolean = abs(tilt) < 0.01f
}

/**
 * Standard snappy ease-out container resize modifier (`260ms FastOutSlowInEasing`,
 * or critically damped zero-bounce spring fallback when requested).
 */
fun Modifier.snappyResize(
    reducedMotion: Boolean? = null,
    useCriticallyDampedSpring: Boolean = false,
): Modifier = composed {
    val isReduced = reducedMotion ?: LocalReducedMotion.current
    if (isReduced) {
        this
    } else if (useCriticallyDampedSpring) {
        this.animateContentSize(
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioNoBouncy,
                stiffness = 400f,
            ),
        )
    } else {
        this.animateContentSize(
            animationSpec = tween(
                durationMillis = 280,
                easing = FastOutSlowInEasing,
            ),
        )
    }
}
