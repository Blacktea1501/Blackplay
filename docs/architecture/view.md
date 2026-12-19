# View

[Docs home](../README.md) › Architecture › View

Package: [`view/`](../../app/src/main/java/dev/blacktea/videoplayer/view/). Everything here is Jetpack Compose. The view reads state from the [model](model.md) and [controller](controller.md) and calls controller functions. It contains no logic about what actions mean.

## Screens

| Screen | File | Takes | Role |
|---|---|---|---|
| `PlayerScreen` | [PlayerScreen.kt](../../app/src/main/java/dev/blacktea/videoplayer/view/PlayerScreen.kt) | model, player, controller, library controller | The main screen. Draws the video, controls and overlays. |
| `LibraryScreen` | [LibraryScreen.kt](../../app/src/main/java/dev/blacktea/videoplayer/view/LibraryScreen.kt) | library controller | The video gallery, drawn when `controller.libraryVisible`. See [Library](../features/library.md). |
| `SettingsScreen` | [SettingsScreen.kt](../../app/src/main/java/dev/blacktea/videoplayer/view/SettingsScreen.kt) | model, controller | The settings page, drawn on top when `controller.settingsVisible`. |

`PlayerScreen` receives the `Player` separately (`player = model.videoPlayer` from `MainActivity`) because only the video surface needs the engine, and the `PlayerModel` interface does not expose it.

## Layers of the player screen, bottom to top

1. `VideoSurface`: the picture and the gesture layer.
2. `HoldSpeedLabel`: the speed pill shown while holding.
3. An `AnimatedVisibility` that fades `PlayerTopBar` and `PlayerControls` in and out. See [Auto-hide controls](../features/auto-hide-controls.md).
4. `LibraryScreen`, when `controller.libraryVisible`. With no video open it is the whole screen.
5. `SettingsScreen`, when open.

## Components

All in [`view/components/`](../../app/src/main/java/dev/blacktea/videoplayer/view/components/). They are stateless: values in, callbacks out, no model or controller imports.

| Component | File | Draws |
|---|---|---|
| `VideoSurface` | VideoSurface.kt | The `PlayerView` (controller turned off) and the invisible gesture layer. |
| `PlayerTopBar` | PlayerTopBar.kt | Loop, speed, share, library and settings buttons. |
| `PlayerControls` | PlayerControls.kt | The bottom block: seek bar and the seven buttons. |
| `SeekBar` | SeekBar.kt | The thin hand-drawn seek bar. |
| `StepButton`, `PlayPauseButton`, `SkipButton`, `NeighbourVideoButton` | ControlButtons.kt | The round buttons. |
| `ShareButton` | ShareButton.kt | The share icon in the top bar. |
| `LoopButton` | LoopButton.kt | The Loop button: a repeat icon, filled white when on. |
| `SpeedControl` | SpeedControl.kt | The speed pill and its dropdown. |
| `TracksControl` | TracksControl.kt | The audio and subtitles button and its menu. |
| `StyledMenu`, `StyledMenuItem` | StyledMenu.kt | The look shared by the speed and sort menus: a rounded dark panel, the selected option highlighted and ticked. |
| `OpenButton` | OpenButtons.kt | The Library button in the top bar: a four-squares icon. |
| `VideoCard` | VideoCard.kt | One video in the library grid: thumbnail, length, title, details. |
| `LibrarySearchField`, `LibraryMessage` | LibraryControls.kt | The search box and the empty-state message. |
| `SelectionBar` | SelectionBar.kt | The bar that replaces the search row while videos are picked: close, count, All/None, and the Share, Move and Delete icons. |
| `dragSelect` | DragSelect.kt | A modifier for the library grid: hold and drag across cards to pick them. |
| `MoveFolderDialog` | MoveFolderDialog.kt | The `Move to` dialog: folders to choose from and a field for a new one. |
| `FolderCard` | FolderCard.kt | A folder in the library grid: a stacked picture, the name and the video count. |
| `SettingsButton` | SettingsButton.kt | The three-dot button. |
| `SettingsSectionHeader`, `InfoRow`, `RadioRow`, `SwitchRow` | SettingsRows.kt | Rows of the settings page. |
| `HoldSpeedLabel` | HoldSpeedLabel.kt | The temporary speed pill. |

