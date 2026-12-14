package com.mahyay.shared.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.mahyay.core.domain.Cities
import com.mahyay.shared.ui.res.Res
import com.mahyay.shared.ui.res.cancel
import com.mahyay.shared.ui.res.location_busy
import com.mahyay.shared.ui.res.location_current
import com.mahyay.shared.ui.res.location_failed
import com.mahyay.shared.ui.res.location_near
import com.mahyay.shared.ui.res.location_pick_city
import com.mahyay.shared.ui.res.location_search
import com.mahyay.shared.ui.res.location_title
import com.mahyay.shared.ui.res.location_unknown_cairo
import com.mahyay.shared.ui.res.location_unknown_web
import com.mahyay.shared.ui.res.location_use_mine
import org.jetbrains.compose.resources.stringResource

/** الموقع: من الجهاز مرة واحدة، أو اختيار مدينة. بلا موقع يُقال صراحة إن المواقيت حسب القاهرة. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LocationSection(platform: MahyayPlatform, onChanged: () -> Unit) {
    var showCities by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var version by remember { mutableStateOf(0) }

    val request = platform.rememberLocationRequester { ok ->
        busy = false
        failed = !ok
        if (!ok) showCities = true
        version++
        onChanged()
    }

    val location = remember(version) { platform.location }
    val city = remember(version) { Cities.byId(platform.cityId) }
    val near = location?.let { Cities.nearest(it) }
    val label = when {
        city != null -> city.nameAr
        near != null -> stringResource(Res.string.location_near, near.nameAr)
        location != null -> formatCoord(location.latitude, location.longitude)
        else -> null
    }

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(Res.string.location_title), style = MaterialTheme.typography.titleSmall)
            Text(
                if (label != null) stringResource(Res.string.location_current, label)
                else stringResource(if (platform.fallbackToCairo) Res.string.location_unknown_cairo else Res.string.location_unknown_web),
                style = MaterialTheme.typography.bodyMedium,
                color = if (label == null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
            )
            if (failed) {
                Text(
                    stringResource(Res.string.location_failed),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(enabled = !busy, onClick = {
                    busy = true
                    failed = false
                    request()
                }) { Text(stringResource(if (busy) Res.string.location_busy else Res.string.location_use_mine)) }
                OutlinedButton(onClick = { showCities = true }) { Text(stringResource(Res.string.location_pick_city)) }
            }
        }
    }

    if (showCities) {
        CityPicker(
            onDismiss = { showCities = false },
            onPick = { c ->
                platform.saveCity(c)
                showCities = false
                failed = false
                version++
                onChanged()
            },
        )
    }
}

@Composable
private fun CityPicker(onDismiss: () -> Unit, onPick: (Cities.City) -> Unit) {
    var query by remember { mutableStateOf("") }
    val results = remember(query) { Cities.search(query) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Res.string.location_pick_city)) },
        text = {
            Column {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text(stringResource(Res.string.location_search)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                LazyColumn(Modifier.heightIn(max = 360.dp)) {
                    items(results, key = { it.id }) { c ->
                        Text(
                            c.nameAr,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onPick(c) }
                                .heightIn(min = 48.dp)
                                .padding(vertical = 12.dp),
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Res.string.cancel)) } },
    )
}
