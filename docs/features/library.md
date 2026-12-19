# Library

[Docs home](../README.md) › Features › Library

A gallery of the videos on the device, grouped by folder, with thumbnails, search and sorting. Videos can be picked to share them, move them to another folder or delete them. It is the home screen of the app.

## What the user sees

- **Home screen:** the library shows when the app opens and no video is open. It lists the folders; tapping a folder opens it, and tapping a video card plays that video.
- **Folder cards:** the picture of the folder's newest video drawn as a small stack, the folder name and the number of videos. Folders are ordered by their newest video. Videos in no named folder are grouped as `Other`.
- **Inside a folder:** the folder name with a back arrow, the number of videos, the sort menu and the videos as cards. Back (the arrow or the back gesture) returns to the folders.
- **Cards:** a thumbnail with the length in a corner, the title, and a line with the resolution and file size (for example `1080p · 4.8 MB`).
- **Search:** typing filters the list. Case is ignored, a word can match part of a title, and every word must match. The folder name counts too. At the top level a search lists the matching videos from every folder instead of the folders; inside a folder it searches that folder. Going back to the folders clears the search.
- **Sort:** `Newest`, `Oldest`, `Name`, `Longest` or `Largest`, from the menu on the right (the same rounded menu as the speed menu; the current order is ticked). It applies to videos, so it shows inside a folder and in search results, not on the folder list.
- **Next and previous** (in the player) move through the videos of the open video's folder, in the chosen sort order.
- **Browse files:** opens Android's own file picker, for a video the library does not list.
- **Library button** (the four-squares icon in the top bar of the player): pauses the video and opens the library over it. The back arrow, or the back gesture, returns to the video, which carries on if it was playing. Choosing the same video again does the same; the controller decides that (`onLibraryVideoChosen`, `onVideoPicked`).
- **Back gesture from a video:** closes the video and shows the library.
- **Without permission:** the library explains that it needs access and offers `Allow access`, `Open app settings` and `Browse files instead`. When the permission is granted (in the dialog or in the system settings) the list loads by itself.
- **Pinned search, scrolling header:** the search box stays at the top. The title and the count row scroll away with the cards. Once they are gone, the search row also shows a back arrow (up to the folders inside a folder, back to the video at the top level when one is open) and, when videos are listed, a sort button.
- **Select mode:** hold a video card to start picking videos. The search row is replaced by a bar with a close button, `N selected`, `All` (or `None` when everything listed is picked), `Share`, `Move` and `Delete` (the last three are icons). A tap on a card then ticks or unticks it instead of playing it. Holding a card and dragging across others picks every card the finger passes over; near the top or bottom edge the list scrolls on its own. Dragging only adds, a tap removes. Back or the close button leaves select mode. Opening or closing a folder also clears the picks. Select mode needs Android 11 or newer; on older versions a hold does nothing.
- **Share:** opens Android's share sheet with the picked videos (one video, or several at once), so another app such as a messenger or Photos can receive them. The files are not changed. Picking ends once the sheet is open.
- **Move:** opens a `Move to` dialog listing the folders the picked videos can go to, and a `New folder` field with `Create and move`. A new folder is made under `Movies`; typing the name of an existing folder uses that folder. Android then asks `Allow Blackplay to modify N videos?`, and a note such as `Moved 2 videos to Movies` follows.
- **Delete:** Android asks `Allow Blackplay to move N videos to trash?`. The videos go to the system trash, where Android keeps them for about 30 days (the Photos or Files app can restore them). If one of them was open in the player, the player closes it.
- **Empty states:** "No videos found" when the device has none, "No matches" when the search or folder hides everything.

## How it fits together

| Layer | Class | Job |
|---|---|---|
| Model | `VideoLibrary` (interface), `MediaStoreVideoLibrary` | Lists the videos from Android's MediaStore and makes thumbnails. |
| Model | `VideoItem` | One video: id, title, length, size, date added, width, height, folder, folder path. The `uri` is built from the id on demand. |
| Model | `FolderItem` | One folder: name, label, number of videos, the cover video and the folder's path. |
| Controller | `LibraryController` | Holds the list, the search text, the open folder and the sort order, and works out which folders and videos to show. |
| Controller | `LibraryRequest` | A change waiting for Android's permission dialog: `Trash` or `Move`. |
| Controller | `PlayerController` | Decides when the library is on screen (`libraryVisible`) and what back means. |
| View | `LibraryScreen` | Draws the pinned search box and the grid (folders or videos), with the title and count row as its first item. |
| View | `SelectionBar`, `MoveFolderDialog`, `dragSelect` | The bar shown while picking, the dialog for choosing where to move, and the hold-and-drag gesture on the grid. |
| View | `VideoCard`, `FolderCard`, `LibrarySearchField`, `LibraryMessage` | Stateless widgets in [view/components](../../app/src/main/java/dev/blacktea/videoplayer/view/components/). |

### Reading the list

