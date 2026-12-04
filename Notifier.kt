package com.sigmastudio.linkwallet

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.RemoteInput

object Notifier {
    const val CHANNEL = "links_channel"
    const val ID = 1
    const val KEY_REPLY = "key_reply"

    fun ensureChannel(ctx: Context) {
        if (Build.VERSION.SDK_INT >= 26) {
            val ch = NotificationChannel(CHANNEL, "حفظ الروابط", NotificationManager.IMPORTANCE_LOW)
            ch.setShowBadge(false)
            ctx.getSystemService(NotificationManager::class.java).createNotificationChannel(ch)
        }
    }

    fun build(ctx: Context, status: String?): Notification {
        val remoteInput = RemoteInput.Builder(KEY_REPLY).setLabel("الصق الرابط هنا").build()

        val replyIntent = Intent(ctx, ReplyReceiver::class.java).setPackage(ctx.packageName)
        var flags = PendingIntent.FLAG_UPDATE_CURRENT
        if (Build.VERSION.SDK_INT >= 31) flags = flags or PendingIntent.FLAG_MUTABLE
        val replyPi = PendingIntent.getBroadcast(ctx, 0, replyIntent, flags)

        val action = NotificationCompat.Action.Builder(R.drawable.ic_link, "إرسال رابط", replyPi)
            .addRemoteInput(remoteInput)
            .setAllowGeneratedReplies(false)
            .build()

        val openPi = PendingIntent.getActivity(
            ctx, 1, Intent(ctx, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val total = Db(ctx).count()
        return NotificationCompat.Builder(ctx, CHANNEL)
            .setSmallIcon(R.drawable.ic_link)
            .setContentTitle("محفظة الروابط")
            .setContentText(status ?: "اضغط «إرسال رابط» والصق الرابط ($total محفوظ)")
            .setContentIntent(openPi)
            .addAction(action)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()
    }

    /** يحدّث نفس الإشعار (يبقى ظاهراً وجاهزاً لرابط آخر). */
    fun update(ctx: Context, status: String?) {
        ensureChannel(ctx)
        ctx.getSystemService(NotificationManager::class.java).notify(ID, build(ctx, status))
    }
}
