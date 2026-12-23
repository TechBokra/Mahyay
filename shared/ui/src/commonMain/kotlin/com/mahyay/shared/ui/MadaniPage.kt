package com.mahyay.shared.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mahyay.core.content.AyahRef
import com.mahyay.core.content.MadaniLayout
import com.mahyay.core.content.QuranIndex
import com.mahyay.core.content.QuranText
import com.mahyay.shared.ui.res.Res
import com.mahyay.shared.ui.res.mushaf_juz_word
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import org.jetbrains.compose.resources.stringResource

/** علامتان لا يحملهما خط Digital Khatt V1 (الإمالة في 11:41 والإشمام في 12:11): كلمتاهما تُرسمان بخط Amiri Quran. */
private val MISSING_IN_DK = setOf('\u06EA', '\u06EB')

/**
 * صفحة المصحف المدني كما في المطبوع: 15 سطراً، بداية كل سطر ونهايته من بيانات QUL، والنص نص Tanzil حرفياً.
 * الأسطر الكاملة تُوزَّع كلماتها على عرض السطر، والأسطر الوسطى (آخر السورة وصفحتا الفاتحة والبقرة) تُتوسَّط.
 */
@Composable
internal fun MadaniPage(
    layout: MadaniLayout,
    text: QuranText,
    page: Int,
    names: List<String>,
    dkFont: FontFamily,
    fallbackFont: FontFamily,
    marked: Set<AyahRef>,
    onSurah: (Int) -> Unit,
    onAyah: (AyahRef) -> Unit,
) {
    val lines = remember(page) { layout.page(page) }
    val tokens = remember(page) {
        lines.map { if (it is MadaniLayout.Line.Words) MadaniLayout.tokens(text, it) else emptyList() }
    }
    val firstAyah = tokens.firstOrNull { it.isNotEmpty() }?.first()?.ayah ?: AyahRef(1, 1)
    val basmala = remember { MadaniLayout.ayahWords(text, AyahRef(1, 1)).joinToString(" ") }
    val onSurface = MaterialTheme.colorScheme.onSurface
    val accent = MaterialTheme.colorScheme.primary
    val markedColor = MaterialTheme.colorScheme.tertiary

    Column(Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Row(Modifier.widthIn(max = 560.dp).fillMaxWidth().padding(horizontal = 8.dp)) {
            Text(names.getOrElse(firstAyah.surah - 1) { "" }, style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
            Text(stringResource(Res.string.mushaf_juz_word) + " " + arabicDigits(QuranIndex.juz(firstAyah)), style = MaterialTheme.typography.labelMedium)
        }
        BoxWithConstraints(Modifier.weight(1f).widthIn(max = 560.dp).fillMaxWidth().padding(vertical = 4.dp)) {
            val density = LocalDensity.current
            // حجم الخط من الأصغر بين ارتفاع السطر وعرضه (السطر الكامل نحو 22 «em» بهذا الخط).
            val lineHeight = maxHeight / MadaniLayout.LINES // الصفحتان الأوليان 8 أسطر بالحجم نفسه، متوسطة
            val size = with(density) { minOf(lineHeight * 0.48f, maxWidth / 22f).toSp() }
            val style = TextStyle(fontFamily = dkFont, fontSize = size, color = onSurface, textAlign = TextAlign.Center)
            Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
                lines.forEachIndexed { i, line ->
                    Box(Modifier.height(lineHeight).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        when (line) {
                            is MadaniLayout.Line.SurahName -> Surface(
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, accent),
                                modifier = Modifier.fillMaxWidth(0.8f).clickable(role = Role.Button) { onSurah(line.surah) },
                            ) {
                                Text(names.getOrElse(line.surah - 1) { "" }, style = MaterialTheme.typography.titleMedium, color = accent, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 2.dp))
                            }
                            MadaniLayout.Line.Basmala -> Text(basmala, style = style)
                            is MadaniLayout.Line.Words -> JustifiedLine(centered = line.centered, gap = with(density) { (size.value * 0.3f).dp.roundToPx() }) {
                                tokens[i].forEach { t ->
                                    val click = Modifier.clickable(role = Role.Button) { onAyah(t.ayah) }
                                    when (t) {
                                        is MadaniLayout.Token.Word -> Text(
                                            t.text,
                                            style = if (t.text.any { it in MISSING_IN_DK }) style.copy(fontFamily = fallbackFont) else style,
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = click,
                                        )
                                        is MadaniLayout.Token.End -> Text(
                                            "\u06DD" + arabicDigits(t.ayah.ayah),
                                            style = style.copy(color = if (t.ayah in marked) markedColor else accent),
                                            maxLines = 1,
                                            softWrap = false,
                                            modifier = click,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        Text(arabicDigits(page), style = MaterialTheme.typography.labelLarge)
    }
}

/**
 * سطر مصحف: الكلمات بعرضها الطبيعي، والفراغ الزائد يُوزَّع بينها بالتساوي (أو تُتوسَّط بفراغ [gap] في الأسطر الوسطى).
 * إن زاد عرض الكلمات على السطر يُصغَّر السطر كله بالنسبة نفسها، فلا تنقطع كلمة ولا تنتقل.
 */
@Composable
private fun JustifiedLine(centered: Boolean, gap: Int, content: @Composable () -> Unit) {
    Layout(content, Modifier.fillMaxWidth()) { measurables, constraints ->
        val loose = Constraints()
        val placeables = measurables.map { it.measure(loose) }
        val width = constraints.maxWidth
        val words = placeables.sumOf { it.width }
        val minGaps = gap * (placeables.size - 1).coerceAtLeast(0)
        val scale = if (words + minGaps > width && words + minGaps > 0) width.toFloat() / (words + minGaps) else 1f
        val height = placeables.maxOfOrNull { it.height } ?: 0
        layout(width, height) {
            val spacing: Float = when {
                scale < 1f -> gap * scale
                centered || placeables.size < 2 -> gap.toFloat()
                else -> (width - words).toFloat() / (placeables.size - 1)
            }
            val used = placeables.sumOf { it.width } * scale + spacing * (placeables.size - 1).coerceAtLeast(0)
            var x = if (centered || placeables.size < 2) (width - used) / 2f else 0f
            placeables.forEach { p ->
                // موضع مطلق: من اليمين في RTL، وأصل التصغير حافة الكلمة اليسرى.
                val w = p.width * scale
                val left = if (layoutDirection == androidx.compose.ui.unit.LayoutDirection.Rtl) width - x - w else x
                p.placeWithLayer(left.toInt(), (height - p.height) / 2) {
                    scaleX = scale
                    scaleY = scale
                    transformOrigin = TransformOrigin(0f, 0.5f)
                }
                x += p.width * scale + spacing
            }
        }
    }
}
