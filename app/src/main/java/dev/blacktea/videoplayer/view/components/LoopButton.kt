package dev.blacktea.videoplayer.view.components

import androidx.compose.ui.res.stringResource
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import dev.blacktea.videoplayer.R
import dev.blacktea.videoplayer.view.theme.*

/** Toggle for repeating the video: a repeat icon, filled white while looping is on. Holds no state. */
@Composable
fun LoopButton(looping: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    FilledTonalIconButton(
        onClick = onClick,
        colors = IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = if (looping) HighlightColor else OverlayColor,
            contentColor = if (looping) OnHighlightColor else ContentColor,
        ),
        modifier = modifier,
    ) {
        Icon(painterResource(R.drawable.ic_loop), contentDescription = stringResource(if (looping) R.string.loop_on else R.string.loop_off))
    }
}