`MediaStoreVideoLibrary.loadVideos()` queries `MediaStore.Video.Media` on the IO dispatcher. It needs the storage permission (`READ_MEDIA_VIDEO`, or `READ_EXTERNAL_STORAGE` up to API 32), so without it the list is empty. On every `ON_RESUME` of the activity (`LifecycleEventEffect`), `PlayerScreen` passes the result of the permission check to `LibraryController.onAccessChecked(granted)`. That reloads the list when the app comes back to the front, for example after the user granted the permission or added a file. While reloading, the old list stays on screen. `loaded` says whether there is a list at all: it is false until the first read finishes and again once access is taken away, so the view shows a spinner then, not "No videos".

### Showing the right videos

`LibraryController.folder` is the open folder, or null at the top level. `showingFolders` is true when no folder is open and the search is blank; then the view draws `folderItems`, one `FolderItem` per folder with its video count and cover (its newest video), ordered by the cover's date. Otherwise the view draws `videos`: derived state holding the videos of the open folder (all folders when none is open, as in a search), filtered by the search words and sorted with the chosen order (ties broken by id so the order is stable). Both are recomputed only when their inputs change. `onFolderOpened(name)` and `onFolderClosed()` move between the levels. If a refresh removes the last video of the open folder, the folder closes. `playlistAround(videoId)` gives the player the open video's folder in the chosen order, for next and previous.

### Header and scrolling

The search box is pinned at the top and never moves. The title and the count row are the first item of the grid (`LibraryGrid`), spanning every column, so they scroll away with the videos. An earlier version put the header above the grid and shrank it while scrolling, which resized the grid and made the list jump by the height of the header.

`VideoGrid` reports `firstVisibleItemIndex` to `LibraryController.onListScrolled(firstVisibleItem)`. The controller sets `compactHeader` to true once the first item (the header) is out of view. Then the search row also shows the back arrow and a sort button, so they stay in reach. Each level gets a new grid, so a folder always opens at its top.

The grid has at least two columns (`LibraryColumns` in `LibraryScreen`), and more on wide screens, where a card is at least 160 dp wide. A plain adaptive grid showed one full-width column on phones about 360 dp wide, such as the Galaxy S22. The view only reads `compactHeader`. When there is no grid (loading, no access, no videos, no matches), the header is drawn above the message instead.

### Thumbnails

`MediaStoreVideoLibrary.thumbnailFor(video)` returns a bitmap from `ContentResolver.loadThumbnail` (Android 10 and up) or `MediaStore.Video.Thumbnails` (older). Results are kept in an in-memory cache of 24 MB, and at most three are made at the same time. A card asks for its thumbnail when it appears (`produceState`), so only what is on screen is loaded, and the work is cancelled when a card scrolls away. Failures return null and the card shows a play icon.

### Select, move and delete

The hold and the drag are one gesture, `Modifier.dragSelect` on the grid ([DragSelect.kt](../../app/src/main/java/dev/blacktea/videoplayer/view/components/DragSelect.kt)). It watches touches before the cards do, waits for a long press, then reports the key (the video id) of the card under the finger, and again for each card the finger moves over, to `selection.onVideoHeld`. After the hold starts it consumes the touch, so the cards do not also count it as a tap and the grid does not scroll by it. At the top or bottom edge it scrolls the grid itself.

Picking lives in `LibrarySelection` ([LibrarySelection.kt](../../app/src/main/java/dev/blacktea/videoplayer/controller/LibrarySelection.kt)), reached as `controller.selection`; the names in this section are its own unless they say otherwise. `selectedIds` holds the picked videos; `selecting` is true while it is not empty. `onVideoHeld(videoId)` picks a video and so starts picking (only when `VideoLibrary.canManage`, which is Android 11 and up; the view reads that as `canSelect`). A tap on a card goes to `LibraryController.onVideoClicked(video)`, which picks or unpicks the video while picking and otherwise plays it (it calls `onVideoChosen`, which `PlayerViewModel` connects to `PlayerController.onLibraryVideoChosen`). `onSelectAllClicked` and `onCancelled` (the close button, or back) do what they say. A refresh drops picked videos that no longer exist.

Sharing is simple: `onShareClicked()` sets `shareRequest` to the picked videos; `ChangeRequestEffects` hands the links to `Context.shareVideos` ([ShareVideos.kt](../../app/src/main/java/dev/blacktea/videoplayer/view/ShareVideos.kt)), which builds the intent (`ACTION_SEND` for one video, `ACTION_SEND_MULTIPLE` for several, with the links in `EXTRA_STREAM` and the clip data, and `FLAG_GRANT_READ_URI_PERMISSION` so the chosen app may read them) and opens the chooser, and then calls `onShareLaunched()`, which ends picking. It needs no permission dialog of its own.

Android does not let an app change videos it did not create without asking, so move and delete go through a system dialog:

1. `onDeleteClicked()` or a chosen destination sets `request` to a `LibraryRequest` (`Trash` or `Move`).
2. `ChangeRequestEffects` in `LibraryScreen` asks `requestSender()` for the dialog (`MediaStore.createTrashRequest` or `createWriteRequest`) and launches it.
3. `onRequestResult(granted)` finishes the work. A refusal changes nothing and keeps the picks. For a trash, it sets the note and tells `onVideosTrashed` which ids went, so `PlayerController.onVideosRemoved` closes an open video that was trashed. For a move, `VideoLibrary.move` updates each video's `RELATIVE_PATH` and the note says how many moved.
4. The controller clears the picks, sets `message` (the view shows it as a toast, then calls `onMessageShown`) and refreshes the list.

