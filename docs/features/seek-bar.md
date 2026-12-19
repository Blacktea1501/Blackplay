# Seek bar

[Docs home](../README.md) › Features › Seek bar

A thin seek bar. Dragging it moves the video itself, so the big picture follows your finger.

## What the user sees

- A thin bar with the current time on the left and the length on the right.
- Tapping or dragging the bar moves the thumb, and the picture on screen jumps to that moment as you drag.
- The video pauses while you drag. If it was playing, it carries on when you let go.

## How it works

The controller side is `Scrubber`, reached as `controller.scrubber`.

| Step | Who | What |
|---|---|---|
| Touch down | `SeekBar` -> `scrubber.onScrubStarted()` | `scrubbing = true`. Pauses a playing video and remembers it was playing. Turns scrubbing mode on. |
| Move | `SeekBar` -> `scrubber.onScrubChanged(fraction)` | Stores `scrubFraction` and calls `model.seekTo(fraction * duration)`. |
| Release | `scrubber.onScrubFinished()` | Turns scrubbing mode off, does one last frame-exact `seekTo`, sets `scrubbing = false`, and resumes playing if it was playing (and the video did not end). |

While `scrubbing`, `scrubber.displayedPositionMs` returns the drag position, so the time labels and thumb follow the finger and not the video.

### Scrubbing mode while dragging

A finger sends 60 or more seeks per second. Plain seeks are too slow for that: each new seek cancels the one before it, so on a heavy video nothing is shown until the finger stops. On a 4K HEVC file, a 2 second drag showed 1 frame this way.

`model.changeScrubbingMode(true)` turns on ExoPlayer's scrubbing mode (`setScrubbingModeEnabled`), made for this. Seeks no longer wait for each other, the decoder is not flushed when it can be avoided, audio is switched off, and frames that will be replaced are decoded but not shown. It also sets `SeekParameters.CLOSEST_SYNC`, so a seek lands on the nearest keyframe. `changeScrubbingMode(false)` goes back to frame-exact seeks, and the final seek on release lands on the precise position.

Measured on the emulator (a software decoder, slower than a phone): the 4K HEVC file showed about 25 frames in a 2 second drag, and the 1080p files (mp4, webm) finish each seek in about 6 ms.

### Why the bar is hand-drawn

Material's `Slider` is too thick. `SeekBar` draws a thin track and handles touch itself.

## History

Earlier versions showed a small floating preview frame while dragging and only seeked on release, because seeking on every move stalled some codecs, notably software AV1. Scrubbing mode plus pausing during the drag replaced that, and the preview was removed. See [Design decisions](../architecture/decisions.md).

## Code

- View: `SeekBar` and `PlayerControls` in [view/components](../../app/src/main/java/dev/blacktea/videoplayer/view/components/)
- Controller: `onScrub...` in [PlayerController.kt](../../app/src/main/java/dev/blacktea/videoplayer/controller/PlayerController.kt)
- Model: `seekTo`, `changeScrubbingMode` in [ExoPlayerModel.kt](../../app/src/main/java/dev/blacktea/videoplayer/model/ExoPlayerModel.kt)
- Tests: `PlaybackControlsTest` (drag position, live seeks, scrubbing mode on and off, pause and resume)

## Related

- [Auto-hide controls](auto-hide-controls.md): the controls stay open while dragging.
- [Frame stepping](frame-stepping.md), [Controller](../architecture/controller.md)
