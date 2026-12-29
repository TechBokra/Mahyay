package com.mahyay.shared.ui

import androidx.compose.runtime.Composable
import org.jetbrains.compose.resources.StringResource

/**
 * الأرقام في الواجهة عربية-هندية (٠١٢٣…) بقرار صاحب المنتج (2026-12-23).
 * تبقى لاتينية داخل الكلمات اللاتينية (MP3Quran، 3bagbrew) والإصدارات العشرية (CC BY 4.0) والروابط.
 */
fun arabicNumerals(s: String): String {
    if (s.none { it in '0'..'9' } || "://" in s) return s
    val out = StringBuilder(s.length)
    var i = 0
    while (i < s.length) {
        val c = s[i]
        if (c !in '0'..'9') { out.append(c); i++; continue }
        var j = i
        while (j < s.length && (s[j] in '0'..'9' || (s[j] == '.' && j + 1 < s.length && s[j + 1] in '0'..'9'))) j++
        val run = s.substring(i, j)
        val before = s.getOrNull(i - 1)
        val after = s.getOrNull(j)
        val latinNeighbour = (before != null && before.isAsciiLetter()) || (after != null && after.isAsciiLetter())
        val keep = latinNeighbour || '.' in run || precededByLatinWord(s, i)
        if (keep) out.append(run) else run.forEach { out.append('٠' + (it - '0')) }
        i = j
    }
    return out.toString()
}

private fun Char.isAsciiLetter() = this in 'a'..'z' || this in 'A'..'Z'

/** «CC BY 4» أو «CC0»: رقم بعد كلمة لاتينية وفراغ واحد يبقى لاتينياً. */
private fun precededByLatinWord(s: String, i: Int): Boolean {
    if (i < 2 || s[i - 1] != ' ') return false
    return s[i - 2].isAsciiLetter()
}

/**
 * يحل محل stringResource في كل شاشات shared:ui (ملفاتها لا تستورد نسخة المكتبة، فهذه تُستخدم):
 * النص نفسه من الموارد، بأرقام عربية.
 */
@Composable
fun stringResource(resource: StringResource): String = arabicNumerals(org.jetbrains.compose.resources.stringResource(resource))

@Composable
fun stringResource(resource: StringResource, vararg formatArgs: Any): String =
    arabicNumerals(org.jetbrains.compose.resources.stringResource(resource, *formatArgs))