`moveDestinations` lists every folder except those all picked videos are in already. Android only accepts videos under `DCIM`, `Movies` and `Pictures`, so for a folder elsewhere, such as `Download/Holiday`, the videos go to a folder of the same name under `Movies` (`Movies/Holiday`) and the dialog says so (`saved in Movies/Holiday`). The library groups folders by name, so both show as one folder. `newFolderName` removes the characters Android does not allow (`\ / : * ? " < > |` and control characters), collapses spaces, cuts the name to 60 characters and trims dots; `canCreateFolder` is false when nothing is left.

### Back inside the library

`LibraryScreen` registers a back handler while a folder is open, which calls `onFolderClosed()`, and another while picking, which calls `selection.onCancelled()`. It is registered after the player's handlers, so it runs first: with the library open over a video, back goes up from a folder to the folders, and then back to the video.

### Home screen and back

`PlayerController.libraryVisible` is `libraryRequested || !model.hasVideo`. With no video open the library is simply the home screen, and back leaves the app. With a video open, `onLibraryClicked()` pauses it and sets `libraryRequested`; `onLibraryClosed()` clears it and resumes. `onBackPressed()` (back while a video is on screen) closes the video through `model.close()`, which makes the library visible. See [Open with and permissions](open-with-and-permissions.md) for the permission flow.

## Code

- Model: [VideoItem.kt](../../app/src/main/java/dev/blacktea/videoplayer/model/VideoItem.kt), [FolderItem.kt](../../app/src/main/java/dev/blacktea/videoplayer/model/FolderItem.kt), [VideoLibrary.kt](../../app/src/main/java/dev/blacktea/videoplayer/model/VideoLibrary.kt), [MediaStoreVideoLibrary.kt](../../app/src/main/java/dev/blacktea/videoplayer/model/MediaStoreVideoLibrary.kt)
- Controller: [LibraryController.kt](../../app/src/main/java/dev/blacktea/videoplayer/controller/LibraryController.kt), [LibrarySelection.kt](../../app/src/main/java/dev/blacktea/videoplayer/controller/LibrarySelection.kt), [LibraryRequest.kt](../../app/src/main/java/dev/blacktea/videoplayer/controller/LibraryRequest.kt), and `onVideosRemoved`, `onLibraryClicked`, `onLibraryClosed`, `onBrowseFilesClicked`, `onAllowAccessClicked`, `onBackPressed` in [PlayerController.kt](../../app/src/main/java/dev/blacktea/videoplayer/controller/PlayerController.kt)
- View: [LibraryScreen.kt](../../app/src/main/java/dev/blacktea/videoplayer/view/LibraryScreen.kt), [VideoCard.kt](../../app/src/main/java/dev/blacktea/videoplayer/view/components/VideoCard.kt), [FolderCard.kt](../../app/src/main/java/dev/blacktea/videoplayer/view/components/FolderCard.kt), [DragSelect.kt](../../app/src/main/java/dev/blacktea/videoplayer/view/components/DragSelect.kt), [SelectionBar.kt](../../app/src/main/java/dev/blacktea/videoplayer/view/components/SelectionBar.kt), [MoveFolderDialog.kt](../../app/src/main/java/dev/blacktea/videoplayer/view/components/MoveFolderDialog.kt), [LibraryControls.kt](../../app/src/main/java/dev/blacktea/videoplayer/view/components/LibraryControls.kt)
- Formatting: [LibraryFormat.kt](../../app/src/main/java/dev/blacktea/videoplayer/util/LibraryFormat.kt) (`formatFileSize`, `formatResolutionLabel`, `formatVideoDetails`, `formatVideoCount`, `formatFolderCount`)
- Tests: `LibraryControllerTest`, `LibrarySelectionTest` (both with `FakeVideoLibrary`), `NavigationTest`, `LibraryFormatTest`

The `MediaStore` code and the Compose screens are not unit tested. See [Testing](../guides/testing.md).

## Known limits

- On Android 14 and up a user can allow only selected photos and videos ("limited access"). The library then lists only those; `Browse files` reaches the rest.
- The list reflects MediaStore. A file that Android has not indexed yet does not show until it has.
- The search, folder and sort choices are kept only while the app runs.
- Select, move and delete need Android 11 (API 30) or newer. Older versions only play.
- Videos can only be moved into folders under `DCIM`, `Movies` and `Pictures`; Android refuses other places such as `Download`. Moving to a folder elsewhere uses a same-named folder under `Movies`, and a new folder is always made there.
- Moving changes the file's folder only; the app cannot rename videos or create empty folders.
- Deleting goes to Android's trash (restorable for about 30 days), not a permanent delete.

## Related

- [Open with and permissions](open-with-and-permissions.md), [Playback controls](playback-controls.md), [Controller](../architecture/controller.md), [View](../architecture/view.md)
