# Library

[Docs home](../README.md) › Features › Library

A gallery of the videos on the device, grouped by folder, with thumbnails, search and sorting. It is the home screen of the app.

## What the user sees

- **Home screen:** the library shows when the app opens and no video is open. It lists the folders; tapping a folder opens it, and tapping a video card plays that video.
- **Folder cards:** the picture of the folder's newest video drawn as a small stack, the folder name and the number of videos. Folders are ordered by their newest video. Videos in no named folder are grouped as `Other`.
- **Inside a folder:** the folder name with a back arrow, the number of videos, the sort menu and the videos as cards. Back (the arrow or the back gesture) returns to the folders.
- **Cards:** a thumbnail with the length in a corner, the title, and a line with the resolution and file size (for example `1080p · 4.8 MB`).
- **Search:** typing filters the list. Case is ignored, a word can match part of a title, and every word must match. The folder name counts too. At the top level a search lists the matching videos from every folder instead of the folders; inside a folder it searches that folder. Going back to the folders clears the search.
- **Sort:** `Newest`, `Oldest`, `Name`, `Longest` or `Largest`, from the menu on the right. It applies to videos, so it shows inside a folder and in search results, not on the folder list.
- **Next and previous** (in the player) move through the videos of the open video's folder, in the chosen sort order.
- **Browse files:** opens Android's own file picker, for a video the library does not list.
- **Library button** (top bar of the player): pauses the video and opens the library over it. The back arrow, or the back gesture, returns to the video, which carries on if it was playing. Choosing the same video again does the same.
- **Back gesture from a video:** closes the video and shows the library.
- **Without permission:** the library explains that it needs access and offers `Allow access`, `Open app settings` and `Browse files instead`. When the permission is granted (in the dialog or in the system settings) the list loads by itself.
- **Pinned search, scrolling header:** the search box stays at the top. The title and the count row scroll away with the cards. Once they are gone, the search row also shows a back arrow (up to the folders inside a folder, back to the video at the top level when one is open) and, when videos are listed, a sort button.
- **Empty states:** "No videos found" when the device has none, "No matches" when the search or folder hides everything.

## How it fits together

| Layer | Class | Job |
|---|---|---|
| Model | `VideoLibrary` (interface), `MediaStoreVideoLibrary` | Lists the videos from Android's MediaStore and makes thumbnails. |
| Model | `VideoItem` | One video: id, title, length, size, date added, width, height, folder. The `uri` is built from the id on demand. |
| Model | `FolderItem` | One folder: name, label, number of videos and the cover video. |
| Controller | `LibraryController` | Holds the list, the search text, the open folder and the sort order, and works out which folders and videos to show. |
| Controller | `PlayerController` | Decides when the library is on screen (`libraryVisible`) and what back means. |
| View | `LibraryScreen` | Draws the pinned search box and the grid (folders or videos), with the title and count row as its first item. |
| View | `VideoCard`, `FolderCard`, `LibrarySearchField`, `LibraryMessage` | Stateless widgets in [view/components](../../app/src/main/java/dev/blacktea/videoplayer/view/components/). |

### Reading the list

`MediaStoreVideoLibrary.loadVideos()` queries `MediaStore.Video.Media` on the IO dispatcher. It needs the storage permission (`READ_MEDIA_VIDEO`, or `READ_EXTERNAL_STORAGE` up to API 32), so without it the list is empty. `MainActivity` counts every `onResume`, and `PlayerScreen` passes the result of the permission check to `LibraryController.onAccessChecked(granted)` each time. That reloads the list when the app comes back to the front, for example after the user granted the permission or added a file. While reloading, the old list stays on screen.

### Showing the right videos

`LibraryController.folder` is the open folder, or null at the top level. `showingFolders` is true when no folder is open and the search is blank; then the view draws `folderItems`, one `FolderItem` per folder with its video count and cover (its newest video), ordered by the cover's date. Otherwise the view draws `videos`: derived state holding the videos of the open folder (all folders when none is open, as in a search), filtered by the search words and sorted with the chosen order (ties broken by id so the order is stable). Both are recomputed only when their inputs change. `onFolderOpened(name)` and `onFolderClosed()` move between the levels. If a refresh removes the last video of the open folder, the folder closes. `playlistAround(videoId)` gives the player the open video's folder in the chosen order, for next and previous.

### Header and scrolling

