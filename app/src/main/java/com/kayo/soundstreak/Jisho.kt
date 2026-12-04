package com.kayo.soundstreak

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast

/**
 * Looks a kanji up in Jisho. Prefers an installed Jisho app (through "process text" or "share"),
 * and falls back to jisho.org, which opens in the app if it handles those links, or else in the browser.
 */
object Jisho {
    private fun isJisho(pkg: String, label: CharSequence?) =
        pkg.contains("jisho", ignoreCase = true) || (label?.contains("jisho", ignoreCase = true) == true)

    private fun findHandler(context: Context, action: String): Intent? {
        val probe = Intent(action).setType("text/plain")
        val pm = context.packageManager
        val hit = pm.queryIntentActivities(probe, PackageManager.MATCH_ALL).firstOrNull {
            isJisho(it.activityInfo.packageName, it.loadLabel(pm))
        } ?: return null
        return Intent(action).setType("text/plain")
            .setClassName(hit.activityInfo.packageName, hit.activityInfo.name)
    }

    fun open(context: Context, kanji: String) {
        val intents = listOfNotNull(
            findHandler(context, Intent.ACTION_PROCESS_TEXT)
                ?.putExtra(Intent.EXTRA_PROCESS_TEXT, kanji)
                ?.putExtra(Intent.EXTRA_PROCESS_TEXT_READONLY, true),
            findHandler(context, Intent.ACTION_SEND)?.putExtra(Intent.EXTRA_TEXT, kanji),
            Intent(Intent.ACTION_VIEW, Uri.parse("https://jisho.org/search/" + Uri.encode("$kanji #kanji"))),
        )
        for (intent in intents) {
            try {
                context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                return
            } catch (_: ActivityNotFoundException) {
            } catch (_: SecurityException) {
            }
        }
        Toast.makeText(context, "Couldn't open Jisho", Toast.LENGTH_SHORT).show()
    }
}
