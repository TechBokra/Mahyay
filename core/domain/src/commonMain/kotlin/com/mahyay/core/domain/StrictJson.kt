package com.mahyay.core.domain

/**
 * فحص نحوي صارم لـ JSON قبل التحليل: kotlinx.serialization يقبل قيماً غير مقتبسة (مثل oops)
 * ويستبدل المفاتيح المكررة بصمت. ملف التصحيحات يأتي من الشبكة، فأي خلل نحوي أو مفتاح مكرر
 * في أي كائن يُسقط الملف كله ويرجع التطبيق إلى الجدول المدمج.
 * يعيد null إن كان النص سليماً، وإلا وصف الخطأ.
 */
internal object StrictJson {
    fun problem(text: String): String? = try {
        val p = Parser(text)
        p.ws(); p.value(); p.ws()
        if (p.i != text.length) "trailing content at ${p.i}" else null
    } catch (e: IllegalArgumentException) {
        e.message
    }

    private class Parser(val s: String) {
        var i = 0
        private var depth = 0

        fun fail(what: String): Nothing = throw IllegalArgumentException("$what at $i")

        fun ws() { while (i < s.length && s[i] in " \t\r\n") i++ }

        fun value() {
            if (i >= s.length) fail("unexpected end")
            when (s[i]) {
                '{' -> obj()
                '[' -> arr()
                '"' -> str()
                't' -> lit("true")
                'f' -> lit("false")
                'n' -> lit("null")
                else -> num()
            }
        }

        private fun lit(word: String) {
            if (!s.startsWith(word, i)) fail("invalid literal")
            i += word.length
        }

        private fun num() {
            val m = NUMBER.matchAt(s, i) ?: fail("invalid value")
            i += m.value.length
        }

        fun str(): String {
            if (s.getOrNull(i) != '"') fail("expected string")
            i++
            val sb = StringBuilder()
            while (true) {
                if (i >= s.length) fail("unterminated string")
                val c = s[i++]
                when {
                    c == '"' -> return sb.toString()
                    c < ' ' -> fail("control character in string")
                    c == '\\' -> {
                        val e = s.getOrNull(i++) ?: fail("bad escape")
                        when (e) {
                            '"', '\\', '/' -> sb.append(e)
                            'b' -> sb.append('\b')
                            'f' -> sb.append('\u000C')
                            'n' -> sb.append('\n')
                            'r' -> sb.append('\r')
                            't' -> sb.append('\t')
                            'u' -> {
                                val hex = s.substring(i, minOf(i + 4, s.length))
                                if (hex.length != 4 || !hex.all { it.isDigit() || it.lowercaseChar() in 'a'..'f' }) fail("bad \\u escape")
                                sb.append(hex.toInt(16).toChar()); i += 4
                            }
                            else -> fail("bad escape")
                        }
                    }
                    else -> sb.append(c)
                }
            }
        }

        private fun obj() {
            enter(); i++; ws()
            val keys = HashSet<String>()
            if (s.getOrNull(i) == '}') { i++; depth--; return }
            while (true) {
                ws()
                val k = str()
                if (!keys.add(k)) fail("duplicate key \"$k\"")
                ws(); if (s.getOrNull(i) != ':') fail("expected ':'"); i++
                ws(); value(); ws()
                when (s.getOrNull(i)) {
                    ',' -> i++
                    '}' -> { i++; depth--; return }
                    else -> fail("expected ',' or '}'")
                }
            }
        }

        private fun arr() {
            enter(); i++; ws()
            if (s.getOrNull(i) == ']') { i++; depth--; return }
            while (true) {
                ws(); value(); ws()
                when (s.getOrNull(i)) {
                    ',' -> i++
                    ']' -> { i++; depth--; return }
                    else -> fail("expected ',' or ']'")
                }
            }
        }

        private fun enter() { if (++depth > 32) fail("nesting too deep") }
    }

    private val NUMBER = Regex("-?(0|[1-9][0-9]*)([.][0-9]+)?([eE][+-]?[0-9]+)?")
}
