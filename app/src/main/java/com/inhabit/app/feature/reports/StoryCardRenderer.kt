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
import androidx.core.content.ContextCompat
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
    EDITORIAL("Editorial"),
    BENTO("Bento"),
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
    val surface: Int,
    val surfaceElevated: Int,
    val rimTop: Int,
    val rimBottom: Int,
    val hasSpecularRim: Boolean,
    val divider: Int,
    val inkPrimary: Int,
    val inkSecondary: Int,
    val inkMuted: Int,
    val accent: Int,
    val accentSoft: Int,
    val hitColor: Int,
    val trackBg: Int,
    val auraOne: Int?,
    val auraTwo: Int?,
    val grainAlpha: Int,
    val isLight: Boolean,
)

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
        bgTop = 0xFF000000.toInt(),
        bgBottom = 0xFF050508.toInt(),
        surface = 0xFF14141C.toInt(),
        surfaceElevated = 0xFF1D1D28.toInt(),
        rimTop = Color.TRANSPARENT,
        rimBottom = Color.TRANSPARENT,
        hasSpecularRim = false,
        divider = 0x16FFFFFF,
        inkPrimary = 0xFFF5F4F0.toInt(),
        inkSecondary = 0xFFB0B2BF.toInt(),
        inkMuted = 0xFF707382.toInt(),
        accent = tonalSeed.primaryArgb,
        accentSoft = withAlpha(tonalSeed.primaryArgb, 52),
        hitColor = 0xFF56D697.toInt(),
        trackBg = 0x1FFFFFFF,
        auraOne = withAlpha(tonalSeed.primaryContainerArgb, 78),
        auraTwo = withAlpha(tonalSeed.promoArgb, 42),
        grainAlpha = 11,
        isLight = false,
    )

    StoryTheme.GLASS -> StoryPalette(
        bgTop = 0xFF171B36.toInt(),
        bgBottom = 0xFF080A15.toInt(),
        surface = 0x20FFFFFF,
        surfaceElevated = 0x2CFFFFFF,
        rimTop = 0x38FFFFFF,
        rimBottom = 0x0DFFFFFF,
        hasSpecularRim = true,
        divider = 0x1EFFFFFF,
        inkPrimary = 0xFFFAFAFF.toInt(),
        inkSecondary = 0xFFCDD0E6.toInt(),
        inkMuted = 0xFF8C90B0.toInt(),
        accent = 0xFFD9DCFF.toInt(),
        accentSoft = 0x33D9DCFF,
        hitColor = 0xFF79E4B4.toInt(),
        trackBg = 0x24FFFFFF,
        auraOne = 0x704B51D4,
        auraTwo = 0x586E2B86,
        grainAlpha = 7,
        isLight = false,
    )

    StoryTheme.PAPER -> StoryPalette(
        bgTop = 0xFFF6F4EF.toInt(),
        bgBottom = 0xFFECE8DF.toInt(),
        surface = 0xFFE9E4DA.toInt(),
        surfaceElevated = 0xFFFDFCF9.toInt(),
        rimTop = Color.TRANSPARENT,
        rimBottom = Color.TRANSPARENT,
        hasSpecularRim = false,
        divider = 0x1617171C,
        inkPrimary = 0xFF17171C.toInt(),
        inkSecondary = 0xFF50505A.toInt(),
        inkMuted = 0xFF7E7D85.toInt(),
        accent = blendColor(tonalSeed.primaryContainerArgb, 0xFF17171C.toInt(), 0.25f),
        accentSoft = withAlpha(blendColor(tonalSeed.primaryContainerArgb, 0xFF17171C.toInt(), 0.25f), 32),
        hitColor = 0xFF206B47.toInt(),
        trackBg = 0x1917171C,
        auraOne = null,
        auraTwo = null,
        grainAlpha = 10,
        isLight = true,
    )

    StoryTheme.TONAL -> {
        val deepBase = blendColor(tonalSeed.primaryContainerArgb, 0xFF06070D.toInt(), 0.72f)
        val deepAlt = blendColor(tonalSeed.promoArgb, 0xFF08080F.toInt(), 0.74f)
        val tonalSurface = blendColor(tonalSeed.primaryContainerArgb, 0xFF0E1019.toInt(), 0.62f)
        val tonalElevated = blendColor(tonalSeed.primaryArgb, deepBase, 0.78f)
        val luminousInk = blendColor(tonalSeed.primaryArgb, 0xFFFFFFFF.toInt(), 0.52f)
        StoryPalette(
            bgTop = deepBase,
            bgBottom = deepAlt,
            surface = tonalSurface,
            surfaceElevated = tonalElevated,
            rimTop = Color.TRANSPARENT,
            rimBottom = Color.TRANSPARENT,
            hasSpecularRim = false,
            divider = withAlpha(luminousInk, 34),
            inkPrimary = 0xFFF7F7FC.toInt(),
            inkSecondary = blendColor(luminousInk, 0xFFC4C6D6.toInt(), 0.32f),
            inkMuted = withAlpha(luminousInk, 165),
            accent = luminousInk,
            accentSoft = withAlpha(luminousInk, 46),
            hitColor = blendColor(tonalSeed.primaryArgb, 0xFF7BE8B4.toInt(), 0.45f),
            trackBg = withAlpha(luminousInk, 42),
            auraOne = withAlpha(tonalSeed.primaryContainerArgb, 118),
            auraTwo = withAlpha(tonalSeed.promoArgb, 92),
            grainAlpha = 8,
            isLight = false,
        )
    }
}

private data class ActiveMetrics(
    val hasSleepOrWake: Boolean,
    val sleepWakeHeadline: String,
    val sleepWakeSubline: String,
    val hasHydration: Boolean,
    val hydrationHeadline: String,
    val hydrationSubline: String,
    val hydrationRatio: Float,
    val showRoutineBlock: Boolean,
)

