# Speed and the hold gesture

[Docs home](../README.md) › Features › Speed and the hold gesture

Hold the right half of the screen to play faster; drag right to go faster still.

## What the user sees

1. Press and hold on the right half of the screen. The video plays at 2x and a speed pill shows at the top.
2. Keep holding and drag right. The speed rises from 2x to 4x in steps of 0.1. Dragging back left lowers it.
3. Let go. The speed returns to what it was, and a video that was paused pauses again.

Start the hold a little left of the right edge, so the finger has room to drag right.

## How it works

The gesture is detected in `VideoSurface` ([VideoSurface.kt](../../app/src/main/java/dev/blacktea/videoplayer/view/components/VideoSurface.kt)). It reports raw facts; the controller's `HoldGesture`, reached as `controller.hold`, decides what they mean.

| Event | View calls | Controller does |
|---|---|---|
| Long press in the right half | `onHoldStart` -> `hold.onStarted()` | Remembers the current speed and whether the video was paused. Plays if paused. Applies the base speed (2x). |
| Finger moves | `onHoldDrag(rightFraction)` -> `hold.onDragged` | Maps the drag to a speed (below). |
| Finger lifts | `onHoldEnd` -> `hold.onEnded()` | Restores the speed. Pauses again if it was paused before. |

`rightFraction` is how far the finger moved right from where it started, as a share of the screen width.

### The speed mapping

- Constants in the controller: base 2x, max 4x, a drag range of 0.3 of the screen width.
- `progress = (rightFraction / 0.3)` limited to 0..1, and `speed = 2 + progress * 2`.
- The speed is rounded to whole tenths: it counts tenths with `Math.round(speed * 10)` and divides once, so the value is the float nearest to, say, 2.3. This stops noise such as 2.3000002 from reaching the screen. `formatSpeed` in `util/` also rounds for display.
- Dragging left past the start keeps 2x; dragging right past 30% of the width keeps 4x.

### The hold zone

The hold only starts when the first touch lands in the right half of the screen (`HOLD_ZONE_START = 0.5`). The hold gesture is the last detector in the modifier chain, so it sees events first and can consume them. See [View](../architecture/view.md).

### Interaction with other features

- While `hold.speed` is set, the [controls do not auto-hide](auto-hide-controls.md).
- A pinch or drag that moves before the long-press time passes cancels the hold, so [zoom gestures](zoom.md) do not trigger it.

## The speed menu

Separate from the hold gesture: the speed pill in the top bar sets a steady speed from 0.25x to 2x. See [Playback controls](playback-controls.md).

## Code

- View: `VideoSurface`, `HoldSpeedLabel`
- Controller: `onHold...` in [PlayerController.kt](../../app/src/main/java/dev/blacktea/videoplayer/controller/PlayerController.kt)
- Helper: [SpeedFormat.kt](../../app/src/main/java/dev/blacktea/videoplayer/util/SpeedFormat.kt)
- Tests: `HoldSpeedTest`, `SpeedFormatTest`

## Related

- [Controller](../architecture/controller.md), [Zoom](zoom.md)
