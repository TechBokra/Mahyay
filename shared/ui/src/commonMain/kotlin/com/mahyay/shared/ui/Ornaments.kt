package com.mahyay.shared.ui

import androidx.compose.foundation.Canvas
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
internal fun prayerSky(prayer: Prayer?): Brush {
    val (top, bottom) = when (prayer) {
        Prayer.FAJR -> Color(0xFF1D3557) to Color(0xFF1E5B4A)
        Prayer.SUNRISE, Prayer.DHUHR -> Color(0xFF1E6B54) to Color(0xFF14513F)
        Prayer.ASR -> Color(0xFF1E5B4A) to Color(0xFF4F5426)
        Prayer.MAGHRIB -> Color(0xFF3A2E55) to Color(0xFF7A4434)
        Prayer.ISHA -> Color(0xFF0F2433) to Color(0xFF173B33)
        null -> Color(0xFF1E6B54) to Color(0xFF14513F)
    }
    return Brush.linearGradient(listOf(top, bottom))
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

