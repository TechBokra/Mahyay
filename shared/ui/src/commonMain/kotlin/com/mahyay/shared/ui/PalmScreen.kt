package com.mahyay.shared.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.mahyay.core.domain.account.UserProfile
import com.mahyay.core.domain.kids.KidsState
import com.mahyay.core.domain.kids.KidsTask
import com.mahyay.core.domain.kids.Palm
import com.mahyay.core.domain.tracking.LocalPrayerLog
import com.mahyay.core.domain.tracking.PrayerStatus
import com.mahyay.shared.ui.res.*
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.LocalDate
import kotlinx.datetime.minus
import org.jetbrains.compose.resources.stringArrayResource

/**
 * «نخلة اليوم» لأي مستخدم يريد أن ينتظم بالتدريج: هدف يختاره لنفسه، وسعفة لكل عمل، وبستان لكل أسبوع.
 * اختيارية (لا تظهر في الرئيسية حتى تُفعَّل)، وعلى الجهاز وحده. الصلوات والقرآن من السجل نفسه، فلا تسجيل مرتين.
 */
private const val PREF_PALM_ON = "palm.on"

/** صلوات اليوم من الجهاز والحساب معاً، دون «فاتتني». */
private fun prayersDone(log: LocalPrayerLog, profile: UserProfile?, date: LocalDate): Int {
    val remote = profile?.dailyPrayers?.get(date).orEmpty().mapNotNull { (k, v) -> PrayerStatus.of(v)?.let { k to it } }
    return (log.statuses(date) + remote).values.count { it != PrayerStatus.MISSED }
}

private fun palmOf(platform: MahyayPlatform, state: KidsState, log: LocalPrayerLog, profile: UserProfile?, date: LocalDate): Palm =
    state.palm(date, prayersDone(log, profile, date), quranPagesToday(platform, date).isNotEmpty() || !profile?.dailyQuran?.get(date).isNullOrEmpty())

@Composable
private fun rememberProfile(platform: MahyayPlatform, tick: Int): UserProfile? {
    val user by platform.account.user.collectAsState()
    var profile by remember { mutableStateOf<UserProfile?>(null) }
    LaunchedEffect(user?.uid, tick) { profile = if (user != null) platform.account.loadProfile() else null }
    return profile
}

