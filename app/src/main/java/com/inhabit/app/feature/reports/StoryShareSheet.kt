package com.inhabit.app.feature.reports

import android.content.Intent
import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.IosShare
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.inhabit.app.core.audio.InhabitSoundEngine
import com.inhabit.app.core.designsystem.LocalInhabitColors
import com.inhabit.app.core.designsystem.LocalInhabitFontFamily
import com.inhabit.app.core.designsystem.LocalInhabitFontScale
import com.inhabit.app.core.designsystem.LocalInhabitMotion
import com.inhabit.app.core.designsystem.ScallopedCookieShape
import com.inhabit.app.core.designsystem.components.ExpressiveSwitch
import com.inhabit.app.core.designsystem.components.InhabitSnackbarData
import com.inhabit.app.core.designsystem.inhabitTabularMetricStyle
import com.inhabit.app.core.designsystem.motion.AmbientHueBadge
import com.inhabit.app.core.designsystem.motion.AnchoredBadgeBox
import com.inhabit.app.core.designsystem.motion.DotFieldLoader
import com.inhabit.app.core.designsystem.motion.LocalReducedMotion
import com.inhabit.app.core.designsystem.motion.MorphChevronArrowIcon
import com.inhabit.app.core.designsystem.shape.G2RoundedCornerShape
import com.inhabit.app.core.designsystem.shape.G2TopRoundedShape
import com.inhabit.app.core.reports.InhabitReport
import com.inhabit.app.core.reports.ReportPeriod
import com.inhabit.app.core.reports.RhythmTier
import com.inhabit.app.data.preferences.AppFont
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * 100% solid opaque Story Studio sheet with sticky status-bar-safe header,
 * damped-spring sliding selectors, G2 aesthetic swatches, DotFieldLoader reveal,
 * and pixel-identical PNG export parity.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StoryShareSheet(
    report: InhabitReport,
    soundEngine: InhabitSoundEngine,
    appFont: AppFont = AppFont.PLUS_JAKARTA,
    onSelectDemoPeriod: ((ReportPeriod) -> Unit)? = null,
    onShowSnackbar: (InhabitSnackbarData) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val colors = LocalInhabitColors.current
    val scheme = MaterialTheme.colorScheme
    val fontFamily = LocalInhabitFontFamily.current
    val fontScale = LocalInhabitFontScale.current
    val motion = LocalInhabitMotion.current
    val reducedMotion = LocalReducedMotion.current
    val scope = rememberCoroutineScope()
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var selectedLayout by remember { mutableStateOf(StoryLayout.BENTO) }
    var selectedTheme by remember { mutableStateOf(StoryTheme.TONAL) }
    var selectedAspect by remember { mutableStateOf(StoryAspect.STORY_9_16) }
    var showTaskNames by remember { mutableStateOf(true) }
    var isExporting by remember { mutableStateOf(false) }
    var isSwitchingAspect by remember { mutableStateOf(false) }

    LaunchedEffect(selectedAspect) {
        if (!reducedMotion && motion.animationsEnabled) {
            isSwitchingAspect = true
            delay(200L)
            isSwitchingAspect = false
        }
    }

    val tonalSeed = remember(scheme.primary, scheme.primaryContainer, colors.promo, scheme.onPrimary) {
        StoryTonalSeed(
            primaryArgb = scheme.primary.toArgb(),
            primaryContainerArgb = scheme.primaryContainer.toArgb(),
            promoArgb = colors.promo.toArgb(),
            onPrimaryArgb = scheme.onPrimary.toArgb(),
        )
    }

    val typefaces = remember(context, appFont) {
        StoryTypefaces.load(context, appFont)
    }
    val brandMarkBitmap = remember(context) {
        StoryCardRenderer.createBrandMarkBitmap(context, 128)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        dragHandle = null,
        containerColor = colors.sheetContainer,
        scrimColor = Color.Black.copy(alpha = 0.62f),
        contentColor = scheme.onSurface,
        shape = G2TopRoundedShape(28.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(top = 10.dp),
        ) {
            // Sticky drag pill + header (never clips under status bar)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 36.dp, height = 4.dp)
                        .clip(CircleShape)
                        .background(scheme.onSurfaceVariant.copy(alpha = 0.36f)),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "Story Studio",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = scheme.onSurface,
                            maxLines = 1,
                        )
                        Surface(
                            shape = G2RoundedCornerShape(12.dp),
                            color = colors.sheetField,
                        ) {
                            Text(
                                text = "${selectedAspect.widthPx} \u00D7 ${selectedAspect.heightPx}",
                                style = inhabitTabularMetricStyle(
                                    fontFamily = fontFamily,
                                    sizeSp = 11f,
                                    fontScale = fontScale,
                                    weight = FontWeight.SemiBold,
                                ),
                                color = scheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                        if (report.tier == RhythmTier.LOCKED_IN) {
                            AmbientHueBadge(text = "Locked In")
                        }
                    }

                    val closeInteraction = remember { MutableInteractionSource() }
                    val closePressed by closeInteraction.collectIsPressedAsState()
                    val closeScale by animateFloatAsState(
                        targetValue = if (closePressed) 0.92f else 1f,
                        animationSpec = motion.expressiveSpring(),
                        label = "close_press",
                    )
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .graphicsLayer {
                                scaleX = closeScale
                                scaleY = closeScale
                            }
                            .clip(CircleShape)
                            .background(colors.sheetField)
                            .clickable(
                                interactionSource = closeInteraction,
                                indication = null,
                            ) {
                                soundEngine.playSoftTap()
                                onDismiss()
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close Story Studio",
                            tint = scheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            // Scrollable studio controls & live preview
            Column(
                modifier = Modifier
                    .weight(1f, fill = false)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                if (onSelectDemoPeriod != null) {
                    SlidingPillSelectorRow(
                        items = ReportPeriod.entries,
                        selected = report.period,
                        labelFor = { it.label },
                        onSelect = { idx, period ->
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            soundEngine.playTabSelect(idx)
                            onSelectDemoPeriod(period)
                        },
                    )
                }

                // Live pixel-identical scaled preview
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    val aspectRatio = selectedAspect.widthPx.toFloat() / selectedAspect.heightPx.toFloat()
                    val previewWidth = if (selectedAspect == StoryAspect.STORY_9_16) 226.dp else 264.dp
                    val previewShape = G2RoundedCornerShape(24.dp)
                    val previewKey = Triple(selectedTheme, selectedLayout, selectedAspect) to (showTaskNames to report)

                    AnimatedContent(
                        targetState = previewKey,
                        transitionSpec = {
                            val dur = if (!reducedMotion && motion.animationsEnabled) 200 else 0
                            (fadeIn(tween(dur, easing = FastOutSlowInEasing)) +
                                scaleIn(initialScale = 0.97f, animationSpec = tween(dur, easing = FastOutSlowInEasing))) togetherWith
                                (fadeOut(tween(dur / 2, easing = FastOutSlowInEasing)) +
                                    scaleOut(targetScale = 0.985f, animationSpec = tween(dur / 2, easing = FastOutSlowInEasing)))
                        },
                        label = "story_poster_preview",
                    ) { (triple, pair) ->
                        val (theme, layout, aspect) = triple
                        val (showNames, activeReport) = pair
                        Box(
                            modifier = Modifier
                                .width(previewWidth)
                                .aspectRatio(aspectRatio)
                                .shadow(elevation = 16.dp, shape = previewShape, clip = false)
                                .clip(previewShape),
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawIntoCanvas { canvas ->
                                    StoryCardRenderer.drawStoryPoster(
                                        canvas = canvas.nativeCanvas,
                                        width = size.width,
                                        height = size.height,
                                        report = activeReport,
                                        theme = theme,
                                        layout = layout,
                                        aspect = aspect,
                                        showTaskNames = showNames,
                                        tonalSeed = tonalSeed,
                                        typefaces = typefaces,
                                        brandMark = brandMarkBitmap,
                                    )
                                }
                            }
                            if (isExporting || isSwitchingAspect) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(scheme.scrim.copy(alpha = 0.42f)),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    DotFieldLoader(
                                        modifier = Modifier.size(120.dp),
                                        dotColor = scheme.primary,
                                        cornerRadius = 22.dp,
                                        columns = 8,
                                        rows = 8,
                                    )
                                }
                            }
                        }
                    }
                }

                // Damped-spring sliding selectors: Ratio & Layout (Bento default)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SlidingPillSelectorRow(
                        items = StoryAspect.entries,
                        selected = selectedAspect,
                        labelFor = { it.label },
                        onSelect = { idx, aspect ->
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            soundEngine.playTabSelect(idx)
                            selectedAspect = aspect
                        },
                    )
                    SlidingPillSelectorRow(
                        items = StoryLayout.entries,
                        selected = selectedLayout,
                        labelFor = { it.label },
                        onSelect = { idx, layout ->
                            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                            soundEngine.playTabSelect(idx)
                            selectedLayout = layout
                        },
                    )
                }

                // Expressive G2 aesthetic swatches with DiagonalBadgePop scalloped check
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Aesthetic",
                        style = MaterialTheme.typography.labelMedium,
                        color = scheme.onSurfaceVariant,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        StoryTheme.entries.forEach { theme ->
                            val selected = theme == selectedTheme
                            MiniPosterSwatchCard(
                                theme = theme,
                                tonalSeed = tonalSeed,
                                selected = selected,
                                onClick = {
                                    view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                    soundEngine.playDetentTick()
                                    selectedTheme = theme
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }

                // Borderless tonal privacy toggle row with ExpressiveSwitch
                Surface(
                    shape = G2RoundedCornerShape(20.dp),
                    color = colors.sheetField,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(end = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = "Show task names",
                                style = MaterialTheme.typography.titleSmall,
                                color = scheme.onSurface,
                            )
                            Text(
                                text = "Hide personal habit titles when sharing",
                                style = MaterialTheme.typography.bodySmall,
                                color = scheme.onSurfaceVariant,
                            )
                        }
                        ExpressiveSwitch(
                            checked = showTaskNames,
                            onCheckedChange = { checked ->
                                soundEngine.playToggle(checked)
                                showTaskNames = checked
                            },
                        )
                    }
                }
            }

            // Pinned bottom CTAs with clean navigation bar breathing room
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(top = 6.dp, bottom = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                val shareInteraction = remember { MutableInteractionSource() }
                val sharePressed by shareInteraction.collectIsPressedAsState()
                val shareScale by animateFloatAsState(
                    targetValue = if (sharePressed) 0.97f else 1f,
                    animationSpec = motion.expressiveSpring(),
                    label = "share_cta_scale",
                )
                Button(
                    enabled = !isExporting,
                    onClick = {
                        if (isExporting) return@Button
                        isExporting = true
                        view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                        soundEngine.playSoftTap()
                        scope.launch {
                            try {
                                val bmp = StoryCardRenderer.renderPosterBitmap(
                                    context = context,
                                    report = report,
                                    theme = selectedTheme,
                                    layout = selectedLayout,
                                    aspect = selectedAspect,
                                    showTaskNames = showTaskNames,
                                    appFont = appFont,
                                    tonalSeed = tonalSeed,
                                    brandMark = brandMarkBitmap,
                                )
                                val uri = StoryCardRenderer.saveBitmapToCacheForShare(context, bmp, report)
                                val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "image/png"
                                    putExtra(Intent.EXTRA_STREAM, uri)
                                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                }
                                context.startActivity(Intent.createChooser(sendIntent, "Share poster"))
                                bmp.recycle()
                            } catch (_: Throwable) {
                                onShowSnackbar(
                                    InhabitSnackbarData(
                                        message = "Could not export poster PNG",
                                        icon = Icons.Rounded.Close,
                                    ),
                                )
                            } finally {
                                isExporting = false
                            }
                        }
                    },
                    interactionSource = shareInteraction,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = scheme.primary,
                        contentColor = scheme.onPrimary,
                    ),
                    contentPadding = PaddingValues(vertical = 15.dp),
                    modifier = Modifier
                        .weight(1.25f)
                        .graphicsLayer {
                            scaleX = shareScale
                            scaleY = shareScale
                        },
                ) {
                    Icon(
                        imageVector = Icons.Rounded.IosShare,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Share to Story",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    MorphChevronArrowIcon(
                        extended = sharePressed,
                        tint = scheme.onPrimary,
                        size = 15.dp,
                    )
                }

                val saveInteraction = remember { MutableInteractionSource() }
                val savePressed by saveInteraction.collectIsPressedAsState()
                val saveScale by animateFloatAsState(
                    targetValue = if (savePressed) 0.97f else 1f,
                    animationSpec = motion.expressiveSpring(),
                    label = "save_cta_scale",
                )
                Surface(
                    shape = CircleShape,
                    color = colors.sheetField,
                    modifier = Modifier
                        .weight(1f)
                        .graphicsLayer {
                            scaleX = saveScale
                            scaleY = saveScale
                        }
                        .clip(CircleShape)
                        .clickable(
                            enabled = !isExporting,
                            interactionSource = saveInteraction,
                            indication = null,
                        ) {
                            if (isExporting) return@clickable
                            isExporting = true
                            soundEngine.playSoftTap()
                            scope.launch {
                                try {
                                    val bmp = StoryCardRenderer.renderPosterBitmap(
                                        context = context,
                                        report = report,
                                        theme = selectedTheme,
                                        layout = selectedLayout,
                                        aspect = selectedAspect,
                                        showTaskNames = showTaskNames,
                                        appFont = appFont,
                                        tonalSeed = tonalSeed,
                                        brandMark = brandMarkBitmap,
                                    )
                                    val saved = StoryCardRenderer.saveBitmapToGallery(context, bmp, report)
                                    bmp.recycle()
                                    if (saved) {
                                        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                        soundEngine.playHabitComplete()
                                        onShowSnackbar(
                                            InhabitSnackbarData(
                                                message = "Saved to Gallery",
                                                icon = Icons.Rounded.Download,
                                            ),
                                        )
                                    } else {
                                        onShowSnackbar(
                                            InhabitSnackbarData(
                                                message = "Could not save PNG",
                                                icon = Icons.Rounded.Close,
                                            ),
                                        )
                                    }
                                } finally {
                                    isExporting = false
                                }
                            }
                        },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = null,
                            tint = scheme.onSurface,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Save PNG",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                            color = scheme.onSurface,
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun <T> SlidingPillSelectorRow(
    items: List<T>,
    selected: T,
    labelFor: (T) -> String,
    onSelect: (Int, T) -> Unit,
) {
    val colors = LocalInhabitColors.current
    val scheme = MaterialTheme.colorScheme
    val reducedMotion = LocalReducedMotion.current
    val selectedIndex = items.indexOf(selected).coerceAtLeast(0)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .clip(CircleShape)
            .background(colors.sheetField)
            .padding(4.dp),
    ) {
        val segmentWidth = maxWidth / items.size.coerceAtLeast(1)
        val targetOffset: Dp = segmentWidth * selectedIndex
        val indicatorOffset by animateDpAsState(
            targetValue = targetOffset,
            animationSpec = if (reducedMotion) {
                tween(0)
            } else {
                spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessMedium)
            },
            label = "story_selector_thumb",
        )

        Box(
            modifier = Modifier
                .offset { IntOffset(indicatorOffset.roundToPx(), 0) }
                .width(segmentWidth)
                .fillMaxHeight()
                .clip(CircleShape)
                .background(scheme.primary),
        )

        Row(modifier = Modifier.fillMaxSize()) {
            items.forEachIndexed { idx, item ->
                val isSelected = idx == selectedIndex
                val fg by animateColorAsState(
                    targetValue = if (isSelected) scheme.onPrimary else scheme.onSurfaceVariant,
                    animationSpec = tween(if (reducedMotion) 0 else 180, easing = FastOutSlowInEasing),
                    label = "pill_fg_$idx",
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { onSelect(idx, item) },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = labelFor(item),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        ),
                        color = fg,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniPosterSwatchCard(
    theme: StoryTheme,
    tonalSeed: StoryTonalSeed,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scheme = MaterialTheme.colorScheme
    val motion = LocalInhabitMotion.current
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val cardScale by animateFloatAsState(
        targetValue = when {
            pressed -> 0.95f
            selected -> 1.03f
            else -> 1f
        },
        animationSpec = if (motion.animationsEnabled) {
            spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium)
        } else {
            tween(0)
        },
        label = "swatch_scale",
    )
    val swatchShape = G2RoundedCornerShape(18.dp)
    val outlineColor by animateColorAsState(
        targetValue = if (selected) scheme.primary else Color.Transparent,
        animationSpec = tween(if (motion.animationsEnabled) 180 else 0, easing = FastOutSlowInEasing),
        label = "swatch_ring",
    )

    Column(
        modifier = modifier
            .graphicsLayer {
                scaleX = cardScale
                scaleY = cardScale
            }
            .clickable(
                interactionSource = interaction,
                indication = null,
                onClick = onClick,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        AnchoredBadgeBox(
            showBadge = selected,
            badgeAlignment = Alignment.TopEnd,
            restingOffsetX = 4.dp,
            restingOffsetY = (-4).dp,
            badge = {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .clip(ScallopedCookieShape(lobes = 8, depthFraction = 0.12f))
                        .background(scheme.primary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "Selected aesthetic",
                        tint = scheme.onPrimary,
                        modifier = Modifier.size(13.dp),
                    )
                }
            },
            modifier = Modifier.fillMaxWidth(),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.82f)
                    .clip(swatchShape)
                    .drawWithContent {
                        drawContent()
                        if (outlineColor.alpha > 0.01f) {
                            val outline = swatchShape.createOutline(size, layoutDirection, this)
                            drawOutline(
                                outline = outline,
                                color = outlineColor,
                                style = Stroke(width = 2.5.dp.toPx()),
                            )
                        }
                    },
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawIntoCanvas { canvas ->
                        StoryCardRenderer.drawMiniThemeSwatch(
                            canvas = canvas.nativeCanvas,
                            width = size.width,
                            height = size.height,
                            theme = theme,
                            tonalSeed = tonalSeed,
                        )
                    }
                }
            }
        }
        Text(
            text = theme.label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            ),
            color = if (selected) scheme.onSurface else scheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
