package com.mahyay.shared.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mahyay.shared.ui.res.Res
import com.mahyay.shared.ui.res.amiri_quran
import com.mahyay.shared.ui.res.app_name
import com.mahyay.shared.ui.res.back
import com.mahyay.shared.ui.res.dev_message_closing
import com.mahyay.shared.ui.res.dev_message_dua
import com.mahyay.shared.ui.res.dev_message_main
import com.mahyay.shared.ui.res.dev_message_opening
import com.mahyay.shared.ui.res.dev_message_title
import com.mahyay.shared.ui.res.dev_message_waqf
import com.mahyay.shared.ui.res.dev_sources_body
import com.mahyay.shared.ui.res.dev_sources_title
import com.mahyay.shared.ui.res.dev_hadith_link
import com.mahyay.shared.ui.res.logo_description
import com.mahyay.shared.ui.res.mahyay_logo
import org.jetbrains.compose.resources.Font
import org.jetbrains.compose.resources.painterResource

/** رسالة المطور كما في 1.3.1: وقف لله تعالى وصدقة جارية، بالنص نفسه. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeveloperMessageScreen(onBack: () -> Unit, modifier: Modifier = Modifier, onOpenHadith: (() -> Unit)? = null) {
    val scheme = MaterialTheme.colorScheme
    val amiri = FontFamily(Font(Res.font.amiri_quran))
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(Res.string.dev_message_title), modifier = Modifier.semantics { heading() }) },
                navigationIcon = { BackPill(onClick = onBack) },
            )
        },
    ) { inner ->
        Column(
            Modifier.fillMaxSize().padding(inner).verticalScroll(rememberScrollState()).padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(Modifier.widthIn(max = 560.dp).fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Image(
                    painterResource(Res.drawable.mahyay_logo), stringResource(Res.string.logo_description),
                    contentScale = ContentScale.Crop, modifier = Modifier.size(96.dp).clip(RoundedCornerShape(24.dp)),
                )
                Text(stringResource(Res.string.app_name), fontFamily = amiri, fontSize = 34.sp, color = scheme.primary)
                Surface(shape = RoundedCornerShape(50), color = scheme.tertiary.copy(alpha = 0.15f)) {
                    Text(stringResource(Res.string.dev_message_waqf), style = MaterialTheme.typography.labelLarge, color = scheme.tertiary, modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
                }
                SectionCard {
                    Text(stringResource(Res.string.dev_message_opening), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    OrnamentDivider(Modifier.padding(horizontal = 32.dp))
                    Text(stringResource(Res.string.dev_message_main), style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                    OrnamentDivider(Modifier.padding(horizontal = 32.dp))
                    Text(stringResource(Res.string.dev_message_closing), style = MaterialTheme.typography.bodyLarge, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                }
                Column(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(prayerSky(null)).starPattern(Color.White, alpha = 0.07f).padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(stringResource(Res.string.dev_message_dua), fontFamily = amiri, fontSize = 22.sp, lineHeight = 40.sp, color = Color.White, textAlign = TextAlign.Center)
                }
                SectionCard {
                    CardTitle(stringResource(Res.string.dev_sources_title))
                    Text(stringResource(Res.string.dev_sources_body), style = MaterialTheme.typography.bodyMedium, lineHeight = 26.sp)
                    if (onOpenHadith != null) androidx.compose.material3.TextButton(onClick = onOpenHadith) { Text(stringResource(Res.string.dev_hadith_link)) }
                }
            }
        }
    }
}
