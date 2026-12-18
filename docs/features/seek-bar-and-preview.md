# Seek bar and preview

[Docs home](../README.md) › Features › Seek bar and preview

A thin seek bar with a small preview picture while you drag it.

## What the user sees

- A thin bar with the current time on the left and the length on the right.
- Tapping or dragging the bar moves the thumb.
- While dragging, a small preview frame and its time appear above the bar.
- The video jumps to the position only when you let go.

## How it works

| Step | Who | What |
|---|---|---|
| Touch down | `SeekBar` -> `controller.onScrubStarted()` | `scrubbing = true`, the old preview is cleared. |
| Move | `SeekBar` -> `controller.onScrubChanged(fraction)` | Stores `scrubFraction`. Cancels the previous preview request and starts a new one on the controller's scope. |
| Preview ready | `model.previewFrameAt(ms)` | Returns a `Bitmap`; the controller stores it in `previewFrame`. |
| Release | `controller.onScrubFinished()` | Calls `model.seekTo(fraction * duration)`, then `scrubbing = false`. |

While `scrubbing`, `controller.displayedPositionMs` returns the drag position, so the time labels and thumb follow the finger and not the video.

### Preview frames

Class: `FramePreviewLoader` in [FramePreviewLoader.kt](../../app/src/main/java/dev/blacktea/videoplayer/model/FramePreviewLoader.kt). `ExoPlayerModel` makes a new one for each opened video.

- Uses `MediaMetadataRetriever.getScaledFrameAtTime` with `OPTION_CLOSEST_SYNC`: the nearest keyframe. It is fast and not frame-exact, which is fine for a preview.
- Frames are 320 px wide. The height comes from the video size and rotation.
- `MediaMetadataRetriever` is not thread-safe, so all work runs on one background thread. Closing the loader is queued behind running work.
- Failures return null, and the previous preview stays.

### Why the video does not seek while dragging

Seeking on every move stalled some codecs, notably software AV1. One seek on release is reliable. See [Design decisions](../architecture/decisions.md).

### Why the bar is hand-drawn

Material's `Slider` is too thick. `SeekBar` draws a thin track and handles touch itself.

## Code

- View: `SeekBar`, `FramePreviewPopup`, `PlayerControls` in [view/components](../../app/src/main/java/dev/blacktea/videoplayer/view/components/)
- Controller: `onScrub...` in [PlayerController.kt](../../app/src/main/java/dev/blacktea/videoplayer/controller/PlayerController.kt)
- Model: [FramePreviewLoader.kt](../../app/src/main/java/dev/blacktea/videoplayer/model/FramePreviewLoader.kt)
- Tests: `PlaybackControlsTest` (drag position, seek only on release)

## Related

- [Auto-hide controls](auto-hide-controls.md): the controls stay open while dragging.
- [Frame stepping](frame-stepping.md), [Controller](../architecture/controller.md)
