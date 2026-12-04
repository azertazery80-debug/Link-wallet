package com.sigmastudio.linkwallet

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            try { LinkService.start(ctx) } catch (_: Exception) { Notifier.update(ctx, null) }
        }
    }
}
