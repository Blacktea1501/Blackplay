# Adding a feature

[Docs home](../README.md) › Guides › Adding a feature

A checklist that keeps the [MVC split](../architecture/overview.md) intact. The rule behind it: logic goes in the model or the controller, and views stay dumb.

## 1. Decide where each piece goes

| If it is... | Put it in | Example |
|---|---|---|
| About the video or the player engine | Model | Seeking, speed, loop, frame stepping |
| A saved user setting | Model (`PlayerSettings`) | Skip interval |
| About the interaction, not the video | Controller | Controls shown, seek bar dragged, zoom |
| A decision about what an action means | Controller | "Hold starts at 2x and raises with the drag" |
| Drawing, layout, animation | View | The pill that shows the speed |
| Touch detection | View (reports facts only) | Long press, pinch |
| A pure helper with no state | `util/` | Time formatting |
| Android APIs for windows, dialogs, pickers | View, driven by controller state | Hiding the system bars |

## 2. The steps

1. **State.** Add the state to the controller (interaction), the model (video) or the settings as `mutableStateOf` with a `private set`.
2. **Interface.** If the model changed, add the function or property to `PlayerModel`, implement it in `ExoPlayerModel`, and add it to `FakePlayerModel` in the tests.
3. **Action.** Add an `on...` function to the controller named after the user's action. Call `interacted()` if it should restart the [auto-hide](../features/auto-hide-controls.md) countdown.
4. **View.** Add a stateless component in `view/components/` that takes values and callbacks. Wire it in `PlayerScreen` or `SettingsScreen` by passing controller state in and controller functions out. Components do not import the model or controller.
5. **Settings.** For a new setting, add it to the `PlayerSettings` interface with a `change...` function, implement it in `PreferencesPlayerSettings` (with a default and a `KEY_...`) and in `MemoryPlayerSettings`, add a controller function, and add a row in `SettingsScreen`. See [Settings and video info](../features/settings-and-video-info.md).
6. **Tests.** Write unit tests for the controller logic. See [Testing](testing.md).
7. **Docs.** Update the feature page, or add one under `docs/features/`, and link it from the [docs home](../README.md). Update [Controls and gestures](../reference/controls-and-gestures.md) when the user's controls change.

## 3. Check yourself

- Does any composable decide what an action means? Move that to the controller.
- Does the controller import a Compose UI or Android view class? It should only use Compose runtime state.
- Does the controller touch the ExoPlayer? It should only call `PlayerModel`.
- Can you test the new rule without a device? If not, find the part that needs Android and keep it as thin as possible.
- Is an Android API call (window, dialog) driven by controller state?

## 4. Gestures need extra care

Detectors in `VideoSurface` share one touch area, and the order matters. A detector that consumes events can stop others from working. Read [View](../architecture/view.md#the-gesture-layer) before adding one, and check that single taps still toggle the controls.

## Related

- [Project structure](../architecture/project-structure.md), [Controller](../architecture/controller.md), [Model](../architecture/model.md), [View](../architecture/view.md)
- [Design decisions](../architecture/decisions.md)
