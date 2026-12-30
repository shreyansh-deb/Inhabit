package com.inhabit.app.feature.reports

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.inhabit.app.R
import com.inhabit.app.core.reports.InhabitReport
import com.inhabit.app.core.reports.MatrixCellState
import com.inhabit.app.core.reports.ReportAggregator
import com.inhabit.app.core.reports.ReportPeriod
import com.inhabit.app.core.reports.RhythmTier
import com.inhabit.app.data.preferences.AppFont
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Random
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.tan

enum class StoryLayout(val label: String) {
    BENTO("Bento"),
    EDITORIAL("Editorial"),
    MINIMAL("Minimal"),
}

enum class StoryTheme(val label: String) {
    OBSIDIAN("Obsidian"),
    GLASS("Glass"),
    PAPER("Paper"),
    TONAL("Tonal"),
}

enum class StoryAspect(
    val label: String,
    val widthPx: Int,
    val heightPx: Int,
) {
    STORY_9_16("9:16 Story", 1080, 1920),
    FEED_4_5("4:5 Feed", 1080, 1350),
}

data class StoryTonalSeed(
    val primaryArgb: Int,
    val primaryContainerArgb: Int,
    val promoArgb: Int,
    val onPrimaryArgb: Int,
) {
    companion object {
        val DefaultIris = StoryTonalSeed(
            primaryArgb = 0xFFB4B8FF.toInt(),
            primaryContainerArgb = 0xFF4347C7.toInt(),
            promoArgb = 0xFF5E1B75.toInt(),
            onPrimaryArgb = 0xFF181A45.toInt(),
        )
    }
}

data class StoryTypefaces(
    val regular: Typeface,
    val medium: Typeface,
    val semiBold: Typeface,
    val bold: Typeface,
) {
    companion object {
        fun load(context: Context, appFont: AppFont): StoryTypefaces {
            val (regId, medId, semiId, boldId) = when (appFont) {
                AppFont.PLUS_JAKARTA -> listOf(
                    R.font.plus_jakarta_regular,
                    R.font.plus_jakarta_medium,
                    R.font.plus_jakarta_semibold,
                    R.font.plus_jakarta_bold,
                )
                AppFont.OUTFIT -> listOf(
                    R.font.outfit_regular,
                    R.font.outfit_medium,
                    R.font.outfit_semibold,
                    R.font.outfit_bold,
                )
                AppFont.SPACE_GROTESK -> listOf(
                    R.font.space_grotesk_regular,
                    R.font.space_grotesk_medium,
                    R.font.space_grotesk_semibold,
                    R.font.space_grotesk_bold,
                )
                AppFont.SYSTEM -> return fallbackSystem()
            }
            return StoryTypefaces(
                regular = ResourcesCompat.getFont(context, regId) ?: Typeface.create("sans-serif", Typeface.NORMAL),
                medium = ResourcesCompat.getFont(context, medId) ?: Typeface.create("sans-serif-medium", Typeface.NORMAL),
                semiBold = ResourcesCompat.getFont(context, semiId) ?: Typeface.create("sans-serif-medium", Typeface.NORMAL),
                bold = ResourcesCompat.getFont(context, boldId) ?: Typeface.create("sans-serif", Typeface.BOLD),
            )
        }

        fun fallbackSystem(): StoryTypefaces = StoryTypefaces(
            regular = Typeface.create("sans-serif", Typeface.NORMAL),
            medium = Typeface.create("sans-serif-medium", Typeface.NORMAL),
            semiBold = Typeface.create("sans-serif-medium", Typeface.NORMAL),
            bold = Typeface.create("sans-serif", Typeface.BOLD),
        )
    }
}

internal data class StoryPalette(
    val bgTop: Int,
    val bgBottom: Int,
    val heroFill: Int,
    val heroFillEnd: Int,
    val sleepFill: Int,
    val sleepFillEnd: Int,
    val hydrationFill: Int,
    val hydrationFillEnd: Int,
    val routineFill: Int,
    val innerChip: Int,
    val rimTop: Int,
    val rimBottom: Int,
    val hasSpecularRim: Boolean,
    val divider: Int,
    val inkPrimary: Int,
    val inkSecondary: Int,
    val inkMuted: Int,
    val accent: Int,
    val accentSoft: Int,
    val sleepAccent: Int,
    val hydroAccent: Int,
    val hitColor: Int,
    val lateColor: Int,
    val trackBg: Int,
    val auraOne: Int?,
    val auraTwo: Int?,
    val grainAlpha: Int,
    val isLight: Boolean,
)

private enum class PosterIconKind { MOON, DROPLET, CHECKLIST }
private enum class WatermarkKind { SCALLOP, CLOVER, PENTAGON }

private fun blendColor(a: Int, b: Int, ratio: Float): Int {
    val t = ratio.coerceIn(0f, 1f)
    val al = (Color.alpha(a) + (Color.alpha(b) - Color.alpha(a)) * t).toInt()
    val r = (Color.red(a) + (Color.red(b) - Color.red(a)) * t).toInt()
    val g = (Color.green(a) + (Color.green(b) - Color.green(a)) * t).toInt()
    val bl = (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * t).toInt()
    return Color.argb(al, r, g, bl)
}

private fun withAlpha(color: Int, alpha: Int): Int =
    Color.argb(alpha.coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))

internal fun paletteFor(theme: StoryTheme, tonalSeed: StoryTonalSeed): StoryPalette = when (theme) {
    StoryTheme.OBSIDIAN -> StoryPalette(
        bgTop = 0xFF050508.toInt(),
        bgBottom = 0xFF08090F.toInt(),
        heroFill = 0xFF13141E.toInt(),
        heroFillEnd = 0xFF0E0F18.toInt(),
        sleepFill = 0xFF13141E.toInt(),
        sleepFillEnd = 0xFF101322.toInt(),
        hydrationFill = 0xFF13141E.toInt(),
        hydrationFillEnd = 0xFF0E1A1A.toInt(),
        routineFill = 0xFF13141E.toInt(),
        innerChip = 0x1EFFFFFF,
        rimTop = 0x2EFFFFFF,
        rimBottom = 0x06FFFFFF,
        hasSpecularRim = true,
        divider = 0x1AFFFFFF,
        inkPrimary = 0xFFF5F4F0.toInt(),
        inkSecondary = 0xFFB8BAD0.toInt(),
        inkMuted = 0xFF7C8098.toInt(),
        accent = tonalSeed.primaryArgb,
        accentSoft = withAlpha(tonalSeed.primaryArgb, 48),
        sleepAccent = 0xFFAAB8FF.toInt(),
        hydroAccent = 0xFF6CE3CE.toInt(),
        hitColor = 0xFF56D697.toInt(),
        lateColor = 0xFFFF6D84.toInt(),
        trackBg = 0x22FFFFFF,
        auraOne = withAlpha(tonalSeed.primaryContainerArgb, 92),
        auraTwo = withAlpha(tonalSeed.promoArgb, 68),
        grainAlpha = 10,
        isLight = false,
    )

    StoryTheme.GLASS -> StoryPalette(
        bgTop = 0xFF111328.toInt(),
        bgBottom = 0xFF080A14.toInt(),
        heroFill = 0x22FFFFFF,
        heroFillEnd = 0x14FFFFFF,
        sleepFill = 0x2C1E3A7A,
        sleepFillEnd = 0x18162B5E,
        hydrationFill = 0x2C1A5C52,
        hydrationFillEnd = 0x18124039,
        routineFill = 0x1BFFFFFF,
        innerChip = 0x20FFFFFF,
        rimTop = 0x42FFFFFF,
        rimBottom = 0x10FFFFFF,
        hasSpecularRim = true,
        divider = 0x22FFFFFF,
        inkPrimary = 0xFFFAFAFF.toInt(),
        inkSecondary = 0xFFD0D3EB.toInt(),
        inkMuted = 0xFF969BBD.toInt(),
        accent = 0xFFB4B8FF.toInt(),
        accentSoft = 0x38B4B8FF,
        sleepAccent = 0xFFCBD4FF.toInt(),
        hydroAccent = 0xFF8EF0DD.toInt(),
        hitColor = 0xFF78E3AF.toInt(),
        lateColor = 0xFFFF7A90.toInt(),
        trackBg = 0x26FFFFFF,
        auraOne = 0x7A4B51D4,
        auraTwo = 0x626E2B86,
        grainAlpha = 7,
        isLight = false,
    )

    StoryTheme.PAPER -> StoryPalette(
        bgTop = 0xFFF5F4EF.toInt(),
        bgBottom = 0xFFEEECE5.toInt(),
        heroFill = 0xFFE9E7F7.toInt(),
        heroFillEnd = 0xFFDFDCF3.toInt(),
        sleepFill = 0xFFE4ECF8.toInt(),
        sleepFillEnd = 0xFFD7E3F5.toInt(),
        hydrationFill = 0xFFE1F1EE.toInt(),
        hydrationFillEnd = 0xFFD2E9E4.toInt(),
        routineFill = 0xFFEDEAE2.toInt(),
        innerChip = 0xBFFFFFFF.toInt(),
        rimTop = Color.TRANSPARENT,
        rimBottom = Color.TRANSPARENT,
        hasSpecularRim = false,
        divider = 0x1814141A,
        inkPrimary = 0xFF14141A.toInt(),
        inkSecondary = 0xFF454652.toInt(),
        inkMuted = 0xFF6E707D.toInt(),
        accent = 0xFF4347C7.toInt(),
        accentSoft = 0x244347C7,
        sleepAccent = 0xFF2B4CA3.toInt(),
        hydroAccent = 0xFF17665B.toInt(),
        hitColor = 0xFF1E6E47.toInt(),
        lateColor = 0xFFC73652.toInt(),
        trackBg = 0x1814141A,
        auraOne = null,
        auraTwo = null,
        grainAlpha = 9,
        isLight = true,
    )

    StoryTheme.TONAL -> StoryPalette(
        bgTop = 0xFF090A10.toInt(),
        bgBottom = 0xFF090A10.toInt(),
        heroFill = 0xFF4D1962.toInt(),
        heroFillEnd = 0xFF39124B.toInt(),
        sleepFill = 0xFF1A346E.toInt(),
        sleepFillEnd = 0xFF132753.toInt(),
        hydrationFill = 0xFF164F47.toInt(),
        hydrationFillEnd = 0xFF0F3B35.toInt(),
        routineFill = 0xFF171824.toInt(),
        innerChip = 0x1FFFFFFF,
        rimTop = Color.TRANSPARENT,
        rimBottom = Color.TRANSPARENT,
        hasSpecularRim = false,
        divider = 0x1CFFFFFF,
        inkPrimary = 0xFFF8F8FC.toInt(),
        inkSecondary = 0xFFD9DCF0.toInt(),
        inkMuted = 0xFFA7ACC7.toInt(),
        accent = blendColor(tonalSeed.primaryArgb, 0xFFB4B8FF.toInt(), 0.4f),
        accentSoft = 0x36FFFFFF,
        sleepAccent = 0xFFB8CAFF.toInt(),
        hydroAccent = 0xFF7DE8D5.toInt(),
        hitColor = 0xFF7CE69B.toInt(),
        lateColor = 0xFFFF6E86.toInt(),
        trackBg = 0x26FFFFFF,
        auraOne = withAlpha(0xFF4D1962.toInt(), 52),
        auraTwo = withAlpha(0xFF164F47.toInt(), 42),
        grainAlpha = 6,
        isLight = false,
    )
}

