package com.mahyay.web

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import com.mahyay.shared.ui.MahyayApp

@OptIn(ExperimentalComposeUiApi::class)
fun main() {
    // يُحمِّل قاعدة المناطق الزمنية قبل أي حساب للمواقيت.
    JsJodaTimeZoneModule
    val platform = WebPlatform()
    ComposeViewport("composeApp") {
        MahyayApp(platform)
    }
}
