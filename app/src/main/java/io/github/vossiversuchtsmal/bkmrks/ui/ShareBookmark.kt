package io.github.vossiversuchtsmal.bkmrks.ui

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import io.github.vossiversuchtsmal.bkmrks.MainActivity

/** Lets the user send a bookmark to another app. */
fun shareBookmark(context: Context, title: String, url: String) {
    val send = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_TEXT, url)
        if (title.isNotBlank()) putExtra(Intent.EXTRA_SUBJECT, title)
    }
    val chooser = Intent.createChooser(send, null)
        // Bkmrks accepts shared links itself, but the bookmark is already here
        .putExtra(Intent.EXTRA_EXCLUDE_COMPONENTS, arrayOf(ComponentName(context, MainActivity::class.java)))
    context.startActivity(chooser)
}
