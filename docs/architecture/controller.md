# Controller

[Docs home](../README.md) › Architecture › Controller

There are two controllers. `LibraryController` ([LibraryController.kt](../../app/src/main/java/dev/blacktea/videoplayer/controller/LibraryController.kt)) runs the [library](../features/library.md): it loads the list, works out which videos to show for the search, folder and sort order, and runs select mode with move and delete. The picking, moving, sharing and deleting of videos live in `LibrarySelection` ([LibrarySelection.kt](../../app/src/main/java/dev/blacktea/videoplayer/controller/LibrarySelection.kt)), which the library views and tests reach as `controller.selection`. Only a tap on a video card goes through `LibraryController.onVideoClicked`, because it either picks the video or plays it. The scroll positions are kept by `ScrollMemory` ([ScrollMemory.kt](../../app/src/main/java/dev/blacktea/videoplayer/controller/ScrollMemory.kt)). The sort orders and folder labels are plain functions in [LibraryOrdering.kt](../../app/src/main/java/dev/blacktea/videoplayer/controller/LibraryOrdering.kt). The rest of this page is about `PlayerController` in [PlayerController.kt](../../app/src/main/java/dev/blacktea/videoplayer/controller/PlayerController.kt). It turns user actions into changes on the [model](model.md) and holds the state of the interaction, which belongs to neither the video nor the drawing code.

The parts of the interaction with their own rules sit in small classes next to `PlayerController`. It creates them, hands them what they share (the model, the auto-hide countdown, the controls), and exposes each as a property. The views and tests call them directly:

| Property | Class | File | Owns |
|---|---|---|---|
| `zoom` | `ZoomState` | [ZoomState.kt](../../app/src/main/java/dev/blacktea/videoplayer/controller/ZoomState.kt) | Zoom and pan, pinch, drag and double tap zoom. |
| `hold` | `HoldGesture` | [HoldGesture.kt](../../app/src/main/java/dev/blacktea/videoplayer/controller/HoldGesture.kt) | The temporary speed while the screen is held, and where a hold may start. |
| `tracks` | `TrackChoices` | [TrackChoices.kt](../../app/src/main/java/dev/blacktea/videoplayer/controller/TrackChoices.kt) | The audio and subtitle menu, and loading a subtitle file. |
| `scrubber` | `Scrubber` | [Scrubber.kt](../../app/src/main/java/dev/blacktea/videoplayer/controller/Scrubber.kt) | Dragging the seek bar and swiping across the picture, and where a swipe may start. |
| `taps` | `PictureTaps` | [PictureTaps.kt](../../app/src/main/java/dev/blacktea/videoplayer/controller/PictureTaps.kt) | Telling a tap from a double tap, showing or hiding the controls, and skipping. |

Their constructors are `internal`, so only the controller makes them. The functions only the controller calls, such as `zoom.reset()` and `scrubber.cancel()`, are `internal` too.

```kotlin
PlayerController(
    model: PlayerModel,        // the interface, never the ExoPlayer
    scope: CoroutineScope,     // owns the background loop
    clock: () -> Long = SystemClock::elapsedRealtime,  // tests pass a fake clock
    playlist: () -> List<VideoItem> = { emptyList() }, // the library list, for next and previous
)
```

## Interaction state

Observable from views, changeable only by the controller.

| State | Meaning | Feature |
|---|---|---|
| `controlsVisible` | Controls are shown. | [Auto-hide controls](../features/auto-hide-controls.md) |
| `scrubber.scrubbing`, `scrubber.scrubFraction` | The seek bar is being dragged, and where. | [Seek bar](../features/seek-bar.md) |
| `speedMenuVisible` | The speed dropdown is open. | [Playback controls](../features/playback-controls.md) |
| `settingsVisible` | The settings page is open. | [Settings and video info](../features/settings-and-video-info.md) |
| `hold.speed` | The temporary speed while holding, or null. | [Speed and the hold gesture](../features/speed-and-hold-gesture.md) |
| `zoom.scale`, `zoom.panX`, `zoom.panY` | How far the picture is zoomed and moved. | [Zoom](../features/zoom.md) |
| `taps.skipFlash` | The skip a double tap just made, shown as a label for a moment. | [Controls and gestures](../reference/controls-and-gestures.md) |
| `pictureInPictureActive` | The app is a floating window. | [Picture in picture](../features/picture-in-picture.md) |
| `libraryRequested`, `pickerRequested` | The library was asked for over a video, and the system file picker should open. | [Library](../features/library.md) |
| `permissionRequested`, `permissionDenied` | Storage permission flow. | [Open with and permissions](../features/open-with-and-permissions.md) |