/** بطاقة الرئيسية لمن فعّلها. */
@Composable
internal fun PalmTodayCard(platform: MahyayPlatform, date: LocalDate, tick: Int, onOpen: () -> Unit) {
    if (remember(tick) { platform.readPref(PREF_PALM_ON) } != "1") return
    val profile = rememberProfile(platform, tick)
    val palm = remember(tick, date, profile) {
        palmOf(platform, KidsState.decode(platform.readPref(PREF_KIDS)), LocalPrayerLog.decode(platform.readPref(PREF_PRAYER_LOG)), profile, date)
    }
    SectionCard(onClick = onOpen) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            PalmView(palm, Modifier.size(width = 84.dp, height = 76.dp))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                CardTitle(stringResource(Res.string.kids_palm_title), stringResource(Res.string.kids_palm_count, palm.fronds))
                Text(stringResource(palmMessage(palm)), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

private fun palmMessage(palm: Palm) = when {
    palm.fronds == Palm.FRONDS -> Res.string.kids_palm_full
    palm.fruitful -> Res.string.kids_palm_fruit
    palm.fronds > 0 -> Res.string.kids_palm_grow
    else -> Res.string.kids_palm_start
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PalmScreen(platform: MahyayPlatform, onBack: () -> Unit, onOpenMushaf: () -> Unit, onOpenAdhkar: () -> Unit, onOpenPrayer: () -> Unit) {
    val tick = platform.rememberResumeTick()
    val date = remember(tick) { khatmaDate(platform) }
    var on by remember { mutableStateOf(platform.readPref(PREF_PALM_ON) == "1") }
    var editing by remember { mutableStateOf(!on) }
    var state by remember(tick) { mutableStateOf(KidsState.decode(platform.readPref(PREF_KIDS))) }
    val log = remember(tick) { LocalPrayerLog.decode(platform.readPref(PREF_PRAYER_LOG)) }
    val profile = rememberProfile(platform, tick)
    val type = MaterialTheme.typography
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    fun save(next: KidsState) { state = next; platform.writePref(PREF_KIDS, KidsState.encode(next)) }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(Res.string.kids_palm_title), modifier = Modifier.semantics { heading() }) },
                navigationIcon = { BackPill(onClick = onBack) },
            )
        },
    ) { inner ->
        Box(Modifier.padding(inner)) {
            PageColumnNoInsets {
                if (editing) {
                    Text(stringResource(Res.string.palm_intro), style = type.bodyLarge)
                    SectionCard {
                        var prayers by remember { mutableStateOf(state.prayersTarget) }
                        var days by remember { mutableStateOf(state.daysTarget) }
                        CardTitle(stringResource(Res.string.palm_goal))
                        Text(stringResource(Res.string.palm_goal_body), style = type.bodyMedium, color = muted)
                        Choice(stringResource(Res.string.kids_agree_prayers), 1..5, prayers) { prayers = it }
                        Choice(stringResource(Res.string.kids_agree_days), 3..7, days) { days = it }
                        Button(modifier = Modifier.fillMaxWidth().height(50.dp), onClick = {
                            save(state.agree(prayers, days, ""))
                            platform.writePref(PREF_PALM_ON, "1"); on = true; editing = false
                        }) { Text(stringResource(if (on) Res.string.kids_save else Res.string.palm_start)) }
                    }
                }
                if (!on) return@PageColumnNoInsets
                val week = KidsState.week(date).map { palmOf(platform, state, log, profile, it) }
                val today = week.first { it.date == date }
                SectionCard {
                    CardTitle(stringResource(Res.string.kids_palm_title), stringResource(Res.string.kids_palm_count, today.fronds))
                    val desc = stringResource(Res.string.kids_palm_desc, today.fronds)
                    PalmView(today, Modifier.fillMaxWidth().height(210.dp).semantics { contentDescription = desc })
                    val back = today.fronds == 0 && state.days.isNotEmpty() && palmOf(platform, state, log, profile, date.minus(1, DateTimeUnit.DAY)).fronds == 0
                    Text(stringResource(if (back) Res.string.palm_welcome_back else palmMessage(today)), style = type.titleMedium, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
                }
                val tasks = state.tasks(date)
                val read = quranPagesToday(platform, date).isNotEmpty() || !profile?.dailyQuran?.get(date).isNullOrEmpty()
                SectionCard {
                    val done = prayersDone(log, profile, date)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconTile(Res.drawable.ic_mosque)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(Res.string.palm_prayers, done, state.prayersTarget), style = type.titleMedium, fontWeight = FontWeight.Bold)
                            Text(stringResource(Res.string.palm_prayers_body), style = type.bodyMedium, color = muted)
                        }
                        TextButton(onClick = onOpenPrayer) { Text(stringResource(Res.string.kids_open)) }
                    }
                    KidTask(Res.drawable.ic_book, stringResource(Res.string.kids_quran), stringResource(Res.string.kids_quran_hint), read || KidsTask.QURAN in tasks, enabled = !read, onOpen = onOpenMushaf) { save(state.toggle(date, KidsTask.QURAN)) }
                    KidTask(Res.drawable.ic_beads, stringResource(Res.string.kids_adhkar), stringResource(Res.string.kids_adhkar_hint), KidsTask.ADHKAR in tasks, gold = true, onOpen = onOpenAdhkar) { save(state.toggle(date, KidsTask.ADHKAR)) }
                    val deeds = stringArrayResource(Res.array.palm_deeds)
                    val deed = if (deeds.isEmpty()) "" else deeds[date.toEpochDays().mod(deeds.size)]
                    KidTask(Res.drawable.ic_heart, stringResource(Res.string.palm_deed), deed, KidsTask.DEED in tasks, onOpen = null) { save(state.toggle(date, KidsTask.DEED)) }
                }
                SectionCard {
                    Garden(week, state.daysTarget, date)
                    if (state.reached(week)) Text(stringResource(Res.string.palm_reached), style = type.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                    Text(stringResource(Res.string.palm_garden_body), style = type.bodySmall, color = muted)
                }
                Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        stringResource(Res.string.kids_hadith_steady), textAlign = TextAlign.Center, color = MaterialTheme.colorScheme.primary,
                        fontFamily = androidx.compose.ui.text.font.FontFamily(org.jetbrains.compose.resources.Font(Res.font.amiri_quran)),
                        style = type.titleMedium.copy(lineHeight = androidx.compose.ui.unit.TextUnit(36f, androidx.compose.ui.unit.TextUnitType.Sp)),
                    )
                    Text(stringResource(Res.string.kids_hadith_steady_ref), style = type.bodySmall, color = muted)
                }
                if (!editing) Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = { editing = true }) { Text(stringResource(Res.string.palm_edit)) }
                    TextButton(onClick = { platform.writePref(PREF_PALM_ON, "0"); onBack() }) { Text(stringResource(Res.string.palm_off)) }
                }
            }
        }
    }
}
