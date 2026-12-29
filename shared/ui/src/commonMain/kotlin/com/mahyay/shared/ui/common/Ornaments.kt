package com.mahyay.shared.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mahyay.core.model.Prayer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/*
 * زخارف خفيفة رُسمت لـ 2.0 من الصفر (نجمة ثمانية تقليدية): مسار واحد يُبنى مرة لكل حجم ويُرسم بخط رفيع،
 * فلا صور ولا حركة مستمرة ولا كلفة على التمرير.
 */

/** مسار نجمة ثمانية (مربعان متداخلان بزاوية ٤٥°) حول [c] بنصف قطر [r]. */
private fun Path.star8(c: Offset, r: Float) {
    for (k in 0..1) {
        val base = k * PI / 4
        for (i in 0..3) {
            val a = base + i * PI / 2
            val p = Offset(c.x + r * cos(a).toFloat(), c.y + r * sin(a).toFloat())
            if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
        }
        close()
    }
}

/** شبكة نجوم ثمانية خفيفة خلف المحتوى، تُبنى مرة واحدة لكل حجم. */
internal fun Modifier.starPattern(color: Color, cell: Dp = 44.dp, alpha: Float = 0.08f): Modifier = drawWithCache {
    val step = cell.toPx()
    val path = Path()
    var y = 0f
    var row = 0
    while (y < size.height + step) {
        var x = if (row % 2 == 0) 0f else step / 2
        while (x < size.width + step) { path.star8(Offset(x, y), step * 0.32f); x += step }
        y += step * 0.87f; row++
    }
    val stroke = Stroke(width = 1.dp.toPx())
    onDrawBehind { drawPath(path, color.copy(alpha = alpha), style = stroke) }
}

/** تدرّج بطاقة الصلاة القادمة بحسب وقتها: فجر، ضحى، عصر، غروب، ليل. كلها داكنة ليبقى النص الأبيض واضحاً. */
@Composable
internal fun prayerSky(prayer: Prayer?): Brush {
    val (top, bottom) = when (prayer) {
        Prayer.FAJR -> Color(0xFF0A3B33) to Color(0xFF12694A)
        Prayer.SUNRISE, Prayer.DHUHR -> Color(0xFF127050) to Color(0xFF0A4430)
        Prayer.ASR -> Color(0xFF0D5A3F) to Color(0xFF55601F)
        Prayer.MAGHRIB -> Color(0xFF0A4430) to Color(0xFF8A5E14)
        Prayer.ISHA -> Color(0xFF062219) to Color(0xFF0D4632)
        null -> Color(0xFF127050) to Color(0xFF0A4430)
    }
    return Brush.linearGradient(listOf(calm(top), calm(bottom)))
}

/** فاصل زخرفي صغير: خطان ونجمة ثمانية في الوسط. */
@Composable
internal fun OrnamentDivider(modifier: Modifier = Modifier, color: Color = MaterialTheme.colorScheme.tertiary) {
    Row(modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Canvas(Modifier.weight(1f).height(1.dp)) {
            drawLine(Brush.horizontalGradient(listOf(Color.Transparent, color.copy(alpha = 0.6f))), Offset(0f, 0f), Offset(size.width, 0f), 1.dp.toPx())
        }
        Canvas(Modifier.padding(horizontal = 8.dp).size(12.dp)) {
            drawPath(Path().apply { star8(Offset(size.width / 2, size.height / 2), size.minDimension / 2) }, color, style = Stroke(1.2.dp.toPx()))
        }
        Canvas(Modifier.weight(1f).height(1.dp)) {
            drawLine(Brush.horizontalGradient(listOf(color.copy(alpha = 0.6f), Color.Transparent)), Offset(0f, 0f), Offset(size.width, 0f), 1.dp.toPx())
        }
    }
}


/** ألوان بلاطات الأبواب الكبيرة: من ألوان مَحيّاي نفسها (الأخضر والذهبي) مع درجتين مساندتين. */
internal enum class TileTone(val top: Color, val bottom: Color) {
    GREEN(Color(0xFF127050), Color(0xFF073323)),
    NIGHT(Color(0xFF0F4A3D), Color(0xFF051F18)),
    GOLD(Color(0xFFC08A2E), Color(0xFF70490C)),
    TEAL(Color(0xFF4A9A5E), Color(0xFF1C5A34)),
}

/**
 * بلاطة باب كبيرة: تدرّج لوني، ونقش النجمة الثمانية خفيفاً، ورمز في مربع شفاف، ثم العنوان وسطر يشرحه.
 * للأبواب الرئيسة في القرآن والأذكار؛ الصفوف العادية تبقى بطاقات فاتحة.
 */
@Composable
internal fun FeatureTile(
    icon: org.jetbrains.compose.resources.DrawableResource,
    title: String,
    body: String,
    tone: TileTone,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    androidx.compose.material3.Surface(
        onClick = onClick,
        shape = androidx.compose.foundation.shape.RoundedCornerShape(22.dp),
        color = Color.Transparent,
        modifier = modifier.heightIn(min = 150.dp),
    ) {
        androidx.compose.foundation.layout.Box(
            Modifier.background(Brush.linearGradient(listOf(calm(tone.top), calm(tone.bottom)))).starPattern(Color.White, cell = 36.dp, alpha = 0.10f),
        ) {
            androidx.compose.foundation.layout.Column(
                Modifier.padding(16.dp),
                verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp),
            ) {
                androidx.compose.foundation.layout.Box(
                    Modifier.size(46.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = 0.16f)),
                    contentAlignment = androidx.compose.ui.Alignment.Center,
                ) {
                    androidx.compose.material3.Icon(org.jetbrains.compose.resources.painterResource(icon), null, tint = Color.White, modifier = Modifier.size(24.dp))
                }
                androidx.compose.foundation.layout.Spacer(Modifier.height(4.dp))
                androidx.compose.material3.Text(title, color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
                androidx.compose.material3.Text(body, color = Color.White.copy(alpha = 0.82f), style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
