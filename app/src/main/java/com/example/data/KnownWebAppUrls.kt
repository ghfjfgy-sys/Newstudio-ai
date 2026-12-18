package com.example.data

import com.example.model.InstalledAppInfo

object KnownWebAppUrls {

    private val exactOrSubstringMap = listOf(
        "youtube" to "https://m.youtube.com",
        "spotify" to "https://open.spotify.com",
        "instagram" to "https://www.instagram.com",
        "whatsapp" to "https://web.whatsapp.com",
        "telegram" to "https://web.telegram.org",
        "discord" to "https://discord.com/app",
        "reddit" to "https://www.reddit.com",
        "twitter" to "https://x.com",
        "com.twitter" to "https://x.com",
        "github" to "https://github.com",
        "wikipedia" to "https://en.m.wikipedia.org",
        "twitch" to "https://m.twitch.tv",
        "chess" to "https://www.chess.com",
        "lichess" to "https://lichess.org",
        "chrome" to "https://www.google.com",
        "browser" to "https://www.google.com",
        "webview" to "https://www.google.com",
        "maps" to "https://maps.google.com",
        "gmail" to "https://mail.google.com",
        "calendar" to "https://calendar.google.com",
        "drive" to "https://drive.google.com",
        "keep" to "https://keep.google.com",
        "translate" to "https://translate.google.com",
        "pinterest" to "https://www.pinterest.com",
        "tiktok" to "https://www.tiktok.com",
        "netflix" to "https://www.netflix.com",
        "notion" to "https://www.notion.so"
    )

    fun resolve(app: InstalledAppInfo): String? = resolve(app.packageName, app.label)

    fun resolve(packageName: String, label: String): String? {
        val haystack = "$packageName $label".lowercase()
        return exactOrSubstringMap.firstOrNull { (key, _) ->
            haystack.contains(key)
        }?.second
    }
}
