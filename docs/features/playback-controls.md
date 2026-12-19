# Playback controls

[Docs home](../README.md) › Features › Playback controls

Play and pause, replay, loop, next and previous video, skip and the speed menu. For the full list of controls see [Controls and gestures](../reference/controls-and-gestures.md).

## What the user sees

- A round **play/pause** button in the middle of the bottom row. At the end of a video it shows a replay icon.
- **Previous** and **next video** buttons at the two ends of the bottom row. Next is dimmed on the last video.
- **Skip** buttons (`-10` and `+10` by default) between them and the step buttons.
- **Step** buttons (`‹` and `›`) between skip and play. See [Frame stepping](frame-stepping.md).
- A **Share** icon in the top bar: pauses the video and opens Android's share sheet for it, so another app can receive the file.
- A **Loop** button in the top bar, a repeat icon only. It is filled white when on.
- A **speed** pill in the top bar (shows `1x`) that opens a menu from 0.25x to 2x. The menu is a rounded, slightly see-through dark panel with a thin border; the current speed is bold, tinted and ticked.

## How it works

| Action | Controller | Model |
|---|---|---|
| Play/pause | `onPlayPauseClicked` | `togglePlayPause()`: pauses if playing (or buffering to play); otherwise plays, and a finished video starts again from 0. |
| Loop | `onLoopClicked` | `toggleLoop()`: switches the player's repeat mode between one and off. `isLooping` follows the player's listener. |
| Previous video | `onPreviousClicked` | One press: `seekTo(0)`. A second press within 0.4 seconds: `open(video)` for the video before it in the library list (or `seekTo(0)` again when there is none). |
| Next video | `onNextClicked` | `open(video)` for the video after it in the library list. Nothing at the end of the list. |
| Skip | `onSkipClicked(forward)` | `skipBy(±skipSeconds * 1000)`, clamped to the video. The skip interval is a [setting](settings-and-video-info.md). |
| Speed button | `onSpeedButtonClicked` | none; opens the menu (`speedMenuVisible`). |
| Pick a speed | `onSpeedSelected(speed)` | `changePlaybackSpeed(speed)`; closes the menu. |
| Share | `onShareClicked`, `onShareLaunched` | Pauses a playing video and sets `shareRequested`; `shareUri` is then the open video's link. The view (`PlayerScreen`) opens the share sheet with `Context.shareVideos` (the helper the [library](library.md) uses too) and calls `onShareLaunched()`. The video stays paused, which also keeps the floating window from opening. |

The speeds in the menu come from `PlayerModel.AVAILABLE_SPEEDS`.

## Details worth knowing

- Previous and next follow the library list as shown: its search, folder and sort order. The controller gets that list through its `playlist` parameter. A video that is not in the list (for example one picked with *Browse files*) has no neighbours, so next does nothing and a double press of previous only restarts it again.
- The open video is matched to the list by its MediaStore id (`PlayerModel.videoId`).
- The skip-video icons are drawn by hand, because the core icon set has none.

- The replay icon appears when `model.hasEnded` is true. The icon is `Icons.Filled.Refresh`.
- There is no pause or repeat icon in the core icon set, so the pause icon is drawn with two bars and the repeat icon is a vector drawable (`ic_loop.xml`). See [Design decisions](../architecture/decisions.md).
- Share works for any open video, also one opened from another app, as far as that app lets this one read it. Sharing a video of this app's library or a file from the picker passes read permission on to the chosen app.
- The speed menu keeps the controls open while it is showing. See [Auto-hide controls](auto-hide-controls.md).
- Speed can also change temporarily by holding the screen. See [Speed and the hold gesture](speed-and-hold-gesture.md).

## Code

- View: `PlayerControls`, `ControlButtons`, `LoopButton`, `SpeedControl`, `PlayerTopBar` in [view/components](../../app/src/main/java/dev/blacktea/videoplayer/view/components/).
- Controller: [PlayerController.kt](../../app/src/main/java/dev/blacktea/videoplayer/controller/PlayerController.kt)
- Model: [ExoPlayerModel.kt](../../app/src/main/java/dev/blacktea/videoplayer/model/ExoPlayerModel.kt)
- Tests: `PlaybackControlsTest`

## Related

- [Controller](../architecture/controller.md), [View](../architecture/view.md)