Theme: [`view/theme/`](../../app/src/main/java/dev/blacktea/videoplayer/view/theme/) has the Material theme and the app's colors. The app is always dark, so [Colors.kt](../../app/src/main/java/dev/blacktea/videoplayer/view/theme/Colors.kt) names each color by what it is for: `ContentColor` for text and icons, quieter steps such as `DetailColor` and `HintColor`, `HighlightColor` with `OnHighlightColor` for controls drawn light, backgrounds such as `ScreenColor` and `OverlayColor`, and a few more. Views use these names, never `Color.White` or a raw value, so a shade changes in one place.

## Text and languages

All text the user reads is in `res/values/strings.xml` (English), with a translation in `res/values-de/strings.xml` (German). The system language picks the file. To add a language, copy `strings.xml` into `res/values-xx/` and translate it. Counts use `<plurals>`, so each language gets its own plural rules.

The controller holds no text. It reports what happened, such as `LibraryNote.Moved(moved, total, folder)` or `DestinationDetails`, and the view turns that into words with `stringResource` ([LibraryTexts.kt](../../app/src/main/java/dev/blacktea/videoplayer/view/LibraryTexts.kt)). The one exception is the folder name, which the library searches and sorts by: `PlayerViewModel` passes the controller a function that translates the two names that are not real folders, Favorites and Other.

## The gesture layer

`VideoSurface` puts a transparent box over the picture. Several detectors share it, and their order in the modifier chain matters, because the one written last sees touch events first:

| Order in code | Detector | Consumes events? |
|---|---|---|
| 1 | `clickable` for single taps | Yes, the tap. |
| 2 | Double-tap detector | No, so the clickable still gets every tap. |
| 3 | `detectTransformGestures` for pinch and drag | Only after moving past the touch slop. |
| 4 | Hold gesture (long press, then drag) | Yes, once the hold starts. It must be last so it wins before the others. |

An earlier version used `detectTapGestures` for the double tap. It consumed every tap, so single taps stopped working. See [Known issues](../reference/known-issues.md).

The layer only reports raw touches. The controller makes the decisions, so the unit tests cover them: whether two taps are a double tap (`taps.onPictureTapped`), where a hold may start (`hold.canStart`), where a swipe seek may start, which excludes the system gesture strips at the screen edges (`scrubber.canStartSwipeSeek`), and whether a drag is a seek or something else (`scrubber.swipeVerdict`).

How the gestures behave is described in [Zoom](../features/zoom.md) and [Speed and the hold gesture](../features/speed-and-hold-gesture.md).

## Platform glue in `PlayerScreen`

These touch Android APIs, so they live in the view. In each case the controller decides, and the view applies:

| Glue | Driven by |
|---|---|
| File picker (`OpenDocument`) | The Open button; the result goes to `controller.onVideoPicked`. |
| Storage permission dialog | `controller.permissionRequested` |
| "Allow access" toast | `controller.permissionDenied` |
| Hiding and showing the system bars | `controller.systemBarsHidden` |
| Keeping the screen on | `controller.keepScreenOn` |

`PictureInPictureEffect` ([PictureInPicture.kt](../../app/src/main/java/dev/blacktea/videoplayer/view/PictureInPicture.kt)) is platform glue for the floating window; the controller decides when it applies.

The permission check helper is in [StoragePermission.kt](../../app/src/main/java/dev/blacktea/videoplayer/view/StoragePermission.kt).

## Related

- [Overview](overview.md), [Controller](controller.md)
- [Adding a feature](../guides/adding-a-feature.md): where a new widget goes.
