package com.mahyay.shared.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.heightIn
import com.mahyay.shared.ui.res.Res
import com.mahyay.shared.ui.res.back
import com.mahyay.shared.ui.res.ic_chevron_back
import com.mahyay.shared.ui.res.report_error
import com.mahyay.shared.ui.res.report_subject
import com.mahyay.shared.ui.res.report_body
import com.mahyay.shared.ui.res.count_and
import com.mahyay.shared.ui.res.less_than_minute
import com.mahyay.shared.ui.res.day_one
import com.mahyay.shared.ui.res.day_two
import com.mahyay.shared.ui.res.day_few
import com.mahyay.shared.ui.res.day_many
import com.mahyay.shared.ui.res.hour_one
import com.mahyay.shared.ui.res.hour_two
import com.mahyay.shared.ui.res.hour_few
import com.mahyay.shared.ui.res.hour_many
import com.mahyay.shared.ui.res.minute_one
import com.mahyay.shared.ui.res.minute_two
import com.mahyay.shared.ui.res.minute_few
import com.mahyay.shared.ui.res.minute_many
import androidx.compose.runtime.getValue
import com.mahyay.shared.ui.res.rakaa_few
import com.mahyay.shared.ui.res.rakaa_many
import com.mahyay.shared.ui.res.rakaa_one
import com.mahyay.shared.ui.res.rakaa_two
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import com.mahyay.shared.ui.res.amiri_quran
import com.mahyay.shared.ui.res.status_bad
import com.mahyay.shared.ui.res.status_ok
import com.mahyay.shared.ui.res.status_warn
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

/** رقم بأرقام عربية للعرض. */
internal fun ar(n: Int): String = arabicDigits(n)

/** صيغة العدد العربية: واحد، اثنان، ٣–١٠ جمع، ١١ فأكثر مفرد منصوب أو مجرور حسب الكلمة. */
@Composable
private fun counted(n: Int, one: org.jetbrains.compose.resources.StringResource, two: org.jetbrains.compose.resources.StringResource,
    few: org.jetbrains.compose.resources.StringResource, many: org.jetbrains.compose.resources.StringResource): String = when {
    n == 1 -> stringResource(one)
    n == 2 -> stringResource(two)
    n in 3..10 || n == 0 -> stringResource(few, ar(n))
    else -> stringResource(many, ar(n))
}

@Composable
internal fun daysText(n: Int): String = counted(n, Res.string.day_one, Res.string.day_two, Res.string.day_few, Res.string.day_many)

/** مدة بالساعات والدقائق: «ساعتان و١٥ دقيقة»، «٣٢ دقيقة»، «ساعة». */
@Composable
internal fun durationText(totalMinutes: Long): String {
    val h = (totalMinutes / 60).toInt()
    val m = (totalMinutes % 60).toInt()
    val hours = if (h > 0) counted(h, Res.string.hour_one, Res.string.hour_two, Res.string.hour_few, Res.string.hour_many) else null
    val mins = if (m > 0) counted(m, Res.string.minute_one, Res.string.minute_two, Res.string.minute_few, Res.string.minute_many) else null
    return when {
        hours != null && mins != null -> stringResource(Res.string.count_and, hours, mins)
        hours != null -> hours
        mins != null -> mins
        else -> stringResource(Res.string.less_than_minute)
    }
}

/** عدد الركعات بصيغة العدد العربية: ركعة واحدة، ركعتان، ٣–١٠ ركعات، ١١ فأكثر ركعة. */
@Composable
internal fun rakaat(n: Int): String = when (n) {
    1 -> stringResource(com.mahyay.shared.ui.res.Res.string.rakaa_one)
    2 -> stringResource(com.mahyay.shared.ui.res.Res.string.rakaa_two)
    in 3..10 -> stringResource(com.mahyay.shared.ui.res.Res.string.rakaa_few, ar(n))
    else -> stringResource(com.mahyay.shared.ui.res.Res.string.rakaa_many, ar(n))
}

internal val CardShape = RoundedCornerShape(20.dp)

/** عمود الصفحة: تمرير، وعرض أقصى 640 على الشاشات الواسعة، ومسافات التصميم. */
@Composable
internal fun PageColumn(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.fillMaxSize().statusBarsPadding().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(Modifier.widthIn(max = 640.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp), content = content)
    }
}

/** مثل [PageColumn] لشاشة داخل Scaffold له شريط علوي (الحواف محسوبة فيه). */
@Composable
internal fun PageColumnNoInsets(modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Column(Modifier.widthIn(max = 640.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(14.dp), content = content)
    }
}

/** بطاقة التصميم: بيضاء بزوايا 20، وتُضغط إن أُعطيت onClick. */
@Composable
internal fun SectionCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    container: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    padding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = CardDefaults.cardColors(containerColor = container)
    val inner: @Composable ColumnScope.() -> Unit = {
        Column(Modifier.padding(padding), verticalArrangement = Arrangement.spacedBy(10.dp), content = content)
    }
    if (onClick != null) {
        Card(onClick = onClick, modifier = modifier.fillMaxWidth(), shape = CardShape, colors = colors, content = inner)
    } else {
        Card(modifier = modifier.fillMaxWidth(), shape = CardShape, colors = colors, content = inner)
    }
}