Derived values, read-only:

| Value | Meaning |
|---|---|
| `scrubber.displayedPositionMs` | The position the seek bar shows: the drag position while dragging, else the video position. |
| `libraryVisible` | True when the library is on screen: always with no video open, or when asked for over a video. |
| `systemBarsHidden` | True while a video is on screen, except on the settings page and in the library. |
| `keepScreenOn` | True while a video is on screen. |
| `canEnterPictureInPicture`, `pictureInPictureAspectRatio`, `pictureInPictureShowsPause` | Whether leaving the app shrinks it to a floating window, its shape, and which icon its button shows. |

See [System bars and screen on](../features/system-bars-and-screen-on.md).

## Actions

The view calls these. Each starts with `on` and is named after the user's action, not the result.

| Group | Functions |
|---|---|
| Opening | `onVideoPicked`, `onLibraryVideoChosen`, `onExternalVideoReceived`, `onPermissionDialogLaunched`, `onPermissionResult`, `onPermissionMessageShown`, `onExternalRequestDropped`, `onAppStarted` |
| App visibility | `onAppVisible`, `onAppHidden` (start and stop the background loop) |
| Library | `onLibraryClicked`, `onLibraryClosed`, `onBrowseFilesClicked`, `onPickerLaunched`, `onAllowAccessClicked`, `onBackPressed`, `onVideosRemoved` (closes the open video when the library trashed it) |
| Surface | `taps.onPictureTapped` (tells a tap from a double tap), `hold.canStart`, `hold.onStarted`, `hold.onDragged`, `hold.onEnded`, `scrubber.canStartSwipeSeek`, `scrubber.swipeVerdict`, `scrubber.onSwipeSeekStarted`, `scrubber.onSwipeSeekDragged`, `scrubber.onSwipeSeekEnded`, `zoom.onGesture` |
| Buttons | `onPlayPauseClicked`, `onLoopClicked`, `onStepClicked`, `onSkipClicked`, `onPreviousClicked`, `onNextClicked`, `onSettingsButtonClicked`, `onSettingsClosed`, `onShareClicked`, `onShareLaunched` |
| Speed menu | `onSpeedButtonClicked`, `onSpeedMenuDismissed`, `onSpeedSelected` |
| Seek bar | `scrubber.onScrubStarted`, `scrubber.onScrubChanged`, `scrubber.onScrubFinished` |
| Audio and subtitles | `tracks.onButtonClicked`, `tracks.onAudioSelected`, `tracks.onSubtitleSelected`, `tracks.onLoadFileClicked`, `tracks.onFilePicked` and the rest of `TrackChoices` |
| Settings | `onSkipSecondsSelected`, `onAutoHideToggled`, `onAutoHideSecondsSelected`, `onFadeToggled` |

## The background loop

One coroutine wakes every 100 ms (`PROGRESS_POLL`) and does three jobs:

1. While the controls are visible and a video is open, `model.refreshProgress()` copies position and duration into state. Nothing is polled while the controls are hidden.
2. While the controls are visible, it hides them if the user has been idle long enough.
3. While the settings page is open, `model.refreshVideoInfo()` updates the frame rate and other details.

It runs only while the app can be seen. The `init` block starts it, `PlayerScreen` calls `onAppHidden()` when the activity stops and `onAppVisible()` when it starts again (`LifecycleStartEffect`). A floating window counts as visible, because the activity stays started.

## Idle tracking

Every action calls `interacted()`, which stores the current time. `isIdle()` is true when auto-hide is on, nothing holds the controls open (dragging, speed menu, settings page, holding, a video that cannot play), and the configured delay has passed. The clock is injected so tests can use virtual time.

## What the controller does not do

- It does not draw anything or import Compose UI. It uses only Compose runtime state.
- It does not touch the ExoPlayer. It calls `PlayerModel` functions.
- It does not show dialogs or change window flags. It exposes state, and `PlayerScreen` applies it.

## Related

- [Overview](overview.md), [Model](model.md), [View](view.md)
- [Testing](../guides/testing.md): the controller has the most tests.
