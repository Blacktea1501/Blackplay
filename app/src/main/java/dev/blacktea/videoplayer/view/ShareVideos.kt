package dev.blacktea.videoplayer.view

import android.content.ClipData
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.net.Uri
import dev.blacktea.videoplayer.MainActivity

/**
 * Platform glue: opens Android's share sheet for [videos]. One video goes as a plain send, several as a
 * multiple send. The chosen app may read them, and this app is left out of the sheet, since it would only play them again.
 */
fun Context.shareVideos(videos: List<Uri>) {
    if (videos.isEmpty()) return
    val send = Intent(if (videos.size == 1) Intent.ACTION_SEND else Intent.ACTION_SEND_MULTIPLE).apply {
        type = "video/*"
        if (videos.size == 1) putExtra(Intent.EXTRA_STREAM, videos[0]) else putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(videos))
        // The chooser needs the links in its clip data to pass the read permission on to the app that is chosen.
        clipData = ClipData.newRawUri(null, videos[0]).also { clip -> videos.drop(1).forEach { clip.addItem(ClipData.Item(it)) } }
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    val chooser = Intent.createChooser(send, null)
    chooser.putExtra(Intent.EXTRA_EXCLUDE_COMPONENTS, arrayOf(ComponentName(this, MainActivity::class.java)))
    startActivity(chooser)
}
