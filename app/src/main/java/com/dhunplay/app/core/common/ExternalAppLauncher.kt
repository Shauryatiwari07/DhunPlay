package com.dhunplay.app.core.common

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.browser.customtabs.CustomTabsIntent

object ExternalAppLauncher {

    fun openUrl(
        context: Context,
        url: String,
        preferredPackage: String? = null
    ): Boolean {
        val parsed = runCatching { Uri.parse(url) }.getOrNull() ?: return false
        val scheme = parsed.scheme?.lowercase()
        if (scheme != "https" && scheme != "http" && scheme != "spotify") return false

        // 1. Try preferred official app if installed
        if (!preferredPackage.isNullOrBlank()) {
            try {
                val appIntent = Intent(Intent.ACTION_VIEW, parsed).apply {
                    setPackage(preferredPackage)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(appIntent)
                return true
            } catch (_: ActivityNotFoundException) {
                // Fall through to generic handler
            } catch (_: SecurityException) {
                // Fall through
            }
        }

        // 2. Try standard VIEW intent (opens official app or browser)
        try {
            val viewIntent = Intent(Intent.ACTION_VIEW, parsed).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(viewIntent)
            return true
        } catch (_: ActivityNotFoundException) {
            // Fall through to Custom Tabs
        }

        // 3. Fallback to Custom Tabs for web URLs
        if (scheme == "https" || scheme == "http") {
            return try {
                val customTabsIntent = CustomTabsIntent.Builder().build()
                customTabsIntent.intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                customTabsIntent.launchUrl(context, parsed)
                true
            } catch (_: Exception) {
                Toast.makeText(context, "No compatible app found to open link.", Toast.LENGTH_SHORT).show()
                false
            }
        }

        Toast.makeText(context, "Required app is not installed on this device.", Toast.LENGTH_SHORT).show()
        return false
    }

    fun shareLink(context: Context, title: String, url: String) {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, if (title.isNotBlank()) "$title\n$url" else url)
        }
        val chooser = Intent.createChooser(shareIntent, "Share via DhunPlay").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }
}
