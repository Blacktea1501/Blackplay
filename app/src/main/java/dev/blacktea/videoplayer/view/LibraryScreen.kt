package dev.blacktea.videoplayer.view

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.*
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import dev.blacktea.videoplayer.controller.*
import dev.blacktea.videoplayer.model.VideoItem
import dev.blacktea.videoplayer.util.*
import dev.blacktea.videoplayer.view.components.*
import dev.blacktea.videoplayer.view.theme.LibraryCardColor

/**
 * The video library: a searchable grid of the videos on the device.
 * It draws the controller's state. [onClose] is null on the home screen, where there is nothing to go back to.
 *
 * The search box stays pinned at the top. The title, folder chips and sort row are the grid's first item,
 * so they scroll away with the videos instead of resizing the grid, which would make the list jump.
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
        SearchBar(controller = controller, onClose = onClose)
        val header: @Composable () -> Unit = { LibraryHeader(controller = controller, onClose = onClose, onBrowseFiles = onBrowseFiles) }
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when {
                !controller.hasAccess -> HeaderAndMessage(header) {
                    LibraryMessage(
                        title = "Allow access to your videos",
                        text = "Blackplay needs permission to list the videos on this device.",
                    ) {
                        Button(
                            onClick = onAllowAccess,
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                        ) { Text("Allow access") }
                        TextButton(onClick = onOpenAppSettings) { Text("Open app settings", color = Color.White) }
                        TextButton(onClick = onBrowseFiles) { Text("Browse files instead", color = Color.White) }
                    }
                }
                !controller.loaded || controller.loading -> HeaderAndMessage(header) {
                    CircularProgressIndicator(color = Color.White)
                }
                controller.allVideos.isEmpty() -> HeaderAndMessage(header) {
                    LibraryMessage(
                        title = "No videos found",
                        text = "Videos on this device show up here.",
                    ) {
                        TextButton(onClick = onBrowseFiles) { Text("Browse files", color = Color.White) }
                    }
                }
                controller.videos.isEmpty() -> HeaderAndMessage(header) {
                    LibraryMessage(
                        title = "No matches",
                        text = "Nothing fits this search. Try another word or folder.",
                    )
                }
                else -> VideoGrid(controller = controller, header = header, onOpenVideo = onOpenVideo)
            }
        }
    }
}

/** The search box, always at the top. Once the header has scrolled away it also holds the back and sort buttons. */
@Composable
private fun SearchBar(controller: LibraryController, onClose: (() -> Unit)?) {
    val compact = controller.compactHeader
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        if (onClose != null) {
            AnimatedVisibility(visible = compact) {
                IconButton(
                    onClick = onClose,
                    colors = IconButtonDefaults.iconButtonColors(contentColor = Color.White),
                ) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to the video") }
            }
        }
        LibrarySearchField(
            state = controller.queryState,
            onClear = { controller.onQueryChanged("") },
            modifier = Modifier.weight(1f),
        )
        AnimatedVisibility(visible = compact) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                controller.folder?.let { name ->
                    SelectedFolderPill(
                        name = name,
                        onClear = { controller.onFolderSelected(null) },
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
                SortMenu(controller) {
                    IconButton(
                        onClick = controller::onSortButtonClicked,
                        colors = IconButtonDefaults.iconButtonColors(contentColor = Color.White),
                    ) { Icon(Icons.AutoMirrored.Filled.List, contentDescription = "Sort order: ${sortLabel(controller.sort)}") }
                }
            }
        }
    }
}

/** The header with a message centered in the room below it, for when there is no list to scroll. */
@Composable
private fun HeaderAndMessage(header: @Composable () -> Unit, message: @Composable BoxScope.() -> Unit) {
    Column(modifier = Modifier.fillMaxSize()) {
        header()
        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center, content = message)
    }
}

/** The title with the folder chips and the sort row. It is the first item of the grid. */
@Composable
private fun LibraryHeader(controller: LibraryController, onClose: (() -> Unit)?, onBrowseFiles: () -> Unit) {
    Column {
        LibraryTitle(onClose = onClose, onBrowseFiles = onBrowseFiles)
        if (controller.folders.isNotEmpty()) {
            FolderChips(
                folders = controller.folders,
                selected = controller.folder,
                onSelected = controller::onFolderSelected,
                modifier = Modifier.padding(top = 8.dp, bottom = 4.dp),
            )
        }
        SortRow(controller = controller)
    }
}

@Composable
private fun LibraryTitle(onClose: (() -> Unit)?, onBrowseFiles: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(start = if (onClose == null) 16.dp else 4.dp, end = 8.dp),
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
        SortMenu(controller) {
            TextButton(onClick = controller::onSortButtonClicked) {
                Text(sortLabel(controller.sort), color = Color.White)
                Icon(Icons.Filled.ArrowDropDown, contentDescription = null, tint = Color.White)
            }
        }
    }
}

/** A sort button with the menu of sort orders that drops down from it. */
@Composable
private fun SortMenu(controller: LibraryController, button: @Composable () -> Unit) {
    Box {
        button()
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

@Composable
private fun VideoGrid(controller: LibraryController, header: @Composable () -> Unit, onOpenVideo: (VideoItem) -> Unit) {
    val navigationBarHeight = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val gridState = rememberLazyGridState()
    // The grid only reports where it is; the controller decides when the header counts as scrolled away.
    LaunchedEffect(gridState) {
        snapshotFlow { gridState.firstVisibleItemIndex }.collect(controller::onListScrolled)
    }
    // Without a list there is nothing to scroll, so the header must not stay compact.
    DisposableEffect(controller) { onDispose { controller.onListScrolled(0) } }
    LazyVerticalGrid(
        state = gridState,
        columns = GridCells.Adaptive(minSize = 160.dp),
        contentPadding = PaddingValues(start = GRID_SIDE_PADDING, end = GRID_SIDE_PADDING, top = 0.dp, bottom = 16.dp + navigationBarHeight),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize(),
    ) {
        // Item 0, as the controller expects. It spans every column and ignores the grid's side padding.
        item(key = HEADER_KEY, span = { GridItemSpan(maxLineSpan) }) {
            Box(modifier = Modifier.ignoreSidePadding(GRID_SIDE_PADDING)) { header() }
        }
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

private val GRID_SIDE_PADDING = 16.dp
private const val HEADER_KEY = "header"

/** Lets a full-width item use the whole width of the grid, as if the grid had no side padding. */
private fun Modifier.ignoreSidePadding(padding: Dp): Modifier = layout { measurable, constraints ->
    val extra = (padding * 2).roundToPx()
    val width = constraints.maxWidth + extra
    val placeable = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
    layout(constraints.maxWidth, placeable.height) { placeable.place(-padding.roundToPx(), 0) }
}

private fun sortLabel(sort: LibrarySort): String = when (sort) {
    LibrarySort.NEWEST -> "Newest"
    LibrarySort.OLDEST -> "Oldest"
    LibrarySort.NAME -> "Name"
    LibrarySort.LONGEST -> "Longest"
    LibrarySort.LARGEST -> "Largest"
}
