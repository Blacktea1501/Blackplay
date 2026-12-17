package dev.blacktea.videoplayer.player.preview

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.Executors

private const val PREVIEW_WIDTH_PX = 320

/**
 * Loads small preview frames from a video, for the seek bar.
 *
 * Uses the nearest keyframe, which is fast but not frame-exact. That is fine for a preview.
 * [MediaMetadataRetriever] is not thread-safe, so all work runs on one background thread.
 */
class FramePreviewLoader(private val context: Context, private val uri: Uri) : AutoCloseable {
    private val executor = Executors.newSingleThreadExecutor()
    private val dispatcher = executor.asCoroutineDispatcher()
    private val retriever = MediaMetadataRetriever()

    private var prepared = false
    private var previewHeightPx = 0

    /** Returns the preview frame nearest to [positionMs], or null if it can't be read. */
    suspend fun frameAt(positionMs: Long): Bitmap? = withContext(dispatcher) {
        runCatching {
            if (!prepared) prepare()
            val timeUs = positionMs * 1000
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                retriever.getScaledFrameAtTime(
                    timeUs,
                    MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                    PREVIEW_WIDTH_PX,
                    previewHeightPx,
                )
            } else {
                retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                    ?.let { Bitmap.createScaledBitmap(it, PREVIEW_WIDTH_PX, previewHeightPx, true) }
            }
        }.getOrNull()
    }

    private fun prepare() {
        retriever.setDataSource(context, uri)
        fun metadata(key: Int) = retriever.extractMetadata(key)?.toIntOrNull() ?: 0

        var width = metadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
        var height = metadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
        val rotation = metadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)
        if (rotation == 90 || rotation == 270) width = height.also { height = width }

        previewHeightPx = if (width > 0 && height > 0) PREVIEW_WIDTH_PX * height / width else PREVIEW_WIDTH_PX * 9 / 16
        prepared = true
    }

    override fun close() {
        // Queued behind any running call, so the retriever is never released mid-use.
        CoroutineScope(dispatcher).launch {
            retriever.release()
            executor.shutdown()
        }
    }
}
