package com.inhabit.app.core.designsystem.motion

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.inhabit.app.core.designsystem.shape.G2RoundedCornerShape

/**
 * Reusable long-press drag-to-reorder column with velocity-coupled horizontal tilt
 * (`[-14f, 14f]`), G2 focus outline on the lifted card, and detent callback on slot swaps.
 */
@Composable
fun <T> VelocityTiltDraggableList(
    items: List<T>,
    itemKey: (T) -> Any,
    onSwap: (fromIndex: Int, toIndex: Int) -> Unit,
    onDragSettled: (List<T>) -> Unit,
    onDetentTick: () -> Unit = {},
    cornerRadius: Dp = 24.dp,
    spacing: Dp = 12.dp,
    modifier: Modifier = Modifier,
    itemContent: @Composable (item: T, isDragging: Boolean) -> Unit,
) {
    val reducedMotion = LocalReducedMotion.current
    val focusColor = MaterialTheme.colorScheme.primary
    val focusShape = remember(cornerRadius) { G2RoundedCornerShape(cornerRadius) }

    var workingList by remember(items) { mutableStateOf(items) }
    var draggingKey by remember { mutableStateOf<Any?>(null) }
    var draggingIndex by remember { mutableIntStateOf(-1) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    var targetTiltDeg by remember { mutableFloatStateOf(0f) }
    val itemHeights = remember { mutableMapOf<Any, Int>() }

    val latestOnSwap by rememberUpdatedState(onSwap)
    val latestOnSettled by rememberUpdatedState(onDragSettled)
    val latestOnDetent by rememberUpdatedState(onDetentTick)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(spacing),
    ) {
        workingList.forEachIndexed { index, item ->
            val currentKey = itemKey(item)
            key(currentKey) {
                val isDragged = draggingKey == currentKey
                val animatedTilt by animateFloatAsState(
                    targetValue = if (isDragged) targetTiltDeg else 0f,
                    animationSpec = spring(
                        dampingRatio = 0.58f,
                        stiffness = 420f,
                    ),
                    label = "drag_tilt_deg",
                )
                val liftScale by animateFloatAsState(
                    targetValue = if (isDragged && !reducedMotion) 1.035f else 1f,
                    animationSpec = spring(
                        dampingRatio = 0.65f,
                        stiffness = 440f,
                    ),
                    label = "drag_lift_scale",
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .zIndex(if (isDragged) 2f else 0f)
                        .onSizeChanged { sz -> itemHeights[currentKey] = sz.height }
                        .graphicsLayer {
                            translationY = if (isDragged) dragOffsetY else 0f
                            rotationZ = if (reducedMotion) 0f else animatedTilt
                            scaleX = liftScale
                            scaleY = liftScale
                            shadowElevation = if (isDragged) 22.dp.toPx() else 0f
                        }
                        .drawWithContent {
                            drawContent()
                            if (isDragged) {
                                val outline = focusShape.createOutline(size, layoutDirection, this)
                                drawOutline(
                                    outline = outline,
                                    color = focusColor.copy(alpha = 0.28f),
                                    style = Stroke(width = 5.dp.toPx()),
                                )
                                drawOutline(
                                    outline = outline,
                                    color = focusColor,
                                    style = Stroke(width = 2.dp.toPx()),
                                )
                            }
                        }
                        .pointerInput(currentKey, reducedMotion) {
                            val tracker = VelocityTracker()
                            detectDragGesturesAfterLongPress(
                                onDragStart = {
                                    tracker.resetTracking()
                                    val found = workingList.indexOfFirst { itemKey(it) == currentKey }
                                    if (found >= 0) {
                                        draggingKey = currentKey
                                        draggingIndex = found
                                        dragOffsetY = 0f
                                        targetTiltDeg = 0f
                                        latestOnDetent()
                                    }
                                },
                                onDragCancel = {
                                    draggingKey = null
                                    draggingIndex = -1
                                    dragOffsetY = 0f
                                    targetTiltDeg = 0f
                                    latestOnSettled(workingList)
                                },
                                onDragEnd = {
                                    val finalList = workingList
                                    draggingKey = null
                                    draggingIndex = -1
                                    dragOffsetY = 0f
                                    targetTiltDeg = 0f
                                    latestOnSettled(finalList)
                                },
                                onDrag = { change, dragAmount ->
                                    change.consume()
                                    tracker.addPosition(change.uptimeMillis, change.position)
                                    val vel = tracker.calculateVelocity()
                                    targetTiltDeg = MotionMath.velocityToTiltDegrees(
                                        velocityXPxPerSec = vel.x,
                                        reducedMotion = reducedMotion,
                                    )
                                    dragOffsetY += dragAmount.y

                                    val curIdx = draggingIndex
                                    if (curIdx in workingList.indices) {
                                        val avgH = (itemHeights[currentKey] ?: 140).coerceAtLeast(64)
                                        val threshold = avgH * 0.62f
                                        if (dragOffsetY > threshold && curIdx < workingList.lastIndex) {
                                            val mutable = workingList.toMutableList()
                                            val moved = mutable.removeAt(curIdx)
                                            mutable.add(curIdx + 1, moved)
                                            workingList = mutable
                                            draggingIndex = curIdx + 1
                                            dragOffsetY -= avgH
                                            latestOnSwap(curIdx, curIdx + 1)
                                            latestOnDetent()
                                        } else if (dragOffsetY < -threshold && curIdx > 0) {
                                            val mutable = workingList.toMutableList()
                                            val moved = mutable.removeAt(curIdx)
                                            mutable.add(curIdx - 1, moved)
                                            workingList = mutable
                                            draggingIndex = curIdx - 1
                                            dragOffsetY += avgH
                                            latestOnSwap(curIdx, curIdx - 1)
                                            latestOnDetent()
                                        }
                                    }
                                },
                            )
                        },
                ) {
                    itemContent(item, isDragged)
                }
            }
        }
    }
}
