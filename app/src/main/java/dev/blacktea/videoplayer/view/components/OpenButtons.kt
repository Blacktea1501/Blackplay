package dev.blacktea.videoplayer.view.components

import androidx.compose.ui.res.stringResource
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import dev.blacktea.videoplayer.R
import dev.blacktea.videoplayer.view.theme.*

/** Icon button (four squares) shown over the video, to open the library and switch to another video. */
@Composable
fun OpenButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    IconButton(
        onClick = onClick,
        colors = IconButtonDefaults.iconButtonColors(contentColor = ContentColor),
        modifier = modifier,
    ) {
        Icon(painterResource(R.drawable.ic_library), contentDescription = stringResource(R.string.library))
    }
}
