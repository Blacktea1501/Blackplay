package dev.blacktea.videoplayer.view

import dev.blacktea.videoplayer.R
import androidx.compose.ui.res.stringResource
import android.app.Activity
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.layout.layout
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.Density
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
 * It lists the folders first; opening one shows its videos. A search lists matching videos from every folder.
 * The search box stays pinned at the top. The title and the count or sort row are the grid's first item,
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
    // Back from a folder goes up to the folders. Registered here, so it wins over the player's back handlers.
    BackHandler(enabled = controller.folder != null, onBack = controller::onFolderClosed)
    // Back while videos are picked only cancels the picking. Registered last, so it wins over the folder one.
    BackHandler(enabled = controller.selecting, onBack = controller::onSelectionCleared)
    ChangeRequestEffects(controller)
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .statusBarsPadding()
            .displayCutoutPadding()
            .imePadding(),
    ) {
        if (controller.selecting) {
            SelectionBar(
                countText = stringResource(R.string.selected_count, controller.selectedIds.size),
                allSelected = controller.videos.all { it.id in controller.selectedIds },
                onClose = controller::onSelectionCleared,
                onSelectAll = controller::onSelectAllClicked,
                onShare = controller::onShareClicked,
                onMove = controller::onMoveClicked,
                onDelete = controller::onDeleteClicked,
            )
        } else {
            SearchBar(controller = controller, onBack = if (controller.folder != null) controller::onFolderClosed else onClose)
        }
        if (controller.moveDialogVisible) {
            val destinations = controller.moveDestinations
            MoveFolderDialog(
                folders = destinations.map { FolderOption(it.label, destinationText(controller.destinationDetails(it))) },
                nameState = controller.newFolderState,
                canCreate = controller.canCreateFolder,
                onFolderChosen = { controller.onMoveDestinationChosen(destinations[it]) },
                onCreate = controller::onNewFolderConfirmed,
                onDismiss = controller::onMoveDialogDismissed,
            )
        }
        val header: @Composable () -> Unit = { LibraryHeader(controller = controller, onClose = onClose, onBrowseFiles = onBrowseFiles) }
        // Platform glue only: a touch anywhere below the search box takes the focus from it, which hides the keyboard.
        // It watches first and consumes nothing, so the cards still get their taps and the grid still scrolls.
        val focusManager = LocalFocusManager.current
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        focusManager.clearFocus()
                    }
                },
        ) {
            when {
                !controller.hasAccess -> HeaderAndMessage(header) {
                    LibraryMessage(
                        title = stringResource(R.string.allow_access_title),
                        text = stringResource(R.string.allow_access_text),
                    ) {
                        Button(
                            onClick = onAllowAccess,
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                        ) { Text(stringResource(R.string.allow_access)) }
                        TextButton(onClick = onOpenAppSettings) { Text(stringResource(R.string.open_app_settings), color = Color.White) }
                        TextButton(onClick = onBrowseFiles) { Text(stringResource(R.string.browse_files_instead), color = Color.White) }
                    }
                }
                !controller.loaded || controller.loading -> HeaderAndMessage(header) {
                    CircularProgressIndicator(color = Color.White)
                }
                controller.allVideos.isEmpty() -> HeaderAndMessage(header) {
                    LibraryMessage(
                        title = stringResource(R.string.no_videos_title),
                        text = stringResource(R.string.no_videos_text),
                    ) {
                        TextButton(onClick = onBrowseFiles) { Text(stringResource(R.string.browse_files), color = Color.White) }
                    }
                }
                !controller.hasResults -> HeaderAndMessage(header) {
                    LibraryMessage(
                        title = stringResource(R.string.no_matches_title),
                        text = stringResource(R.string.no_matches_text),
                    )
                }
                // A new grid for each level. It opens where the controller remembers it was left.
                else -> key(controller.folder, controller.searching) {
                    LibraryGrid(controller = controller, scrollKey = controller.scrollKey, header = header, dragSelectVideos = !controller.showingFolders && controller.canSelect) {
                        if (controller.showingFolders) {
                            items(controller.matchingFolders, key = { "folder:${it.name}" }) { folder ->
                                val pinned = controller.isPinned(folder.name)
                                Box {
                                    FolderCard(
                                        name = folder.label,
                                        details = videoCountText(folder.videoCount),
                                        loadThumbnail = { controller.thumbnailFor(folder.cover) },
                                        onClick = { controller.onFolderOpened(folder.name) },
                                        onLongClick = { controller.onFolderHeld(folder.name) },
                                        pinned = pinned,
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                    StyledMenu(expanded = controller.folderMenu == folder.name, onDismiss = controller::onFolderMenuDismissed) {
                                        StyledMenuItem(
                                            text = stringResource(if (pinned) R.string.unpin else R.string.pin_to_top),
                                            selected = false,
                                            onClick = { controller.onPinToggled(folder.name) },
                                        )
                                    }
                                }
                            }
                        } else {
                            items(controller.videos, key = { it.id }) { video ->
                                VideoCard(
                                    title = video.title,
                                    durationText = formatTime(video.durationMs),
                                    details = formatVideoDetails(video.width, video.height, video.sizeBytes),
                                    loadThumbnail = { controller.thumbnailFor(video) },
                                    onClick = { if (controller.onVideoClicked(video)) onOpenVideo(video) },
                                    selecting = controller.selecting,
                                    selected = video.id in controller.selectedIds,
                                    favorite = controller.isFavorite(video.id),
                                    onFavoriteClick = { controller.onFavoriteToggled(video.id) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Platform glue only: shows Android's permission dialog for a waiting move or delete, tells the
 * controller the answer, and shows the controller's notes as toasts. The controller decides everything else.
 */
@Composable
private fun ChangeRequestEffects(controller: LibraryController) {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        controller.onRequestResult(result.resultCode == Activity.RESULT_OK)
    }
    LaunchedEffect(controller.request) {
        if (controller.request == null) return@LaunchedEffect
        val sender = controller.requestSender()
        if (sender != null) launcher.launch(IntentSenderRequest.Builder(sender).build()) else controller.onRequestResult(false)
    }
    LaunchedEffect(controller.shareRequest) {
        val videos = controller.shareRequest ?: return@LaunchedEffect
        context.shareVideos(videos.map { it.uri })
        controller.onShareLaunched()
    }
    LaunchedEffect(controller.message) {
        controller.message?.let {
            Toast.makeText(context, context.textOf(it), Toast.LENGTH_LONG).show()
            controller.onMessageShown()
        }
    }
}

/** The search box, always at the top. Once the header has scrolled away it also holds the back and sort buttons. */
@Composable
private fun SearchBar(controller: LibraryController, onBack: (() -> Unit)?) {
    val compact = controller.compactHeader
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        if (onBack != null) {
            AnimatedVisibility(visible = compact) {
                IconButton(
                    onClick = onBack,
                    colors = IconButtonDefaults.iconButtonColors(contentColor = Color.White),
                ) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back)) }
            }
        }
        LibrarySearchField(
            state = controller.queryState,
            hint = stringResource(if (controller.showingFolders) R.string.search_folders else R.string.search_videos),
            onClear = { controller.onQueryChanged("") },
            modifier = Modifier.weight(1f),
        )
        AnimatedVisibility(visible = compact) {
            SortMenu(controller) {
                IconButton(
                    onClick = controller::onSortButtonClicked,
                    colors = IconButtonDefaults.iconButtonColors(contentColor = Color.White),
                ) { Icon(Icons.AutoMirrored.Filled.List, contentDescription = stringResource(R.string.sort_order, currentSortLabel(controller))) }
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

/** The title, then the count (with the sort order when videos are listed). It is the first item of the grid. */
@Composable
private fun LibraryHeader(controller: LibraryController, onClose: (() -> Unit)?, onBrowseFiles: () -> Unit) {
    Column {
        val folderLabel = controller.folderLabel
        if (folderLabel != null) {
            FolderTitle(name = folderLabel, onBack = controller::onFolderClosed)
        } else {
            LibraryTitle(onClose = onClose, onBrowseFiles = onBrowseFiles)
        }
        CountRow(controller = controller)
    }
}

/** The title inside a folder: a back arrow to the folders, and the folder name. */
@Composable
private fun FolderTitle(name: String, onBack: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 16.dp),
    ) {
        IconButton(
            onClick = onBack,
            colors = IconButtonDefaults.iconButtonColors(contentColor = Color.White),
        ) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back_to_folders)) }
        Text(
            text = name,
            color = Color.White,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f).padding(start = 4.dp),
        )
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
            ) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back_to_video)) }
        }
        Text(
            text = stringResource(R.string.library),
            color = Color.White,
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.weight(1f).padding(start = if (onClose == null) 0.dp else 4.dp),
        )
        TextButton(onClick = onBrowseFiles) { Text(stringResource(R.string.browse_files), color = Color.White.copy(alpha = 0.8f)) }
    }
}

