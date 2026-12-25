package com.ogtshadow.voidwisplauncher.search

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import com.ogtshadow.voidwisplauncher.R

class SearchActionsRepository(context: Context) {
    private val applicationContext = context.applicationContext

    fun copyText(text: String) {
        val clipboard = applicationContext.getSystemService(ClipboardManager::class.java) ?: return
        clipboard.setPrimaryClip(ClipData.newPlainText(null, text))
    }

    fun searchWithAi(query: String, targetPackage: String?) {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, query)
            targetPackage?.let(::setPackage)
        }
        if (targetPackage == null) {
            val chooser = Intent.createChooser(
                sendIntent,
                applicationContext.getString(R.string.search_with_ai)
            )
            launch(chooser)
        } else {
            launch(sendIntent)
        }
    }

    fun shareText(query: String) {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, query)
        }
        val chooser = Intent.createChooser(
            sendIntent,
            applicationContext.getString(R.string.share_text_title)
        )
        launch(chooser)
    }

    fun searchGoogle(query: String) {
        val uri = Uri.Builder()
            .scheme("https")
            .authority("www.google.com")
            .appendPath("search")
            .appendQueryParameter("q", query)
            .build()
        launch(Intent(Intent.ACTION_VIEW, uri))
    }

    fun searchPlayStore(query: String) {
        val uri = Uri.Builder()
            .scheme("market")
            .authority("search")
            .appendQueryParameter("q", query)
            .build()
        launch(Intent(Intent.ACTION_VIEW, uri))
    }

    private fun launch(intent: Intent) {
        applicationContext.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    companion object {
        const val DEFAULT_AI_PACKAGE = "com.google.android.apps.bard"
    }
}
