package com.mahyay.shared.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.mahyay.shared.ui.res.Res
import com.mahyay.shared.ui.res.back
import com.mahyay.shared.ui.res.privacy_policy
import com.mahyay.shared.ui.res.terms_of_use

/** كتلة نصية من صفحة قانونية: h1 / h2 / p / li / meta (مولّدة بـ tools/legal/gen.py من HTML المنشور). */
private data class LegalBlock(val t: String, val s: String)

/** سياسة الخصوصية أو شروط الاستخدام داخل التطبيق، بالنص المنشور نفسه، بلا خروج إلى المتصفح. */
@OptIn(ExperimentalMaterial3Api::class, org.jetbrains.compose.resources.ExperimentalResourceApi::class)
@Composable
fun LegalScreen(terms: Boolean, onBack: () -> Unit, modifier: Modifier = Modifier) {
    var blocks by remember { mutableStateOf<List<LegalBlock>>(emptyList()) }
    LaunchedEffect(terms) {
        val raw = Res.readBytes(if (terms) "files/legal/terms.txt" else "files/legal/privacy.txt").decodeToString()
        blocks = raw.lines().filter { '|' in it }.map { val (t, s) = it.split('|', limit = 2); LegalBlock(t, s) }
    }
    val title = stringResource(if (terms) Res.string.terms_of_use else Res.string.privacy_policy)
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(title, modifier = Modifier.semantics { heading() }) },
                navigationIcon = { TextButton(onClick = onBack) { Text(stringResource(Res.string.back)) } },
            )
        },
    ) { inner ->
        Column(
            Modifier.fillMaxSize().padding(inner).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            SelectionContainer {
                Column(Modifier.widthIn(max = 640.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val scheme = MaterialTheme.colorScheme
                    blocks.forEach { b ->
                        when (b.t) {
                            "h1" -> Unit // العنوان في الشريط العلوي
                            "meta" -> Text(b.s, style = MaterialTheme.typography.bodySmall, color = scheme.onSurfaceVariant)
                            "h2" -> Text(
                                b.s, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = scheme.primary,
                                modifier = Modifier.padding(top = 10.dp).semantics { heading() },
                            )
                            "li" -> Row {
                                Text("•  ", style = MaterialTheme.typography.bodyLarge, color = scheme.tertiary)
                                Text(b.s, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                            }
                            else -> Text(b.s, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            }
        }
    }
}
