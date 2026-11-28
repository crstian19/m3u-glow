package com.m3u.smartphone.debug

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/**
 * Debug-only hook to prove the crash pipeline end to end.
 *
 * The message carries a fake Xtream URL with fake credentials so an end-to-end run shows that
 * scrubbing works before the report leaves the device.
 */
class DebugCrashReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
        error("deliberate debug crash: http://example.test:8080/get.php?username=demo&password=s3cret")
    }
}
