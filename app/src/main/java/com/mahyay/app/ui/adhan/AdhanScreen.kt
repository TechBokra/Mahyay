package com.mahyay.app.ui.adhan

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.mahyay.app.adhan.AdhanHealth
import com.mahyay.app.adhan.AdhanMode
import com.mahyay.app.adhan.AdhanPrayer
import com.mahyay.app.adhan.AdhanScheduler
import com.mahyay.app.adhan.AdhanStore
import com.mahyay.app.adhan.HealthCheck
import com.mahyay.app.adhan.HealthLevel
import com.mahyay.app.adhan.PrayerTimesEngine
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/** شاشة «صحة الأذان» + صوت لكل صلاة + تجربة الأذان. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdhanScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val store = remember { AdhanStore(context) }
    var refresh by remember { mutableIntStateOf(0) }
    LifecycleResumeEffect(Unit) {
        refresh++
        onPauseOrDispose { }
    }
    val checks = remember(refresh) { AdhanHealth.checks(context) }
    val overall = AdhanHealth.overall(checks)

    val notifPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        AdhanScheduler.scheduleAll(context, "notification-permission")
        refresh++
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("الأذان", modifier = Modifier.semantics { heading() }) },
                navigationIcon = { TextButton(onClick = onBack) { Text("رجوع") } },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                when (overall) {
                    HealthLevel.OK -> "الأذان سيعمل في موعده على هذا الجهاز."
                    HealthLevel.WARN -> "الأذان مضبوط، لكن هناك ما قد يؤخره."
                    HealthLevel.BAD -> "هناك ما يمنع الأذان من العمل في موعده."
                },
                style = MaterialTheme.typography.titleMedium,
            )

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                checks.firstOrNull { it.id == "notifications" }?.level == HealthLevel.BAD
            ) {
                Button(onClick = { notifPermission.launch(Manifest.permission.POST_NOTIFICATIONS) }) {
                    Text("السماح بالإشعارات")
                }
            }

            checks.forEach { HealthRow(it, context) }

            AdhanHealth.manufacturerTip()?.let { tip ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp)) {
                        Text("إرشاد خاص بجهازك", style = MaterialTheme.typography.titleSmall)
                        Text(tip, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = {
                    AdhanScheduler.scheduleAll(context, "manual")
                    refresh++
                    Toast.makeText(context, "أُعيدت الجدولة", Toast.LENGTH_SHORT).show()
                }) { Text("أعد الجدولة الآن") }
                Button(onClick = {
                    val exact = AdhanScheduler.scheduleTest(context, AdhanPrayer.DHUHR)
                    Toast.makeText(
                        context,
                        if (exact) "سيُؤذَّن بعد دقيقة. اقفل الشاشة وانتظر." else "بلا تنبيه دقيق: سيصل إشعار خلال دقائق.",
                        Toast.LENGTH_LONG,
                    ).show()
                }) { Text("جرّب الأذان بعد دقيقة") }
            }

            Text("المواقيت اليوم", style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
            TodayTimes(store)

            Text("الصوت لكل صلاة", style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
            AdhanPrayer.entries.forEach { prayer ->
                PrayerModeRow(prayer, store.mode(prayer)) { mode ->
                    store.setMode(prayer, mode)
                    AdhanScheduler.scheduleAll(context, "settings")
                    refresh++
                }
            }
            Text(
                "الأذان الكامل يحتاج ملفات صوت مرخَّصة، وإلى أن تُضاف يُشغَّل التكبير.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.padding(8.dp))
        }
    }
}

@Composable
private fun HealthRow(check: HealthCheck, context: Context) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.Top) {
            StatusDot(check.level)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(check.title, style = MaterialTheme.typography.titleSmall)
                Text(check.detail, style = MaterialTheme.typography.bodyMedium)
                if (check.fix != null && check.level != HealthLevel.OK) {
                    TextButton(onClick = {
                        try {
                            context.startActivity(check.fix)
                        } catch (_: ActivityNotFoundException) {
                            Toast.makeText(context, "افتح الإعدادات يدويًا", Toast.LENGTH_SHORT).show()
                        }
                    }) { Text(check.fixLabel ?: "إصلاح") }
                }
            }
        }
    }
}

@Composable
fun StatusDot(level: HealthLevel, modifier: Modifier = Modifier) {
    val (color, label) = when (level) {
        HealthLevel.OK -> Color(0xFF2E7D32) to "سليم"
        HealthLevel.WARN -> Color(0xFFF9A825) to "تنبيه"
        HealthLevel.BAD -> Color(0xFFC62828) to "مشكلة"
    }
    Surface(
        color = color,
        shape = CircleShape,
        modifier = modifier
            .size(14.dp)
            .semantics { contentDescription = label },
    ) {}
}

@Composable
private fun TodayTimes(store: AdhanStore) {
    val context = LocalContext.current
    val times = remember { PrayerTimesEngine.forContext(context).timesFor(store.effectiveLocation(), LocalDate.now()) }
    val fmt = remember { DateTimeFormatter.ofPattern("h:mm a", Locale.forLanguageTag("ar")) }
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            AdhanPrayer.entries.forEach { p ->
                Row {
                    Text(p.arabicName, Modifier.weight(1f))
                    Text(times.getValue(p).atZone(ZoneId.systemDefault()).format(fmt))
                }
            }
            if (store.location == null) {
                Text(
                    "الموقع غير معروف، فالمواقيت حسب القاهرة.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun PrayerModeRow(prayer: AdhanPrayer, current: AdhanMode, onSelect: (AdhanMode) -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Text(prayer.arabicName, style = MaterialTheme.typography.titleSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(
                AdhanMode.FULL to "أذان كامل",
                AdhanMode.TAKBIR to "تكبير",
                AdhanMode.SILENT to "إشعار صامت",
                AdhanMode.OFF to "إيقاف",
            ).forEach { (mode, label) ->
                FilterChip(selected = current == mode, onClick = { onSelect(mode) }, label = { Text(label) })
            }
        }
    }
}
