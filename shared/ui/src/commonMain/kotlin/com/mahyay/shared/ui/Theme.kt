package com.mahyay.shared.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mahyay.shared.ui.res.Res
import com.mahyay.shared.ui.res.noto_sans_arabic_bold
import com.mahyay.shared.ui.res.noto_sans_arabic_medium
import com.mahyay.shared.ui.res.noto_sans_arabic_regular
import org.jetbrains.compose.resources.Font

internal val MahyayGreen = Color(0xFF1F5E4B)
internal val MahyayGreenLight = Color(0xFF8FD3B8)
internal val MahyayGold = Color(0xFFB8893B)
internal val MahyayGoldLight = Color(0xFFE6C17A)
private val MahyaySand = Color(0xFFF7F5EF)

private val LightColors = lightColorScheme(
    primary = MahyayGreen,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE4F1EB),
    onPrimaryContainer = Color(0xFF0E3A2D),
    secondary = Color(0xFF9A6E26),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFF6EEDD),
    onSecondaryContainer = Color(0xFF4A3712),
    tertiary = MahyayGold,
    background = MahyaySand,
    onBackground = Color(0xFF1D2B29),
    surface = MahyaySand,
    onSurface = Color(0xFF1D2B29),
    surfaceVariant = Color(0xFFEDEAE0),
    onSurfaceVariant = Color(0xFF55625F),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color(0xFFFBF8EF),
    // Card في Material 3 يأخذ لونه من surfaceContainerHighest: البطاقات بيضاء على الرملي كما في التصميم.
    surfaceContainerHighest = Color.White,
    outline = Color(0xFFD6DDD8),
    outlineVariant = Color(0xFFE3DCC8),
)

private val DarkColors = darkColorScheme(
    primary = MahyayGreenLight,
    onPrimary = Color(0xFF00382A),
    primaryContainer = Color(0xFF1F3A33),
    onPrimaryContainer = Color(0xFFCFE8DD),
    secondary = MahyayGoldLight,
    onSecondary = Color(0xFF3F2E00),
    secondaryContainer = Color(0xFF3A2F1C),
    onSecondaryContainer = Color(0xFFF3DFAE),
    tertiary = MahyayGoldLight,
    background = Color(0xFF10171A),
    onBackground = Color(0xFFE8ECEA),
    surface = Color(0xFF10171A),
    onSurface = Color(0xFFE8ECEA),
    surfaceVariant = Color(0xFF2A3538),
    onSurfaceVariant = Color(0xFFA3B0AC),
    surfaceContainerLowest = Color(0xFF161F22),
    surfaceContainerLow = Color(0xFF1A2427),
    surfaceContainer = Color(0xFF1A2427),
    surfaceContainerHigh = Color(0xFF1F2A2C),
    surfaceContainerHighest = Color(0xFF1A2427),
    outline = Color(0xFF34413F),
    outlineVariant = Color(0xFF2E3A3D),
)

/** هل الواجهة الآن داكنة (حسب اختيار المستخدم في «المظهر» أو النظام). */
internal val LocalDarkTheme = androidx.compose.runtime.staticCompositionLocalOf { false }

/** اختيار المظهر: system (تلقائي حسب الجهاز) أو light أو dark. يُحفظ في PREF_THEME. */
internal object ThemeMode {
    const val PREF_THEME = "ui.theme"
    var mode by androidx.compose.runtime.mutableStateOf<String?>(null)
}

@Composable
internal fun resolveDark(mode: String?): Boolean = when (mode) {
    "light" -> false
    "dark" -> true
    else -> isSystemInDarkTheme()
}

/** لون بطاقة «الصلاة القادمة» البارزة. */
@Composable
internal fun heroColor(): Color = if (LocalDarkTheme.current) Color(0xFF17483A) else MahyayGreen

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
 * أحجام الخط: أكبر من افتراضي Material (ملاحظة صاحب المنتج 2026-12-26: الخط صغير)، لأن الحرف العربي
 * يبدو أصغر من اللاتيني في الحجم نفسه. تكبير الخط من إعدادات الجهاز يُضاف فوقها.
 */
private fun Typography.readable() = copy(
    titleLarge = titleLarge.copy(fontSize = 24.sp, lineHeight = 34.sp),
    titleMedium = titleMedium.copy(fontSize = 18.sp, lineHeight = 28.sp),
    titleSmall = titleSmall.copy(fontSize = 17.sp, lineHeight = 26.sp),
    bodyLarge = bodyLarge.copy(fontSize = 18.sp, lineHeight = 30.sp),
    bodyMedium = bodyMedium.copy(fontSize = 16.sp, lineHeight = 26.sp),
    bodySmall = bodySmall.copy(fontSize = 14.sp, lineHeight = 23.sp),
    labelLarge = labelLarge.copy(fontSize = 16.sp, lineHeight = 24.sp),
    labelMedium = labelMedium.copy(fontSize = 14.sp, lineHeight = 20.sp),
    labelSmall = labelSmall.copy(fontSize = 13.sp, lineHeight = 18.sp),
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
    val typography = Typography().readable().let { if (bundledFont) it.withFamily(arabicFamily()) else it }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl, LocalDarkTheme provides darkTheme) {
        MaterialTheme(
            colorScheme = if (darkTheme) DarkColors else LightColors,
            typography = typography,
            // زوايا التصميم: البطاقات 20، والحقول والقوائم 12، والنوافذ 24.
            shapes = androidx.compose.material3.Shapes(
                extraSmall = androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
                small = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                medium = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
                large = androidx.compose.foundation.shape.RoundedCornerShape(24.dp),
                extraLarge = androidx.compose.foundation.shape.RoundedCornerShape(28.dp),
            ),
            content = content,
        )
    }
}
