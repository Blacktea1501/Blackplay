# Architecture overview

[Docs home](../README.md) › Architecture › Overview

The app follows Model-View-Controller (MVC), not MVVM. The goal is that all logic lives in the model and the controller, and the views are dumb: they draw state and report what the user did.

## The three layers

| Layer | Package | Job | Details |
|---|---|---|---|
| Model | `model/` | What is playing, and the operations on it. Owns the ExoPlayer. | [Model](model.md) |
| View | `view/` | Draws state with Jetpack Compose and forwards input. | [View](view.md) |
| Controller | `controller/` | Turns user actions into model changes. Holds the state of the interaction itself. | [Controller](controller.md) |

A fourth package, `util/`, holds small pure helpers (time, speed and video information formatting) that any layer may use.

```
          user touches the screen
                    |
                    v
   +----------------------------------+
   |  View (Compose)                  |   draws what it reads
   |  PlayerScreen, components        | <---------------------+
   +----------------+-----------------+                       |
                    | calls on...() functions                 |
                    v                                         |
   +----------------------------------+      Compose state    |
   |  Controller                      | ----------------------+
   |  PlayerController                |   (controlsVisible,
   +----------------+-----------------+    zoom, scrubbing, ...)
                    | calls model functions                   |
                    v                                         |
   +----------------------------------+      Compose state    |
   |  Model                           | ----------------------+
   |  PlayerModel -> ExoPlayerModel   |   (isPlaying, positionMs, ...)
   +----------------+-----------------+
                    |
                    v
        ExoPlayer, MediaMetadataRetriever, SharedPreferences
```

## How data flows

1. The user acts on a component, for example a drag on the seek bar.
2. The component calls a callback it was given. Components never import the model or controller.
3. The callback is a controller function such as `scrubber.onScrubChanged`. The controller updates the model (`seekTo`) or its own state.
4. Both expose Compose state (`mutableStateOf`). Compose notices the read values changed and redraws the screens that read them.

Nothing is pushed to the view. The view reads, and Compose does the rest.

## Wiring

`PlayerViewModel` creates everything and keeps it alive while Android recreates the activity (a dark mode, language or font size change), so a playing video carries on:

1. `ExoPlayerModel(app)` and `PreferencesPlayerSettings(app)` are created.
2. `LibraryController` and `PlayerController` are created with the ViewModel's `viewModelScope`; `PlayerController` gets the settings.
3. `MainActivity` draws `PlayerScreen(model, settings, player, controller, ...)` from them.
4. When the ViewModel is cleared (the activity is finished for good), the scope is cancelled and `model.release()` frees the player.

If Android ends the whole process while the app is in the background, `PlayerViewModel` saves the open video's link and position with a `SavedStateHandle` and reopens the video at that position on the next start.

Because the player outlives the activity, `VideoSurface` detaches its `PlayerView` from the player when the view is released.

The activity also reads "Open with" intents. See [Open with and permissions](../features/open-with-and-permissions.md).

## The rules

- The view only reads state and calls controller functions.
- Components in `view/components/` are stateless: they take values and callbacks, and do not import the model or controller. Only the screens (`PlayerScreen`, `LibraryScreen`, `SettingsScreen`) take the model, the settings or a controller.
- The model knows nothing about screens or gestures.
- The controller works against the `PlayerModel` interface, never the ExoPlayer. That is what lets tests replace the player with a fake. See [Testing](../guides/testing.md).
- Platform glue (permission dialogs, window flags, the file picker) sits in the view, but the controller decides when it is needed. Example: `controller.systemBarsHidden` says whether to hide the bars, and `PlayerScreen` applies it to the window.
- Shared helpers live in `util/`.

When in doubt where code belongs, use [Adding a feature](../guides/adding-a-feature.md).

## Related

- [Project structure](project-structure.md) lists every file.
- [Design decisions](decisions.md) explains why MVC and why an interface sits in front of the model.
- [Glossary](../reference/glossary.md)