private data class ActiveMetrics(
    val hasSleepOrWake: Boolean,
    val sleepWakeHeadline: String,
    val sleepWakeSubline: String,
    val driftLabel: String?,
    val driftIsLate: Boolean,
    val hasHydration: Boolean,
    val hydrationHeadline: String,
    val hydrationSubline: String,
    val hydrationRatio: Float,
    val hasRoutineData: Boolean,
)

private fun deriveActiveMetrics(report: InhabitReport): ActiveMetrics {
    val wAct = report.wakeActualAvgMin
    val sAct = report.sleepActualAvgMin
    val hasSleep = report.hasSleepOrWakeConfigured && (wAct != null || sAct != null || report.avgSleepDurationMin != null)
    val sleepHeadline = when {
        wAct != null && sAct != null -> "${ReportAggregator.formatMinute(wAct)} \u2192 ${ReportAggregator.formatMinute(sAct)}"
        wAct != null -> "Wake ${ReportAggregator.formatMinute(wAct)}"
        sAct != null -> "Sleep ${ReportAggregator.formatMinute(sAct)}"
        else -> "Not logged"
    }
    val sleepParts = ArrayList<String>(2)
    report.avgSleepDurationMin?.let { sleepParts.add(ReportAggregator.formatDuration(it)) }
    val totalSleepSnoozes = report.wakeSnoozes + report.sleepSnoozes
    if (totalSleepSnoozes > 0) {
        sleepParts.add("$totalSleepSnoozes snooze${if (totalSleepSnoozes == 1) "" else "s"}")
    }
    val drift = report.wakeDriftAvgMin ?: report.sleepDriftAvgMin
    val driftLabel = drift?.let { if (it == 0) "On time" else ReportAggregator.formatDrift(it) }
    val driftIsLate = drift != null && drift > 10

    val hasHydro = report.hasHydrationConfigured && report.hydrationTarget > 0
    val hydroHeadline = "${report.hydrationLogged}/${report.hydrationTarget}"
    val hydroParts = ArrayList<String>(2)
    report.hydrationAvgGapMin?.let { hydroParts.add("${ReportAggregator.formatDuration(it)} avg gap") }
    if (report.period != ReportPeriod.DAILY && report.hydrationTotalDays > 0) {
        hydroParts.add("${report.hydrationGoalHitDays}/${report.hydrationTotalDays} goal days")
    }
    val hydroRatio = if (report.hydrationTarget > 0) {
        (report.hydrationLogged.toFloat() / report.hydrationTarget.toFloat()).coerceIn(0f, 1f)
    } else 0f

    val hasRoutineData = when (report.period) {
        ReportPeriod.DAILY -> report.dailyTasks.isNotEmpty()
        ReportPeriod.WEEKLY -> report.habitMatrix.isNotEmpty()
        ReportPeriod.MONTHLY -> report.heatmapCells.any { !it.isFuture }
    }

    return ActiveMetrics(
        hasSleepOrWake = hasSleep,
        sleepWakeHeadline = sleepHeadline,
        sleepWakeSubline = sleepParts.joinToString(" \u00B7 "),
        driftLabel = driftLabel,
        driftIsLate = driftIsLate,
        hasHydration = hasHydro,
        hydrationHeadline = hydroHeadline,
        hydrationSubline = hydroParts.joinToString(" \u00B7 "),
        hydrationRatio = hydroRatio,
        hasRoutineData = hasRoutineData,
    )
}

private fun stateHeadlineFor(tier: RhythmTier): String = when (tier) {
    RhythmTier.LOCKED_IN -> "Locked In"
    RhythmTier.STEADY -> "Steady"
    RhythmTier.BUILDING -> "Building"
    RhythmTier.RESETTING -> "Resetting"
}

private fun headerDateLabel(report: InhabitReport): String = when (report.period) {
    ReportPeriod.DAILY -> {
        val month = report.anchorDate.month.name.lowercase().replaceFirstChar { it.uppercase() }.take(3)
        "$month ${report.anchorDate.dayOfMonth}"
    }
    ReportPeriod.WEEKLY -> {
        val sm = report.startDate.month.name.lowercase().replaceFirstChar { it.uppercase() }.take(3)
        val em = report.endDate.month.name.lowercase().replaceFirstChar { it.uppercase() }.take(3)
        if (sm == em) "$sm ${report.startDate.dayOfMonth} \u2013 ${report.endDate.dayOfMonth}"
        else "$sm ${report.startDate.dayOfMonth} \u2013 $em ${report.endDate.dayOfMonth}"
    }
    ReportPeriod.MONTHLY -> {
        val month = report.anchorDate.month.name.lowercase().replaceFirstChar { it.uppercase() }
        "$month ${report.anchorDate.year}"
    }
}

private fun heroStreakLine(report: InhabitReport): String {
    val parts = ArrayList<String>(2)
    if (report.currentStreakDays > 0) parts.add("${report.currentStreakDays}d streak")
    if (report.scheduledTasks > 0) {
        parts.add("${report.completedTasks} of ${report.scheduledTasks} habits")
    }
    return parts.joinToString(" \u00B7 ")
}

private fun wiltFactorFor(tier: RhythmTier): Float = when (tier) {
    RhythmTier.LOCKED_IN -> 0.0f
    RhythmTier.STEADY -> 0.08f
    RhythmTier.BUILDING -> 0.24f
    RhythmTier.RESETTING -> 0.50f
}

/**
 * Pure Android Canvas renderer powering pixel-identical Compose previews,
 * miniature G2 aesthetic swatches, and 1080x1920 / 1080x1350 PNG exports.
 */
object StoryCardRenderer {

    private const val DEFAULT_SMOOTHING = 0.6f

    @Volatile
    private var darkGrainTile: Bitmap? = null

    @Volatile
    private var lightGrainTile: Bitmap? = null

    private fun grainBitmap(isLight: Boolean): Bitmap {
        val existing = if (isLight) lightGrainTile else darkGrainTile
        if (existing != null && !existing.isRecycled) return existing
        val size = 256
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val rng = Random(if (isLight) 9173L else 4201L)
        val pixels = IntArray(size * size)
        for (i in pixels.indices) {
            val v = rng.nextInt(256)
            val shade = if (isLight) (if (v > 128) 255 else 24) else (if (v > 128) 255 else 0)
            pixels[i] = Color.argb((abs(v - 128) * 1.4f).toInt().coerceIn(0, 255), shade, shade, shade)
        }
        bmp.setPixels(pixels, 0, size, 0, 0, size, size)
        if (isLight) lightGrainTile = bmp else darkGrainTile = bmp
        return bmp
    }