The search box is pinned at the top and never moves. The title and the count row are the first item of the grid (`LibraryGrid`), spanning every column, so they scroll away with the videos. An earlier version put the header above the grid and shrank it while scrolling, which resized the grid and made the list jump by the height of the header.

`VideoGrid` reports `firstVisibleItemIndex` to `LibraryController.onListScrolled(firstVisibleItem)`. The controller sets `compactHeader` to true once the first item (the header) is out of view. Then the search row also shows the back arrow and a sort button, so they stay in reach. Each level gets a new grid, so a folder always opens at its top.

The grid has at least two columns (`LibraryColumns` in `LibraryScreen`), and more on wide screens, where a card is at least 160 dp wide. A plain adaptive grid showed one full-width column on phones about 360 dp wide, such as the Galaxy S22. The view only reads `compactHeader`. When there is no grid (loading, no access, no videos, no matches), the header is drawn above the message instead.

### Thumbnails

`MediaStoreVideoLibrary.thumbnailFor(video)` returns a bitmap from `ContentResolver.loadThumbnail` (Android 10 and up) or `MediaStore.Video.Thumbnails` (older). Results are kept in an in-memory cache of 24 MB, and at most three are made at the same time. A card asks for its thumbnail when it appears (`produceState`), so only what is on screen is loaded, and the work is cancelled when a card scrolls away. Failures return null and the card shows a play icon.

### Back inside the library

`LibraryScreen` registers a back handler while a folder is open, which calls `onFolderClosed()`. It is registered after the player's handlers, so it runs first: with the library open over a video, back goes up from a folder to the folders, and then back to the video.

### Home screen and back

`PlayerController.libraryVisible` is `libraryRequested || !model.hasVideo`. With no video open the library is simply the home screen, and back leaves the app. With a video open, `onLibraryClicked()` pauses it and sets `libraryRequested`; `onLibraryClosed()` clears it and resumes. `onBackPressed()` (back while a video is on screen) closes the video through `model.close()`, which makes the library visible. See [Open with and permissions](open-with-and-permissions.md) for the permission flow.

## Code

- Model: [VideoItem.kt](../../app/src/main/java/dev/blacktea/videoplayer/model/VideoItem.kt), [FolderItem.kt](../../app/src/main/java/dev/blacktea/videoplayer/model/FolderItem.kt), [VideoLibrary.kt](../../app/src/main/java/dev/blacktea/videoplayer/model/VideoLibrary.kt), [MediaStoreVideoLibrary.kt](../../app/src/main/java/dev/blacktea/videoplayer/model/MediaStoreVideoLibrary.kt)
- Controller: [LibraryController.kt](../../app/src/main/java/dev/blacktea/videoplayer/controller/LibraryController.kt), and `onLibraryClicked`, `onLibraryClosed`, `onBrowseFilesClicked`, `onAllowAccessClicked`, `onBackPressed` in [PlayerController.kt](../../app/src/main/java/dev/blacktea/videoplayer/controller/PlayerController.kt)
- View: [LibraryScreen.kt](../../app/src/main/java/dev/blacktea/videoplayer/view/LibraryScreen.kt), [VideoCard.kt](../../app/src/main/java/dev/blacktea/videoplayer/view/components/VideoCard.kt), [FolderCard.kt](../../app/src/main/java/dev/blacktea/videoplayer/view/components/FolderCard.kt), [LibraryControls.kt](../../app/src/main/java/dev/blacktea/videoplayer/view/components/LibraryControls.kt)
- Formatting: [LibraryFormat.kt](../../app/src/main/java/dev/blacktea/videoplayer/util/LibraryFormat.kt) (`formatFileSize`, `formatResolutionLabel`, `formatVideoDetails`, `formatVideoCount`, `formatFolderCount`)
- Tests: `LibraryControllerTest` (with `FakeVideoLibrary`), `NavigationTest`, `LibraryFormatTest`

The `MediaStore` code and the Compose screens are not unit tested. See [Testing](../guides/testing.md).

## Known limits

- On Android 14 and up a user can allow only selected photos and videos ("limited access"). The library then lists only those; `Browse files` reaches the rest.
- The list reflects MediaStore. A file that Android has not indexed yet does not show until it has.
- The search, folder and sort choices are kept only while the app runs.

## Related

- [Open with and permissions](open-with-and-permissions.md), [Playback controls](playback-controls.md), [Controller](../architecture/controller.md), [View](../architecture/view.md)
