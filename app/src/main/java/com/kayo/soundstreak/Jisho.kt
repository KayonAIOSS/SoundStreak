package com.kayo.soundstreak

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast

/**
 * Looks a kanji up in Jisho.
 * 1. A Jisho app that accepts text ("process text" or "share") gets the kanji directly.
 * 2. A Jisho app that can only be launched (like JishoX, wtf.boomy.jishox) is opened with the kanji
 *    on the clipboard, ready to paste into its search.
 * 3. Otherwise jisho.org opens in the browser.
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

    private fun findLaunchable(context: Context): Intent? {
        val pm = context.packageManager
        val launcher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val hit = pm.queryIntentActivities(launcher, 0).firstOrNull {
            isJisho(it.activityInfo.packageName, it.loadLabel(pm))
        } ?: return null
        return pm.getLaunchIntentForPackage(hit.activityInfo.packageName)
    }

    fun open(context: Context, kanji: String) {
        val direct = findHandler(context, Intent.ACTION_PROCESS_TEXT) ?: findHandler(context, Intent.ACTION_SEND)
        val launchOnly = if (direct == null) findLaunchable(context) else null
        if (launchOnly != null) {
            val clip = context.getSystemService(ClipboardManager::class.java)
            clip.setPrimaryClip(ClipData.newPlainText("kanji", kanji))
            Toast.makeText(context, "$kanji copied: paste it into Jisho's search", Toast.LENGTH_SHORT).show()
        }
        val intents = listOfNotNull(
            launchOnly,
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
