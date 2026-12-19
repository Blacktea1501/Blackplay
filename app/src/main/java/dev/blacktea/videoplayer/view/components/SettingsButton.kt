package dev.blacktea.videoplayer.view.components

import dev.blacktea.videoplayer.R
import androidx.compose.ui.res.stringResource
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import dev.blacktea.videoplayer.view.theme.*

/** Three-dot button that opens the settings page. */
@Composable
fun SettingsButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    IconButton(
        onClick = onClick,
        colors = IconButtonDefaults.iconButtonColors(contentColor = ContentColor),
        modifier = modifier,
    ) {
        Icon(Icons.Filled.MoreVert, contentDescription = stringResource(R.string.settings))
    }
}
