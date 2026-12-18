# Picture in picture

[Docs home](../README.md) › Features › Picture in picture

Leaving the app while a video plays shrinks it to a small floating window over the other apps.

## What the user sees

- Press Home, or swipe up to leave, while a video plays: the video keeps playing in a small window with the shape of the video.
- The window shows only the picture. Android adds its own buttons (expand, close) when it is tapped.
- Expanding the window returns to the full player with the controls shown.
- Closing the window pauses the video, so it does not play on unseen.
- A paused video, the library and the settings page do not shrink; the app just goes to the background.

## How it works

| Controller value | Meaning |
|---|---|
| `canEnterPictureInPicture` | A video is playing on screen, not in the library or settings, and the seek bar is not being dragged. |
| `pictureInPictureAspectRatio` | The video's width divided by height, limited to 1:2.39 to 2.39:1, which is what Android accepts. 16:9 while unknown. |
| `pictureInPictureActive` | The window is shown. Controls, speed menu and zoom are reset on entering. |

`PictureInPictureEffect` in the view only passes these on: it hands Android the shape and whether leaving may shrink the app (`setAutoEnterEnabled` from Android 12, `onUserLeaveHint` before), and reports back to the controller when the mode changes or the window is closed.

## Code

- Controller: `canEnterPictureInPicture`, `pictureInPictureAspectRatio`, `onPictureInPictureModeChanged`, `onPictureInPictureDismissed` in [PlayerController.kt](../../app/src/main/java/dev/blacktea/videoplayer/controller/PlayerController.kt)
- View: [PictureInPicture.kt](../../app/src/main/java/dev/blacktea/videoplayer/view/PictureInPicture.kt)
- Manifest: `supportsPictureInPicture` on the activity
- Tests: `PictureInPictureTest`

## Related

- [Controller](../architecture/controller.md), [View](../architecture/view.md)
