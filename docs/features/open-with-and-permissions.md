# Open with and permissions

[Docs home](../README.md) › Features › Open with and permissions

The app appears in Android's "Open with" list for videos, and asks for storage permission when a video arrives as a plain file path.

## What the user sees

- Opening a video from a file manager or another app offers this player.
- For some files Android shows a "Allow access to videos" dialog. If it is refused, a message says why the video cannot play.
- The file picker (the Open button) needs no permission.

## How a video arrives

| Source | Path through the code |
|---|---|
| Open button | `ActivityResultContracts.OpenDocument` in `PlayerScreen` -> `controller.onVideoPicked(uri)` |
| Another app | `ACTION_VIEW` intent -> `MainActivity` -> `externalVideoUri` -> `PlayerScreen` -> `controller.onExternalVideoReceived(uri, hasPermission)` |

The manifest has an intent filter for `VIEW` with schemes `content`, `file`, `http` and `https` and MIME type `video/*`. The activity is `singleTask`, so opening another video while the app runs delivers the intent to the running instance (`onNewIntent`).

## Permission rule

`content://` links come with access already. A `file://` path can only be read with the storage permission: `READ_MEDIA_VIDEO` on Android 13 and up, `READ_EXTERNAL_STORAGE` (up to API 32) before that. See [StoragePermission.kt](../../app/src/main/java/dev/blacktea/videoplayer/view/StoragePermission.kt).

The controller makes the decision in `onExternalVideoReceived`:

1. If the video is a `file` URI and there is no permission: remember the URI and set `permissionRequested`.
2. `PlayerScreen` sees that and shows the system dialog.
3. The result goes to `onPermissionResult(granted)`. If granted, the video opens; otherwise `permissionDenied` is set.
4. `PlayerScreen` shows a toast, calls `onPermissionMessageShown()`, and drops the request.

Otherwise the video opens straight away.

## Why the order of effects matters

Granting a runtime permission can restart the activity. The requested video must still open afterwards, and a video restored from before the restart must not win. So:

- `MainActivity` reads the intent on every start, not only fresh ones, and clears it only once the video is open (`forgetExternalVideo`).
- `PlayerScreen` keeps the last opened video in `rememberSaveable` so recreation reopens it.
- The effects run in this order: mirror the model's URI into the saved one, reopen the saved one, then apply the external one (so the incoming video wins), then tell the activity the request is done.
- A denied request is also dropped, so a later request for the same file counts as new.

## Code

- [MainActivity.kt](../../app/src/main/java/dev/blacktea/videoplayer/MainActivity.kt)
- [PlayerScreen.kt](../../app/src/main/java/dev/blacktea/videoplayer/view/PlayerScreen.kt)
- Controller: `onVideoPicked`, `onExternalVideoReceived`, `onPermissionResult`, `onPermissionMessageShown`
- [AndroidManifest.xml](../../app/src/main/AndroidManifest.xml)

The `Uri`-dependent parts are not unit tested, since plain unit tests cannot create an Android `Uri`. See [Testing](../guides/testing.md).

## Related

- [Known issues](../reference/known-issues.md): reinstalling removes the permission grant.
- [Controller](../architecture/controller.md)
