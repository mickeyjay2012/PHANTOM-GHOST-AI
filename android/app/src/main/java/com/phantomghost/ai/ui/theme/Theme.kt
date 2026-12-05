package com.phantomghost.ai.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object GhostColors {
    // Product surfaces stay neutral; the supplied logo remains the only vivid brand element.
    val Obsidian = Color(0xFF090909)
    val Surface = Color(0xFF141414)
    val SurfaceElevated = Color(0xFF1D1D1D)
    val ElectricCyan = Color(0xFF9BAEB4)
    val ElectricBlue = Color(0xFF74858B)
    val NeonPurple = Color(0xFF786A83)
    val TextPrimary = Color(0xFFF2F2F2)
    val TextSecondary = Color(0xFFA3A3A3)
    val Divider = Color(0xFF303030)
    val Error = Color(0xFFE06B6B)
}

private val GhostDarkColorScheme = darkColorScheme(
    primary = Color(0xFFE6E6E6),
    onPrimary = Color(0xFF111111),
    secondary = Color(0xFF9BAEB4),
    onSecondary = Color(0xFF101010),
    background = GhostColors.Obsidian,
    onBackground = GhostColors.TextPrimary,
    surface = GhostColors.Surface,
    onSurface = GhostColors.TextPrimary,
    surfaceVariant = GhostColors.SurfaceElevated,
    onSurfaceVariant = GhostColors.TextSecondary,
    outline = GhostColors.Divider,
    error = GhostColors.Error
)

@Composable
fun PhantomGhostTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = GhostDarkColorScheme,
        content = content
    )
}
