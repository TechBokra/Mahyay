package com.mahyay.app.adhan

import android.content.Context
import android.content.Intent

/**
 * نوايا تشير إلى مكوّنات في وحدة :app، بالاسم لا بالصنف، حتى لا تعتمد هذه الوحدة على التطبيق.
 * اسم المستقبِل وفعله ثابتان كما في 1.3.1: منبّهاته المعلّقة تصل إليه بعد الترقية.
 */
object AppIntents {
    const val ATHAN_RECEIVER = "com.mahyay.app.AthanAlarmReceiver"
    const val ACTION_PLAY_ATHAN = "com.mahyay.app.ACTION_PLAY_ATHAN"

    fun athanAlarm(context: Context): Intent =
        Intent(ACTION_PLAY_ATHAN).setClassName(context.packageName, ATHAN_RECEIVER)

    /** شاشة البداية في التطبيق (MainActivity). */
    fun launch(context: Context): Intent =
        context.packageManager.getLaunchIntentForPackage(context.packageName)
            ?: Intent(Intent.ACTION_MAIN).setPackage(context.packageName)
}
