package com.mahyay.shared.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.border
import androidx.compose.foundation.background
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
import com.mahyay.shared.ui.res.hizb_three_quarters
import com.mahyay.shared.ui.res.hizb_half
import com.mahyay.shared.ui.res.hizb_quarter
import com.mahyay.shared.ui.res.hizb_start
import com.mahyay.shared.ui.res.mushaf_juz_word
import com.mahyay.shared.ui.res.mushaf_juz
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.draw.drawBehind
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.unit.Constraints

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
    selected: AyahRef? = null,
    bookmarked: Boolean = false,
    onToggleBookmark: () -> Unit = {},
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

    val gold = MaterialTheme.colorScheme.tertiary
    val pageColor = MaterialTheme.colorScheme.surface
    // إطار الصفحة: خط خارجي، وشريط مزخرف بنجمة مَحيّاي الثمانية، وخط ذهبي داخلي.
    Box(
        Modifier.fillMaxSize().padding(horizontal = 6.dp, vertical = 4.dp)
            .border(2.dp, accent, RoundedCornerShape(6.dp)).padding(3.dp)
            .background(gold.copy(alpha = 0.10f), RoundedCornerShape(4.dp))
            .starPattern(gold, cell = 13.dp, alpha = 0.55f).padding(7.dp)
            .border(1.5.dp, gold, RoundedCornerShape(3.dp))
            .background(pageColor).padding(horizontal = 6.dp, vertical = 6.dp),
    ) {
    Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
        val hizbLabel = hizbMarkOnPage(page)
        Row(Modifier.widthIn(max = 560.dp).fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            PagePill(stringResource(Res.string.mushaf_juz, QuranIndex.juz(firstAyah)))
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Ribbon(bookmarked, onToggleBookmark)
            }
            PagePill(names.getOrElse(firstAyah.surah - 1) { "" })
        }
        if (hizbLabel != null) {
            Text(hizbLabel, style = MaterialTheme.typography.labelSmall, color = gold, modifier = Modifier.padding(top = 2.dp))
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
                band = accent.copy(alpha = 0.18f),
                modifier = Modifier.width(pageWidth).fillMaxHeight(),
            ) {
                lines.forEachIndexed { i, line ->
                    when (line) {
                        is MadaniLayout.Line.SurahName -> Surface(
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, accent),
                            modifier = Modifier.layoutId(Slot(i, block = true)).clickable(role = Role.Button) { onSurah(line.surah) },
                        ) {
                            Text(names.getOrElse(line.surah - 1) { "" }, style = MaterialTheme.typography.titleMedium, color = accent, textAlign = TextAlign.Center, maxLines = 1, softWrap = false, modifier = Modifier.padding(horizontal = 12.dp, vertical = 2.dp))
                        }
                        MadaniLayout.Line.Basmala -> Text(basmala, style = style, maxLines = 1, softWrap = false, modifier = Modifier.layoutId(Slot(i, block = false)))
                        is MadaniLayout.Line.Words -> tokens[i].forEach { t ->
                            val mod = Modifier.layoutId(Slot(i, block = false, lit = t.ayah == selected)).clickable(role = Role.Button) { onAyah(t.ayah) }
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
        PagePill(arabicDigits(page))
    }
    }
}

/** شارة رأس الصفحة وأسفلها: إطار بيضاوي بخطين، أخضر خارجي وذهبي داخلي. */
@Composable
private fun PagePill(text: String) {
    Surface(
        shape = RoundedCornerShape(50),
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Box(Modifier.padding(2.dp).border(1.dp, MaterialTheme.colorScheme.tertiary, RoundedCornerShape(50)).padding(horizontal = 14.dp, vertical = 3.dp)) {
            Text(text, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, maxLines = 1)
        }
    }
}

/** شريط العلامة أعلى الصفحة: ممتلئ إن كانت الصفحة موضع الوقوف، وفارغ الحواف إن لم تكن. لمسة تضع العلامة أو ترفعها. */
@Composable
private fun Ribbon(on: Boolean, onClick: () -> Unit) {
    val color = MaterialTheme.colorScheme.tertiary
    androidx.compose.foundation.Canvas(Modifier.size(width = 26.dp, height = 34.dp).clickable(role = Role.Button, onClick = onClick)) {
        val w = size.width; val h = size.height
        val path = androidx.compose.ui.graphics.Path().apply {
            moveTo(0f, 0f); lineTo(w, 0f); lineTo(w, h); lineTo(w / 2, h * 0.74f); lineTo(0f, h); close()
        }
        if (on) drawPath(path, color) else drawPath(path, color, style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.dp.toPx()))
    }
}

/** اسم موضع الحزب إن بدأ ربعٌ في هذه الصفحة: «بداية الحزب ٣» أو «ربع الحزب ٣»... */
@Composable
private fun hizbMarkOnPage(page: Int): String? {
    val q = remember(page) {
        val range = QuranIndex.pageRange(page)
        val startQ = QuranIndex.hizbQuarter(range.first)
        val prevQ = if (page == 1) 0 else QuranIndex.hizbQuarter(QuranIndex.pageRange(page - 1).last)
        val endQ = QuranIndex.hizbQuarter(range.last)
        when {
            startQ != prevQ -> startQ
            endQ != startQ -> endQ
            else -> null
        }
    } ?: return null
    val hizb = arabicDigits((q - 1) / 4 + 1)
    return when ((q - 1) % 4) {
        0 -> stringResource(Res.string.hizb_start, hizb)
        1 -> stringResource(Res.string.hizb_quarter, hizb)
        2 -> stringResource(Res.string.hizb_half, hizb)
        else -> stringResource(Res.string.hizb_three_quarters, hizb)
    }
}

/** [lit]: من الآية المظللة. */
private data class Slot(val line: Int, val block: Boolean, val lit: Boolean = false)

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
    band: androidx.compose.ui.graphics.Color,
    modifier: Modifier,
    content: @Composable () -> Unit,
) {
    // تظليل الآية شريط متصل بارتفاع السطر كله، يغطي ما بين كلماتها، ولا يمسّ الآية المجاورة في السطر نفسه.
    var bands by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(emptyList<androidx.compose.ui.geometry.Rect>()) }
    val drawn = modifier.drawBehind {
        val r = androidx.compose.ui.geometry.CornerRadius(6.dp.toPx())
        bands.forEach { drawRoundRect(band, it.topLeft, it.size, r) }
    }
    Layout(content, drawn) { measurables, constraints ->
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
            val lit = mutableListOf<androidx.compose.ui.geometry.Rect>()
            byLine.forEachIndexed { line, idx ->
                if (idx.isEmpty()) return@forEachIndexed
                var from = Float.NaN
                var to = 0f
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
                    if (slots[k].lit) {
                        // نصف الفراغ من كل جانب، وعند طرف السطر الكامل حتى حافته.
                        if (from.isNaN()) from = if (k == idx.first()) (if (centered[line]) x - spacing / 2 else 0f) else x - spacing / 2
                        to = if (k == idx.last()) (if (centered[line]) x + w + spacing / 2 else width.toFloat()) else x + w + spacing / 2
                    }
                    x += w + spacing
                }
                if (!from.isNaN()) {
                    val y = (top + line * lineHeight).toFloat()
                    lit += androidx.compose.ui.geometry.Rect(if (rtl) width - to else from, y, if (rtl) width - from else to, y + lineHeight)
                }
            }
            if (lit != bands) bands = lit
        }
    }
}
