# Playback controls

[Docs home](../README.md) › Features › Playback controls

Play and pause, replay, loop, skip and the speed menu. For the full list of controls see [Controls and gestures](../reference/controls-and-gestures.md).

## What the user sees

- A round **play/pause** button in the middle of the bottom row. At the end of a video it shows a replay icon.
- **Skip** buttons (`-10` and `+10` by default) on the outside of the bottom row.
- **Step** buttons (`‹` and `›`) between skip and play. See [Frame stepping](frame-stepping.md).
- A **Loop** pill in the top bar. It is filled white when on.
- A **speed** pill in the top bar (shows `1x`) that opens a menu from 0.25x to 2x.

## How it works

| Action | Controller | Model |
|---|---|---|
| Play/pause | `onPlayPauseClicked` | `togglePlayPause()`: pauses if playing; if the video ended, seeks to 0 and plays; otherwise plays. |
| Loop | `onLoopClicked` | `toggleLoop()`: switches the player's repeat mode between one and off. `isLooping` follows the player's listener. |
| Skip | `onSkipClicked(forward)` | `skipBy(±skipSeconds * 1000)`, clamped to the video. The skip interval is a [setting](settings-and-video-info.md). |
| Speed button | `onSpeedButtonClicked` | none; opens the menu (`speedMenuVisible`). |
| Pick a speed | `onSpeedSelected(speed)` | `changePlaybackSpeed(speed)`; closes the menu. |

The speeds in the menu come from `PlayerModel.AVAILABLE_SPEEDS`.

## Details worth knowing

- The replay icon appears when `model.hasEnded` is true. The icon is `Icons.Filled.Refresh`.
- There is no pause or repeat icon in the core icon set, so the pause icon is drawn with two bars and Loop is text. See [Design decisions](../architecture/decisions.md).
- The speed menu keeps the controls open while it is showing. See [Auto-hide controls](auto-hide-controls.md).
- Speed can also change temporarily by holding the screen. See [Speed and the hold gesture](speed-and-hold-gesture.md).

## Code

- View: `PlayerControls`, `ControlButtons`, `LoopButton`, `SpeedControl`, `PlayerTopBar` in [view/components](../../app/src/main/java/dev/blacktea/videoplayer/view/components/).
- Controller: [PlayerController.kt](../../app/src/main/java/dev/blacktea/videoplayer/controller/PlayerController.kt)
- Model: [ExoPlayerModel.kt](../../app/src/main/java/dev/blacktea/videoplayer/model/ExoPlayerModel.kt)
- Tests: `PlaybackControlsTest`

## Related

- [Controller](../architecture/controller.md), [View](../architecture/view.md)
