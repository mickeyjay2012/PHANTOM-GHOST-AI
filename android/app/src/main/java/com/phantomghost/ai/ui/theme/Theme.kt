package com.phantomghost.ai.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object GhostColors {
    val Obsidian = Color(0xFF080A12)
    val Surface = Color(0xFF111827)
    val SurfaceElevated = Color(0xFF172235)
    val ElectricCyan = Color(0xFF00D9F5)
    val ElectricBlue = Color(0xFF39BFFF)
    val NeonPurple = Color(0xFF8655E8)
    val TextPrimary = Color(0xFFF4F7FF)
    val TextSecondary = Color(0xFFA8B3C7)
    val Divider = Color(0xFF273449)
    val Error = Color(0xFFFF647C)
}

private val GhostDarkColorScheme = darkColorScheme(
    primary = GhostColors.ElectricCyan,
    onPrimary = GhostColors.Obsidian,
    secondary = GhostColors.NeonPurple,
    onSecondary = GhostColors.TextPrimary,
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
