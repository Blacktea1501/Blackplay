# Open with and permissions

[Docs home](../README.md) › Features › Open with and permissions

The app appears in Android's "Open with" list for videos and in the Share sheet, and asks for the video permission on the first start. The permission lets the [library](library.md) list the videos on the device.

## What the user sees

- Opening a video from a file manager or another app offers this player.
- Sharing a video from another app (for example the Share button in Google Photos) lists Blackplay in the Share sheet; choosing it plays the video.
- For some files Android shows a "Allow access to videos" dialog. If it is refused, a message says why the video cannot play.
- On the very first start Android asks "Allow Blackplay to access photos and videos". The app asks only once; refusing shows no message, because the file picker works without the permission.
- The system file picker (`Browse files` in the [library](library.md)) needs no permission.
- Without the permission the library offers `Allow access`, `Open app settings` and `Browse files instead`.
- Pressing the Library icon (four squares) in the player pauses the video and opens the library. Back returns to the video, which carries on if it was playing. Choosing a video opens it and plays it.
- The back gesture from a video closes it and shows the library. Back from the library leaves the app. On the settings page, back returns to the player first.

## How a video arrives

| Source | Path through the code |
|---|---|
| Library card | `LibraryScreen` -> `LibraryController.onVideoClicked(video)` -> `onVideoChosen` -> `PlayerController.onLibraryVideoChosen(video)` |
| `Browse files` | `ActivityResultContracts.OpenDocument` in `PlayerScreen` -> `controller.onVideoPicked(uri)` |
| Another app (Open with) | `ACTION_VIEW` intent -> `MainActivity` -> `externalVideoUri` -> `PlayerScreen` -> `controller.onExternalVideoReceived(uri, hasPermission)` |
| Another app (Share) | `ACTION_SEND` intent, video in `EXTRA_STREAM` -> `MainActivity` -> the same path as Open with |

The manifest has an intent filter for `SEND` with MIME type `video/*`, for the Share sheet. It handles one video; sharing several at once is not offered. It also has an intent filter for `VIEW` with schemes `content` and `file` and MIME type `video/*`. The activity is `singleTask`, so opening another video while the app runs delivers the intent to the running instance (`onNewIntent`).

## Controller flow for the library, the picker and back

| Action | Controller | Effect |
|---|---|---|
| App starts | `onAppStarted(hasPermission)` | Asks for the permission once (`storagePermissionAsked` is saved in the settings). |
| `Allow access` pressed | `onAllowAccessClicked()` | Sets `permissionRequested`, so the view shows the system dialog. |
| Library icon pressed | `onLibraryClicked()` | Pauses a playing video, sets `libraryRequested`. |
| Back from the library over a video | `onLibraryClosed()` | Clears `libraryRequested`, resumes the video if it was playing before. |
| `Browse files` pressed | `onBrowseFilesClicked()` | Sets `pickerRequested`. |
| Back gesture from a video | `onBackPressed()` | Resets hold, zoom, scrubbing and menus, calls `model.close()`. The library shows because no video is open. |

`PlayerScreen` opens the picker when `pickerRequested` is set and then calls `onPickerLaunched()`. The permission dialog works the same way: after showing it, `PlayerScreen` calls `onPermissionDialogLaunched()`, which clears `permissionRequested`. A flag left set would open a second dialog when the activity is recreated (a rotation, say) while the first one is still open. The answer still arrives after a recreation, because the activity result launcher is registered again under the same key. It also forgets the saved video URI when the video closes, so choosing the same file again opens it again.

## Permission rule

`content://` links come with access already. A `file://` path can only be read with the storage permission: `READ_MEDIA_VIDEO` on Android 13 and up, `READ_EXTERNAL_STORAGE` (up to API 32) before that. See [StoragePermission.kt](../../app/src/main/java/dev/blacktea/videoplayer/view/StoragePermission.kt).

The controller makes the decision in `onExternalVideoReceived`:

1. If the video is a `file` URI and there is no permission: remember the URI and set `permissionRequested`.
2. `PlayerScreen` sees that, shows the system dialog and calls `onPermissionDialogLaunched()`.
3. The result goes to `onPermissionResult(granted)`. If granted, the video opens; otherwise `permissionDenied` is set. Either way `externalRequestFinished` is set.
4. For `permissionDenied`, `PlayerScreen` shows a toast and calls `onPermissionMessageShown()`.

Otherwise the video opens straight away, and `externalRequestFinished` is set.

## Why the order of effects matters

Granting a runtime permission can restart the activity. The requested video must still open afterwards, and a video restored from before the restart must not win. So:

- `MainActivity` reads the intent on every start, not only fresh ones, until the video was opened or refused (`forgetExternalVideo`). It saves that in its instance state (`externalVideoHandled`): after the process was killed, Android recreates the activity with the intent that first started it, and without the saved flag that old video would replace the one restored from before.
- `PlayerViewModel` keeps the model, so a recreated activity finds the open video still playing. After the process was killed, it reopens the saved video at the saved position when it is created.
- The effects run in this order: apply the external video, then, once the controller sets `externalRequestFinished`, tell the activity the request is done (`onExternalVideoHandled`) and call `onExternalRequestDropped()`.
- A denied request is also finished, so a later request for the same file counts as new.

## Code

- [MainActivity.kt](../../app/src/main/java/dev/blacktea/videoplayer/MainActivity.kt)
- [PlayerScreen.kt](../../app/src/main/java/dev/blacktea/videoplayer/view/PlayerScreen.kt)
- Controller: `onAppStarted`, `onLibraryClicked`, `onLibraryClosed`, `onBrowseFilesClicked`, `onPickerLaunched`, `onAllowAccessClicked`, `onBackPressed`, `onVideoPicked`, `onLibraryVideoChosen`, `onExternalVideoReceived`, `onPermissionResult`, `onPermissionMessageShown`, `onExternalRequestDropped`
- Tests: `NavigationTest`
- [AndroidManifest.xml](../../app/src/main/AndroidManifest.xml)

The `Uri`-dependent parts are not unit tested, since plain unit tests cannot create an Android `Uri`. See [Testing](../guides/testing.md).

## Related

- [Library](library.md)
- [Known issues](../reference/known-issues.md): reinstalling removes the permission grant.
- [Controller](../architecture/controller.md)
