package app.booktts.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import app.booktts.R

// Plain intents only: no Play Core / In-App Review library (proprietary, not GPL-compatible).

private val Context.storeWebUrl get() = "https://play.google.com/store/apps/details?id=$packageName"

private fun Context.startOrIgnore(intent: Intent): Boolean = try {
    startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    true
} catch (_: ActivityNotFoundException) {
    false
}

fun Context.openStoreListing() {
    val market = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$packageName"))
    if (!startOrIgnore(market)) startOrIgnore(Intent(Intent.ACTION_VIEW, Uri.parse(storeWebUrl)))
}

fun Context.shareApp() {
    val send = Intent(Intent.ACTION_SEND)
        .setType("text/plain")
        .putExtra(Intent.EXTRA_SUBJECT, getString(R.string.app_name))
        .putExtra(Intent.EXTRA_TEXT, getString(R.string.share_text, storeWebUrl))
    startOrIgnore(Intent.createChooser(send, getString(R.string.share_app)))
}

fun Context.openFeedback() {
    startOrIgnore(Intent(Intent.ACTION_VIEW, Uri.parse("$SOURCE_URL/issues")))
}
