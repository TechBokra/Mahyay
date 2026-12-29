package com.mahyay.shared.ui

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.mahyay.core.domain.kids.Palm
import com.mahyay.core.domain.palm.PalmDay
import androidx.compose.ui.graphics.drawscope.clipRect
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** ترتيب إنبات السعف: من الجانبين إلى الوسط، لتبدو النخلة متوازنة في كل عدد. */
private fun grow(n: Int): List<Int> = (1 until n - 1).toList().let { mid -> mid.indices.map { i -> if (i % 2 == 0) mid[i / 2] else mid[mid.size - 1 - i / 2] } } + listOf(0, n - 1)

/** نخلة مرسومة: سعفة خضراء لكل عمل، وما لم يُعمل خط خفيف، وعذوق ذهبية حين تُثمر. */
@Composable
internal fun PalmView(palm: Palm, modifier: Modifier = Modifier, future: Boolean = false) =
    PalmDrawing(palm.fronds, Palm.FRONDS, PalmDay.PRAYERS, palm.fruitful, modifier, future)

/** نخلة البالغين: الجذع يعلو بالصلوات الخمس، والسعف لأول الوقت والأهداف. */
@Composable
internal fun PalmView(palm: PalmDay, modifier: Modifier = Modifier, future: Boolean = false) =
    PalmDrawing(palm.fronds, palm.slots, palm.prayers, palm.fruitful, modifier, future)

@Composable
private fun PalmDrawing(fronds: Int, slots: Int, trunkParts: Int, fruitful: Boolean, modifier: Modifier, future: Boolean) {
    val dark = LocalDarkTheme.current
    val leaf = if (dark) Color(0xFF8CCB9B) else Color(0xFF1F8A55)
    val leafDeep = if (dark) Color(0xFF6BB383) else Color(0xFF0B5F3C)
    val ghost = (if (dark) Color(0xFFCFDDD5) else Color(0xFF4C5E55)).copy(alpha = if (future) 0.18f else 0.38f)
    val trunk = (if (dark) Color(0xFFC79A62) else Color(0xFF8A6236)).copy(alpha = if (future) 0.35f else 1f)
    val trunkMark = if (dark) Color(0xFF8F6A3C) else Color(0xFF6A4825)
    val ground = if (dark) Color(0xFF5B7F6F) else Color(0xFFD9C79A)
    Canvas(modifier) {
        val h = size.height
        val w = minOf(size.width, h * 1.15f)
        val cx = size.width / 2
        val crown = Offset(cx + w * 0.02f, h * 0.42f)
        drawOval(ground.copy(alpha = 0.45f), Offset(cx - w * 0.30f, h * 0.91f), Size(w * 0.60f, h * 0.09f))
        val trunkPath = Path().apply {
                moveTo(cx - w * 0.055f, h * 0.955f)
                quadraticTo(cx - w * 0.02f, h * 0.68f, crown.x - w * 0.026f, crown.y)
                lineTo(crown.x + w * 0.026f, crown.y)
                quadraticTo(cx + w * 0.03f, h * 0.68f, cx + w * 0.055f, h * 0.955f)
                close()
            }
        val foot = h * 0.955f
        val part = (foot - crown.y) / PalmDay.PRAYERS
        val risen = foot - part * trunkParts
        if (trunkParts < PalmDay.PRAYERS) drawPath(trunkPath, trunk.copy(alpha = trunk.alpha * 0.28f))
        clipRect(top = risen, bottom = foot + 1f) {
            drawPath(trunkPath, trunk)
            // عقدة بين كل صلاة وأختها، لا تُرسم في النخلة الصغيرة.
            if (h > 160f) for (i in 1 until trunkParts) {
                val y = foot - part * i
                drawLine(trunkMark, Offset(cx - w * 0.05f, y + w * 0.012f), Offset(cx + w * 0.05f, y - w * 0.006f), strokeWidth = w * 0.010f, cap = StrokeCap.Round)
            }
        }
        val lit = grow(slots).take(fronds).toSet()
        (0 until slots).filter { it !in lit }.forEach { frond(crown, it, slots, w * 0.40f, ghost, null) }
        if (fruitful) fruit(crown, w)
        (0 until slots).filter { it in lit }.forEach { frond(crown, it, slots, w * 0.44f, if (it % 2 == 0) leaf else leafDeep, leafDeep) }
    }
}

private fun DrawScope.frond(c: Offset, i: Int, n: Int, len: Float, color: Color, rib: Color?) {
    val a = (22.0 - i * 224.0 / (n - 1)) * PI / 180.0 // من اليمين المتدلي إلى اليسار المتدلي مروراً بالأعلى
    val dir = Offset(cos(a).toFloat(), sin(a).toFloat())
    val droop = len * 0.34f * kotlin.math.abs(dir.x)
    val tip = Offset(c.x + dir.x * len, c.y + dir.y * len * 0.86f + droop)
    val mid = Offset(c.x + dir.x * len * 0.55f, c.y + dir.y * len * 0.62f - len * 0.12f)
    val side = Offset(-dir.y, dir.x)
    val t = len * 0.17f
    val shape = Path().apply {
        moveTo(c.x, c.y)
        quadraticTo(mid.x + side.x * t, mid.y + side.y * t, tip.x, tip.y)
        quadraticTo(mid.x - side.x * t, mid.y - side.y * t, c.x, c.y)
        close()
    }
    if (rib == null) drawPath(shape, color, style = Stroke(maxOf(1f, len * 0.018f)))
    else {
        drawPath(shape, color)
        drawPath(Path().apply { moveTo(c.x, c.y); quadraticTo(mid.x, mid.y, tip.x, tip.y) }, Color.White.copy(alpha = 0.35f), style = Stroke(maxOf(1f, len * 0.016f), cap = StrokeCap.Round))
    }
}

/** عذوق التمر تحت التاج. */
private fun DrawScope.fruit(c: Offset, w: Float) {
    val gold = Color(0xFFE0A02E)
    val deep = Color(0xFFB9761A)
    listOf(-1f, 1f).forEach { side ->
        val r = w * 0.021f
        val base = Offset(c.x + side * w * 0.085f, c.y + w * 0.075f)
        drawLine(deep, c, base, strokeWidth = w * 0.010f, cap = StrokeCap.Round)
        for (row in 0..3) for (col in 0..(2 - row / 2)) {
            val x = base.x + (col - (2 - row / 2) / 2f) * r * 1.7f
            drawCircle(if ((row + col) % 2 == 0) gold else deep, r, Offset(x, base.y + row * r * 1.6f))
        }
    }
}