/** عنوان قسم داخل بطاقة، مع نص جانبي اختياري. */
@Composable
internal fun CardTitle(title: String, trailing: String? = null) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f).semantics { heading() })
        if (trailing != null) Text(trailing, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** أيقونة داخل مربع ملوّن (أخضر فاتح أو ذهبي فاتح). */
@Composable
internal fun IconTile(icon: DrawableResource, gold: Boolean = false, size: Dp = 44.dp) {
    val scheme = MaterialTheme.colorScheme
    Box(
        Modifier.size(size).clip(RoundedCornerShape(14.dp))
            .background(if (gold) scheme.secondaryContainer else scheme.primaryContainer),
        contentAlignment = Alignment.Center,
    ) {
        Icon(painterResource(icon), contentDescription = null, tint = if (gold) scheme.secondary else scheme.primary, modifier = Modifier.size(22.dp))
    }
}

/** بلاطة في شبكة المحاور: أيقونة وعنوان ووصف قصير. */
@Composable
internal fun HubTile(icon: DrawableResource, title: String, body: String, gold: Boolean = false, modifier: Modifier = Modifier, onClick: () -> Unit) {
    SectionCard(modifier = modifier, onClick = onClick) {
        IconTile(icon, gold)
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        Text(body, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** شريط تقدم أفقي بسيط (يبدأ من اليمين في RTL). */
@Composable
internal fun ProgressBar(fraction: Float, gold: Boolean = false) {
    val scheme = MaterialTheme.colorScheme
    val shown by androidx.compose.animation.core.animateFloatAsState(fraction.coerceIn(0f, 1f), androidx.compose.animation.core.tween(600))
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(3.dp)).background(scheme.surfaceVariant)) {
        Box(
            Modifier.fillMaxWidth(shown).padding(vertical = 3.dp).clip(RoundedCornerShape(3.dp))
                .background(if (gold) scheme.tertiary else scheme.primary),
        )
    }
}

/** نقطة حالة الأذان (تُستخدم في فحص الأذان على أندرويد). */
@Composable
fun StatusDot(level: StatusLevel, modifier: Modifier = Modifier) {
    val (color, label) = when (level) {
        StatusLevel.OK -> Color(0xFF2E7D32) to org.jetbrains.compose.resources.stringResource(Res.string.status_ok)
        StatusLevel.WARN -> Color(0xFFF9A825) to org.jetbrains.compose.resources.stringResource(Res.string.status_warn)
        StatusLevel.BAD -> Color(0xFFC62828) to org.jetbrains.compose.resources.stringResource(Res.string.status_bad)
    }
    androidx.compose.material3.Surface(
        color = color,
        shape = androidx.compose.foundation.shape.CircleShape,
        modifier = modifier.size(14.dp).semantics { contentDescription = label },
    ) {}
}

/** عنوان صفحة المحور بخط الأميري، ووصف قصير تحته. */
@Composable
internal fun HubTitle(title: String, subtitle: String) {
    Column(Modifier.fillMaxWidth().padding(top = 4.dp)) {
        Text(
            title,
            fontFamily = androidx.compose.ui.text.font.FontFamily(org.jetbrains.compose.resources.Font(Res.font.amiri_quran)),
            fontSize = androidx.compose.ui.unit.TextUnit(28f, androidx.compose.ui.unit.TextUnitType.Sp),
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.semantics { heading() },
        )
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        OrnamentDivider(Modifier.padding(top = 2.dp))
    }
}

/** ترميز نسبة مئوية لـ UTF-8 (لرابط mailto) بلا مكتبات منصّة. */
private fun percentEncode(s: String): String = buildString {
    s.encodeToByteArray().forEach { b ->
        val c = b.toInt() and 0xFF
        if (c in 0x30..0x39 || c in 0x41..0x5A || c in 0x61..0x7A || c == 0x2D || c == 0x2E || c == 0x5F || c == 0x7E) append(c.toChar())
        else append('%').append("0123456789ABCDEF"[c shr 4]).append("0123456789ABCDEF"[c and 15])
    }
}

/** البريد الرسمي للمشروع لبلاغات أخطاء المحتوى الشرعي. */
internal const val REPORT_EMAIL = "mahyay@tech-bokra.com"

/**
 * «أبلغ عن خطأ» تحت كل نص شرعي (خطة العمل: sourceId إلزامي ومراجعة بشرية وزر بلاغ).
 * يفتح رسالة بريد جاهزة فيها الموضع والمصدر والنص كما يظهر، ولا يرسل شيئاً بنفسه.
 */
@Composable
internal fun ReportErrorButton(place: String, source: String?, text: String, modifier: Modifier = Modifier) {
    val uri = androidx.compose.ui.platform.LocalUriHandler.current
    val subject = stringResource(Res.string.report_subject, place)
    val body = stringResource(Res.string.report_body, place, source ?: "—", text.take(1500))
    androidx.compose.material3.TextButton(
        onClick = { runCatching { uri.openUri("mailto:$REPORT_EMAIL?subject=${percentEncode(subject)}&body=${percentEncode(body)}") } },
        modifier = modifier,
    ) {
        androidx.compose.material3.Text(stringResource(Res.string.report_error), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** زر «رجوع» واضح: سهم واسم داخل إطار، بمساحة لمس كبيرة. يُستعمل في رأس كل شاشة فرعية. */
@Composable
internal fun BackPill(onClick: () -> Unit) {
    androidx.compose.material3.Surface(
        onClick = onClick,
        shape = androidx.compose.foundation.shape.RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.padding(start = 8.dp).heightIn(min = 42.dp),
    ) {
        Row(Modifier.padding(start = 10.dp, end = 16.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            androidx.compose.material3.Icon(
                org.jetbrains.compose.resources.painterResource(Res.drawable.ic_chevron_back), null,
                modifier = Modifier.size(20.dp), tint = MaterialTheme.colorScheme.primary,
            )
            Spacer(Modifier.width(4.dp))
            Text(stringResource(Res.string.back), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
        }
    }
}
