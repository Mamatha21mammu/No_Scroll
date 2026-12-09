package com.mamatha.noscrollai

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class UsageAccessReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        // This receiver helps the app appear in usage access settings
        // No specific action needed here, just needs to be declared in manifest
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED -> {
                // App was recognized by system
            }
        }
    }
}