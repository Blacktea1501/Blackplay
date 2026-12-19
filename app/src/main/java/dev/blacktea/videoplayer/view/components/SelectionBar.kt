package dev.blacktea.videoplayer.view.components

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import dev.blacktea.videoplayer.R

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
            colors = IconButtonDefaults.iconButtonColors(contentColor = Color.White),
        ) { Icon(Icons.Filled.Close, contentDescription = "Cancel selecting") }
        Text(
            text = countText,
            color = Color.White,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            modifier = Modifier.weight(1f).padding(start = 4.dp),
        )
        TextButton(onClick = onSelectAll) { Text(if (allSelected) "None" else "All", color = Color.White) }
        // Icons, so five controls fit in a bar on a phone about 360 dp wide.
        IconButton(onClick = onShare, colors = IconButtonDefaults.iconButtonColors(contentColor = Color.White)) {
            Icon(Icons.Filled.Share, contentDescription = "Share")
        }
        IconButton(onClick = onMove, colors = IconButtonDefaults.iconButtonColors(contentColor = Color.White)) {
            Icon(painterResource(R.drawable.ic_move), contentDescription = "Move")
        }
        IconButton(onClick = onDelete, colors = IconButtonDefaults.iconButtonColors(contentColor = Color(0xFFFF8A80))) {
            Icon(Icons.Filled.Delete, contentDescription = "Delete")
        }
    }
}
