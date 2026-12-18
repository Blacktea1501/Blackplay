package dev.blacktea.videoplayer.view

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import dev.blacktea.videoplayer.controller.LibraryController
import dev.blacktea.videoplayer.controller.LibrarySort
import dev.blacktea.videoplayer.model.VideoItem
import dev.blacktea.videoplayer.util.formatTime
import dev.blacktea.videoplayer.util.formatVideoCount
import dev.blacktea.videoplayer.util.formatVideoDetails
import dev.blacktea.videoplayer.view.components.FolderChips
import dev.blacktea.videoplayer.view.components.LibraryMessage
import dev.blacktea.videoplayer.view.components.LibrarySearchField
import dev.blacktea.videoplayer.view.components.VideoCard
import dev.blacktea.videoplayer.view.theme.LibraryCardColor

/**
 * The video library: a searchable grid of the videos on the device.
 * It draws the controller's state. [onClose] is null on the home screen, where there is nothing to go back to.
 */
@Composable
fun LibraryScreen(
    controller: LibraryController,
    onClose: (() -> Unit)?,
    onOpenVideo: (VideoItem) -> Unit,
    onBrowseFiles: () -> Unit,
    onAllowAccess: () -> Unit,
    onOpenAppSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .statusBarsPadding()
            .displayCutoutPadding()
            .imePadding(),
    ) {
        LibraryHeader(controller = controller, onClose = onClose, onBrowseFiles = onBrowseFiles)
        LibrarySearchField(
            query = controller.query,
            onQueryChange = controller::onQueryChanged,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
        if (controller.folders.isNotEmpty()) {
            FolderChips(
                folders = controller.folders,
                selected = controller.folder,
                onSelected = controller::onFolderSelected,
                modifier = Modifier.padding(bottom = 4.dp),
            )
        }
        SortRow(controller = controller)
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when {
                !controller.hasAccess -> LibraryMessage(
                    title = "Allow access to your videos",
                    text = "Blackplay needs permission to list the videos on this device.",
                    modifier = Modifier.align(Alignment.Center),
                ) {
                    Button(
                        onClick = onAllowAccess,
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                    ) { Text("Allow access") }
                    TextButton(onClick = onOpenAppSettings) { Text("Open app settings", color = Color.White) }
                    TextButton(onClick = onBrowseFiles) { Text("Browse files instead", color = Color.White) }
                }
                !controller.loaded || controller.loading -> CircularProgressIndicator(
                    color = Color.White,
                    modifier = Modifier.align(Alignment.Center),
                )
                controller.allVideos.isEmpty() -> LibraryMessage(
                    title = "No videos found",
                    text = "Videos on this device show up here.",
                    modifier = Modifier.align(Alignment.Center),
                ) {
                    TextButton(onClick = onBrowseFiles) { Text("Browse files", color = Color.White) }
                }
                controller.videos.isEmpty() -> LibraryMessage(
                    title = "No matches",
                    text = "Nothing fits this search. Try another word or folder.",
                    modifier = Modifier.align(Alignment.Center),
                )
                else -> VideoGrid(controller = controller, onOpenVideo = onOpenVideo)
            }
        }
    }
}

@Composable
private fun LibraryHeader(controller: LibraryController, onClose: (() -> Unit)?, onBrowseFiles: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(start = if (onClose == null) 16.dp else 4.dp, end = 8.dp, top = 8.dp),
    ) {
        if (onClose != null) {
            IconButton(
                onClick = onClose,
                colors = IconButtonDefaults.iconButtonColors(contentColor = Color.White),
            ) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to the video") }
        }
        Text(
            text = "Library",
            color = Color.White,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f).padding(start = if (onClose == null) 0.dp else 4.dp),
        )
        TextButton(onClick = onBrowseFiles) { Text("Browse files", color = Color.White.copy(alpha = 0.8f)) }
    }
}

/** The number of videos shown on the left, the sort order on the right. */
@Composable
private fun SortRow(controller: LibraryController) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp),
    ) {
        Text(
            text = if (controller.hasAccess && controller.loaded) formatVideoCount(controller.videos.size) else "",
            color = Color.White.copy(alpha = 0.55f),
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.weight(1f),
        )
        Box {
            TextButton(onClick = controller::onSortButtonClicked) {
                Text(sortLabel(controller.sort), color = Color.White)
                Icon(Icons.Filled.ArrowDropDown, contentDescription = null, tint = Color.White)
            }
            DropdownMenu(
                expanded = controller.sortMenuVisible,
                onDismissRequest = controller::onSortMenuDismissed,
                containerColor = LibraryCardColor,
            ) {
                LibrarySort.entries.forEach { option ->
                    DropdownMenuItem(
                        text = { Text(sortLabel(option), color = Color.White) },
                        onClick = { controller.onSortSelected(option) },
                    )
                }
            }
        }
    }
}

@Composable
private fun VideoGrid(controller: LibraryController, onOpenVideo: (VideoItem) -> Unit) {
    val navigationBarHeight = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 160.dp),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 16.dp + navigationBarHeight),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        items(controller.videos, key = { it.id }) { video ->
            VideoCard(
                title = video.title,
                durationText = formatTime(video.durationMs),
                details = formatVideoDetails(video.width, video.height, video.sizeBytes),
                loadThumbnail = { controller.thumbnailFor(video) },
                onClick = { onOpenVideo(video) },
            )
        }
    }
}

private fun sortLabel(sort: LibrarySort): String = when (sort) {
    LibrarySort.NEWEST -> "Newest"
    LibrarySort.OLDEST -> "Oldest"
    LibrarySort.NAME -> "Name"
    LibrarySort.LONGEST -> "Longest"
    LibrarySort.LARGEST -> "Largest"
}
