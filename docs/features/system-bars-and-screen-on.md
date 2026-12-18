# System bars and screen on

[Docs home](../README.md) › Features › System bars and screen on

While a video is open, the clock, battery and navigation bar are hidden, and the screen does not turn off.

## What the user sees

- The status bar (clock, battery) and the navigation bar are hidden while a video is open.
- Swiping in from the screen edge shows them for a moment; they hide again by themselves.
- They are visible on the [settings page](settings-and-video-info.md) and on the "Open video" start screen.
- The screen saver and the screen timeout do not interrupt a video. This holds while the video is paused too, so frame stepping is not cut off.

## How it works

The controller decides, the view applies. See [Overview](../architecture/overview.md#the-rules).

| Controller value | Meaning | What `PlayerScreen` does |
|---|---|---|
| `systemBarsHidden` | `model.hasVideo && !settingsVisible` | `WindowInsetsControllerCompat.hide(systemBars())` or `show(...)` with `BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE`. |
| `keepScreenOn` | `model.hasVideo` | Adds `FLAG_KEEP_SCREEN_ON` to the window and clears it when the effect leaves (so leaving the app releases it). |

### Layout stays put

Hiding the bars changes the window insets. The top bar and bottom controls use `statusBarsIgnoringVisibility` and `navigationBarsIgnoringVisibility`, which keep the padding constant, so the layout does not jump when the bars hide. This also keeps the top bar clear of a camera cutout.

The settings page uses the normal insets, because the bars are visible there.

## Code

- Controller: `systemBarsHidden`, `keepScreenOn` in [PlayerController.kt](../../app/src/main/java/dev/blacktea/videoplayer/controller/PlayerController.kt)
- View: the `LaunchedEffect` and `DisposableEffect` in [PlayerScreen.kt](../../app/src/main/java/dev/blacktea/videoplayer/view/PlayerScreen.kt)
- Edge-to-edge setup: [MainActivity.kt](../../app/src/main/java/dev/blacktea/videoplayer/MainActivity.kt)
- Tests: `PlaybackControlsTest` (the two decisions)

## Related

- [View](../architecture/view.md), [Controller](../architecture/controller.md)
