package dev.blacktea.videoplayer.view.components

import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import dev.blacktea.videoplayer.R
import dev.blacktea.videoplayer.view.theme.*

/** The bar that replaces the search box while videos are being picked: how many, and what to do with them. */
@Composable
fun SelectionBar(
    countText: String,
    allSelected: Boolean,
    onClose: () -> Unit,
    onSelectAll: () -> Unit,
    onShare: () -> Unit,
    onMove: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 8.dp).heightIn(min = 48.dp),
    ) {
        IconButton(
            onClick = onClose,
            colors = IconButtonDefaults.iconButtonColors(contentColor = ContentColor),
        ) { Icon(Icons.Filled.Close, contentDescription = stringResource(R.string.cancel_selecting)) }
        Text(
            text = countText,
            color = ContentColor,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            modifier = Modifier.weight(1f).padding(start = 4.dp),
        )
        TextButton(onClick = onSelectAll) { Text(stringResource(if (allSelected) R.string.select_none else R.string.select_all), color = ContentColor) }
        // Icons, so five controls fit in a bar on a phone about 360 dp wide.
        IconButton(onClick = onShare, colors = IconButtonDefaults.iconButtonColors(contentColor = ContentColor)) {
            Icon(Icons.Filled.Share, contentDescription = stringResource(R.string.share))
        }
        IconButton(onClick = onMove, colors = IconButtonDefaults.iconButtonColors(contentColor = ContentColor)) {
            Icon(painterResource(R.drawable.ic_move), contentDescription = stringResource(R.string.move))
        }
        IconButton(onClick = onDelete, colors = IconButtonDefaults.iconButtonColors(contentColor = DeleteColor)) {
            Icon(Icons.Filled.Delete, contentDescription = stringResource(R.string.delete))
        }
    }
}
