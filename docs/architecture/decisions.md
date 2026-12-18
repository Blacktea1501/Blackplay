# Design decisions

[Docs home](../README.md) › Architecture › Design decisions

Each entry says what was chosen, why, and what it costs. Add an entry when you make a choice that someone might later wonder about.

## MVC, not MVVM

**Chosen:** Model-View-Controller with a single controller. **Why:** the project owner prefers it, and the rule "logic out of the UI" is easy to check: views only read state and call `on...` functions. **Cost:** one controller grows as features are added. If it gets too large, split it by feature (for example a zoom controller) rather than moving logic into views. See [Overview](overview.md).

## An interface in front of the model

**Chosen:** `PlayerModel` is an interface; `ExoPlayerModel` implements it. **Why:** the controller holds the most logic, and it must be testable without a real player. A fake model makes controller tests plain JVM tests. **Cost:** every new model function is declared twice (interface and implementation) and in `FakePlayerModel`. See [Testing](../guides/testing.md).

## Compose state instead of listeners

**Chosen:** model and controller expose `mutableStateOf` values. **Why:** views redraw by reading them, with no observer code. **Cost:** state is only ever changed on the main thread.

## Own controls instead of the player's built-in ones

**Chosen:** `PlayerView` runs with `useController = false`, and the app draws its own controls. **Why:** frame stepping, skip buttons, the seek bar preview and gestures need control the stock controller does not give. See [View](../architecture/view.md).

## A hand-drawn seek bar

**Chosen:** `SeekBar` draws the track itself. **Why:** Material's `Slider` was too thick and its parts could not be restyled thin enough. **Cost:** the bar handles its own touch input. See [Seek bar and preview](../features/seek-bar-and-preview.md).

## The video seeks only on release

**Chosen:** while dragging the seek bar, only a preview frame changes. The player seeks once, on release. **Why:** seeking on every move made some codecs, notably software AV1, stall. See [Seek bar and preview](../features/seek-bar-and-preview.md).

## Forward step plays one frame, backward step seeks

**Chosen:** stepping forward lets the player run until one frame is rendered, then pauses. Stepping back does an exact seek. **Why:** exact seeks on software-decoded AV1 never finished, so seeking for both directions did nothing. Playing one frame needs no seek and is fast. **Cost:** stepping back is slower, because decoding restarts at the previous keyframe. See [Frame stepping](../features/frame-stepping.md).

## Zoom moves the video surface, not the Compose layer

**Chosen:** zoom and pan are applied to the `PlayerView`'s surface view. **Why:** a Compose `graphicsLayer` transform left the picture stuck at the old position after resetting. See [Zoom](../features/zoom.md).

## Double tap fills the screen

**Chosen:** double tap zooms until the picture fills the view, centered, and again returns to normal. An earlier version zoomed 2x at the tapped point. **Why:** the owner found that behavior odd. See [Zoom](../features/zoom.md).

## Only the core icon set

**Chosen:** `material-icons-core` only. **Why:** it avoids pulling in the much larger extended icon library. **Cost:** there is no pause or repeat icon, so the pause icon is drawn by hand and Loop is a text pill. See [Playback controls](../features/playback-controls.md).

## Controls hide on a timer owned by the controller

**Chosen:** the controller counts idle time with an injected clock. **Why:** it keeps the rule in the controller, and tests can use virtual time. See [Auto-hide controls](../features/auto-hide-controls.md).

## Tests cover logic, not drawing

**Chosen:** unit tests for the controller and helpers, an instrumented test for saved settings, nothing for Compose screens. **Why:** the value is in the rules; drawing code changes often and is checked by looking at it. See [Testing](../guides/testing.md).

## No CI for now

A GitHub Actions job for the unit tests was written and dropped, because the git credentials in use could not push workflow files. Tests run locally.

## Related

- [Overview](overview.md), [Known issues](../reference/known-issues.md)
