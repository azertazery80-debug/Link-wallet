package com.sigmastudio.linkwallet

import android.net.Uri

object SourceDetector {
    private val sources = listOf(
        listOf("youtube.com", "youtu.be") to "يوتيوب",
        listOf("facebook.com", "fb.watch", "fb.com", "fb.me") to "فيسبوك",
        listOf("instagram.com", "instagr.am") to "انستغرام",
        listOf("tiktok.com") to "تيك توك",
        listOf("twitter.com", "x.com", "t.co") to "إكس (تويتر)",
        listOf("t.me", "telegram.me") to "تيليغرام",
        listOf("wa.me", "whatsapp.com") to "واتساب",
        listOf("linkedin.com", "lnkd.in") to "لينكدإن",
        listOf("reddit.com", "redd.it") to "ريديت",
        listOf("pinterest.com", "pin.it") to "بنترست",
        listOf("snapchat.com") to "سناب شات",
        listOf("twitch.tv") to "تويتش",
        listOf("dailymotion.com", "dai.ly") to "ديلي موشن",
        listOf("github.com") to "غيت هاب"
    )

    private val urlRegex = Regex("""https?://\S+""")

    /** يستخرج أول رابط من نص (يدعم لصق عنوان + رابط معاً). */
    fun extract(text: String): String? =
        urlRegex.find(text)?.value?.trimEnd('.', ',', ')', '،', '"')

    fun detect(url: String): String {
        val host = Uri.parse(url).host?.lowercase() ?: return "مواقع أخرى"
        for ((domains, name) in sources) {
            if (domains.any { host == it || host.endsWith(".$it") }) return name
        }
        return "مواقع أخرى"
    }
}
