package com.mahyay.app.ui.adhan

import android.Manifest
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.mahyay.app.R
import com.mahyay.app.adhan.AdhanStore
import com.mahyay.app.adhan.LocationFetcher
import com.mahyay.core.domain.Cities
import java.util.Locale

/** الموقع: GPS مرة واحدة أو اختيار مدينة. بلا موقع يُقال صراحة إن المواقيت حسب القاهرة. */
@Composable
fun LocationSection(store: AdhanStore, onChanged: () -> Unit) {
    val context = LocalContext.current
    var showCities by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }

    fun fetch() {
        busy = true
        LocationFetcher.fetchAndSave(context) { ok ->
            android.os.Handler(android.os.Looper.getMainLooper()).post {
                busy = false
                if (!ok) Toast.makeText(context, context.getString(R.string.location_failed), Toast.LENGTH_LONG).show()
                onChanged()
            }
        }
    }

    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) fetch() else showCities = true
    }

    val location = store.location
    val city = Cities.byId(store.locationCityId)
    val near = location?.let { Cities.nearest(com.mahyay.core.model.GeoPoint(it.latitude, it.longitude)) }
    val label = when {
        city != null -> city.nameAr
        near != null -> stringResource(R.string.location_near, near.nameAr)
        location != null -> String.format(Locale.US, "%.3f، %.3f", location.latitude, location.longitude)
        else -> null
    }

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(stringResource(R.string.location_title), style = MaterialTheme.typography.titleSmall)
            Text(
                if (label != null) stringResource(R.string.location_current, label)
                else stringResource(R.string.location_unknown_cairo),
                style = MaterialTheme.typography.bodyMedium,
                color = if (label == null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(enabled = !busy, onClick = {
                    if (LocationFetcher.hasPermission(context)) fetch()
                    else permission.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
                }) { Text(stringResource(if (busy) R.string.location_busy else R.string.location_use_mine)) }
                OutlinedButton(onClick = { showCities = true }) { Text(stringResource(R.string.location_pick_city)) }
            }
        }
    }

    if (showCities) {
        CityPicker(
            onDismiss = { showCities = false },
            onPick = { c ->
                LocationFetcher.saveCity(context, c)
                showCities = false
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
        title = { Text(stringResource(R.string.location_pick_city)) },
        text = {
            Column {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    label = { Text(stringResource(R.string.location_search)) },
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
                                .padding(vertical = 12.dp),
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.cancel)) } },
    )
}