private fun deriveActiveMetrics(report: InhabitReport, showTaskNames: Boolean): ActiveMetrics {
    val wAct = report.wakeActualAvgMin
    val sAct = report.sleepActualAvgMin
    val hasSleep = report.hasSleepOrWakeConfigured && (wAct != null || sAct != null || report.avgSleepDurationMin != null)
    val sleepHeadline = when {
        wAct != null && sAct != null -> "${ReportAggregator.formatMinute(wAct)} \u2192 ${ReportAggregator.formatMinute(sAct)}"
        wAct != null -> "Wake ${ReportAggregator.formatMinute(wAct)}"
        sAct != null -> "Sleep ${ReportAggregator.formatMinute(sAct)}"
        else -> ""
    }
    val sleepParts = ArrayList<String>(3)
    report.avgSleepDurationMin?.let { sleepParts.add(ReportAggregator.formatDuration(it)) }
    val drift = report.wakeDriftAvgMin ?: report.sleepDriftAvgMin
    if (drift != null) {
        sleepParts.add(if (drift == 0) "On time" else ReportAggregator.formatDrift(drift))
    }
    val totalSleepSnoozes = report.wakeSnoozes + report.sleepSnoozes
    if (totalSleepSnoozes > 0) {
        sleepParts.add("$totalSleepSnoozes snooze${if (totalSleepSnoozes == 1) "" else "s"}")
    }

    val hasHydro = report.hasHydrationConfigured &&
        report.hydrationTarget > 0 &&
        (report.hydrationLogged > 0 || report.hydrationGoalHitDays > 0)
    val hydroHeadline = "${report.hydrationLogged}/${report.hydrationTarget} glasses"
    val hydroParts = ArrayList<String>(2)
    report.hydrationAvgGapMin?.let { hydroParts.add("${ReportAggregator.formatDuration(it)} avg gap") }
    if (report.period != ReportPeriod.DAILY && report.hydrationGoalHitDays > 0) {
        hydroParts.add("${report.hydrationGoalHitDays}/${report.hydrationTotalDays} goal days")
    }
    val hydroRatio = if (report.hydrationTarget > 0) {
        (report.hydrationLogged.toFloat() / report.hydrationTarget.toFloat()).coerceIn(0f, 1f)
    } else 0f

    val hasRoutineData = when (report.period) {
        ReportPeriod.DAILY -> report.dailyTasks.isNotEmpty()
        ReportPeriod.WEEKLY -> report.habitMatrix.isNotEmpty()
        ReportPeriod.MONTHLY -> report.heatmapCells.any { !it.isFuture && it.rhythmScore != null }
    }

    return ActiveMetrics(
        hasSleepOrWake = hasSleep,
        sleepWakeHeadline = sleepHeadline,
        sleepWakeSubline = sleepParts.joinToString(" \u00B7 "),
        hasHydration = hasHydro,
        hydrationHeadline = hydroHeadline,
        hydrationSubline = hydroParts.joinToString(" \u00B7 "),
        hydrationRatio = hydroRatio,
        showRoutineBlock = showTaskNames && hasRoutineData,
    )
}

