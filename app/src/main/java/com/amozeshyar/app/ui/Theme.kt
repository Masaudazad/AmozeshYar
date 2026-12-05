package com.amozeshyar.app.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import com.amozeshyar.app.R
import com.amozeshyar.app.data.UiPrefs

val Vazir = FontFamily(
    Font(R.font.vazirmatn_regular, FontWeight.Normal),
    Font(R.font.vazirmatn_medium, FontWeight.Medium),
    Font(R.font.vazirmatn_bold, FontWeight.Bold)
)

data class AccentPreset(
    val name: String,
    val light: Color,
    val dark: Color
)

val AccentPresets = listOf(
    AccentPreset("بنفش", Color(0xFF4F46E5), Color(0xFFA5B4FC)),
    AccentPreset("آبی", Color(0xFF2563EB), Color(0xFF93C5FD)),
    AccentPreset("فیروزه‌ای", Color(0xFF0D9488), Color(0xFF5EEAD4)),
    AccentPreset("سبز", Color(0xFF16A34A), Color(0xFF86EFAC)),
    AccentPreset("نارنجی", Color(0xFFEA580C), Color(0xFFFDBA74)),
    AccentPreset("قرمز", Color(0xFFDC2626), Color(0xFFFCA5A5)),
    AccentPreset("صورتی", Color(0xFFDB2777), Color(0xFFF9A8D4)),
    AccentPreset("خاکستری", Color(0xFF475569), Color(0xFFCBD5E1))
)

private fun vazirTypography(): Typography {
    val base = Typography()
    return base.copy(
        displayLarge = base.displayLarge.copy(fontFamily = Vazir),
        displayMedium = base.displayMedium.copy(fontFamily = Vazir),
        displaySmall = base.displaySmall.copy(fontFamily = Vazir),
        headlineLarge = base.headlineLarge.copy(fontFamily = Vazir),
        headlineMedium = base.headlineMedium.copy(fontFamily = Vazir),
        headlineSmall = base.headlineSmall.copy(fontFamily = Vazir),
        titleLarge = base.titleLarge.copy(fontFamily = Vazir, fontWeight = FontWeight.Bold),
        titleMedium = base.titleMedium.copy(fontFamily = Vazir, fontWeight = FontWeight.Bold),
        titleSmall = base.titleSmall.copy(fontFamily = Vazir),
        bodyLarge = base.bodyLarge.copy(fontFamily = Vazir),
        bodyMedium = base.bodyMedium.copy(fontFamily = Vazir),
        bodySmall = base.bodySmall.copy(fontFamily = Vazir),
        labelLarge = base.labelLarge.copy(fontFamily = Vazir),
        labelMedium = base.labelMedium.copy(fontFamily = Vazir),
        labelSmall = base.labelSmall.copy(fontFamily = Vazir)
    )
}

private val LightColors = lightColorScheme(
    primary = Color(0xFF4F46E5),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE0E7FF),
    onPrimaryContainer = Color(0xFF1E1B4B),
    secondary = Color(0xFF0891B2),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCFFAFE),
    onSecondaryContainer = Color(0xFF083344),
    tertiary = Color(0xFFD97706),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFEF3C7),
    onTertiaryContainer = Color(0xFF451A03),
    background = Color(0xFFF7F8FC),
    onBackground = Color(0xFF16182B),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF16182B),
    surfaceVariant = Color(0xFFEEF0F8),
    onSurfaceVariant = Color(0xFF5B6080),
    outline = Color(0xFFD8DBE8),
    outlineVariant = Color(0xFFE7E9F2),
    error = Color(0xFFDC2626),
    onError = Color.White,
    errorContainer = Color(0xFFFEE2E2),
    onErrorContainer = Color(0xFF7F1D1D)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFFA5B4FC),
    onPrimary = Color(0xFF1E1B4B),
    primaryContainer = Color(0xFF312E81),
    onPrimaryContainer = Color(0xFFE0E7FF),
    secondary = Color(0xFF67E8F9),
    onSecondary = Color(0xFF083344),
    secondaryContainer = Color(0xFF155E75),
    onSecondaryContainer = Color(0xFFCFFAFE),
    tertiary = Color(0xFFFBBF24),
    onTertiary = Color(0xFF451A03),
    tertiaryContainer = Color(0xFF78350F),
    onTertiaryContainer = Color(0xFFFEF3C7),
    background = Color(0xFF0B0E14),
    onBackground = Color(0xFFE9EBF4),
    surface = Color(0xFF141826),
    onSurface = Color(0xFFE9EBF4),
    surfaceVariant = Color(0xFF222839),
    onSurfaceVariant = Color(0xFFA9B0C7),
    outline = Color(0xFF333A50),
    outlineVariant = Color(0xFF252C3F),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFEE2E2)
)

private fun AccentPreset.scheme(dark: Boolean): ColorScheme {
    val base = if (dark) DarkColors else LightColors
    val primary = if (dark) this.dark else this.light
    val onPrimary = if (primary.luminance() > 0.55f) Color(0xFF111827) else Color.White
    val container = lerp(base.surface, primary, if (dark) 0.30f else 0.14f)
    val onContainer = if (dark) base.onSurface else lerp(primary, Color.Black, 0.62f)
    return base.copy(
        primary = primary,
        onPrimary = onPrimary,
        primaryContainer = container,
        onPrimaryContainer = onContainer
    )
}

@Composable
fun AmoozeshyarTheme(content: @Composable () -> Unit) {
    val systemDark = isSystemInDarkTheme()
    val dark = when (UiPrefs.themeMode) {
        1 -> false
        2 -> true
        else -> systemDark
    }
    val accent = AccentPresets[UiPrefs.accent.coerceIn(0, AccentPresets.lastIndex)]
    MaterialTheme(
        colorScheme = accent.scheme(dark),
        typography = vazirTypography()
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            content()
        }
    }
}
