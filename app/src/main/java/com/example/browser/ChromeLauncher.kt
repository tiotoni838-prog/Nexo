package com.example.browser

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.browser.customtabs.CustomTabColorSchemeParams
import androidx.browser.customtabs.CustomTabsClient
import androidx.browser.customtabs.CustomTabsIntent
import androidx.core.graphics.toColorInt
import java.net.URLEncoder

object ChromeLauncher {
    private const val CHROME_PACKAGE = "com.android.chrome"

    fun normalizeUrlOrGoogleSearch(rawInput: String): String {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return "https://www.google.com"
        if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            return trimmed
        }
        val looksLikeDomain = !trimmed.contains(" ") &&
            trimmed.contains(".") &&
            !trimmed.startsWith(".") &&
            !trimmed.endsWith(".")
        return if (looksLikeDomain) {
            "https://$trimmed"
        } else {
            val encoded = URLEncoder.encode(trimmed, "UTF-8")
            "https://www.google.com/search?q=$encoded"
        }
    }

    fun openInGoogleChrome(context: Context, rawUrlOrQuery: String) {
        val targetUrl = normalizeUrlOrGoogleSearch(rawUrlOrQuery)
        val uri = Uri.parse(targetUrl)

        val darkColors = CustomTabColorSchemeParams.Builder()
            .setToolbarColor("#0D1017".toColorInt())
            .setSecondaryToolbarColor("#090B10".toColorInt())
            .setNavigationBarColor("#090B10".toColorInt())
            .build()

        val customTabsIntent = CustomTabsIntent.Builder()
            .setColorScheme(CustomTabsIntent.COLOR_SCHEME_DARK)
            .setDefaultColorSchemeParams(darkColors)
            .setShowTitle(true)
            .setUrlBarHidingEnabled(true)
            .setShareState(CustomTabsIntent.SHARE_STATE_ON)
            .build()

        val chromePkg = CustomTabsClient.getPackageName(
            context,
            listOf(CHROME_PACKAGE),
            true,
        )
        if (chromePkg != null) {
            customTabsIntent.intent.setPackage(chromePkg)
        }

        try {
            customTabsIntent.launchUrl(context, uri)
        } catch (_: Exception) {
            val fallback = Intent(Intent.ACTION_VIEW, uri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(fallback)
        }
    }
}
