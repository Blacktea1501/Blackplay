package dev.blacktea.videoplayer.view.components

import dev.blacktea.videoplayer.R
import androidx.compose.ui.res.stringResource
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import dev.blacktea.videoplayer.view.theme.*

/** Icon button shown over the video, to share the open video with another app. Holds no state. */
@Composable
fun ShareButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    IconButton(
        onClick = onClick,
        colors = IconButtonDefaults.iconButtonColors(contentColor = ContentColor),
        modifier = modifier,
    ) {
        Icon(Icons.Filled.Share, contentDescription = stringResource(R.string.share))
    }
}
