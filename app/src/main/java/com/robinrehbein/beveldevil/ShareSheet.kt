package com.robinrehbein.beveldevil

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.SystemClock
import com.robinrehbein.beveldevil.game.Sharing

/** Opens Android's share sheet with plain text; the player picks where it goes, or nowhere. */
class ShareSheet(private val activity: Activity) : Sharing {
    private var openedAt = -DEBOUNCE

    override fun share(text: String) = activity.runOnUiThread {
        val now = SystemClock.elapsedRealtime()
        if (activity.isFinishing || activity.isDestroyed || now - openedAt < DEBOUNCE) return@runOnUiThread
        openedAt = now
        val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
        try {
            activity.startActivity(Intent.createChooser(send, null))
        } catch (_: ActivityNotFoundException) {
            // nothing on this device can take it
        }
    }

    private companion object {
        const val DEBOUNCE = 1000L
    }
}
