# Frame stepping

[Docs home](../README.md) › Features › Frame stepping

Step through a video one frame at a time with the `‹` and `›` buttons.

## What the user sees

- `›` shows the next frame and pauses. It is fast.
- `‹` shows the previous frame and pauses. It is slower, because the decoder has to restart.

## How it works

Class: `FrameStepper` in [FrameStepper.kt](../../app/src/main/java/dev/blacktea/videoplayer/model/FrameStepper.kt), owned by `ExoPlayerModel`. The controller calls `onStepClicked(forward)`, which calls `model.stepFrame(forward)`.

### Forward

1. Add one to a counter of frames to play (`framesToPlay`), then call `play()`.
2. A `VideoFrameMetadataListener` is told each time a frame is rendered. When the counter reaches zero it posts `pause()` to the main thread.

No seek is needed, so the decoder keeps running. Pressing `›` several times quickly queues several frames.

### Backward

1. Pause and clear any queued forward steps.
2. Work out the frame length from the video's frame rate (30 fps if unknown).
3. Take the last rendered frame time as the starting point, or the current position if the user scrubbed since the last step.
4. Subtract one frame and do an exact seek.

The cursor is a `Double`, because frame lengths such as 33.33 ms do not fit in whole milliseconds, and repeated steps would drift.

The stepper sets `SeekParameters.EXACT` on the player so seeks land on the requested frame.

### Cancelling queued steps

`cancelPendingSteps()` clears the counter. `ExoPlayerModel` calls it in `open()` and `seekTo()`. Without it, a step queued before a seek or before opening another video would make the next frame to render pause the player.

## Why not seek both ways

Exact seeks on software-decoded AV1 never completed, so stepping did nothing. Playing one frame forward avoids seeking. See [Design decisions](../architecture/decisions.md).

## Limits

- Forward stepping does nothing once the video has ended.
- Frame stepping is not unit tested, because it needs a real player. See [Testing](../guides/testing.md).

## Code

- [FrameStepper.kt](../../app/src/main/java/dev/blacktea/videoplayer/model/FrameStepper.kt)
- Buttons: `StepButton` in [ControlButtons.kt](../../app/src/main/java/dev/blacktea/videoplayer/view/components/ControlButtons.kt)

## Related

- [Playback controls](playback-controls.md), [Model](../architecture/model.md)
