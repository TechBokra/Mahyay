package com.mahyay.shared.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mahyay.core.domain.QiblaCalculator
import com.mahyay.shared.ui.res.Res
import com.mahyay.shared.ui.res.back
import com.mahyay.shared.ui.res.qibla_aligned
import com.mahyay.shared.ui.res.qibla_calibrate
import com.mahyay.shared.ui.res.qibla_degrees
import com.mahyay.shared.ui.res.qibla_no_location
import com.mahyay.shared.ui.res.qibla_no_sensor
import com.mahyay.shared.ui.res.qibla_title
import com.mahyay.shared.ui.res.qibla_turn_left
import com.mahyay.shared.ui.res.qibla_turn_right
import com.mahyay.shared.ui.res.qibla_web_no_compass
import com.mahyay.shared.ui.res.qibla_enable_compass
import com.mahyay.shared.ui.res.qibla_web_approximate
import org.jetbrains.compose.resources.stringResource
import kotlin.math.abs
import kotlin.math.roundToInt

/** القبلة بأربع حالات: بلا موقع، بلا بوصلة، يحتاج معايرة، مضبوطة. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QiblaScreen(platform: MahyayPlatform, onBack: () -> Unit, modifier: Modifier = Modifier) {
    val location = platform.location
    val compass = platform.rememberCompass()

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(Res.string.qibla_title), modifier = Modifier.semantics { heading() }) },
                navigationIcon = { TextButton(onClick = onBack) { Text(stringResource(Res.string.back)) } },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            if (location == null) {
                Text(stringResource(Res.string.qibla_no_location), style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
                return@Column
            }
            val qibla = QiblaCalculator.direction(location)
            Text(stringResource(Res.string.qibla_degrees, qibla.roundToInt()), style = MaterialTheme.typography.titleMedium)
            when (compass) {
                CompassState.Unavailable ->
                    Text(stringResource(if (platform.isWeb) Res.string.qibla_web_no_compass else Res.string.qibla_no_sensor), style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
                CompassState.NeedsCalibration ->
                    Text(stringResource(Res.string.qibla_calibrate), style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center)
                is CompassState.NeedsPermission ->
                    Button(onClick = compass.request) { Text(stringResource(Res.string.qibla_enable_compass)) }
                is CompassState.Heading -> {
                    val relative = QiblaCalculator.relativeBearing(qibla, compass.trueDegrees).toFloat()
                    // بوصلة المتصفح بلا تصحيح الانحراف المغناطيسي، فهامش التطابق أوسع.
                    val aligned = abs(relative) <= (if (compass.approximate) 6f else 3f)
                    val deg = abs(relative).roundToInt()
                    val hint = when {
                        aligned -> stringResource(Res.string.qibla_aligned)
                        relative > 0 -> stringResource(Res.string.qibla_turn_right, deg)
                        else -> stringResource(Res.string.qibla_turn_left, deg)
                    }
                    QiblaArrow(relative, aligned, hint)
                    Text(hint, style = MaterialTheme.typography.bodyLarge)
                    if (compass.approximate) {
                        Text(
                            stringResource(Res.string.qibla_web_approximate),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}

/** سهم بسيط أصلي (بلا صورة الكعبة): يدور بفرق الزاوية بين القبلة واتجاه الجهاز. */
@Composable
private fun QiblaArrow(relativeDegrees: Float, aligned: Boolean, description: String) {
    val color = if (aligned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
    val ring = MaterialTheme.colorScheme.outline
    Canvas(
        Modifier
            .size(240.dp)
            .semantics { contentDescription = description },
    ) {
        val r = size.minDimension / 2
        drawCircle(ring, radius = r - 4.dp.toPx(), style = Stroke(width = 2.dp.toPx()))
        rotate(relativeDegrees) {
            val c = center
            val path = Path().apply {
                moveTo(c.x, c.y - r * 0.8f)
                lineTo(c.x - r * 0.18f, c.y)
                lineTo(c.x + r * 0.18f, c.y)
                close()
            }
            drawPath(path, color)
            drawLine(color, Offset(c.x, c.y), Offset(c.x, c.y + r * 0.5f), strokeWidth = 6.dp.toPx())
        }
    }
}
