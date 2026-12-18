package dev.blacktea.videoplayer.model

import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import android.provider.MediaStore
import android.util.LruCache
import android.util.Size
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

private const val THUMBNAIL_WIDTH_PX = 480
private const val THUMBNAIL_HEIGHT_PX = THUMBNAIL_WIDTH_PX * 9 / 16
private const val THUMBNAIL_CACHE_BYTES = 24 * 1024 * 1024

/** At most this many thumbnails are made at once, so scrolling a long list does not swamp the device. */
private const val THUMBNAIL_WORKERS = 3

/** The real [VideoLibrary]: lists videos from Android's MediaStore and takes thumbnails from it. */
class MediaStoreVideoLibrary(context: Context) : VideoLibrary {
    private val resolver = context.applicationContext.contentResolver
    private val workers = Semaphore(THUMBNAIL_WORKERS)
    private val cache = object : LruCache<Long, Bitmap>(THUMBNAIL_CACHE_BYTES) {
        override fun sizeOf(key: Long, value: Bitmap) = value.byteCount
    }

    override suspend fun loadVideos(): List<VideoItem> = withContext(Dispatchers.IO) {
        val columns = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.DURATION,
            MediaStore.Video.Media.SIZE,
            MediaStore.Video.Media.DATE_ADDED,
            MediaStore.Video.Media.WIDTH,
            MediaStore.Video.Media.HEIGHT,
            MediaStore.Video.Media.BUCKET_DISPLAY_NAME,
        )
        val videos = mutableListOf<VideoItem>()
        try {
            resolver.query(videoCollectionUri(), columns, null, null, null)?.use { cursor ->
                val id = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                val name = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
                val duration = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
                val size = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
                val added = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)
                val width = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.WIDTH)
                val height = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.HEIGHT)
                val folder = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
                while (cursor.moveToNext()) {
                    videos += VideoItem(
                        id = cursor.getLong(id),
                        title = (cursor.getString(name) ?: "").substringBeforeLast('.'),
                        durationMs = cursor.getLong(duration),
                        sizeBytes = cursor.getLong(size),
                        addedSeconds = cursor.getLong(added),
                        width = cursor.getInt(width),
                        height = cursor.getInt(height),
                        folder = cursor.getString(folder) ?: "",
                    )
                }
            }
        } catch (e: SecurityException) {
            // The permission was taken away while the app runs: show an empty library.
        }
        videos
    }

    override suspend fun thumbnailFor(video: VideoItem): Bitmap? {
        cache.get(video.id)?.let { return it }
        return withContext(Dispatchers.IO) {
            workers.withPermit {
                val bitmap = try {
                    makeThumbnail(video)
                } catch (e: Exception) {
                    null
                }
                bitmap?.also { cache.put(video.id, it) }
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun makeThumbnail(video: VideoItem): Bitmap? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            resolver.loadThumbnail(video.uri, Size(THUMBNAIL_WIDTH_PX, THUMBNAIL_HEIGHT_PX), null)
        } else {
            MediaStore.Video.Thumbnails.getThumbnail(resolver, video.id, MediaStore.Video.Thumbnails.MINI_KIND, null)
        }
}
