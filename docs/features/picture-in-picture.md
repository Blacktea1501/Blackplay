# Picture in picture

[Docs home](../README.md) › Features › Picture in picture

Leaving the app while a video plays shrinks it to a small floating window over the other apps.

## What the user sees

- Press Home, or swipe up to leave, while a video plays: the video keeps playing in a small window with the shape of the video.
- The window shows only the picture. Tapping it shows Android's buttons (expand, close) and a play/pause button from the app. Pausing in the window keeps it open; the button then shows play.
- Expanding the window returns to the full player with the controls shown.
- Closing the window pauses the video, so it does not play on unseen.
- A paused video, the library and the settings page do not shrink; the app just goes to the background.

## How it works

| Controller value | Meaning |
|---|---|
| `canEnterPictureInPicture` | A video is playing on screen, not in the library or settings, and the seek bar is not being dragged. |
| `pictureInPictureAspectRatio` | The video's width divided by height, limited to 1:2.39 to 2.39:1, which is what Android accepts. 16:9 while unknown. |
| `pictureInPictureShowsPause` | The button shows pause while the video plays, play otherwise. `onPictureInPictureButtonClicked()` toggles playback. |
| `pictureInPictureActive` | The window is shown. Controls, speed menu and zoom are reset on entering. |

`PictureInPictureEffect` in the view only passes these on: it hands Android the shape and whether leaving may shrink the app (`setAutoEnterEnabled` from Android 12, `onUserLeaveHint` before), hands it the play/pause button as a `RemoteAction` (a broadcast to the app, received while the screen is composed), and reports back to the controller when the mode changes, the button is pressed or the window is closed. The icons are `ic_pip_play` and `ic_pip_pause` in `res/drawable`.

## Code

- Controller: `canEnterPictureInPicture`, `pictureInPictureAspectRatio`, `onPictureInPictureModeChanged`, `onPictureInPictureDismissed` in [PlayerController.kt](../../app/src/main/java/dev/blacktea/videoplayer/controller/PlayerController.kt)
- View: [PictureInPicture.kt](../../app/src/main/java/dev/blacktea/videoplayer/view/PictureInPicture.kt)
- Manifest: `supportsPictureInPicture` on the activity
- Tests: `PictureInPictureTest`

## Related

- [Controller](../architecture/controller.md), [View](../architecture/view.md)
