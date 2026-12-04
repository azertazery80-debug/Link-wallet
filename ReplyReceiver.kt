package com.sigmastudio.linkwallet

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.RemoteInput

class ReplyReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val text = RemoteInput.getResultsFromIntent(intent)
            ?.getCharSequence(Notifier.KEY_REPLY)?.toString().orEmpty()
        val url = SourceDetector.extract(text)

        val status = if (url == null) {
            "⚠️ لم أجد رابطاً في النص"
        } else {
            val db = Db(ctx)
            val added = db.add(url)
            if (added) "✓ حُفظ (${SourceDetector.detect(url)}) — المجموع ${db.count()}"
            else "ℹ️ الرابط محفوظ مسبقاً"
        }
        Notifier.update(ctx, status)
    }
}
