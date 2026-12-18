# Library

[Docs home](../README.md) › Features › Library

A gallery of the videos on the device, with thumbnails, search, folders and sorting. It is the home screen of the app.

## What the user sees

- **Home screen:** the library shows when the app opens and no video is open. Tapping a card plays that video.
- **Cards:** a thumbnail with the length in a corner, the title, and a line with the resolution and file size (for example `1080p · 4.8 MB`).
- **Search:** typing filters the list. Case is ignored, a word can match part of a title, and every word must match. The folder name counts too.
- **Folders:** a row of chips: `All`, then each folder that holds videos, the fullest first.
- **Sort:** `Newest`, `Oldest`, `Name`, `Longest` or `Largest`, from the menu on the right.
- **Browse files:** opens Android's own file picker, for a video the library does not list.
- **Library button** (top bar of the player): pauses the video and opens the library over it. The back arrow, or the back gesture, returns to the video, which carries on if it was playing. Choosing the same video again does the same.
- **Back gesture from a video:** closes the video and shows the library.
- **Without permission:** the library explains that it needs access and offers `Allow access`, `Open app settings` and `Browse files instead`. When the permission is granted (in the dialog or in the system settings) the list loads by itself.
- **Compact header:** scrolling down the list shrinks the title, search box, folder chips and sort row into one slim row: back arrow (when there is a video to go back to), a slimmer search box, the chosen folder as a small pill (tap it to show all folders), and a sort button. Scrolling back up, or reaching the first video, brings the full header back.
- **Empty states:** "No videos found" when the device has none, "No matches" when the search or folder hides everything.

## How it fits together

| Layer | Class | Job |
|---|---|---|
| Model | `VideoLibrary` (interface), `MediaStoreVideoLibrary` | Lists the videos from Android's MediaStore and makes thumbnails. |
| Model | `VideoItem` | One video: id, title, length, size, date added, width, height, folder. The `uri` is built from the id on demand. |
| Controller | `LibraryController` | Holds the list, the search text, the folder and the sort order, and works out which videos to show. |
| Controller | `PlayerController` | Decides when the library is on screen (`libraryVisible`) and what back means. |
| View | `LibraryScreen` | Draws the header, search box, chips, sort row and grid. |
| View | `VideoCard`, `LibrarySearchField`, `FolderChips`, `LibraryMessage` | Stateless widgets in [view/components](../../app/src/main/java/dev/blacktea/videoplayer/view/components/). |

### Reading the list

`MediaStoreVideoLibrary.loadVideos()` queries `MediaStore.Video.Media` on the IO dispatcher. It needs the storage permission (`READ_MEDIA_VIDEO`, or `READ_EXTERNAL_STORAGE` up to API 32), so without it the list is empty. `MainActivity` counts every `onResume`, and `PlayerScreen` passes the result of the permission check to `LibraryController.onAccessChecked(granted)` each time. That reloads the list when the app comes back to the front, for example after the user granted the permission or added a file. While reloading, the old list stays on screen.

### Showing the right videos

`LibraryController.videos` is a derived state: the full list, filtered by folder and search words, sorted with the chosen order (ties broken by id so the order is stable). It is recomputed only when one of those inputs changes. `folders` is derived the same way. If a refresh removes the last video of the selected folder, the folder filter resets.

### Compact header

`VideoGrid` reports each scroll of the list to `LibraryController.onListScrolled(deltaY)` through a nested scroll connection, and calls `onListAtTop()` when the grid cannot scroll back any further. The controller adds up finger travel in one direction: 120 px down makes `compactHeader` true, 60 px back up makes it false, and a turn of direction starts the count again, so a small wobble does not flicker the header. The view only reads `compactHeader`. The search box is the same composable in both forms, so it keeps its focus when the header shrinks.

### Thumbnails

`MediaStoreVideoLibrary.thumbnailFor(video)` returns a bitmap from `ContentResolver.loadThumbnail` (Android 10 and up) or `MediaStore.Video.Thumbnails` (older). Results are kept in an in-memory cache of 24 MB, and at most three are made at the same time. A card asks for its thumbnail when it appears (`produceState`), so only what is on screen is loaded, and the work is cancelled when a card scrolls away. Failures return null and the card shows a play icon.

### Home screen and back

`PlayerController.libraryVisible` is `libraryRequested || !model.hasVideo`. With no video open the library is simply the home screen, and back leaves the app. With a video open, `onLibraryClicked()` pauses it and sets `libraryRequested`; `onLibraryClosed()` clears it and resumes. `onBackPressed()` (back while a video is on screen) closes the video through `model.close()`, which makes the library visible. See [Open with and permissions](open-with-and-permissions.md) for the permission flow.

## Code

- Model: [VideoItem.kt](../../app/src/main/java/dev/blacktea/videoplayer/model/VideoItem.kt), [VideoLibrary.kt](../../app/src/main/java/dev/blacktea/videoplayer/model/VideoLibrary.kt), [MediaStoreVideoLibrary.kt](../../app/src/main/java/dev/blacktea/videoplayer/model/MediaStoreVideoLibrary.kt)
- Controller: [LibraryController.kt](../../app/src/main/java/dev/blacktea/videoplayer/controller/LibraryController.kt), and `onLibraryClicked`, `onLibraryClosed`, `onBrowseFilesClicked`, `onAllowAccessClicked`, `onBackPressed` in [PlayerController.kt](../../app/src/main/java/dev/blacktea/videoplayer/controller/PlayerController.kt)
- View: [LibraryScreen.kt](../../app/src/main/java/dev/blacktea/videoplayer/view/LibraryScreen.kt), [VideoCard.kt](../../app/src/main/java/dev/blacktea/videoplayer/view/components/VideoCard.kt), [LibraryControls.kt](../../app/src/main/java/dev/blacktea/videoplayer/view/components/LibraryControls.kt)
- Formatting: [LibraryFormat.kt](../../app/src/main/java/dev/blacktea/videoplayer/util/LibraryFormat.kt) (`formatFileSize`, `formatResolutionLabel`, `formatVideoDetails`, `formatVideoCount`)
- Tests: `LibraryControllerTest` (with `FakeVideoLibrary`), `NavigationTest`, `LibraryFormatTest`

The `MediaStore` code and the Compose screens are not unit tested. See [Testing](../guides/testing.md).

## Known limits

- On Android 14 and up a user can allow only selected photos and videos ("limited access"). The library then lists only those; `Browse files` reaches the rest.
- The list reflects MediaStore. A file that Android has not indexed yet does not show until it has.
- The search, folder and sort choices are kept only while the app runs.

## Related

- [Open with and permissions](open-with-and-permissions.md), [Playback controls](playback-controls.md), [Controller](../architecture/controller.md), [View](../architecture/view.md)
