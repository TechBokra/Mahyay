package com.mahyay.shared.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.LayoutDirection
import com.mahyay.shared.ui.res.Res
import com.mahyay.shared.ui.res.noto_sans_arabic_bold
import com.mahyay.shared.ui.res.noto_sans_arabic_medium
import com.mahyay.shared.ui.res.noto_sans_arabic_regular
import org.jetbrains.compose.resources.Font

private val MahyayGreen = Color(0xFF1F5E4B)
private val MahyayGreenLight = Color(0xFF8FD3B8)
private val MahyayGold = Color(0xFFB8893B)
private val MahyaySand = Color(0xFFF7F5EF)

private val LightColors = lightColorScheme(
    primary = MahyayGreen,
    onPrimary = Color.White,
    secondary = MahyayGold,
    onSecondary = Color.White,
    background = MahyaySand,
    surface = Color.White,
)

private val DarkColors = darkColorScheme(
    primary = MahyayGreenLight,
    onPrimary = Color(0xFF00382A),
    secondary = Color(0xFFE6C17A),
    onSecondary = Color(0xFF3F2E00),
)

@Composable
private fun arabicFamily(): FontFamily = FontFamily(
    Font(Res.font.noto_sans_arabic_regular, FontWeight.Normal),
    Font(Res.font.noto_sans_arabic_medium, FontWeight.Medium),
    Font(Res.font.noto_sans_arabic_bold, FontWeight.Bold),
)

private fun Typography.withFamily(f: FontFamily) = Typography(
    displayLarge = displayLarge.copy(fontFamily = f),
    displayMedium = displayMedium.copy(fontFamily = f),
    displaySmall = displaySmall.copy(fontFamily = f),
    headlineLarge = headlineLarge.copy(fontFamily = f),
    headlineMedium = headlineMedium.copy(fontFamily = f),
    headlineSmall = headlineSmall.copy(fontFamily = f),
    titleLarge = titleLarge.copy(fontFamily = f),
    titleMedium = titleMedium.copy(fontFamily = f),
    titleSmall = titleSmall.copy(fontFamily = f),
    bodyLarge = bodyLarge.copy(fontFamily = f),
    bodyMedium = bodyMedium.copy(fontFamily = f),
    bodySmall = bodySmall.copy(fontFamily = f),
    labelLarge = labelLarge.copy(fontFamily = f),
    labelMedium = labelMedium.copy(fontFamily = f),
    labelSmall = labelSmall.copy(fontFamily = f),
)

/**
 * ثيم مَحيّاي. التطبيق عربي أولاً، فاتجاه الواجهة RTL دائماً.
 * [bundledFont]: الويب لا يملك خطاً عربياً من النظام، فيُستخدم Noto Sans Arabic (OFL 1.1) من الموارد.
 */
@Composable
fun MahyayTheme(
    bundledFont: Boolean = false,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val typography = if (bundledFont) Typography().withFamily(arabicFamily()) else Typography()
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            typography = typography,
            content = content,
        )
    }
}
