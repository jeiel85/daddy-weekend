package com.jeiel85.daddyweekend.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri

/** 지도와 공유처럼 다른 앱에 맡기는 일. 받아 줄 앱이 없으면 false. */
object Outside {
    /** 공유받은 링크가 있으면 그대로, 없으면 주소나 이름으로 찾는다. */
    fun map(context: Context, name: String, address: String, link: String): Boolean =
        (link.isNotEmpty() && view(context, Uri.parse(link))) || view(context, Uri.parse("geo:0,0?q=" + Uri.encode(address.ifEmpty { name })))

    fun share(context: Context, text: String): Boolean =
        start(context, Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), null))

    private fun view(context: Context, uri: Uri) = start(context, Intent(Intent.ACTION_VIEW, uri))
    private fun start(context: Context, intent: Intent) = runCatching { context.startActivity(intent) }.isSuccess
}
