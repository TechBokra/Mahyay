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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.layout.layoutId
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
        BoxWithConstraints(Modifier.weight(1f).fillMaxWidth().padding(vertical = 4.dp), contentAlignment = Alignment.Center) {
            val density = LocalDensity.current
            // الصفحة بنسبة صفحة المصحف المطبوع (العرض نحو 0.66 من الارتفاع)، فلا تتمدد الأسطر على شاشة عريضة.
            val pageWidth = minOf(maxWidth, maxHeight * 0.66f, 620.dp)
            val lineHeight = maxHeight / MadaniLayout.LINES
            // حجم أساسي كبير؛ التخطيط يصغّر الصفحة كلها بنسبة واحدة حتى يتسع أطول سطر كامل.
            val size = with(density) { (lineHeight * 0.62f).toSp() }
            val style = TextStyle(fontFamily = dkFont, fontSize = size, color = onSurface, textAlign = TextAlign.Center)
            MadaniLines(
                lineCount = lines.size,
                lineHeight = with(density) { lineHeight.roundToPx() },
                centered = lines.map { it !is MadaniLayout.Line.Words || it.centered },
                gap = with(density) { (size.value * 0.25f).dp.roundToPx() },
                modifier = Modifier.width(pageWidth).fillMaxHeight(),
            ) {
                lines.forEachIndexed { i, line ->
                    when (line) {
                        is MadaniLayout.Line.SurahName -> Surface(
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, accent),
                            modifier = Modifier.layoutId(Slot(i, block = true)).clickable(role = Role.Button) { onSurah(line.surah) },
                        ) {
                            Text(names.getOrElse(line.surah - 1) { "" }, style = MaterialTheme.typography.titleMedium, color = accent, textAlign = TextAlign.Center, modifier = Modifier.padding(vertical = 2.dp))
                        }
                        MadaniLayout.Line.Basmala -> Text(basmala, style = style, maxLines = 1, softWrap = false, modifier = Modifier.layoutId(Slot(i, block = false)))
                        is MadaniLayout.Line.Words -> tokens[i].forEach { t ->
                            val mod = Modifier.layoutId(Slot(i, block = false)).clickable(role = Role.Button) { onAyah(t.ayah) }
                            when (t) {
                                is MadaniLayout.Token.Word -> Text(
                                    t.text,
                                    style = if (t.text.any { it in MISSING_IN_DK }) style.copy(fontFamily = fallbackFont) else style,
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = mod,
                                )
                                is MadaniLayout.Token.End -> Text(
                                    "\u06DD" + arabicDigits(t.ayah.ayah),
                                    style = style.copy(color = if (t.ayah in marked) markedColor else accent),
                                    maxLines = 1,
                                    softWrap = false,
                                    modifier = mod,
                                )
                            }
                        }
                    }
                }
            }
        }
        Text(arabicDigits(page), style = MaterialTheme.typography.labelLarge)
    }
}

private data class Slot(val line: Int, val block: Boolean)

/**
 * أسطر الصفحة كلها في تخطيط واحد: تُقاس الكلمات بحجم أساسي، ثم يُحسب تصغير واحد للصفحة كلها بحيث يتسع أطول سطر
 * كامل (كلماته وأدنى فراغ بينها)، فتتساوى الكلمات حجماً في كل الأسطر كما في المطبوع. بعدها يُوزَّع ما بقي من عرض كل سطر
 * كامل بين كلماته، وتُتوسَّط الأسطر الوسطى وعناوين السور والبسملة. لا تنتقل كلمة من سطرها أبداً.
 */
@Composable
private fun MadaniLines(
    lineCount: Int,
    lineHeight: Int,
    centered: List<Boolean>,
    gap: Int,
    modifier: Modifier,
    content: @Composable () -> Unit,
) {
    Layout(content, modifier) { measurables, constraints ->
        val width = constraints.maxWidth
        val slots = measurables.map { it.layoutId as Slot }
        val placeables = measurables.mapIndexed { i, m ->
            if (slots[i].block) m.measure(Constraints(maxWidth = (width * 0.8f).toInt())) else m.measure(Constraints())
        }
        val byLine = (0 until lineCount).map { line -> placeables.indices.filter { slots[it].line == line && !slots[it].block } }
        val natural = byLine.map { idx -> idx.sumOf { placeables[it].width } + gap * (idx.size - 1).coerceAtLeast(0) }
        val tallest = placeables.indices.filter { !slots[it].block }.maxOfOrNull { placeables[it].height } ?: 1
        val widest = natural.filterIndexed { i, _ -> !centered[i] }.maxOrNull() ?: natural.maxOrNull() ?: 1
        // تصغير واحد للصفحة: أطول سطر كامل يملأ العرض، ولا يتجاوز ارتفاع الكلمة ارتفاع السطر.
        val scale = minOf(width.toFloat() / widest.coerceAtLeast(1), lineHeight * 0.95f / tallest, 1f)
        val height = constraints.maxHeight
        val top = ((height - lineHeight * lineCount) / 2).coerceAtLeast(0)
        val rtl = layoutDirection == androidx.compose.ui.unit.LayoutDirection.Rtl
        layout(width, height) {
            placeables.forEachIndexed { i, p ->
                if (slots[i].block) p.place((width - p.width) / 2, top + slots[i].line * lineHeight + (lineHeight - p.height) / 2)
            }
            byLine.forEachIndexed { line, idx ->
                if (idx.isEmpty()) return@forEachIndexed
                val words = idx.sumOf { placeables[it].width } * scale
                val spacing = if (centered[line] || idx.size < 2) gap * scale else (width - words) / (idx.size - 1)
                var x = if (centered[line] || idx.size < 2) (width - words - spacing * (idx.size - 1)) / 2f else 0f
                idx.forEach { k ->
                    val p = placeables[k]
                    val w = p.width * scale
                    val left = if (rtl) width - x - w else x
                    val y = top + line * lineHeight + ((lineHeight - p.height * scale) / 2).toInt()
                    p.placeWithLayer(left.toInt(), y) {
                        scaleX = scale
                        scaleY = scale
                        transformOrigin = TransformOrigin(0f, 0f)
                    }
                    x += w + spacing
                }
            }
        }
    }
}
