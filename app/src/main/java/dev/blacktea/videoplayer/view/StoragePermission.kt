package dev.blacktea.videoplayer.view

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat

/** The permission that allows reading video files by path. It was renamed in Android 13. */
val VideoReadPermission: String =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_VIDEO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

fun Context.hasVideoReadPermission(): Boolean =
    ContextCompat.checkSelfPermission(this, VideoReadPermission) == PackageManager.PERMISSION_GRANTED
