package com.mahyay.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection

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

/**
 * ثيم مَحيّاي. التطبيق عربي أولًا، لذلك نفرض اتجاه RTL على كل الواجهة
 * بغض النظر عن لغة الجهاز.
 */
@Composable
fun MahyayTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            content = content,
        )
    }
}
