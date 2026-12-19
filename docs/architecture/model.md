# Model

[Docs home](../README.md) › Architecture › Model

Package: [`model/`](../../app/src/main/java/dev/blacktea/videoplayer/model/). The model holds what is playing and the operations on it. It knows nothing about screens or gestures.

## The interface and its implementation

| Type | File | Role |
|---|---|---|
| `PlayerModel` | [PlayerModel.kt](../../app/src/main/java/dev/blacktea/videoplayer/model/PlayerModel.kt) | The contract the controller and views use: observable state and operations. |
| `ExoPlayerModel` | [ExoPlayerModel.kt](../../app/src/main/java/dev/blacktea/videoplayer/model/ExoPlayerModel.kt) | The real model. Owns the ExoPlayer, the frame stepper and the settings. |
| `FakePlayerModel` | `app/src/test/.../controller/FakePlayerModel.kt` | A stand-in for tests, with no player behind it. |
| `VideoLibrary`, `MediaStoreVideoLibrary`, `VideoItem` | [model/](../../app/src/main/java/dev/blacktea/videoplayer/model/) | The list of videos on the device and their thumbnails, for the [library](../features/library.md). The controller works against the `VideoLibrary` interface, and `FakeVideoLibrary` replaces it in tests. |

The interface exists so the [controller](controller.md) can be unit tested without ExoPlayer. See [Design decisions](decisions.md).

## State

All state is Compose state, so views redraw when it changes. The setters are private; only the model changes it.

| Property | Meaning |
|---|---|
| `videoUri`, `hasVideo` | The open video, or none. |
| `videoId` | The library id of the open video, or null when it is not from the library. Used to find its neighbours for next and previous. |
| `isPlaying`, `hasEnded` | Playback status. `isPlaying` is also true while the video buffers to play, unlike ExoPlayer's own `isPlaying`, so a pause during buffering is not lost. |
| `playbackError` | Why the open video cannot play (`UNREADABLE`, `UNSUPPORTED` or `OTHER`, from the player's error code), or null. `PlayerScreen` shows a message for it over the picture. |
| `positionMs`, `durationMs` | Position and length. Copied from the player by `refreshProgress()`. |
| `playbackSpeed`, `isLooping` | Set through the player's listener, so they always match the engine. |
| `videoAspectRatio` | Width over height of the shown picture, or null until known. Used by [zoom](../features/zoom.md). |
| `videoInfo` | Details for the [settings page](../features/settings-and-video-info.md), or null. |
| `skipSeconds`, `autoHideControls`, `autoHideSeconds`, `fadeControls` | Saved settings, read from `PlayerSettings`. |

## Operations

| Function | What it does |
|---|---|
| `open(video)` | Opens a library video. Same as `open(uri)` with the video's link. |
| `open(uri)` | Opens a video. Ignored when it is already open, unless it failed to play: then it is tried again. Cancels pending frame steps, clears `playbackError`, prepares the player and starts playing. |
| `play()`, `pause()` | Play or pause. Playing a finished video restarts it from 0. Both are safe to call in any state, so callers do not check `isPlaying` first. |
| `togglePlayPause()` | Pauses a playing video, plays a paused or finished one. A default in the interface, built on `play()` and `pause()`. |
| `seekTo(ms)` | Jumps to a position. Cancels pending frame steps. |
| `skipBy(deltaMs)` | Jumps relative to the current position, clamped to the video. |
| `changePlaybackSpeed(speed)` | Sets the speed. Named `change...` because a Kotlin property setter would clash with the JVM name. |
| `toggleLoop()` | Switches between repeat-one and no repeat. |
| `stepFrame(forward)` | See [Frame stepping](../features/frame-stepping.md). |
| `changeScrubbingMode(enabled)` | On: rapid seeks are cheap, for dragging the seek bar. Off: frame-exact seeks. See [Seek bar](../features/seek-bar.md). |
| `change...(...)` for settings | Saves a setting. See below. |
| `refreshProgress()` | Copies position and duration into state. The controller calls it while the controls are visible. |
| `refreshVideoInfo()` | Reads format details and measures the real frame rate. Called while the settings page is open. |
| `release()` | On `ExoPlayerModel` only. Frees the player. |

## Helpers owned by the model

- **`PlayerSettings`** ([file](../../app/src/main/java/dev/blacktea/videoplayer/model/PlayerSettings.kt)) keeps user settings in `SharedPreferences` (file `player_settings`) and exposes them as Compose state. Covered by an instrumented test because it needs a `Context`.
- **`FrameStepper`** ([file](../../app/src/main/java/dev/blacktea/videoplayer/model/FrameStepper.kt)) steps one frame at a time.
- **`VideoInfo`** ([file](../../app/src/main/java/dev/blacktea/videoplayer/model/VideoInfo.kt)) is a plain data class with resolution, frame rates, codecs, decoder, bitrate, dynamic range, duration and audio details. `DynamicRange` is SDR, HDR10 or HLG.

## Constants

`PlayerModel.AVAILABLE_SPEEDS` (0.25x to 2x for the speed menu) and `PlayerModel.DEFAULT_SPEED` live in the interface's companion object, so views and the model share them.

## Threading

Call everything from the main thread. The player model starts no threads of its own. `MediaStoreVideoLibrary` reads the list and makes thumbnails on the IO dispatcher, at most three thumbnails at a time.

## Related

- [Overview](overview.md), [Controller](controller.md)
- [Testing](../guides/testing.md): the model's ExoPlayer code is not unit tested on purpose.
