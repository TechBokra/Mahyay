package com.mahyay.shared.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import com.mahyay.shared.ui.res.*
import org.jetbrains.compose.resources.stringArrayResource

/** أسئلة عن استعمال التطبيق وحده. لا فتاوى هنا. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FaqScreen(platform: MahyayPlatform, onBack: () -> Unit, onOpenReport: () -> Unit) {
    val q = stringArrayResource(if (platform.isWeb) Res.array.faq_web_q else Res.array.faq_q)
    val a = stringArrayResource(if (platform.isWeb) Res.array.faq_web_a else Res.array.faq_a)
    var open by rememberSaveable { mutableIntStateOf(-1) }
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(Res.string.faq_title), modifier = Modifier.semantics { heading() }) },
                navigationIcon = { BackPill(onClick = onBack) },
            )
        },
    ) { inner ->
        Box(Modifier.padding(inner)) {
            PageColumnNoInsets {
                q.forEachIndexed { i, question ->
                    SectionCard(onClick = { open = if (open == i) -1 else i }) {
                        Text(question, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        if (open == i) Text(a.getOrElse(i) { "" }, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                TextButton(onClick = onOpenReport) { Text(stringResource(Res.string.faq_ask)) }
            }
        }
    }
}
