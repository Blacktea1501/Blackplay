# Auto-hide controls

[Docs home](../README.md) › Features › Auto-hide controls

The controls hide on their own after a few seconds, with a fade.

## What the user sees

- The top bar and bottom controls disappear after 5 seconds without any interaction.
- A tap on the picture shows or hides them at once.
- They fade in over 0.2 seconds and fade out over 0.8 seconds.
- Both behaviors can be changed on the [settings page](settings-and-video-info.md): auto-hide on or off, the delay (3, 5, 10, 15 or 30 seconds) and the fade on or off.

## What keeps the controls open

The countdown does not run while any of these is true:

- the seek bar is being dragged,
- the speed menu is open,
- the settings page is open,
- the screen is being held for [fast playback](speed-and-hold-gesture.md),
- the video cannot play (`PlayerModel.playbackError`), so the way back to the library stays in sight.

When it ends, the countdown starts again from zero.

## How it works

All logic is in the controller. See [Controller](../architecture/controller.md).

1. Every user action calls `interacted()`, which stores `clock()`.
2. The [background loop](../architecture/controller.md#the-background-loop) runs every 100 ms. If `controlsVisible` and `isIdle()` are both true, it sets `controlsVisible = false`.
3. `isIdle()` is false when auto-hide is off or something above keeps the controls open. Otherwise it compares `clock() - lastInteractionMs` with `autoHideSeconds * 1000`.

The clock is a constructor parameter (`SystemClock.elapsedRealtime` by default), so tests pass virtual time.

## The fade

`PlayerScreen` wraps the top bar and controls in one `AnimatedVisibility` with `fadeIn(200 ms)` and `fadeOut(800 ms)`. When the fade setting is off, it uses `EnterTransition.None` and `ExitTransition.None`. The fade applies to hiding by tap as well as by timer.

## Settings

| Setting | Default | Where saved |
|---|---|---|
| Hide controls automatically | on | `PlayerSettings.autoHideControls` |
| Hide controls after | 5 seconds | `PlayerSettings.autoHideSeconds` |
| Fade controls in and out | on | `PlayerSettings.fadeControls` |

Changing the delay or the switch counts as an interaction, so the controls do not vanish while the user is in the settings.

## Code

- Controller: `interacted`, `isIdle`, the loop started by `onAppVisible`, `taps.onPictureTapped`, `onAutoHide...`, `onFadeToggled`
- View: `AnimatedVisibility` in [PlayerScreen.kt](../../app/src/main/java/dev/blacktea/videoplayer/view/PlayerScreen.kt)
- Model: [PlayerSettings.kt](../../app/src/main/java/dev/blacktea/videoplayer/model/PlayerSettings.kt)
- Tests: `AutoHideTest` (idle time, custom delay, off, reset, each keep-open case)

## Related

- [Seek bar](seek-bar.md), [Playback controls](playback-controls.md)