/** The number of folders or videos shown on the left, the sort order on the right when videos are listed. */
@Composable
private fun CountRow(controller: LibraryController) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 8.dp).heightIn(min = 48.dp),
    ) {
        val ready = controller.hasAccess && controller.loaded
        Text(
            text = when {
                !ready -> ""
                controller.showingFolders -> folderCountText(controller.matchingFolders.size)
                else -> videoCountText(controller.videos.size)
            },
            color = Color.White.copy(alpha = 0.55f),
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.weight(1f),
        )
        SortMenu(controller) {
            TextButton(onClick = controller::onSortButtonClicked) {
                Text(currentSortLabel(controller), color = Color.White)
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
        StyledMenu(expanded = controller.sortMenuVisible, onDismiss = controller::onSortMenuDismissed) {
            if (controller.showingFolders) {
                FolderSort.entries.forEach { option ->
                    StyledMenuItem(text = folderSortLabel(option), selected = option == controller.folderSort, onClick = { controller.onFolderSortSelected(option) })
                }
            } else {
                LibrarySort.entries.forEach { option ->
                    StyledMenuItem(text = sortLabel(option), selected = option == controller.sort, onClick = { controller.onSortSelected(option) })
                }
            }
        }
    }
}

/** The grid under the search box. Its first item is [header]; [content] adds the cards. */
@Composable
private fun LibraryGrid(
    controller: LibraryController,
    scrollKey: String?,
    header: @Composable () -> Unit,
    dragSelectVideos: Boolean,
    content: LazyGridScope.() -> Unit,
) {
    val navigationBarHeight = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    // The controller remembers where this list was left, so it opens there again after a video or a folder.
    val start = remember(scrollKey) { controller.scrollPositionOf(scrollKey) }
    val gridState = rememberLazyGridState(start.firstVisibleItem, start.offset)
    // The grid only reports where it is; the controller decides when the header counts as scrolled away.
    LaunchedEffect(gridState) {
        snapshotFlow { gridState.firstVisibleItemIndex }.collect(controller::onListScrolled)
    }
    LaunchedEffect(gridState, scrollKey) {
        snapshotFlow { gridState.firstVisibleItemIndex to gridState.firstVisibleItemScrollOffset }
            .collect { (index, offset) -> controller.onScrollPositionChanged(scrollKey, index, offset) }
    }
    // Without a list there is nothing to scroll, so the header must not stay compact.
    DisposableEffect(controller) { onDispose { controller.onListScrolled(0) } }
    LazyVerticalGrid(
        state = gridState,
        columns = LibraryColumns,
        contentPadding = PaddingValues(start = GRID_SIDE_PADDING, end = GRID_SIDE_PADDING, top = 0.dp, bottom = 16.dp + navigationBarHeight),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxSize().dragSelect(gridState, enabled = dragSelectVideos) { key -> (key as? Long)?.let(controller::onVideoHeld) },
    ) {
        // Item 0, as the controller expects. It spans every column and ignores the grid's side padding.
        item(key = HEADER_KEY, span = { GridItemSpan(maxLineSpan) }) {
            Box(modifier = Modifier.ignoreSidePadding(GRID_SIDE_PADDING)) { header() }
        }
        content()
    }
}

/**
 * As many columns as fit cards of at least [CARD_MIN_WIDTH], but never fewer than [MIN_COLUMNS].
 * A plain adaptive grid dropped to one full-width column on phones about 360 dp wide, such as a Galaxy S22.
 */
private val LibraryColumns = object : GridCells {
    override fun Density.calculateCrossAxisCellSizes(availableSize: Int, spacing: Int): List<Int> {
        val count = maxOf(MIN_COLUMNS, (availableSize + spacing) / (CARD_MIN_WIDTH.roundToPx() + spacing))
        val room = availableSize - spacing * (count - 1)
        val cell = room / count
        // The leftover pixels go to the first columns, so the cells fill the width exactly.
        return List(count) { cell + if (it < room - cell * count) 1 else 0 }
    }
}

private const val MIN_COLUMNS = 2
private val CARD_MIN_WIDTH = 160.dp
private val GRID_SIDE_PADDING = 16.dp
private const val HEADER_KEY = "header"

/** Lets a full-width item use the whole width of the grid, as if the grid had no side padding. */
private fun Modifier.ignoreSidePadding(padding: Dp): Modifier = layout { measurable, constraints ->
    val extra = (padding * 2).roundToPx()
    val width = constraints.maxWidth + extra
    val placeable = measurable.measure(constraints.copy(minWidth = width, maxWidth = width))
    layout(constraints.maxWidth, placeable.height) { placeable.place(-padding.roundToPx(), 0) }
}

@Composable
private fun currentSortLabel(controller: LibraryController): String =
    if (controller.showingFolders) folderSortLabel(controller.folderSort) else sortLabel(controller.sort)

@Composable
private fun folderSortLabel(sort: FolderSort): String = stringResource(
    when (sort) {
        FolderSort.NEWEST -> R.string.sort_newest
        FolderSort.NAME -> R.string.sort_name
        FolderSort.MOST_VIDEOS -> R.string.sort_most_videos
    },
)

@Composable
private fun sortLabel(sort: LibrarySort): String = stringResource(
    when (sort) {
        LibrarySort.NEWEST -> R.string.sort_newest
        LibrarySort.OLDEST -> R.string.sort_oldest
        LibrarySort.NAME -> R.string.sort_name
        LibrarySort.LONGEST -> R.string.sort_longest
        LibrarySort.LARGEST -> R.string.sort_largest
    },
)