private fun stateHeadlineFor(tier: RhythmTier): String = when (tier) {
    RhythmTier.LOCKED_IN -> "Locked in"
    RhythmTier.STEADY -> "In rhythm"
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

private fun heroSummaryLine(report: InhabitReport): String {
    val parts = ArrayList<String>(2)
    if (report.currentStreakDays > 0) {
        parts.add("${report.currentStreakDays}d streak")
    }
    when {
        report.scheduledTasks <= 0 -> Unit
        report.period == ReportPeriod.DAILY ->
            parts.add("${report.completedTasks} of ${report.scheduledTasks} habits")
        else ->
            parts.add("${report.completionRatePercent}% consistency")
    }
    return parts.joinToString(" \u00B7 ")
}

/**
 * Pure Android Canvas renderer powering pixel-identical Compose live previews,
 * miniature aesthetic swatches, and crisp 1080x1920 / 1080x1350 PNG exports.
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
            pixels[i] = if (isLight) {
                val shade = if (v > 128) 255 else 24
                Color.argb((abs(v - 128) * 1.4f).toInt().coerceIn(0, 255), shade, shade, shade)
            } else {
                val shade = if (v > 128) 255 else 0
                Color.argb((abs(v - 128) * 1.5f).toInt().coerceIn(0, 255), shade, shade, shade)
            }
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
        ContextCompat.getDrawable(context, R.drawable.ic_launcher_background)?.let { bg ->
            bg.setBounds(0, 0, sizePx, sizePx)
            bg.draw(canvas)
        }
        ContextCompat.getDrawable(context, R.drawable.ic_launcher_foreground)?.let { fg ->
            fg.setBounds(0, 0, sizePx, sizePx)
            fg.draw(canvas)
        }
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
        val resolvedBrand = brandMark ?: createBrandMarkBitmap(context, 128)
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
            brandMark = resolvedBrand,
        )
        return bitmap
    }

    /**
     * Draws a crisp miniature swatch thumbnail illustrating the real material,
     * tonal surface stepping, and ink contrast of a [StoryTheme].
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
            shader = LinearGradient(0f, 0f, width * 0.3f, height, p.bgTop, p.bgBottom, Shader.TileMode.CLAMP)
        }
        canvas.drawRect(0f, 0f, width, height, bgPaint)

        p.auraOne?.let { aura ->
            val r = width * 0.95f
            val ap = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    width * 0.72f, height * 0.24f, r,
                    intArrayOf(aura, Color.TRANSPARENT),
                    floatArrayOf(0f, 1f),
                    Shader.TileMode.CLAMP,
                )
            }
            canvas.drawCircle(width * 0.72f, height * 0.24f, r, ap)
        }
        p.auraTwo?.let { aura ->
            val r = width * 0.85f
            val ap = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    width * 0.18f, height * 0.78f, r,
                    intArrayOf(aura, Color.TRANSPARENT),
                    floatArrayOf(0f, 1f),
                    Shader.TileMode.CLAMP,
                )
            }
            canvas.drawCircle(width * 0.18f, height * 0.78f, r, ap)
        }

        val pad = width * 0.14f
        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.inkPrimary }
        val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.accent }
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.inkMuted }

        // Mini headline bar + accent dot
        val topBar = RectF(pad, height * 0.18f, pad + width * 0.42f, height * 0.18f + height * 0.09f)
        canvas.drawPath(buildG2AndroidPath(topBar, topBar.height() * 0.45f, DEFAULT_SMOOTHING), barPaint)
        canvas.drawCircle(width - pad - width * 0.08f, topBar.centerY(), width * 0.075f, accentPaint)

        // Two miniature tonal blocks representing card material
        val cardTop = height * 0.44f
        val cardH = height * 0.38f
        val gap = width * 0.08f
        val leftW = (width - pad * 2f - gap) * 0.58f
        val leftRect = RectF(pad, cardTop, pad + leftW, cardTop + cardH)
        val rightRect = RectF(leftRect.right + gap, cardTop, width - pad, cardTop + cardH)
        drawPanel(canvas, leftRect, width * 0.10f, p, strokePx = 1.2f)
        drawPanel(canvas, rightRect, width * 0.10f, p, strokePx = 1.2f)

        val inner = RectF(
            leftRect.left + width * 0.07f,
            leftRect.top + height * 0.11f,
            leftRect.left + width * 0.32f,
            leftRect.top + height * 0.17f,
        )
        canvas.drawPath(buildG2AndroidPath(inner, inner.height() * 0.45f, DEFAULT_SMOOTHING), subPaint)
        val fillR = RectF(
            rightRect.left + width * 0.08f,
            rightRect.bottom - height * 0.22f,
            rightRect.right - width * 0.08f,
            rightRect.bottom - height * 0.08f,
        )
        canvas.drawPath(buildG2AndroidPath(fillR, fillR.width() * 0.35f, DEFAULT_SMOOTHING), accentPaint)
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
        val metrics = deriveActiveMetrics(report, showTaskNames)

        drawBackdrop(canvas, width, height, p, scale, layout)

        val padX = (if (layout == StoryLayout.MINIMAL) 82f else 76f) * scale
        val topPad = (if (isTall) 92f else 58f) * scale
        val bottomPad = (if (isTall) 72f else 46f) * scale

        when (layout) {
            StoryLayout.EDITORIAL -> drawEditorialLayout(
                canvas, width, height, padX, topPad, bottomPad, scale, isTall,
                report, metrics, p, typefaces, brandMark,
            )
            StoryLayout.BENTO -> drawBentoLayout(
                canvas, width, height, padX, topPad, bottomPad, scale, isTall,
                report, metrics, p, typefaces, brandMark,
            )
            StoryLayout.MINIMAL -> drawMinimalLayout(
                canvas, width, height, padX, topPad, bottomPad, scale, isTall,
                report, metrics, p, typefaces, brandMark,
            )
        }
    }

    private fun drawBackdrop(
        canvas: Canvas,
        width: Float,
        height: Float,
        p: StoryPalette,
        scale: Float,
        layout: StoryLayout,
    ) {
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, width * 0.18f, height,
                p.bgTop, p.bgBottom,
                Shader.TileMode.CLAMP,
            )
        }
        canvas.drawRect(0f, 0f, width, height, bgPaint)

        p.auraOne?.let { aura ->
            val r = width * (if (layout == StoryLayout.MINIMAL) 0.92f else 0.78f)
            val cx = if (layout == StoryLayout.MINIMAL) width * 0.50f else width * 0.72f
            val cy = if (layout == StoryLayout.MINIMAL) height * 0.34f else height * 0.25f
            val ap = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    cx, cy, r,
                    intArrayOf(aura, Color.TRANSPARENT),
                    floatArrayOf(0f, 1f),
                    Shader.TileMode.CLAMP,
                )
            }
            canvas.drawCircle(cx, cy, r, ap)
        }
        p.auraTwo?.let { aura ->
            val r = width * 0.72f
            val cx = width * 0.14f
            val cy = if (layout == StoryLayout.MINIMAL) height * 0.78f else height * 0.68f
            val ap = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    cx, cy, r,
                    intArrayOf(aura, Color.TRANSPARENT),
                    floatArrayOf(0f, 1f),
                    Shader.TileMode.CLAMP,
                )
            }
            canvas.drawCircle(cx, cy, r, ap)
        }

        if (p.grainAlpha > 0) {
            val shader = BitmapShader(grainBitmap(p.isLight), Shader.TileMode.REPEAT, Shader.TileMode.REPEAT)
            val gp = Paint().apply {
                this.shader = shader
                alpha = p.grainAlpha
                isFilterBitmap = false
            }
            canvas.drawRect(0f, 0f, width, height, gp)
        }
    }

    private fun drawHeaderRow(
        canvas: Canvas,
        width: Float,
        padX: Float,
        topY: Float,
        scale: Float,
        report: InhabitReport,
        p: StoryPalette,
        typefaces: StoryTypefaces,
        brandMark: Bitmap?,
    ): Float {
        val markSize = 60f * scale
        if (brandMark != null) {
            val dst = RectF(padX, topY, padX + markSize, topY + markSize)
            canvas.drawBitmap(brandMark, null, dst, Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG))
        }
        val brandP = makePaint(p.inkPrimary, 29f * scale, typefaces.semiBold, tnum = false, letterSpacingEm = -0.02f)
        canvas.drawText("Inhabit", padX + markSize + 18f * scale, topY + markSize * 0.65f, brandP)

        val dateP = makePaint(
            p.inkSecondary, 27f * scale, typefaces.medium,
            tnum = true, letterSpacingEm = -0.01f, align = Paint.Align.RIGHT,
        )
        canvas.drawText(headerDateLabel(report), width - padX, topY + markSize * 0.64f, dateP)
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
            withAlpha(p.inkMuted, 138),
            22f * scale,
            typefaces.medium,
            tnum = false,
            letterSpacingEm = -0.01f,
            align = Paint.Align.CENTER,
        )
        canvas.drawText("Inhabited offline", width / 2f, height - bottomPad, footerP)
    }

    /**
     * Layout 1: Editorial (default) - open atmospheric space, state-first giant numeral,
     * borderless hairline data strip, and compact unboxed routine list when names are visible.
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
        p: StoryPalette,
        typefaces: StoryTypefaces,
        brandMark: Bitmap?,
    ) {
        val contentW = width - padX * 2f
        val headerBottom = drawHeaderRow(canvas, width, padX, topPad, scale, report, p, typefaces, brandMark)

        val footerY = height - bottomPad
        val footerReserve = 66f * scale
        val bottomAnchor = footerY - footerReserve

        // Reserve lower strip height dynamically based on active metrics (airier when empty!)
        val hasStrip = metrics.hasSleepOrWake || metrics.hasHydration
        val stripH = if (hasStrip) (if (isTall) 160f else 128f) * scale else 0f
        val routineH = if (metrics.showRoutineBlock) {
            when (report.period) {
                ReportPeriod.DAILY -> (report.dailyTasks.take(if (isTall) 5 else 3).size * (if (isTall) 62f else 52f) + 52f) * scale
                ReportPeriod.WEEKLY -> (report.habitMatrix.take(if (isTall) 5 else 3).size * (if (isTall) 58f else 48f) + 52f) * scale
                ReportPeriod.MONTHLY -> (if (isTall) 320f else 220f) * scale
            }
        } else 0f

        val lowerGap = if (hasStrip && metrics.showRoutineBlock) (if (isTall) 54f else 36f) * scale else 0f
        val lowerTotalH = stripH + lowerGap + routineH
        val heroZoneBottom = bottomAnchor - lowerTotalH - (if (lowerTotalH > 0f) (if (isTall) 56f else 36f) * scale else 0f)
        val heroCenterY = headerBottom + (heroZoneBottom - headerBottom) * (if (lowerTotalH > 0f) 0.50f else 0.46f)

        // Hero zone: open atmospheric typography
        val stateLabel = stateHeadlineFor(report.tier)
        val stateP = makePaint(p.accent, (if (isTall) 36f else 30f) * scale, typefaces.medium, tnum = false, letterSpacingEm = -0.02f)
        val scoreSize = (if (isTall) 256f else 192f) * scale
        val scoreP = makePaint(p.inkPrimary, scoreSize, typefaces.bold, tnum = true, letterSpacingEm = -0.055f)
        val scoreBaseline = heroCenterY + scoreSize * 0.25f

        canvas.drawText(stateLabel, padX, scoreBaseline - scoreSize * 0.78f, stateP)
        canvas.drawText(report.rhythmScore.toString(), padX - 8f * scale, scoreBaseline, scoreP)

        // Precision ring on right side of hero zone
        val ringDiameter = (if (isTall) 186f else 146f) * scale
        val ringStroke = 15f * scale
        val ringCx = width - padX - ringDiameter / 2f
        val ringCy = scoreBaseline - scoreSize * 0.36f
        drawPrecisionRing(canvas, ringCx, ringCy, ringDiameter, ringStroke, report.rhythmScore, p)
        val pctP = makePaint(
            p.inkPrimary, (if (isTall) 36f else 28f) * scale, typefaces.semiBold,
            tnum = true, align = Paint.Align.CENTER,
        )
        canvas.drawText("${report.completionRatePercent}%", ringCx, ringCy + pctP.textSize * 0.34f, pctP)

        val summary = heroSummaryLine(report)
        if (summary.isNotBlank()) {
            val summaryP = makePaint(p.inkSecondary, (if (isTall) 30f else 25f) * scale, typefaces.medium, tnum = true, letterSpacingEm = -0.01f)
            canvas.drawText(summary, padX, scoreBaseline + (if (isTall) 64f else 48f) * scale, summaryP)
        }

        // Hairline divider above lower data strip
        var cursorY = bottomAnchor - lowerTotalH
        val divP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = p.divider
            strokeWidth = 1.5f * scale
        }
        if (lowerTotalH > 0f) {
            canvas.drawLine(padX, cursorY - (if (isTall) 32f else 22f) * scale, width - padX, cursorY - (if (isTall) 32f else 22f) * scale, divP)
        }

        // Borderless two-column metric strip
        if (hasStrip) {
            val both = metrics.hasSleepOrWake && metrics.hasHydration
            if (both) {
                val midX = padX + contentW * 0.56f
                drawEditorialMetricColumn(canvas, padX, cursorY, "Sleep & wake", metrics.sleepWakeHeadline, metrics.sleepWakeSubline, p, typefaces, scale, isTall)
                canvas.drawLine(midX - 28f * scale, cursorY + 4f * scale, midX - 28f * scale, cursorY + stripH - 28f * scale, divP)
                drawEditorialMetricColumn(canvas, midX, cursorY, "Hydration", metrics.hydrationHeadline, metrics.hydrationSubline, p, typefaces, scale, isTall)
            } else if (metrics.hasSleepOrWake) {
                drawEditorialMetricColumn(canvas, padX, cursorY, "Sleep & wake", metrics.sleepWakeHeadline, metrics.sleepWakeSubline, p, typefaces, scale, isTall)
            } else {
                drawEditorialMetricColumn(canvas, padX, cursorY, "Hydration", metrics.hydrationHeadline, metrics.hydrationSubline, p, typefaces, scale, isTall)
            }
            cursorY += stripH + lowerGap
        }

        // Compact unboxed routine list / matrix / heatmap
        if (metrics.showRoutineBlock) {
            drawRoutineSection(
                canvas = canvas,
                bounds = RectF(padX, cursorY, width - padX, cursorY + routineH),
                report = report,
                p = p,
                typefaces = typefaces,
                scale = scale,
                isTall = isTall,
                boxed = false,
            )
        }

        drawFooter(canvas, width, height, bottomPad, scale, p, typefaces)
    }

    private fun drawEditorialMetricColumn(
        canvas: Canvas,
        x: Float,
        y: Float,
        label: String,
        headline: String,
        subline: String,
        p: StoryPalette,
        typefaces: StoryTypefaces,
        scale: Float,
        isTall: Boolean,
    ) {
        val lblP = makePaint(p.inkMuted, (if (isTall) 24f else 20f) * scale, typefaces.medium, tnum = false, letterSpacingEm = -0.01f)
        val valP = makePaint(p.inkPrimary, (if (isTall) 46f else 36f) * scale, typefaces.semiBold, tnum = true, letterSpacingEm = -0.03f)
        val subP = makePaint(p.inkSecondary, (if (isTall) 23f else 19f) * scale, typefaces.regular, tnum = true, letterSpacingEm = -0.01f)
        canvas.drawText(label, x, y + lblP.textSize, lblP)
        canvas.drawText(headline, x, y + lblP.textSize + (if (isTall) 56f else 44f) * scale, valP)
        if (subline.isNotBlank()) {
            canvas.drawText(subline, x, y + lblP.textSize + (if (isTall) 96f else 78f) * scale, subP)
        }
    }

    /**
     * Layout 2: Asymmetric Bento (borderless tonal stepping, 60/40 split row that auto-expands
     * when one metric is missing, vertical hydration fill bar, clean unoutlined routine block).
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
        p: StoryPalette,
        typefaces: StoryTypefaces,
        brandMark: Bitmap?,
    ) {
        val contentW = width - padX * 2f
        val gap = (if (isTall) 26f else 20f) * scale
        var cursorY = drawHeaderRow(canvas, width, padX, topPad, scale, report, p, typefaces, brandMark) + (if (isTall) 48f else 32f) * scale
        val footerReserve = 66f * scale
        val usableH = (height - bottomPad - footerReserve) - cursorY

        val hasMiddle = metrics.hasSleepOrWake || metrics.hasHydration
        val showBottom = metrics.showRoutineBlock

        val heroH = when {
            hasMiddle && showBottom -> usableH * 0.34f
            hasMiddle || showBottom -> usableH * 0.48f
            else -> usableH * 0.72f
        }
        val middleH = when {
            hasMiddle && showBottom -> (usableH - heroH - gap * 2f) * 0.46f
            hasMiddle -> usableH - heroH - gap
            else -> 0f
        }
        val bottomH = if (showBottom) usableH - heroH - (if (hasMiddle) middleH + gap * 2f else gap) else 0f

        // 1. Dominant top Bento hero tile
        val heroRect = RectF(padX, cursorY, padX + contentW, cursorY + heroH)
        drawPanel(canvas, heroRect, 48f * scale, p, strokePx = 1.6f * scale)
        val hPad = 48f * scale
        val stateP = makePaint(p.accent, (if (isTall) 30f else 25f) * scale, typefaces.medium, tnum = false, letterSpacingEm = -0.02f)
        val scoreSize = (if (isTall) 190f else 148f) * scale
        val scoreP = makePaint(p.inkPrimary, scoreSize, typefaces.bold, tnum = true, letterSpacingEm = -0.055f)
        val baseLine = heroRect.centerY() + scoreSize * 0.28f
        canvas.drawText(stateHeadlineFor(report.tier), heroRect.left + hPad, baseLine - scoreSize * 0.80f, stateP)
        canvas.drawText(report.rhythmScore.toString(), heroRect.left + hPad - 6f * scale, baseLine, scoreP)

        val summary = heroSummaryLine(report)
        if (summary.isNotBlank()) {
            val sumP = makePaint(p.inkSecondary, (if (isTall) 26f else 22f) * scale, typefaces.medium, tnum = true)
            canvas.drawText(summary, heroRect.left + hPad, baseLine + 44f * scale, sumP)
        }

        val ringD = (if (isTall) 186f else 144f) * scale
        val rCx = heroRect.right - hPad - ringD / 2f
        val rCy = heroRect.centerY()
        drawPrecisionRing(canvas, rCx, rCy, ringD, 16f * scale, report.rhythmScore, p)
        val ringPctP = makePaint(p.inkPrimary, (if (isTall) 36f else 28f) * scale, typefaces.semiBold, tnum = true, align = Paint.Align.CENTER)
        canvas.drawText("${report.completionRatePercent}%", rCx, rCy + ringPctP.textSize * 0.34f, ringPctP)
        cursorY = heroRect.bottom + gap

        // 2. Asymmetric 60 / 40 split row (auto-expands if only one metric has data)
        if (hasMiddle) {
            if (metrics.hasSleepOrWake && metrics.hasHydration) {
                val leftW = (contentW - gap) * 0.60f
                val sleepRect = RectF(padX, cursorY, padX + leftW, cursorY + middleH)
                val hydroRect = RectF(sleepRect.right + gap, cursorY, padX + contentW, cursorY + middleH)
                drawBentoSleepTile(canvas, sleepRect, report, metrics, p, typefaces, scale, isTall)
                drawBentoHydrationTile(canvas, hydroRect, metrics, p, typefaces, scale, isTall)
            } else if (metrics.hasSleepOrWake) {
                val fullRect = RectF(padX, cursorY, padX + contentW, cursorY + middleH)
                drawBentoSleepTile(canvas, fullRect, report, metrics, p, typefaces, scale, isTall)
            } else {
                val fullRect = RectF(padX, cursorY, padX + contentW, cursorY + middleH)
                drawBentoHydrationTile(canvas, fullRect, metrics, p, typefaces, scale, isTall)
            }
            cursorY += middleH + gap
        }

        // 3. Routine block (hidden cleanly when Show task names is OFF)
        if (showBottom && bottomH > 80f * scale) {
            val botRect = RectF(padX, cursorY, padX + contentW, cursorY + bottomH)
            drawPanel(canvas, botRect, 44f * scale, p, strokePx = 1.6f * scale)
            val bPad = 40f * scale
            drawRoutineSection(
                canvas = canvas,
                bounds = RectF(botRect.left + bPad, botRect.top + bPad * 0.85f, botRect.right - bPad, botRect.bottom - bPad * 0.85f),
                report = report,
                p = p,
                typefaces = typefaces,
                scale = scale,
                isTall = isTall,
                boxed = true,
            )
        }

        drawFooter(canvas, width, height, bottomPad, scale, p, typefaces)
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
        drawPanel(canvas, rect, 40f * scale, p, strokePx = 1.5f * scale)
        val pad = 38f * scale
        val lblP = makePaint(p.inkMuted, (if (isTall) 24f else 20f) * scale, typefaces.medium, tnum = false)
        canvas.drawText("Sleep & wake", rect.left + pad, rect.top + pad + lblP.textSize * 0.8f, lblP)

        val valP = makePaint(p.inkPrimary, (if (isTall) 44f else 34f) * scale, typefaces.semiBold, tnum = true, letterSpacingEm = -0.03f)
        val valY = rect.top + pad + lblP.textSize + (if (isTall) 52f else 42f) * scale
        canvas.drawText(metrics.sleepWakeHeadline, rect.left + pad, valY, valP)

        if (metrics.sleepWakeSubline.isNotBlank()) {
            val subP = makePaint(p.inkSecondary, (if (isTall) 22f else 18f) * scale, typefaces.regular, tnum = true)
            canvas.drawText(metrics.sleepWakeSubline, rect.left + pad, valY + 34f * scale, subP)
        }

        // Clean mini floating band chart (Weekly/Monthly) or Wake/Sleep pill bar (Daily)
        val chartTop = valY + (if (isTall) 64f else 48f) * scale
        val chartBottom = rect.bottom - pad
        if (chartBottom - chartTop < 26f * scale) return

        val points = report.sleepWakePoints
        if (report.period == ReportPeriod.DAILY) {
            val trackH = 14f * scale
            val cy = (chartTop + chartBottom) / 2f
            val trackRect = RectF(rect.left + pad, cy - trackH / 2f, rect.right - pad, cy + trackH / 2f)
            canvas.drawPath(buildG2AndroidPath(trackRect, trackH / 2f, DEFAULT_SMOOTHING), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.trackBg })
            val pt = points.firstOrNull()
            if (pt != null) {
                val span = trackRect.width()
                fun xFor(m: Int) = trackRect.left + (ReportAggregator.normalizeMinuteOfDay(m) / 1440f) * span
                pt.actualWakeMin?.let { canvas.drawCircle(xFor(it), cy, 12f * scale, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.accent }) }
                pt.actualSleepMin?.let { canvas.drawCircle(xFor(it), cy, 12f * scale, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.hitColor }) }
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
            val barW = (step * if (points.size <= 7) 0.44f else 0.62f).coerceIn(6f * scale, 26f * scale)
            val trackP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.trackBg }
            val barP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.accent }
            points.forEachIndexed { idx, pt ->
                val left = rect.left + pad + idx * step + (step - barW) / 2f
                val bg = RectF(left, chartTop, left + barW, chartBottom)
                canvas.drawPath(buildG2AndroidPath(bg, barW * 0.45f, DEFAULT_SMOOTHING), trackP)
                val sMin = pt.actualSleepMin
                val wMin = pt.actualWakeMin
                if (sMin != null && wMin != null) {
                    val top = min(yFor(sMin), yFor(wMin))
                    val bot = maxOf(yFor(sMin), yFor(wMin))
                    val bRect = RectF(left, top, left + barW, (top + maxOf(bot - top, 12f * scale)).coerceAtMost(chartBottom))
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
        drawPanel(canvas, rect, 40f * scale, p, strokePx = 1.5f * scale)
        val pad = 38f * scale
        val lblP = makePaint(p.inkMuted, (if (isTall) 24f else 20f) * scale, typefaces.medium, tnum = false)
        canvas.drawText("Hydration", rect.left + pad, rect.top + pad + lblP.textSize * 0.8f, lblP)

        val ratioText = metrics.hydrationHeadline.substringBefore(" ")
        val valP = makePaint(p.inkPrimary, (if (isTall) 54f else 42f) * scale, typefaces.bold, tnum = true, letterSpacingEm = -0.04f)
        val valY = rect.top + pad + lblP.textSize + (if (isTall) 62f else 48f) * scale
        canvas.drawText(ratioText, rect.left + pad, valY, valP)

        val unitP = makePaint(p.inkSecondary, (if (isTall) 22f else 18f) * scale, typefaces.regular, tnum = true)
        canvas.drawText("glasses", rect.left + pad, valY + 32f * scale, unitP)

        if (metrics.hydrationSubline.isNotBlank()) {
            val subP = makePaint(p.inkMuted, (if (isTall) 19f else 16f) * scale, typefaces.medium, tnum = true)
            canvas.drawText(metrics.hydrationSubline.substringBefore(" \u00B7 "), rect.left + pad, rect.bottom - pad, subP)
        }

        // Clean vertical G2 fill bar anchored neatly on the right side
        val barW = 28f * scale
        val barTop = rect.top + pad + 18f * scale
        val barBottom = rect.bottom - pad - (if (metrics.hydrationSubline.isNotBlank()) 32f * scale else 0f)
        if (barBottom - barTop > 40f * scale) {
            val barRect = RectF(rect.right - pad - barW, barTop, rect.right - pad, barBottom)
            canvas.drawPath(buildG2AndroidPath(barRect, barW * 0.45f, DEFAULT_SMOOTHING), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.trackBg })
            val fillH = ((barBottom - barTop) * metrics.hydrationRatio).coerceAtLeast(if (metrics.hydrationRatio > 0f) 24f * scale else 0f)
            if (fillH > 0f) {
                val fRect = RectF(barRect.left, barBottom - fillH, barRect.right, barBottom)
                val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = if (metrics.hydrationRatio >= 1f) p.hitColor else p.accent
                }
                canvas.drawPath(buildG2AndroidPath(fRect, barW * 0.45f, DEFAULT_SMOOTHING), fillPaint)
            }
        }
    }

    /**
     * Layout 3: Minimal Story - 65% full-bleed atmospheric backdrop + giant score typography
     * + 2 to 3 compact translucent/tonal telemetry pills pinned along the bottom margin.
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
        brandMark: Bitmap?,
    ) {
        drawHeaderRow(canvas, width, padX, topPad, scale, report, p, typefaces, brandMark)

        // Giant atmospheric ring motif floating subtly behind hero numeral
        val heroCy = height * (if (isTall) 0.43f else 0.44f)
        val haloD = (if (isTall) 560f else 420f) * scale
        drawPrecisionRing(
            canvas,
            cx = width / 2f,
            cy = heroCy,
            diameter = haloD,
            strokeW = 10f * scale,
            score = report.rhythmScore,
            p = p,
            trackAlphaOverride = 0.08f,
        )

        val stateP = makePaint(
            p.accent, (if (isTall) 38f else 32f) * scale, typefaces.medium,
            tnum = false, letterSpacingEm = -0.02f, align = Paint.Align.CENTER,
        )
        val scoreSize = (if (isTall) 280f else 220f) * scale
        val scoreP = makePaint(
            p.inkPrimary, scoreSize, typefaces.bold,
            tnum = true, letterSpacingEm = -0.06f, align = Paint.Align.CENTER,
        )
        val scoreBase = heroCy + scoreSize * 0.28f
        canvas.drawText(stateHeadlineFor(report.tier), width / 2f, scoreBase - scoreSize * 0.78f, stateP)
        canvas.drawText(report.rhythmScore.toString(), width / 2f, scoreBase, scoreP)

        val summary = heroSummaryLine(report)
        if (summary.isNotBlank()) {
            val sumP = makePaint(
                p.inkSecondary, (if (isTall) 29f else 24f) * scale, typefaces.medium,
                tnum = true, align = Paint.Align.CENTER,
            )
            canvas.drawText(summary, width / 2f, scoreBase + (if (isTall) 72f else 54f) * scale, sumP)
        }

        // Bottom 2-3 compact telemetry pills (only non-empty metrics!)
        val pills = ArrayList<String>(3)
        if (metrics.hasSleepOrWake && metrics.sleepWakeHeadline.isNotBlank()) {
            pills.add(metrics.sleepWakeHeadline)
        }
        if (metrics.hasHydration) {
            pills.add(metrics.hydrationHeadline)
        }
        if (report.currentStreakDays > 0 && pills.size < 3) {
            pills.add("${report.currentStreakDays}d streak")
        }
        if (pills.isNotEmpty()) {
            val pillP = makePaint(p.inkPrimary, (if (isTall) 25f else 22f) * scale, typefaces.semiBold, tnum = true, align = Paint.Align.CENTER)
            val pillH = (if (isTall) 74f else 62f) * scale
            val pillGap = 16f * scale
            val widths = pills.map { pillP.measureText(it) + 52f * scale }
            val totalRowW = widths.sum() + pillGap * (pills.size - 1)
            val pillY = height - bottomPad - (if (isTall) 118f else 92f) * scale
            if (totalRowW <= width - padX * 1.4f) {
                var px = (width - totalRowW) / 2f
                pills.forEachIndexed { idx, label ->
                    val r = RectF(px, pillY - pillH, px + widths[idx], pillY)
                    drawPanel(canvas, r, pillH * 0.5f, p, strokePx = 1.4f * scale)
                    canvas.drawText(label, r.centerX(), r.centerY() + pillP.textSize * 0.34f, pillP)
                    px += widths[idx] + pillGap
                }
            } else {
                // Wrap nicely into 2 centered rows on very wide values
                val topRow = pills.take(2)
                val topW = topRow.map { pillP.measureText(it) + 46f * scale }
                var tx = (width - (topW.sum() + pillGap)) / 2f
                topRow.forEachIndexed { idx, label ->
                    val r = RectF(tx, pillY - pillH * 2f - pillGap, tx + topW[idx], pillY - pillH - pillGap)
                    drawPanel(canvas, r, pillH * 0.5f, p, strokePx = 1.4f * scale)
                    canvas.drawText(label, r.centerX(), r.centerY() + pillP.textSize * 0.34f, pillP)
                    tx += topW[idx] + pillGap
                }
                if (pills.size == 3) {
                    val w3 = pillP.measureText(pills[2]) + 46f * scale
                    val r3 = RectF((width - w3) / 2f, pillY - pillH, (width + w3) / 2f, pillY)
                    drawPanel(canvas, r3, pillH * 0.5f, p, strokePx = 1.4f * scale)
                    canvas.drawText(pills[2], r3.centerX(), r3.centerY() + pillP.textSize * 0.34f, pillP)
                }
            }
        }

        drawFooter(canvas, width, height, bottomPad, scale, p, typefaces)
    }

    private fun drawRoutineSection(
        canvas: Canvas,
        bounds: RectF,
        report: InhabitReport,
        p: StoryPalette,
        typefaces: StoryTypefaces,
        scale: Float,
        isTall: Boolean,
        boxed: Boolean,
    ) {
        val headerLabel = when (report.period) {
            ReportPeriod.DAILY -> "Routine"
            ReportPeriod.WEEKLY -> "This week"
            ReportPeriod.MONTHLY -> "This month"
        }
        val lblP = makePaint(p.inkMuted, (if (isTall) 24f else 20f) * scale, typefaces.medium, tnum = false)
        canvas.drawText(headerLabel, bounds.left, bounds.top + lblP.textSize * 0.85f, lblP)

        val countP = makePaint(p.inkMuted, (if (isTall) 22f else 18f) * scale, typefaces.medium, tnum = true, align = Paint.Align.RIGHT)
        canvas.drawText("${report.completedTasks} of ${report.scheduledTasks}", bounds.right, bounds.top + lblP.textSize * 0.85f, countP)

        val bodyTop = bounds.top + lblP.textSize + (if (boxed) 22f else 18f) * scale
        val bodyBottom = bounds.bottom
        val bodyH = (bodyBottom - bodyTop).coerceAtLeast(36f * scale)

        when (report.period) {
            ReportPeriod.DAILY -> {
                val maxRows = if (isTall) 5 else 3
                val rows = report.dailyTasks.take(maxRows)
                if (rows.isEmpty()) return
                val step = bodyH / rows.size.toFloat()
                val titleP = makePaint(p.inkPrimary, (if (isTall) 28f else 23f) * scale, typefaces.medium, tnum = false)
                val timeP = makePaint(p.inkSecondary, (if (isTall) 25f else 21f) * scale, typefaces.medium, tnum = true, align = Paint.Align.RIGHT)
                val divP = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.divider; strokeWidth = 1.2f * scale }
                val dotDone = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.hitColor }
                val dotTodo = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = p.trackBg }
                rows.forEachIndexed { idx, row ->
                    val cy = bodyTop + idx * step + step * 0.5f
                    val r = 9.5f * scale
                    canvas.drawCircle(bounds.left + r, cy, r, if (row.isCompleted) dotDone else dotTodo)
                    canvas.drawText(row.title.take(26), bounds.left + r * 2f + 18f * scale, cy + titleP.textSize * 0.34f, titleP)
                    val trailing = when {
                        row.isInterval -> "${row.completedCount}/${row.targetCount}"
                        row.actualCompletedMinuteOfDay != null -> ReportAggregator.formatMinute(row.actualCompletedMinuteOfDay)
                        else -> ""
                    }
                    if (trailing.isNotEmpty()) {
                        canvas.drawText(trailing, bounds.right, cy + timeP.textSize * 0.34f, timeP)
                    }
                    if (boxed && idx < rows.lastIndex) {
                        canvas.drawLine(bounds.left + r * 2f + 18f * scale, bodyTop + (idx + 1) * step, bounds.right, bodyTop + (idx + 1) * step, divP)
                    }
                }
            }

            ReportPeriod.WEEKLY -> {
                val maxRows = if (isTall) 5 else 3
                val rows = report.habitMatrix.take(maxRows)
                if (rows.isEmpty()) return
                val step = bodyH / rows.size.toFloat()
                val labelW = bounds.width() * 0.44f
                val colW = (bounds.width() - labelW) / 7f
                val titleP = makePaint(p.inkPrimary, (if (isTall) 26f else 22f) * scale, typefaces.medium, tnum = false)
                val dotSize = min(colW * 0.56f, step * 0.54f).coerceAtMost(32f * scale)
                rows.forEachIndexed { rIdx, row ->
                    val cy = bodyTop + rIdx * step + step * 0.5f
                    canvas.drawText(row.title.take(18), bounds.left, cy + titleP.textSize * 0.34f, titleP)
                    row.cells.take(7).forEachIndexed { cIdx, state ->
                        val cx = bounds.left + labelW + cIdx * colW + colW / 2f
                        val cColor = when (state) {
                            MatrixCellState.COMPLETED -> p.hitColor
                            MatrixCellState.COMPLETED_SNOOZED -> p.accent
                            MatrixCellState.MISSED -> withAlpha(p.inkMuted, 64)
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
                        score >= 75 -> withAlpha(p.accent, 185)
                        score >= 55 -> withAlpha(p.accent, 118)
                        score > 0 -> withAlpha(p.accent, 64)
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

    private fun drawPrecisionRing(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        diameter: Float,
        strokeW: Float,
        score: Int,
        p: StoryPalette,
        trackAlphaOverride: Float? = null,
    ) {
        val half = diameter / 2f - strokeW / 2f
        val rect = RectF(cx - half, cy - half, cx + half, cy + half)
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = strokeW
            strokeCap = Paint.Cap.ROUND
            color = if (trackAlphaOverride != null) {
                withAlpha(p.inkPrimary, (trackAlphaOverride * 255).toInt())
            } else {
                p.trackBg
            }
        }
        val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = strokeW
            strokeCap = Paint.Cap.ROUND
            color = p.accent
        }
        canvas.drawArc(rect, -90f, 360f, false, trackPaint)
        val sweep = 360f * (score.coerceIn(0, 100) / 100f)
        if (sweep > 0.5f) {
            canvas.drawArc(rect, -90f, sweep, false, arcPaint)
        }
    }

    private fun drawPanel(
        canvas: Canvas,
        rect: RectF,
        radius: Float,
        p: StoryPalette,
        strokePx: Float,
    ) {
        val path = buildG2AndroidPath(rect, radius, DEFAULT_SMOOTHING)
        canvas.drawPath(
            path,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.FILL
                color = p.surface
            },
        )
        if (p.hasSpecularRim) {
            canvas.drawPath(
                path,
                Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    style = Paint.Style.STROKE
                    strokeWidth = strokePx
                    shader = LinearGradient(
                        0f, rect.top, 0f, rect.bottom,
                        p.rimTop, p.rimBottom,
                        Shader.TileMode.CLAMP,
                    )
                },
            )
        }
    }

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
     * Clamps transition length p <= min(w, h) / 2 and tapers smoothing to 0 on full capsules.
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

        // Top-right
        run {
            val cx = rt - r
            val cy = t + r
            val (sX, sY) = arcPt(cx, cy, -PI / 2.0 + alpha)
            val (eX, eY) = arcPt(cx, cy, -alpha)
            path.cubicTo(
                (rt - p + p1).toFloat(), t,
                (sX - p2 * ca).toFloat(), (sY - p2 * sa).toFloat(),
                sX, sY,
            )
            path.arcTo(RectF(cx - r, cy - r, cx + r, cy + r), -90f + arcStartDeg, arcSweepDeg, false)
            path.cubicTo(
                (eX + p2 * sa).toFloat(), (eY + p2 * ca).toFloat(),
                rt, (t + p - p1).toFloat(),
                rt, t + p,
            )
        }
        path.lineTo(rt, b - p)

        // Bottom-right
        run {
            val cx = rt - r
            val cy = b - r
            val (sX, sY) = arcPt(cx, cy, alpha)
            val (eX, eY) = arcPt(cx, cy, PI / 2.0 - alpha)
            path.cubicTo(
                rt, (b - p + p1).toFloat(),
                (sX + p2 * sa).toFloat(), (sY - p2 * ca).toFloat(),
                sX, sY,
            )
            path.arcTo(RectF(cx - r, cy - r, cx + r, cy + r), arcStartDeg, arcSweepDeg, false)
            path.cubicTo(
                (eX - p2 * ca).toFloat(), (eY + p2 * sa).toFloat(),
                (rt - p + p1).toFloat(), b,
                rt - p, b,
            )
        }
        path.lineTo(l + p, b)

        // Bottom-left
        run {
            val cx = l + r
            val cy = b - r
            val (sX, sY) = arcPt(cx, cy, PI / 2.0 + alpha)
            val (eX, eY) = arcPt(cx, cy, PI - alpha)
            path.cubicTo(
                (l + p - p1).toFloat(), b,
                (sX + p2 * ca).toFloat(), (sY + p2 * sa).toFloat(),
                sX, sY,
            )
            path.arcTo(RectF(cx - r, cy - r, cx + r, cy + r), 90f + arcStartDeg, arcSweepDeg, false)
            path.cubicTo(
                (eX - p2 * sa).toFloat(), (eY - p2 * ca).toFloat(),
                l, (b - p + p1).toFloat(),
                l, b - p,
            )
        }
        path.lineTo(l, t + p)

        // Top-left
        run {
            val cx = l + r
            val cy = t + r
            val (sX, sY) = arcPt(cx, cy, PI + alpha)
            val (eX, eY) = arcPt(cx, cy, 3.0 * PI / 2.0 - alpha)
            path.cubicTo(
                l, (t + p - p1).toFloat(),
                (sX - p2 * sa).toFloat(), (sY + p2 * ca).toFloat(),
                sX, sY,
            )
            path.arcTo(RectF(cx - r, cy - r, cx + r, cy + r), 180f + arcStartDeg, arcSweepDeg, false)
            path.cubicTo(
                (eX + p2 * ca).toFloat(), (eY - p2 * sa).toFloat(),
                (l + p - p1).toFloat(), t,
                l + p, t,
            )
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
