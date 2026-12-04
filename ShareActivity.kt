package com.sigmastudio.linkwallet

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.Toast

class ShareActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val text = intent?.getStringExtra(Intent.EXTRA_TEXT).orEmpty()
        val url = SourceDetector.extract(text)
        val msg = if (url == null) {
            "لم أجد رابطاً"
        } else {
            val db = Db(this)
            val added = db.add(url)
            Notifier.update(this, if (added) "✓ حُفظ (${SourceDetector.detect(url)}) — المجموع ${db.count()}" else "ℹ️ الرابط محفوظ مسبقاً")
            if (added) "تم الحفظ ✓" else "محفوظ مسبقاً"
        }
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()
        finish()
    }
}
