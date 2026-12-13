package com.mahyay.app.ui.qibla

import android.content.Context
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.mahyay.app.R
import com.mahyay.app.adhan.AdhanStore
import com.mahyay.core.domain.QiblaCalculator
import com.mahyay.core.model.GeoPoint
import kotlin.math.roundToInt

/**
 * القبلة بأربع حالات: بلا موقع، بلا حساس، يحتاج معايرة، مضبوطة.
 * في حالة المعايرة لا يُعرض سهم قد يكون خاطئاً.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QiblaScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val store = remember { AdhanStore(context) }
    val location = store.location
    val sensorManager = remember { context.getSystemService(Context.SENSOR_SERVICE) as SensorManager }
    val rotation = remember { sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR) }

    var headingTrue by remember { mutableFloatStateOf(0f) }
    var accuracy by remember { mutableIntStateOf(SensorManager.SENSOR_STATUS_UNRELIABLE) }

    if (location != null && rotation != null) {
        val declination = remember(location) {
            GeomagneticField(location.latitude.toFloat(), location.longitude.toFloat(), 0f, System.currentTimeMillis()).declination
        }
        DisposableEffect(rotation) {
            val matrix = FloatArray(9)
            val orientation = FloatArray(3)
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    SensorManager.getRotationMatrixFromVector(matrix, event.values)
                    SensorManager.getOrientation(matrix, orientation)
                    val magnetic = Math.toDegrees(orientation[0].toDouble()).toFloat()
                    headingTrue = ((magnetic + declination) + 360f) % 360f
                    // بعض الأجهزة لا تستدعي onAccuracyChanged لهذا الحساس؛ نقرأ الدقة من الحدث أيضاً.
                    accuracy = event.accuracy
                }

                override fun onAccuracyChanged(sensor: Sensor, newAccuracy: Int) {
                    accuracy = newAccuracy
                }
            }
            sensorManager.registerListener(listener, rotation, SensorManager.SENSOR_DELAY_UI)
            onDispose { sensorManager.unregisterListener(listener) }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(R.string.qibla_title), modifier = Modifier.semantics { heading() }) },
                navigationIcon = { TextButton(onClick = onBack) { Text(stringResource(R.string.back)) } },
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
            when {
                location == null -> Text(stringResource(R.string.qibla_no_location), style = MaterialTheme.typography.bodyLarge)
                else -> {
                    val qibla = QiblaCalculator.direction(GeoPoint(location.latitude, location.longitude))
                    Text(
                        stringResource(R.string.qibla_degrees, qibla.roundToInt()),
                        style = MaterialTheme.typography.titleMedium,
                    )
                    when {
                        rotation == null -> Text(stringResource(R.string.qibla_no_sensor), style = MaterialTheme.typography.bodyLarge)
                        accuracy <= SensorManager.SENSOR_STATUS_ACCURACY_LOW ->
                            Text(stringResource(R.string.qibla_calibrate), style = MaterialTheme.typography.bodyLarge)
                        else -> {
                            val relative = QiblaCalculator.relativeBearing(qibla, headingTrue.toDouble()).toFloat()
                            val aligned = kotlin.math.abs(relative) <= 3f
                            val deg = kotlin.math.abs(relative).roundToInt()
                            val hint = when {
                                aligned -> stringResource(R.string.qibla_aligned)
                                relative > 0 -> stringResource(R.string.qibla_turn_right, deg)
                                else -> stringResource(R.string.qibla_turn_left, deg)
                            }
                            QiblaArrow(relative, aligned, hint)
                            Text(hint, style = MaterialTheme.typography.bodyLarge)
                        }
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
