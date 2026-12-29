package com.inhabit.app.core.designsystem.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.inhabit.app.R
import com.inhabit.app.core.designsystem.shape.G2RoundedCornerShape

/**
 * In-app Inhabit app icon clipped to an exact G2 continuous squircle boundary
 * matching the exported store artwork and legacy launcher mipmaps.
 */
@Composable
fun InhabitBrandMark(
    modifier: Modifier = Modifier,
    size: Dp = 46.dp,
    smoothing: Float = G2RoundedCornerShape.DEFAULT_SMOOTHING,
    contentDescription: String? = "Inhabit",
) {
    val squircleShape = G2RoundedCornerShape(
        radius = size * 0.225f,
        smoothing = smoothing,
    )
    Box(
        modifier = modifier
            .size(size)
            .clip(squircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(id = R.drawable.ic_launcher_background),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Image(
            painter = painterResource(id = R.drawable.ic_launcher_foreground),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
    }
}
