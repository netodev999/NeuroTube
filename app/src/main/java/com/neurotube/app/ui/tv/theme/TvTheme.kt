package com.neurotube.app.ui.tv.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.unit.dp
import com.neurotube.app.ui.theme.NeuroTubeFontFamily

private val TvShapes =
    Shapes(
        extraSmall = RoundedCornerShape(8.dp),
        small = RoundedCornerShape(10.dp),
        medium = RoundedCornerShape(12.dp),
        large = RoundedCornerShape(16.dp),
        extraLarge = RoundedCornerShape(24.dp),
    )

/**
 * TV layer over [com.neurotube.app.ui.theme.NeuroTubeTheme]: keeps the already-resolved
 * color scheme (all theme modes work unchanged) and swaps in the ten-foot type scale,
 * larger shapes, and TV layout tokens.
 */
@Composable
fun TvTheme(content: @Composable () -> Unit) {
    val appFont = MaterialTheme.typography.bodyLarge.fontFamily ?: NeuroTubeFontFamily
    CompositionLocalProvider(LocalTvDimens provides TvDimens()) {
        MaterialTheme(
            colorScheme = MaterialTheme.colorScheme,
            typography = remember(appFont) { tvTypography(appFont) },
            shapes = TvShapes,
            content = content,
        )
    }
}
