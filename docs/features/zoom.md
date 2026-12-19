# Zoom

[Docs home](../README.md) › Features › Zoom

Pinch to zoom, drag to move the picture, and double tap to fill the screen.

## What the user sees

| Gesture | Result |
|---|---|
| Pinch | Zoom between 1x and 8x. The point under the fingers stays in place. |
| Drag while zoomed in | Move the picture. It cannot be dragged past its edges. |
| Double tap | The picture grows, centered, until it fills the whole screen. The parts that stick out are cut off. |
| Double tap again | Back to the normal view. |

Opening a different video resets the zoom.

## State

All in [ZoomState.kt](../../app/src/main/java/dev/blacktea/videoplayer/controller/ZoomState.kt), reached as `controller.zoom`: `scale` (1 to 8), `panX` and `panY` (pixels from the center). The view reads them and applies them.

## The math

The picture scales around the center of the view, then moves by the pan. `applyZoom` keeps the point under the fingers fixed:

```
fromCenter = centroid - viewCenter
newPan     = fromCenter - (newZoom / oldZoom) * (fromCenter - oldPan) + dragChange
```

The pan is then limited to `±(zoom - 1) * size / 2` in each direction, so the picture's edge never moves inside the screen edge. At zoom 1 the limit is 0, so the picture is always centered.

### Fill zoom

A double tap in the middle third of the picture zooms (`ZoomState.onDoubleTapped(width, height)`, reached through `taps.onPictureTapped`, which tells the double tap apart). It needs the video's shape. It asks `model.videoAspectRatio` and compares it with the view's aspect ratio:

```
fillZoom = max(videoAspect / viewAspect, viewAspect / videoAspect)
```

Whichever way the picture is letterboxed, this scales its short side up to the view. Double tap does nothing until the aspect ratio is known (before the first frame).

## How the view applies it

`VideoSurface` sets `scaleX`, `scaleY`, `translationX` and `translationY` on the `PlayerView`'s own video surface view, in the `AndroidView` update block. It also turns off `clipChildren` so the enlarged picture is not cut at the old bounds.

Applying the transform with a Compose `graphicsLayer` did not work: after zooming out, the picture stayed in its zoomed position. See [Design decisions](../architecture/decisions.md).

## Gesture detection

Three detectors in `VideoSurface` work together, in this order: a non-consuming double-tap detector, `detectTransformGestures` for pinch and drag, and the hold gesture. The double-tap detector watches taps without consuming them, so a single tap still toggles the controls. Two taps count as a double tap within the system's double tap timeout (300 ms by default, measured between the two releases) and double tap slop (the distance between the two touches, 100 dp by default). `VideoSurface` reads both from the platform and passes them with each tap, so the controller follows what the device is set to. A tap in a skip zone waits the timeout plus 50 ms for a second tap. The tap that starts a double tap also toggles the controls, and so does the second one, so the controls end up as they were.

See [View](../architecture/view.md) for why the order matters.

## Code

- View: [VideoSurface.kt](../../app/src/main/java/dev/blacktea/videoplayer/view/components/VideoSurface.kt)
- Controller: `zoom.onGesture`, `taps.onPictureTapped` (a double tap in the middle third), `ZoomState.apply`, `ZoomState.reset`
- Model: `videoAspectRatio` in [ExoPlayerModel.kt](../../app/src/main/java/dev/blacktea/videoplayer/model/ExoPlayerModel.kt)
- Tests: `ZoomTest` (limits, fixed point, edge limits, fill on portrait and landscape screens)

## Related

- [Speed and the hold gesture](speed-and-hold-gesture.md), [Controller](../architecture/controller.md)
- [Known issues](../reference/known-issues.md): pinch cannot be tested with adb.