    fun createBrandMarkBitmap(context: Context, sizePx: Int = 128): Bitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val rect = RectF(0f, 0f, sizePx.toFloat(), sizePx.toFloat())
        val clipPath = buildG2AndroidPath(rect, sizePx * 0.225f, DEFAULT_SMOOTHING)
        canvas.save()
        canvas.clipPath(clipPath)
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, 0f, sizePx.toFloat(), 0xFF0D0F18.toInt(), 0xFF16192C.toInt(), Shader.TileMode.CLAMP)
        }
        canvas.drawRect(rect, bg)
        canvas.restore()
        return bitmap
    }

    fun renderPosterBitmap(
        context: Context,
        report: InhabitReport,
        theme: StoryTheme,
        layout: StoryLayout,
        aspect: StoryAspect,
        showTaskNames: Boolean,
        appFont: AppFont = AppFont.PLUS_JAKARTA,
        tonalSeed: StoryTonalSeed = StoryTonalSeed.DefaultIris,
        brandMark: Bitmap? = null,
    ): Bitmap {
        val w = aspect.widthPx
        val h = aspect.heightPx
        val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val typefaces = StoryTypefaces.load(context, appFont)
        drawStoryPoster(
            canvas = canvas,
            width = w.toFloat(),
            height = h.toFloat(),
            report = report,
            theme = theme,
            layout = layout,
            aspect = aspect,
            showTaskNames = showTaskNames,
            tonalSeed = tonalSeed,
            typefaces = typefaces,
            brandMark = brandMark,
        )
        return bitmap
    }

    /**
     * Draws a G2 miniature thumbnail showing the real Bento block palette and scalloped accent.
     */
    fun drawMiniThemeSwatch(
        canvas: Canvas,
        width: Float,
        height: Float,
        theme: StoryTheme,
        tonalSeed: StoryTonalSeed,
    ) {
        val p = paletteFor(theme, tonalSeed)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, width * 0.25f, height, p.bgTop, p.bgBottom, Shader.TileMode.CLAMP)
        }
        canvas.drawRect(0f, 0f, width, height, bgPaint)

        p.auraOne?.let { aura ->
            val r = width * 0.9f
            canvas.drawCircle(
                width * 0.75f,
                height * 0.22f,
                r,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(
                        width * 0.75f, height * 0.22f, r,
                        intArrayOf(aura, Color.TRANSPARENT),
                        floatArrayOf(0f, 1f),
                        Shader.TileMode.CLAMP,
                    )
                },
            )
        }

        val pad = width * 0.11f
        val gap = width * 0.06f
        val heroRect = RectF(pad, pad, width - pad, height * 0.44f)
        drawGradientPanel(canvas, heroRect, width * 0.11f, p.heroFill, p.heroFillEnd, p, 1.1f)
        canvas.save()
        canvas.clipPath(buildG2AndroidPath(heroRect, width * 0.11f, DEFAULT_SMOOTHING))
        canvas.drawPath(
            buildScallopedPath(heroRect.right - width * 0.06f, heroRect.top + height * 0.05f, width * 0.20f, 8, 0.12f),
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = withAlpha(p.inkPrimary, if (p.isLight) 16 else 22) },
        )
        canvas.restore()

        val scoreBar = RectF(heroRect.left + width * 0.08f, heroRect.top + height * 0.11f, heroRect.left + width * 0.36f, heroRect.top + height * 0.22f)
        canvas.drawPath(buildG2AndroidPath(scoreBar, scoreBar.height() * 0.42f, DEFAULT_SMOOTHING), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.inkPrimary })
        canvas.drawPath(
            buildScallopedPath(heroRect.right - width * 0.16f, heroRect.centerY() + height * 0.03f, width * 0.11f, 8, 0.11f),
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.accent },
        )

        val rowTop = heroRect.bottom + gap
        val rowH = height * 0.26f
        val colW = (width - pad * 2f - gap) / 2f
        val sleepRect = RectF(pad, rowTop, pad + colW, rowTop + rowH)
        val hydroRect = RectF(sleepRect.right + gap, rowTop, width - pad, rowTop + rowH)
        drawGradientPanel(canvas, sleepRect, width * 0.10f, p.sleepFill, p.sleepFillEnd, p, 1.0f)
        drawGradientPanel(canvas, hydroRect, width * 0.10f, p.hydrationFill, p.hydrationFillEnd, p, 1.0f)

        val miniBar = RectF(sleepRect.left + width * 0.07f, sleepRect.bottom - height * 0.10f, sleepRect.right - width * 0.07f, sleepRect.bottom - height * 0.055f)
        canvas.drawPath(buildG2AndroidPath(miniBar, miniBar.height() * 0.45f, DEFAULT_SMOOTHING), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.sleepAccent })
        val miniHydro = RectF(hydroRect.left + width * 0.07f, hydroRect.bottom - height * 0.10f, hydroRect.right - width * 0.07f, hydroRect.bottom - height * 0.055f)
        drawWavyProgressBar(canvas, miniHydro, 0.65f, p.hydroAccent, p.trackBg, p.inkPrimary, 0.08f)

        val botRect = RectF(pad, rowTop + rowH + gap, width - pad, height - pad)
        drawGradientPanel(canvas, botRect, width * 0.10f, p.routineFill, p.routineFill, p, 1.0f)
    }

    fun drawStoryPoster(
        canvas: Canvas,
        width: Float,
        height: Float,
        report: InhabitReport,
        theme: StoryTheme,
        layout: StoryLayout,
        aspect: StoryAspect,
        showTaskNames: Boolean,
        tonalSeed: StoryTonalSeed = StoryTonalSeed.DefaultIris,
        typefaces: StoryTypefaces = StoryTypefaces.fallbackSystem(),
        brandMark: Bitmap?,
    ) {
        val p = paletteFor(theme, tonalSeed)
        val isTall = aspect == StoryAspect.STORY_9_16
        val scale = min(width / 1080f, height / (if (isTall) 1920f else 1350f))
        val metrics = deriveActiveMetrics(report)

        drawBackdrop(canvas, width, height, p, layout)

        val padX = (if (layout == StoryLayout.MINIMAL) 76f else 62f) * scale
        val topPad = (if (isTall) 72f else 50f) * scale
        val bottomPad = (if (isTall) 56f else 40f) * scale

        when (layout) {
            StoryLayout.BENTO -> drawBentoLayout(
                canvas, width, height, padX, topPad, bottomPad, scale, isTall,
                report, metrics, showTaskNames, p, typefaces,
            )
            StoryLayout.EDITORIAL -> drawEditorialLayout(
                canvas, width, height, padX, topPad, bottomPad, scale, isTall,
                report, metrics, showTaskNames, p, typefaces,
            )
            StoryLayout.MINIMAL -> drawMinimalLayout(
                canvas, width, height, padX, topPad, bottomPad, scale, isTall,
                report, metrics, p, typefaces,
            )
        }
    }

    private fun drawBackdrop(
        canvas: Canvas,
        width: Float,
        height: Float,
        p: StoryPalette,
        layout: StoryLayout,
    ) {
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, 0f, width * 0.2f, height, p.bgTop, p.bgBottom, Shader.TileMode.CLAMP)
        }
        canvas.drawRect(0f, 0f, width, height, bgPaint)

        p.auraOne?.let { aura ->
            val r = width * (if (layout == StoryLayout.EDITORIAL) 0.92f else 0.78f)
            val cx = if (layout == StoryLayout.MINIMAL) width * 0.50f else width * 0.70f
            val cy = if (layout == StoryLayout.EDITORIAL) height * 0.28f else height * 0.22f
            canvas.drawCircle(
                cx, cy, r,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(
                        cx, cy, r,
                        intArrayOf(aura, Color.TRANSPARENT),
                        floatArrayOf(0f, 1f),
                        Shader.TileMode.CLAMP,
                    )
                },
            )
        }
        p.auraTwo?.let { aura ->
            val r = width * 0.76f
            canvas.drawCircle(
                width * 0.16f, height * 0.72f, r,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(
                        width * 0.16f, height * 0.72f, r,
                        intArrayOf(aura, Color.TRANSPARENT),
                        floatArrayOf(0f, 1f),
                        Shader.TileMode.CLAMP,
                    )
                },
            )
        }

        if (p.grainAlpha > 0) {
            val shader = BitmapShader(grainBitmap(p.isLight), Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
            canvas.drawRect(
                0f, 0f, width, height,
                Paint().apply {
                    this.shader = shader
                    alpha = p.grainAlpha
                    isFilterBitmap = false
                },
            )
        }
    }

    /**
     * Header featuring the reactive framed `i` mark (tilting with report tier posture),
     * crisp `Inhabit` wordmark, and soft G2 period pill.
     */
    private fun drawHeaderRow(
        canvas: Canvas,
        width: Float,
        padX: Float,
        topY: Float,
        scale: Float,
        report: InhabitReport,
        p: StoryPalette,
        typefaces: StoryTypefaces,
    ): Float {
        val markSize = 68f * scale
        drawReactivePresenceMark(
            canvas = canvas,
            rect = RectF(padX, topY, padX + markSize, topY + markSize),
            tier = report.tier,
            p = p,
            scale = scale,
        )
        val brandP = makePaint(p.inkPrimary, 32f * scale, typefaces.semiBold, tnum = false, letterSpacingEm = -0.025f)
        canvas.drawText("Inhabit", padX + markSize + 20f * scale, topY + markSize * 0.65f, brandP)

        val dateLabel = headerDateLabel(report)
        val dateP = makePaint(p.inkPrimary, 24f * scale, typefaces.semiBold, tnum = true, align = Paint.Align.CENTER)
        val pillW = dateP.measureText(dateLabel) + 42f * scale
        val pillH = 52f * scale
        val pillRect = RectF(width - padX - pillW, topY + (markSize - pillH) / 2f, width - padX, topY + (markSize + pillH) / 2f)
        drawGradientPanel(canvas, pillRect, pillH * 0.48f, p.innerChip, p.innerChip, p, 1.2f * scale)
        canvas.drawText(dateLabel, pillRect.centerX(), pillRect.centerY() + dateP.textSize * 0.34f, dateP)
        return topY + markSize
    }

    private fun drawFooter(
        canvas: Canvas,
        width: Float,
        height: Float,
        bottomPad: Float,
        scale: Float,
        p: StoryPalette,
        typefaces: StoryTypefaces,
    ) {
        val footerP = makePaint(
            withAlpha(p.inkMuted, 175),
            22f * scale,
            typefaces.medium,
            tnum = false,
            letterSpacingEm = -0.01f,
            align = Paint.Align.CENTER,
        )
        canvas.drawText("Inhabited offline", width / 2f, height - bottomPad, footerP)
    }

    /**
     * Reactive architectural framed `i` mark mirroring Inhabit's living posture:
     * upright luminous pillar on Locked In / Steady, gently wilting lean on Resetting.
     */
    private fun drawReactivePresenceMark(
        canvas: Canvas,
        rect: RectF,
        tier: RhythmTier,
        p: StoryPalette,
        scale: Float,
    ) {
        val wilt = wiltFactorFor(tier)
        val framePath = buildG2AndroidPath(rect, rect.width() * 0.28f, DEFAULT_SMOOTHING)
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                rect.left, rect.top, rect.left, rect.bottom,
                if (p.isLight) 0xFF1A1D2E.toInt() else 0xFF101322.toInt(),
                if (p.isLight) 0xFF282D48.toInt() else 0xFF1A1E36.toInt(),
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawPath(framePath, bg)

        val glowColor = if (tier == RhythmTier.LOCKED_IN) p.accent else withAlpha(p.accent, (190 - wilt * 90).toInt())
        if (wilt < 0.15f) {
            canvas.save()
            canvas.clipPath(framePath)
            val r = rect.width() * 0.65f
            canvas.drawCircle(
                rect.centerX(), rect.top + rect.height() * 0.26f, r,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = RadialGradient(
                        rect.centerX(), rect.top + rect.height() * 0.26f, r,
                        intArrayOf(withAlpha(p.accent, 96), Color.TRANSPARENT),
                        floatArrayOf(0f, 1f),
                        Shader.TileMode.CLAMP,
                    )
                },
            )
            canvas.restore()
        }

        // Outer open-threshold G2 border inside frame
        val inset = rect.width() * 0.17f
        val innerFrame = RectF(rect.left + inset, rect.top + inset, rect.right - inset, rect.bottom - inset)
        canvas.drawPath(
            buildG2AndroidPath(innerFrame, innerFrame.width() * 0.28f, DEFAULT_SMOOTHING),
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 3.2f * scale
                color = withAlpha(0xFFE8EAFF.toInt(), 215)
            },
        )

        // Tilted inner `i` stem + dot responding to tier wiltFactor
        val leanDeg = wilt * 17f
        val stemW = rect.width() * 0.12f
        val stemH = rect.height() * (0.31f - wilt * 0.04f)
        val stemBottom = rect.bottom - rect.height() * 0.25f
        val dotR = rect.width() * 0.07f
        val dotY = stemBottom - stemH - rect.height() * (0.11f - wilt * 0.03f)

        canvas.save()
        canvas.rotate(leanDeg, rect.centerX(), stemBottom)
        val stemRect = RectF(rect.centerX() - stemW / 2f, stemBottom - stemH, rect.centerX() + stemW / 2f, stemBottom)
        canvas.drawPath(
            buildG2AndroidPath(stemRect, stemW * 0.48f, DEFAULT_SMOOTHING),
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFE8EAFF.toInt() },
        )
        canvas.drawCircle(
            rect.centerX() + wilt * rect.width() * 0.04f,
            dotY,
            dotR,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = glowColor },
        )
        canvas.restore()
    }

    /**
     * Layout 1 (Default): Full-bleed stacked Material 3 Expressive tonal G2 Bento cards.
     */
    private fun drawBentoLayout(
        canvas: Canvas,
        width: Float,
        height: Float,
        padX: Float,
        topPad: Float,
        bottomPad: Float,
        scale: Float,
        isTall: Boolean,
        report: InhabitReport,
        metrics: ActiveMetrics,
        showTaskNames: Boolean,
        p: StoryPalette,
        typefaces: StoryTypefaces,
    ) {
        val contentW = width - padX * 2f
        val gap = (if (isTall) 28f else 22f) * scale
        var cursorY = drawHeaderRow(canvas, width, padX, topPad, scale, report, p, typefaces) + (if (isTall) 38f else 28f) * scale
        val footerReserve = 62f * scale
        val usableH = (height - bottomPad - footerReserve) - cursorY

        val heroH = usableH * (if (isTall) 0.34f else 0.36f)
        val middleH = usableH * (if (isTall) 0.30f else 0.33f)
        val bottomH = usableH - heroH - middleH - gap * 2f

        // 1. Hero Rhythm Score Card (Deep Plum / Lavender / Glass / Smoked Obsidian)
        val heroRect = RectF(padX, cursorY, padX + contentW, cursorY + heroH)
        drawGradientPanel(canvas, heroRect, 50f * scale, p.heroFill, p.heroFillEnd, p, 1.8f * scale)
        drawCornerWatermark(canvas, heroRect, 50f * scale, WatermarkKind.SCALLOP, p.inkPrimary, if (p.isLight) 16 else 21, atTopEnd = true)

        val hPad = 48f * scale
        val badgeTop = heroRect.top + hPad * 0.85f
        val tierBottom = drawTierAndStreakBadges(canvas, heroRect.left + hPad, badgeTop, report, p, typefaces, scale, isTall)

        val scoreSize = (if (isTall) 196f else 156f) * scale
        val scoreP = makePaint(p.inkPrimary, scoreSize, typefaces.bold, tnum = true, letterSpacingEm = -0.055f)
        val lblP = makePaint(p.inkSecondary, (if (isTall) 28f else 24f) * scale, typefaces.medium, tnum = false)
        val scoreBaseline = (tierBottom + heroRect.bottom) * 0.5f + scoreSize * 0.34f

        canvas.drawText("Rhythm score", heroRect.left + hPad, scoreBaseline - scoreSize * 0.78f, lblP)
        canvas.drawText(report.rhythmScore.toString(), heroRect.left + hPad - 6f * scale, scoreBaseline, scoreP)

        val sealD = (if (isTall) 244f else 192f) * scale
        drawCompletionSeal(
            canvas = canvas,
            cx = heroRect.right - hPad - sealD / 2f,
            cy = (tierBottom + heroRect.bottom) * 0.5f + 6f * scale,
            diameter = sealD,
            report = report,
            p = p,
            typefaces = typefaces,
            scale = scale,
        )

        cursorY = heroRect.bottom + gap

        // 2. 2-Column Sleep & Hydration Bento row
        val halfW = (contentW - gap) / 2f
        val sleepRect = RectF(padX, cursorY, padX + halfW, cursorY + middleH)
        val hydroRect = RectF(sleepRect.right + gap, cursorY, padX + contentW, cursorY + middleH)
        drawBentoSleepTile(canvas, sleepRect, report, metrics, p, typefaces, scale, isTall)
        drawBentoHydrationTile(canvas, hydroRect, metrics, p, typefaces, scale, isTall)
        cursorY = sleepRect.bottom + gap

        // 3. Routine Ledger / Matrix / Heatmap Bento tile
        val botRect = RectF(padX, cursorY, padX + contentW, cursorY + bottomH)
        drawGradientPanel(canvas, botRect, 46f * scale, p.routineFill, p.routineFill, p, 1.6f * scale)
        drawCornerWatermark(canvas, botRect, 46f * scale, WatermarkKind.CLOVER, p.accent, if (p.isLight) 14 else 16, atTopEnd = false)
        val bPad = 40f * scale
        drawRoutineSection(
            canvas = canvas,
            bounds = RectF(botRect.left + bPad, botRect.top + bPad * 0.9f, botRect.right - bPad, botRect.bottom - bPad * 0.9f),
            report = report,
            metrics = metrics,
            showTaskNames = showTaskNames,
            p = p,
            typefaces = typefaces,
            scale = scale,
            isTall = isTall,
        )

        drawFooter(canvas, width, height, bottomPad, scale, p, typefaces)
    }

    /**
     * Layout 2: Magazine-poster Editorial hierarchy with larger sculpted score,
     * atmospheric glow, scalloped completion emblem, two tonal pill strips, and grounded routine card.
     */
    private fun drawEditorialLayout(
        canvas: Canvas,
        width: Float,
        height: Float,
        padX: Float,
        topPad: Float,
        bottomPad: Float,
        scale: Float,
        isTall: Boolean,
        report: InhabitReport,
        metrics: ActiveMetrics,
        showTaskNames: Boolean,
        p: StoryPalette,
        typefaces: StoryTypefaces,
    ) {
        val contentW = width - padX * 2f
        val gap = (if (isTall) 26f else 20f) * scale
        var cursorY = drawHeaderRow(canvas, width, padX, topPad, scale, report, p, typefaces) + (if (isTall) 46f else 30f) * scale
        val footerReserve = 62f * scale
        val bottomAnchor = height - bottomPad - footerReserve

        val pillsH = (if (isTall) 186f else 150f) * scale
        val routineH = (bottomAnchor - cursorY) * (if (isTall) 0.36f else 0.34f)
        val heroBottom = bottomAnchor - routineH - gap - pillsH - gap

        // Atmospheric hero zone
        val badgeBottom = drawTierAndStreakBadges(canvas, padX, cursorY, report, p, typefaces, scale, isTall)
        val scoreSize = (if (isTall) 292f else 224f) * scale
        val scoreP = makePaint(p.inkPrimary, scoreSize, typefaces.bold, tnum = true, letterSpacingEm = -0.055f)
        val scoreBaseline = (badgeBottom + heroBottom) * 0.5f + scoreSize * 0.32f
        val lblP = makePaint(p.accent, (if (isTall) 32f else 26f) * scale, typefaces.semiBold, tnum = false)
        canvas.drawText("Rhythm score", padX, scoreBaseline - scoreSize * 0.78f, lblP)
        canvas.drawText(report.rhythmScore.toString(), padX - 8f * scale, scoreBaseline, scoreP)

        val sealD = (if (isTall) 248f else 192f) * scale
        drawCompletionSeal(
            canvas = canvas,
            cx = width - padX - sealD / 2f,
            cy = (badgeBottom + heroBottom) * 0.5f + 8f * scale,
            diameter = sealD,
            report = report,
            p = p,
            typefaces = typefaces,
            scale = scale,
        )

        // Hairline accent divider above pill strips
        var y = heroBottom
        val sleepRect = RectF(padX, y, padX + (contentW - gap) / 2f, y + pillsH)
        val hydroRect = RectF(sleepRect.right + gap, y, padX + contentW, y + pillsH)
        drawEditorialPillStrip(canvas, sleepRect, PosterIconKind.MOON, "Sleep & wake", metrics.sleepWakeHeadline, metrics.driftLabel ?: metrics.sleepWakeSubline, p.sleepFill, p.sleepFillEnd, p.sleepAccent, p, typefaces, scale, isTall, isLate = metrics.driftIsLate)
        drawEditorialPillStrip(canvas, hydroRect, PosterIconKind.DROPLET, "Hydration", "${metrics.hydrationHeadline} glasses", metrics.hydrationSubline.ifBlank { "${(metrics.hydrationRatio * 100).toInt()}% of goal" }, p.hydrationFill, p.hydrationFillEnd, p.hydroAccent, p, typefaces, scale, isTall, wavyRatio = metrics.hydrationRatio)
        y = sleepRect.bottom + gap

        // Grounded Routine Bento card
        val botRect = RectF(padX, y, padX + contentW, bottomAnchor)
        drawGradientPanel(canvas, botRect, 44f * scale, p.routineFill, p.routineFill, p, 1.5f * scale)
        drawCornerWatermark(canvas, botRect, 44f * scale, WatermarkKind.PENTAGON, p.accent, if (p.isLight) 12 else 15, atTopEnd = true)
        val bPad = 38f * scale
        drawRoutineSection(
            canvas = canvas,
            bounds = RectF(botRect.left + bPad, botRect.top + bPad * 0.85f, botRect.right - bPad, botRect.bottom - bPad * 0.85f),
            report = report,
            metrics = metrics,
            showTaskNames = showTaskNames,
            p = p,
            typefaces = typefaces,
            scale = scale,
            isTall = isTall,
        )

        drawFooter(canvas, width, height, bottomPad, scale, p, typefaces)
    }

    /**
     * Layout 3: Swiss-Expressive Minimal poster — spacious canvas, reactive `i` mark,
     * giant sculpted score + wavy progress divider, aligned stat columns, subtle G2 frame.
     */
    private fun drawMinimalLayout(
        canvas: Canvas,
        width: Float,
        height: Float,
        padX: Float,
        topPad: Float,
        bottomPad: Float,
        scale: Float,
        isTall: Boolean,
        report: InhabitReport,
        metrics: ActiveMetrics,
        p: StoryPalette,
        typefaces: StoryTypefaces,
    ) {
        val frameMargin = 28f * scale
        val frameRect = RectF(frameMargin, frameMargin, width - frameMargin, height - frameMargin)
        canvas.drawPath(
            buildG2AndroidPath(frameRect, 58f * scale, DEFAULT_SMOOTHING),
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 1.8f * scale
                color = p.divider
            },
        )
        drawCornerWatermark(canvas, frameRect, 58f * scale, WatermarkKind.SCALLOP, p.accent, if (p.isLight) 12 else 14, atTopEnd = true)

        drawHeaderRow(canvas, width, padX, topPad, scale, report, p, typefaces)

        val heroCy = height * (if (isTall) 0.42f else 0.43f)
        drawCompletionSeal(
            canvas = canvas,
            cx = width / 2f,
            cy = heroCy,
            diameter = (if (isTall) 460f else 360f) * scale,
            report = report,
            p = p,
            typefaces = typefaces,
            scale = scale,
            drawInnerScore = false,
            softMode = true,
        )

        val stateP = makePaint(p.accent, (if (isTall) 32f else 28f) * scale, typefaces.semiBold, tnum = false, align = Paint.Align.CENTER)
        val scoreSize = (if (isTall) 276f else 218f) * scale
        val scoreP = makePaint(p.inkPrimary, scoreSize, typefaces.bold, tnum = true, letterSpacingEm = -0.06f, align = Paint.Align.CENTER)
        val scoreBase = heroCy + scoreSize * 0.29f
        canvas.drawText(stateHeadlineFor(report.tier), width / 2f, scoreBase - scoreSize * 0.78f, stateP)
        canvas.drawText(report.rhythmScore.toString(), width / 2f, scoreBase, scoreP)

        val summary = heroStreakLine(report)
        if (summary.isNotBlank()) {
            val sumP = makePaint(p.inkSecondary, (if (isTall) 28f else 24f) * scale, typefaces.medium, tnum = true, align = Paint.Align.CENTER)
            canvas.drawText(summary, width / 2f, scoreBase + (if (isTall) 68f else 52f) * scale, sumP)
        }

        // Single sculpted Wavy Progress divider
        val waveY = height * (if (isTall) 0.69f else 0.68f)
        val waveRect = RectF(padX, waveY, width - padX, waveY + 34f * scale)
        drawWavyProgressBar(
            canvas = canvas,
            rect = waveRect,
            ratio = (report.rhythmScore / 100f).coerceIn(0f, 1f),
            activeColor = p.accent,
            trackColor = p.trackBg,
            endDotColor = p.inkPrimary,
            scale = scale,
        )

        // Aligned 3-column summary stats
        val statsTop = waveRect.bottom + (if (isTall) 72f else 48f) * scale
        val cols = listOf(
            Triple("Completion", "${report.completionRatePercent}%", "${report.completedTasks}/${report.scheduledTasks} tasks"),
            Triple("Sleep", report.avgSleepDurationMin?.let { ReportAggregator.formatDuration(it) } ?: "\u2014", metrics.driftLabel ?: "Logged"),
            Triple("Hydration", metrics.hydrationHeadline, if (metrics.hasHydration) "${(metrics.hydrationRatio * 100).toInt()}% goal" else "None"),
        )
        val colW = (width - padX * 2f) / 3f
        cols.forEachIndexed { idx, (label, value, sub) ->
            val cx = padX + colW * idx + colW / 2f
            val lP = makePaint(p.inkMuted, (if (isTall) 22f else 19f) * scale, typefaces.medium, tnum = false, align = Paint.Align.CENTER)
            val vP = makePaint(p.inkPrimary, (if (isTall) 46f else 36f) * scale, typefaces.bold, tnum = true, letterSpacingEm = -0.03f, align = Paint.Align.CENTER)
            val sP = makePaint(p.inkSecondary, (if (isTall) 20f else 17f) * scale, typefaces.regular, tnum = true, align = Paint.Align.CENTER)
            canvas.drawText(label, cx, statsTop, lP)
            canvas.drawText(value, cx, statsTop + (if (isTall) 58f else 46f) * scale, vP)
            canvas.drawText(sub, cx, statsTop + (if (isTall) 96f else 78f) * scale, sP)
        }

        drawFooter(canvas, width, height, bottomPad, scale, p, typefaces)
    }

    private fun drawTierAndStreakBadges(
        canvas: Canvas,
        startX: Float,
        topY: Float,
        report: InhabitReport,
        p: StoryPalette,
        typefaces: StoryTypefaces,
        scale: Float,
        isTall: Boolean,
    ): Float {
        val pillH = (if (isTall) 50f else 44f) * scale
        val tierLabel = stateHeadlineFor(report.tier)
        val tierP = makePaint(
            if (report.tier == RhythmTier.LOCKED_IN && !p.isLight) 0xFF141628.toInt() else p.inkPrimary,
            (if (isTall) 23f else 20f) * scale,
            typefaces.semiBold,
            tnum = false,
            align = Paint.Align.CENTER,
        )
        val tierW = tierP.measureText(tierLabel) + 40f * scale
        val tierRect = RectF(startX, topY, startX + tierW, topY + pillH)
        val tierPath = buildG2AndroidPath(tierRect, pillH * 0.48f, DEFAULT_SMOOTHING)
        val tierPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            if (report.tier == RhythmTier.LOCKED_IN) {
                shader = LinearGradient(
                    tierRect.left, tierRect.top, tierRect.right, tierRect.bottom,
                    intArrayOf(p.accent, p.hydroAccent, p.accent),
                    floatArrayOf(0f, 0.55f, 1f),
                    Shader.TileMode.CLAMP,
                )
            } else {
                color = p.innerChip
            }
        }
        canvas.drawPath(tierPath, tierPaint)
        canvas.drawText(tierLabel, tierRect.centerX(), tierRect.centerY() + tierP.textSize * 0.34f, tierP)

        val streakText = heroStreakLine(report)
        if (streakText.isNotBlank()) {
            val sx = tierRect.right + 16f * scale
            val cloverR = pillH * 0.42f
            canvas.drawPath(
                buildCloverPath(sx + cloverR, tierRect.centerY(), cloverR),
                Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.hitColor },
            )
            val strP = makePaint(p.inkSecondary, (if (isTall) 22f else 19f) * scale, typefaces.medium, tnum = true)
            canvas.drawText(streakText, sx + cloverR * 2f + 12f * scale, tierRect.centerY() + strP.textSize * 0.34f, strP)
        }
        return tierRect.bottom
    }

    private fun drawCompletionSeal(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        diameter: Float,
        report: InhabitReport,
        p: StoryPalette,
        typefaces: StoryTypefaces,
        scale: Float,
        drawInnerScore: Boolean = true,
        softMode: Boolean = false,
    ) {
        val outerR = diameter * 0.50f
        val innerR = diameter * 0.43f
        val alpha1 = if (softMode) 14 else if (p.isLight) 20 else 28
        val alpha2 = if (softMode) 22 else if (p.isLight) 32 else 44
        canvas.drawPath(
            buildScallopedPath(cx, cy, outerR, 10, 0.085f),
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = withAlpha(p.accent, alpha1) },
        )
        canvas.drawPath(
            buildScallopedPath(cx, cy, innerR, 10, 0.085f),
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = withAlpha(p.accent, alpha2) },
        )
        if (drawInnerScore) {
            val strokeW = 14f * scale
            val ringR = diameter * 0.34f
            val rect = RectF(cx - ringR, cy - ringR, cx + ringR, cy + ringR)
            canvas.drawArc(
                rect, 140f, 260f, false,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    this.strokeWidth = strokeW
                    strokeCap = Paint.Cap.ROUND
                    color = p.trackBg
                },
            )
            val sweep = 260f * (report.rhythmScore.coerceIn(0, 100) / 100f)
            if (sweep > 0.5f) {
                canvas.drawArc(
                    rect, 140f, sweep, false,
                    Paint(Paint.ANTI_ALIAS_FLAG).apply {
                        style = Paint.Style.STROKE
                        this.strokeWidth = strokeW
                        strokeCap = Paint.Cap.ROUND
                        color = p.accent
                    },
                )
            }
            val pctP = makePaint(p.inkPrimary, diameter * 0.165f, typefaces.bold, tnum = true, align = Paint.Align.CENTER)
            val doneP = makePaint(p.inkSecondary, diameter * 0.082f, typefaces.medium, tnum = false, align = Paint.Align.CENTER)
            canvas.drawText("${report.completionRatePercent}%", cx, cy + pctP.textSize * 0.18f, pctP)
            canvas.drawText("done", cx, cy + pctP.textSize * 0.18f + doneP.textSize * 1.25f, doneP)
        }
    }

    private fun drawBentoSleepTile(
        canvas: Canvas,
        rect: RectF,
        report: InhabitReport,
        metrics: ActiveMetrics,
        p: StoryPalette,
        typefaces: StoryTypefaces,
        scale: Float,
        isTall: Boolean,
    ) {
        drawGradientPanel(canvas, rect, 44f * scale, p.sleepFill, p.sleepFillEnd, p, 1.5f * scale)
        drawCornerWatermark(canvas, rect, 44f * scale, WatermarkKind.CLOVER, p.sleepAccent, if (p.isLight) 16 else 20, atTopEnd = false)
        val pad = 34f * scale

        drawScallopedHaloIcon(canvas, rect.left + pad + 34f * scale, rect.top + pad + 34f * scale, 68f * scale, p.sleepAccent, p.sleepAccent, if (p.isLight) 0xFFFFFFFF.toInt() else 0xFF101836.toInt(), PosterIconKind.MOON, scale)
        val lblP = makePaint(p.inkSecondary, (if (isTall) 23f else 20f) * scale, typefaces.medium, tnum = false)
        canvas.drawText("Sleep & wake", rect.left + pad + 82f * scale, rect.top + pad + 42f * scale, lblP)

        val valP = makePaint(p.inkPrimary, (if (isTall) 40f else 33f) * scale, typefaces.bold, tnum = true, letterSpacingEm = -0.03f)
        val valY = rect.top + pad + (if (isTall) 132f else 112f) * scale
        canvas.drawText(metrics.sleepWakeHeadline, rect.left + pad, valY, valP)

        var nextY = valY + 38f * scale
        metrics.driftLabel?.let { dLabel ->
            val badgeColor = if (metrics.driftIsLate) p.lateColor else p.hitColor
            val dP = makePaint(badgeColor, (if (isTall) 20f else 18f) * scale, typefaces.semiBold, tnum = true, align = Paint.Align.CENTER)
            val bw = dP.measureText(dLabel) + 24f * scale
            val bh = 34f * scale
            val bRect = RectF(rect.left + pad, nextY - bh + 8f * scale, rect.left + pad + bw, nextY + 8f * scale)
            canvas.drawPath(buildG2AndroidPath(bRect, bh * 0.45f, DEFAULT_SMOOTHING), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = withAlpha(badgeColor, if (p.isLight) 34 else 48) })
            canvas.drawText(dLabel, bRect.centerX(), bRect.centerY() + dP.textSize * 0.34f, dP)
            nextY = bRect.bottom + 20f * scale
        }

        val chartTop = nextY + 14f * scale
        val chartBottom = rect.bottom - pad - 10f * scale
        if (chartBottom - chartTop < 30f * scale) return

        val points = report.sleepWakePoints
        if (report.period == ReportPeriod.DAILY) {
            val trackH = 18f * scale
            val cy = (chartTop + chartBottom) / 2f
            val trackRect = RectF(rect.left + pad, cy - trackH / 2f, rect.right - pad, cy + trackH / 2f)
            canvas.drawPath(buildG2AndroidPath(trackRect, trackH / 2f, DEFAULT_SMOOTHING), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.trackBg })
            val pt = points.firstOrNull()
            if (pt != null) {
                fun xFor(m: Int) = trackRect.left + (ReportAggregator.normalizeMinuteOfDay(m) / 1440f) * trackRect.width()
                val wAct = pt.actualWakeMin
                val sAct = pt.actualSleepMin
                if (wAct != null && sAct != null) {
                    val sx = min(xFor(wAct), xFor(sAct))
                    val ex = maxOf(xFor(wAct), xFor(sAct))
                    val spanR = RectF(sx, trackRect.top, maxOf(ex, sx + trackH), trackRect.bottom)
                    canvas.drawPath(
                        buildG2AndroidPath(spanR, trackH / 2f, DEFAULT_SMOOTHING),
                        Paint(Paint.ANTI_ALIAS_FLAG).apply {
                            shader = LinearGradient(sx, 0f, ex, 0f, withAlpha(p.hitColor, 180), withAlpha(p.sleepAccent, 210), Shader.TileMode.CLAMP)
                        },
                    )
                }
                val markerW = 14f * scale
                val markerH = 34f * scale
                wAct?.let {
                    val mr = RectF(xFor(it) - markerW / 2f, cy - markerH / 2f, xFor(it) + markerW / 2f, cy + markerH / 2f)
                    canvas.drawPath(buildG2AndroidPath(mr, markerW * 0.45f, DEFAULT_SMOOTHING), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.hitColor })
                }
                sAct?.let {
                    val mr = RectF(xFor(it) - markerW / 2f, cy - markerH / 2f, xFor(it) + markerW / 2f, cy + markerH / 2f)
                    canvas.drawPath(buildG2AndroidPath(mr, markerW * 0.45f, DEFAULT_SMOOTHING), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.sleepAccent })
                }
            }
        } else if (points.isNotEmpty()) {
            val axisStart = -180f
            val axisSpan = 840f
            fun yFor(m: Int): Float {
                val n = ReportAggregator.normalizeMinuteOfDay(m)
                val rel = if (n >= 720) (n - 1440).toFloat() else n.toFloat()
                return chartTop + ((rel - axisStart) / axisSpan).coerceIn(0f, 1f) * (chartBottom - chartTop)
            }
            val availW = rect.width() - pad * 2f
            val step = availW / points.size.toFloat()
            val barW = (step * if (points.size <= 7) 0.48f else 0.64f).coerceIn(5f * scale, 22f * scale)
            val trackP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.trackBg }
            val barP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.sleepAccent }
            points.forEachIndexed { idx, pt ->
                val left = rect.left + pad + idx * step + (step - barW) / 2f
                val bg = RectF(left, chartTop, left + barW, chartBottom)
                canvas.drawPath(buildG2AndroidPath(bg, barW * 0.45f, DEFAULT_SMOOTHING), trackP)
                val sMin = pt.actualSleepMin
                val wMin = pt.actualWakeMin
                if (sMin != null && wMin != null) {
                    val top = min(yFor(sMin), yFor(wMin))
                    val bot = maxOf(yFor(sMin), yFor(wMin))
                    val bRect = RectF(left, top, left + barW, (top + maxOf(bot - top, 14f * scale)).coerceAtMost(chartBottom))
                    canvas.drawPath(buildG2AndroidPath(bRect, barW * 0.45f, DEFAULT_SMOOTHING), barP)
                }
            }
        }
    }

    private fun drawBentoHydrationTile(
        canvas: Canvas,
        rect: RectF,
        metrics: ActiveMetrics,
        p: StoryPalette,
        typefaces: StoryTypefaces,
        scale: Float,
        isTall: Boolean,
    ) {
        drawGradientPanel(canvas, rect, 44f * scale, p.hydrationFill, p.hydrationFillEnd, p, 1.5f * scale)
        drawCornerWatermark(canvas, rect, 44f * scale, WatermarkKind.SCALLOP, p.hydroAccent, if (p.isLight) 16 else 22, atTopEnd = false)
        val pad = 34f * scale

        drawScallopedHaloIcon(canvas, rect.left + pad + 34f * scale, rect.top + pad + 34f * scale, 68f * scale, p.hydroAccent, p.hydroAccent, if (p.isLight) 0xFFFFFFFF.toInt() else 0xFF0A2A25.toInt(), PosterIconKind.DROPLET, scale)
        val lblP = makePaint(p.inkSecondary, (if (isTall) 23f else 20f) * scale, typefaces.medium, tnum = false)
        canvas.drawText("Hydration", rect.left + pad + 82f * scale, rect.top + pad + 42f * scale, lblP)

        val valP = makePaint(p.inkPrimary, (if (isTall) 46f else 38f) * scale, typefaces.bold, tnum = true, letterSpacingEm = -0.04f)
        val valY = rect.top + pad + (if (isTall) 136f else 114f) * scale
        canvas.drawText("${metrics.hydrationHeadline} glasses", rect.left + pad, valY, valP)

        if (metrics.hydrationSubline.isNotBlank()) {
            val subP = makePaint(p.inkSecondary, (if (isTall) 21f else 18f) * scale, typefaces.medium, tnum = true)
            canvas.drawText(metrics.hydrationSubline, rect.left + pad, valY + 34f * scale, subP)
        }

        // Smooth high-DPI Wavy Progress Indicator matching in-app widget
        val waveH = 38f * scale
        val waveY = rect.bottom - pad - waveH - 22f * scale
        drawWavyProgressBar(
            canvas = canvas,
            rect = RectF(rect.left + pad, waveY, rect.right - pad, waveY + waveH),
            ratio = metrics.hydrationRatio,
            activeColor = if (metrics.hydrationRatio >= 1f) p.hitColor else p.hydroAccent,
            trackColor = p.trackBg,
            endDotColor = p.inkPrimary,
            scale = scale,
        )
    }

    private fun drawEditorialPillStrip(
        canvas: Canvas,
        rect: RectF,
        iconKind: PosterIconKind,
        label: String,
        headline: String,
        subline: String,
        fillStart: Int,
        fillEnd: Int,
        accent: Int,
        p: StoryPalette,
        typefaces: StoryTypefaces,
        scale: Float,
        isTall: Boolean,
        isLate: Boolean = false,
        wavyRatio: Float? = null,
    ) {
        drawGradientPanel(canvas, rect, 36f * scale, fillStart, fillEnd, p, 1.4f * scale)
        val pad = 28f * scale
        drawScallopedHaloIcon(canvas, rect.left + pad + 28f * scale, rect.top + pad + 28f * scale, 56f * scale, accent, accent, if (p.isLight) 0xFFFFFFFF.toInt() else 0xFF101322.toInt(), iconKind, scale)
        val lblP = makePaint(p.inkSecondary, (if (isTall) 21f else 18f) * scale, typefaces.medium, tnum = false)
        canvas.drawText(label, rect.left + pad + 70f * scale, rect.top + pad + 35f * scale, lblP)

        val valP = makePaint(p.inkPrimary, (if (isTall) 32f else 26f) * scale, typefaces.bold, tnum = true, letterSpacingEm = -0.025f)
        canvas.drawText(headline, rect.left + pad, rect.centerY() + (if (isTall) 28f else 24f) * scale, valP)

        if (wavyRatio != null) {
            val waveRect = RectF(rect.left + pad, rect.bottom - pad - 24f * scale, rect.right - pad, rect.bottom - pad)
            drawWavyProgressBar(canvas, waveRect, wavyRatio, accent, p.trackBg, p.inkPrimary, scale * 0.72f)
        } else if (subline.isNotBlank()) {
            val sColor = if (isLate) p.lateColor else p.inkSecondary
            val sP = makePaint(sColor, (if (isTall) 20f else 17f) * scale, typefaces.semiBold, tnum = true)
            canvas.drawText(subline, rect.left + pad, rect.bottom - pad + 2f * scale, sP)
        }
    }

    private fun drawRoutineSection(
        canvas: Canvas,
        bounds: RectF,
        report: InhabitReport,
        metrics: ActiveMetrics,
        showTaskNames: Boolean,
        p: StoryPalette,
        typefaces: StoryTypefaces,
        scale: Float,
        isTall: Boolean,
    ) {
        val headerLabel = when (report.period) {
            ReportPeriod.DAILY -> if (showTaskNames) "Routine" else "Daily summary"
            ReportPeriod.WEEKLY -> "This week"
            ReportPeriod.MONTHLY -> "This month"
        }
        drawScallopedHaloIcon(canvas, bounds.left + 26f * scale, bounds.top + 26f * scale, 52f * scale, p.accent, p.accent, if (p.isLight) 0xFFFFFFFF.toInt() else 0xFF13141E.toInt(), PosterIconKind.CHECKLIST, scale)
        val lblP = makePaint(p.inkPrimary, (if (isTall) 28f else 23f) * scale, typefaces.semiBold, tnum = false)
        canvas.drawText(headerLabel, bounds.left + 68f * scale, bounds.top + 34f * scale, lblP)

        val countP = makePaint(p.inkSecondary, (if (isTall) 24f else 20f) * scale, typefaces.semiBold, tnum = true, align = Paint.Align.RIGHT)
        canvas.drawText("${report.completedTasks} of ${report.scheduledTasks}", bounds.right, bounds.top + 34f * scale, countP)

        val bodyTop = bounds.top + 74f * scale
        val bodyBottom = bounds.bottom
        val bodyH = (bodyBottom - bodyTop).coerceAtLeast(48f * scale)

        when (report.period) {
            ReportPeriod.DAILY -> {
                if (!showTaskNames || report.dailyTasks.isEmpty()) {
                    // Sleek privacy summary + completion wave bar instead of blank void
                    val bigPct = makePaint(p.inkPrimary, (if (isTall) 58f else 44f) * scale, typefaces.bold, tnum = true)
                    canvas.drawText("${report.completionRatePercent}% complete", bounds.left, bodyTop + bodyH * 0.36f, bigPct)
                    val waveRect = RectF(bounds.left, bodyTop + bodyH * 0.56f, bounds.right, bodyTop + bodyH * 0.56f + 34f * scale)
                    drawWavyProgressBar(canvas, waveRect, (report.completionRatePercent / 100f).coerceIn(0f, 1f), p.accent, p.trackBg, p.inkPrimary, scale)
                    return
                }
                val maxRows = if (isTall) 5 else 3
                val rows = report.dailyTasks.take(maxRows)
                val rowGap = 12f * scale
                val rowH = ((bodyH - rowGap * (rows.size - 1)) / rows.size.toFloat()).coerceAtMost(84f * scale)
                val titleP = makePaint(p.inkPrimary, (if (isTall) 26f else 22f) * scale, typefaces.medium, tnum = false)
                val timeP = makePaint(p.inkSecondary, (if (isTall) 23f else 19f) * scale, typefaces.semiBold, tnum = true, align = Paint.Align.RIGHT)
                rows.forEachIndexed { idx, row ->
                    val rTop = bodyTop + idx * (rowH + rowGap)
                    val rRect = RectF(bounds.left, rTop, bounds.right, rTop + rowH)
                    canvas.drawPath(buildG2AndroidPath(rRect, 22f * scale, DEFAULT_SMOOTHING), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.innerChip })
                    val checkCx = rRect.left + 32f * scale
                    val checkR = 13f * scale
                    val dotColor = if (row.isCompleted) p.hitColor else p.trackBg
                    canvas.drawCircle(checkCx, rRect.centerY(), checkR, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = withAlpha(dotColor, if (row.isCompleted) 230 else 160) })
                    canvas.drawText(row.title.take(24), checkCx + 28f * scale, rRect.centerY() + titleP.textSize * 0.34f, titleP)
                    val trailing = when {
                        row.isInterval -> "${row.completedCount}/${row.targetCount}"
                        row.actualCompletedMinuteOfDay != null -> ReportAggregator.formatMinute(row.actualCompletedMinuteOfDay)
                        else -> "Pending"
                    }
                    canvas.drawText(trailing, rRect.right - 22f * scale, rRect.centerY() + timeP.textSize * 0.34f, timeP)
                }
            }

            ReportPeriod.WEEKLY -> {
                val maxRows = if (isTall) 5 else 3
                val rows = report.habitMatrix.take(maxRows)
                if (rows.isEmpty()) return
                val step = bodyH / rows.size.toFloat()
                val labelW = bounds.width() * 0.42f
                val colW = (bounds.width() - labelW) / 7f
                val titleP = makePaint(p.inkPrimary, (if (isTall) 25f else 21f) * scale, typefaces.medium, tnum = false)
                val dotSize = min(colW * 0.58f, step * 0.56f).coerceAtMost(36f * scale)
                rows.forEachIndexed { rIdx, row ->
                    val cy = bodyTop + rIdx * step + step * 0.5f
                    val display = if (showTaskNames) row.title.take(16) else "Habit ${rIdx + 1}"
                    canvas.drawText(display, bounds.left, cy + titleP.textSize * 0.34f, titleP)
                    row.cells.take(7).forEachIndexed { cIdx, state ->
                        val cx = bounds.left + labelW + cIdx * colW + colW / 2f
                        val cColor = when (state) {
                            MatrixCellState.COMPLETED -> p.hitColor
                            MatrixCellState.COMPLETED_SNOOZED -> p.accent
                            MatrixCellState.MISSED -> withAlpha(p.lateColor, 86)
                            MatrixCellState.FUTURE -> p.trackBg
                            MatrixCellState.NOT_SCHEDULED -> Color.TRANSPARENT
                        }
                        if (cColor != Color.TRANSPARENT) {
                            val cr = RectF(cx - dotSize / 2f, cy - dotSize / 2f, cx + dotSize / 2f, cy + dotSize / 2f)
                            canvas.drawPath(buildG2AndroidPath(cr, dotSize * 0.32f, DEFAULT_SMOOTHING), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cColor })
                        }
                    }
                }
            }

            ReportPeriod.MONTHLY -> {
                val cells = report.heatmapCells
                if (cells.isEmpty()) return
                val firstOffset = cells.first().date.dayOfWeek.value - 1
                val totalSlots = firstOffset + cells.size
                val numRows = ((totalSlots + 6) / 7).coerceAtLeast(1)
                val gap = 12f * scale
                val tileW = (bounds.width() - gap * 6f) / 7f
                val tileH = (bodyH - gap * (numRows - 1)) / numRows.toFloat()
                val size = min(tileW, tileH)
                val startX = bounds.left + (bounds.width() - (size * 7f + gap * 6f)) / 2f
                val startY = bodyTop + (bodyH - (size * numRows + gap * (numRows - 1))) / 2f
                cells.forEachIndexed { i, cell ->
                    val slot = firstOffset + i
                    val r = slot / 7
                    val c = slot % 7
                    val tx = startX + c * (size + gap)
                    val ty = startY + r * (size + gap)
                    val tr = RectF(tx, ty, tx + size, ty + size)
                    val score = cell.rhythmScore
                    val fillColor = when {
                        cell.isFuture || score == null -> p.trackBg
                        score >= 90 -> p.accent
                        score >= 75 -> withAlpha(p.accent, 195)
                        score >= 55 -> withAlpha(p.accent, 130)
                        score > 0 -> withAlpha(p.accent, 68)
                        else -> p.trackBg
                    }
                    canvas.drawPath(
                        buildG2AndroidPath(tr, size * 0.30f, DEFAULT_SMOOTHING),
                        Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fillColor },
                    )
                }
            }
        }
    }

    private fun drawWavyProgressBar(
        canvas: Canvas,
        rect: RectF,
        ratio: Float,
        activeColor: Int,
        trackColor: Int,
        endDotColor: Int,
        scale: Float,
    ) {
        val cy = rect.centerY()
        val sw = (11f * scale).coerceAtLeast(2.2f)
        val amp = (rect.height() * 0.28f).coerceAtLeast(1.8f)
        val clamped = ratio.coerceIn(0f, 1f)
        val splitX = rect.left + rect.width() * clamped

        // Flat trailing track
        if (splitX < rect.right) {
            canvas.drawLine(
                splitX, cy, rect.right, cy,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = sw * 0.85f
                    strokeCap = Paint.Cap.ROUND
                    color = trackColor
                },
            )
        }
        // Smooth sine wave active fill
        if (clamped > 0.01f) {
            val wavelength = (58f * scale).coerceAtLeast(12f)
            val path = Path()
            val steps = ((splitX - rect.left) / (3f * scale).coerceAtLeast(1f)).toInt().coerceIn(8, 220)
            for (i in 0..steps) {
                val x = rect.left + (splitX - rect.left) * (i / steps.toFloat())
                val y = cy + sin((x - rect.left) / wavelength * 2.0 * PI).toFloat() * amp
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            canvas.drawPath(
                path,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = sw
                    strokeCap = Paint.Cap.ROUND
                    strokeJoin = Paint.Join.ROUND
                    color = activeColor
                },
            )
            val endY = cy + sin((splitX - rect.left) / wavelength * 2.0 * PI).toFloat() * amp
            canvas.drawCircle(splitX, endY, sw * 0.62f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = endDotColor })
        }
    }

    private fun drawScallopedHaloIcon(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        size: Float,
        haloColor: Int,
        coreColor: Int,
        iconTint: Int,
        kind: PosterIconKind,
        scale: Float,
    ) {
        canvas.drawPath(
            buildScallopedPath(cx, cy, size * 0.56f, 8, 0.10f),
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = withAlpha(haloColor, 26) },
        )
        canvas.drawPath(
            buildScallopedPath(cx, cy, size * 0.48f, 8, 0.10f),
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = withAlpha(haloColor, 50) },
        )
        canvas.drawPath(
            buildScallopedPath(cx, cy, size * 0.39f, 8, 0.11f),
            Paint(Paint.ANTI_ALIAS_FLAG).apply { color = coreColor },
        )
        val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = iconTint
            style = Paint.Style.STROKE
            strokeWidth = 3.2f * scale
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        val r = size * 0.16f
        when (kind) {
            PosterIconKind.MOON -> {
                val p = Path().apply {
                    addCircle(cx, cy, r, Path.Direction.CW)
                }
                val cut = Path().apply {
                    addCircle(cx + r * 0.52f, cy - r * 0.36f, r * 0.85f, Path.Direction.CW)
                }
                p.op(cut, Path.Op.DIFFERENCE)
                canvas.drawPath(p, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = iconTint })
            }
            PosterIconKind.DROPLET -> {
                val p = Path().apply {
                    moveTo(cx, cy - r * 1.15f)
                    cubicTo(cx + r * 0.95f, cy - r * 0.05f, cx + r * 1.05f, cy + r * 0.95f, cx, cy + r * 1.0f)
                    cubicTo(cx - r * 1.05f, cy + r * 0.95f, cx - r * 0.95f, cy - r * 0.05f, cx, cy - r * 1.15f)
                    close()
                }
                canvas.drawPath(p, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = iconTint })
            }
            PosterIconKind.CHECKLIST -> {
                val p = Path().apply {
                    moveTo(cx - r * 0.9f, cy + r * 0.05f)
                    lineTo(cx - r * 0.25f, cy + r * 0.7f)
                    lineTo(cx + r * 0.95f, cy - r * 0.6f)
                }
                canvas.drawPath(p, iconPaint)
            }
        }
    }

    private fun drawCornerWatermark(
        canvas: Canvas,
        clipRect: RectF,
        cornerRadius: Float,
        kind: WatermarkKind,
        tint: Int,
        alpha: Int,
        atTopEnd: Boolean,
    ) {
        canvas.save()
        canvas.clipPath(buildG2AndroidPath(clipRect, cornerRadius, DEFAULT_SMOOTHING))
        val r = min(clipRect.width(), clipRect.height()) * 0.34f
        val cx = clipRect.right - r * 0.32f
        val cy = if (atTopEnd) clipRect.top + r * 0.32f else clipRect.bottom - r * 0.32f
        val path = when (kind) {
            WatermarkKind.SCALLOP -> buildScallopedPath(cx, cy, r, 8, 0.12f)
            WatermarkKind.CLOVER -> buildCloverPath(cx, cy, r)
            WatermarkKind.PENTAGON -> buildPentagonPath(cx, cy, r)
        }
        canvas.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = withAlpha(tint, alpha) })
        canvas.restore()
    }

    private fun drawGradientPanel(
        canvas: Canvas,
        rect: RectF,
        radius: Float,
        startColor: Int,
        endColor: Int,
        p: StoryPalette,
        strokePx: Float,
    ) {
        val path = buildG2AndroidPath(rect, radius, DEFAULT_SMOOTHING)
        canvas.drawPath(
            path,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                if (startColor == endColor) {
                    color = startColor
                } else {
                    shader = LinearGradient(rect.left, rect.top, rect.right, rect.bottom, startColor, endColor, Shader.TileMode.CLAMP)
                }
            },
        )
        if (p.hasSpecularRim) {
            canvas.drawPath(
                path,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = strokePx
                    shader = LinearGradient(0f, rect.top, 0f, rect.bottom, p.rimTop, p.rimBottom, Shader.TileMode.CLAMP)
                },
            )
        }
    }

    private fun buildScallopedPath(cx: Float, cy: Float, radius: Float, lobes: Int, depthFraction: Float): Path {
        val path = Path()
        val steps = 120
        val baseR = radius * (1f - depthFraction)
        val amp = radius * depthFraction
        for (i in 0..steps) {
            val theta = (i.toDouble() / steps) * 2.0 * PI
            val r = baseR + amp * cos(lobes * theta).toFloat()
            val x = cx + r * cos(theta).toFloat()
            val y = cy + r * sin(theta).toFloat()
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        return path
    }

    private fun buildCloverPath(cx: Float, cy: Float, radius: Float): Path =
        buildScallopedPath(cx, cy, radius, lobes = 4, depthFraction = 0.22f)

    private fun buildPentagonPath(cx: Float, cy: Float, radius: Float): Path =
        buildScallopedPath(cx, cy, radius, lobes = 5, depthFraction = 0.12f)

    private fun makePaint(
        color: Int,
        textSizePx: Float,
        typeface: Typeface,
        tnum: Boolean,
        letterSpacingEm: Float = 0f,
        align: Paint.Align = Paint.Align.LEFT,
    ): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        this.textSize = textSizePx
        this.typeface = typeface
        this.textAlign = align
        this.letterSpacing = letterSpacingEm
        if (tnum) {
            this.fontFeatureSettings = "tnum"
        }
    }

    /**
     * Exact closed-form G2 continuous squircle path matching Compose G2RoundedCornerShape.
     */
    fun buildG2AndroidPath(
        rect: RectF,
        cornerRadius: Float,
        smoothing: Float = DEFAULT_SMOOTHING,
    ): Path {
        val path = Path()
        val w = rect.width()
        val h = rect.height()
        if (w <= 0f || h <= 0f) return path

        val maxR = min(w, h) / 2f
        val r = cornerRadius.coerceIn(0f, maxR)
        if (r <= 0.01f) {
            path.addRect(rect, Path.Direction.CW)
            return path
        }
        val ratio = r / maxR
        val effS = if (ratio > 0.72f) {
            smoothing * ((1f - ratio) / 0.28f).coerceIn(0f, 1f)
        } else {
            smoothing
        }.coerceIn(0f, 0.85f)

        val p = min(r * (1f + effS), maxR)
        val beta = ((PI / 2.0) * (1.0 - effS * 0.65)).coerceIn(0.15, PI / 2.0)
        val halfBeta = beta / 2.0
        val alpha = ((PI / 2.0) - beta) / 2.0
        val sinHalf = sin(halfBeta)
        val cosHalf = cos(halfBeta)
        val cDist = r * tan(alpha / 2.0)
        val p1 = (0.75 * r * sinHalf / (cosHalf * cosHalf * cosHalf)).coerceIn(0.0, p * 0.82)
        val p2 = (cDist * 1.45).coerceIn(0.0, p * 0.55)
        val arcStartDeg = Math.toDegrees(alpha).toFloat()
        val arcSweepDeg = Math.toDegrees(beta).toFloat()

        val l = rect.left
        val t = rect.top
        val rt = rect.right
        val b = rect.bottom
        val ca = cos(alpha)
        val sa = sin(alpha)

        fun arcPt(cx: Float, cy: Float, angleRad: Double): Pair<Float, Float> =
            (cx + r * cos(angleRad).toFloat()) to (cy + r * sin(angleRad).toFloat())

        path.moveTo(l + p, t)
        path.lineTo(rt - p, t)

        run {
            val cx = rt - r
            val cy = t + r
            val (sX, sY) = arcPt(cx, cy, -PI / 2.0 + alpha)
            val (eX, eY) = arcPt(cx, cy, -alpha)
            path.cubicTo((rt - p + p1).toFloat(), t, (sX - p2 * ca).toFloat(), (sY - p2 * sa).toFloat(), sX, sY)
            path.arcTo(RectF(cx - r, cy - r, cx + r, cy + r), -90f + arcStartDeg, arcSweepDeg, false)
            path.cubicTo((eX + p2 * sa).toFloat(), (eY + p2 * ca).toFloat(), rt, (t + p - p1).toFloat(), rt, t + p)
        }
        path.lineTo(rt, b - p)

        run {
            val cx = rt - r
            val cy = b - r
            val (sX, sY) = arcPt(cx, cy, alpha)
            val (eX, eY) = arcPt(cx, cy, PI / 2.0 - alpha)
            path.cubicTo(rt, (b - p + p1).toFloat(), (sX + p2 * sa).toFloat(), (sY - p2 * ca).toFloat(), sX, sY)
            path.arcTo(RectF(cx - r, cy - r, cx + r, cy + r), arcStartDeg, arcSweepDeg, false)
            path.cubicTo((eX - p2 * ca).toFloat(), (eY + p2 * sa).toFloat(), (rt - p + p1).toFloat(), b, rt - p, b)
        }
        path.lineTo(l + p, b)

        run {
            val cx = l + r
            val cy = b - r
            val (sX, sY) = arcPt(cx, cy, PI / 2.0 + alpha)
            val (eX, eY) = arcPt(cx, cy, PI - alpha)
            path.cubicTo((l + p - p1).toFloat(), b, (sX + p2 * ca).toFloat(), (sY + p2 * sa).toFloat(), sX, sY)
            path.arcTo(RectF(cx - r, cy - r, cx + r, cy + r), 90f + arcStartDeg, arcSweepDeg, false)
            path.cubicTo((eX - p2 * sa).toFloat(), (eY - p2 * ca).toFloat(), l, (b - p + p1).toFloat(), l, b - p)
        }
        path.lineTo(l, t + p)

        run {
            val cx = l + r
            val cy = t + r
            val (sX, sY) = arcPt(cx, cy, PI + alpha)
            val (eX, eY) = arcPt(cx, cy, 3.0 * PI / 2.0 - alpha)
            path.cubicTo(l, (t + p - p1).toFloat(), (sX - p2 * sa).toFloat(), (sY + p2 * ca).toFloat(), sX, sY)
            path.arcTo(RectF(cx - r, cy - r, cx + r, cy + r), 180f + arcStartDeg, arcSweepDeg, false)
            path.cubicTo((eX + p2 * ca).toFloat(), (eY - p2 * sa).toFloat(), (l + p - p1).toFloat(), t, l + p, t)
        }

        path.close()
        return path
    }

    suspend fun saveBitmapToCacheForShare(
        context: Context,
        bitmap: Bitmap,
        report: InhabitReport,
    ): Uri = withContext(Dispatchers.IO) {
        val dir = File(context.cacheDir, "shared_reports").apply { mkdirs() }
        dir.listFiles()?.forEach { file ->
            if (file.lastModified() < System.currentTimeMillis() - 86_400_000L) {
                runCatching { file.delete() }
            }
        }
        val slug = report.period.name.lowercase()
        val file = File(dir, "inhabit_${slug}_${report.anchorDate}_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
            out.flush()
        }
        FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
    }

    suspend fun saveBitmapToGallery(
        context: Context,
        bitmap: Bitmap,
        report: InhabitReport,
    ): Boolean = withContext(Dispatchers.IO) {
        val displayName = "Inhabit_${report.period.name}_${report.anchorDate}_${System.currentTimeMillis()}.png"
        val resolver = context.contentResolver
        return@withContext runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Inhabit")
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values) ?: return@runCatching false
                resolver.openOutputStream(uri)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                    out.flush()
                } ?: return@runCatching false
                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                true
            } else {
                @Suppress("DEPRECATION")
                val dir = File(
                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                    "Inhabit",
                ).apply { mkdirs() }
                val file = File(dir, displayName)
                FileOutputStream(file).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                    out.flush()
                }
                true
            }
        }.getOrDefault(false)
    }
}
