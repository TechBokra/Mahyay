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

/*
 * ألوان الشعار نفسه (docs/brand): زمرّدي غامق للمئذنة، وذهب الهلال، وأخضر الورقة. لا ألوان من خارجه.
 * الداكن أخضر مَحيّاي كما عرفه الناس في التطبيق المنشور، والذهب فيه للعناوين والأزرار.
 */
internal val MahyayGreen = Color(0xFF0B4F38)
internal val MahyayGold = Color(0xFFA87422)
internal val MahyayGoldLight = Color(0xFFF2C24B)
private val MahyayMist = Color(0xFFF5F8F5)

private val LightColors = lightColorScheme(
    primary = MahyayGreen,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDDEFE4),
    onPrimaryContainer = Color(0xFF06301F),
    secondary = Color(0xFF8A5E14),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFBF0D3),
    onSecondaryContainer = Color(0xFF46300A),
    tertiary = MahyayGold,
    background = MahyayMist,
    onBackground = Color(0xFF13241C),
    surface = MahyayMist,
    onSurface = Color(0xFF13241C),
    surfaceVariant = Color(0xFFE4EEE7),
    onSurfaceVariant = Color(0xFF4C5E55),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color.White,
    surfaceContainerHigh = Color(0xFFEDF5EF),
    // Card في Material 3 يأخذ لونه من surfaceContainerHighest: البطاقات بيضاء على الأخضر الفاتح جداً.
    surfaceContainerHighest = Color.White,
    outline = Color(0xFFC4D4CA),
    outlineVariant = Color(0xFFDCE6DF),
)

private val DarkColors = darkColorScheme(
    primary = MahyayGoldLight,
    onPrimary = Color(0xFF2B1F00),
    primaryContainer = Color(0xFF2A6450),
    onPrimaryContainer = Color(0xFFFBE7B0),
    secondary = Color(0xFFF0CE78),
    onSecondary = Color(0xFF2B1F00),
    secondaryContainer = Color(0xFF55501F),
    onSecondaryContainer = Color(0xFFF7E3AC),
    tertiary = MahyayGoldLight,
    background = Color(0xFF123D30),
    onBackground = Color(0xFFF1F6F2),
    surface = Color(0xFF123D30),
    onSurface = Color(0xFFF1F6F2),
    surfaceVariant = Color(0xFF285A4A),
    onSurfaceVariant = Color(0xFFBFD3C8),
    surfaceContainerLowest = Color(0xFF0E3328),
    surfaceContainerLow = Color(0xFF194B3C),
    surfaceContainer = Color(0xFF194B3C),
    surfaceContainerHigh = Color(0xFF205545),
    surfaceContainerHighest = Color(0xFF194B3C),
    outline = Color(0xFF4A7D6B),
    outlineVariant = Color(0xFF2C6150),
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
internal fun heroColor(): Color = if (LocalDarkTheme.current) Color(0xFF0A2C21) else MahyayGreen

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
