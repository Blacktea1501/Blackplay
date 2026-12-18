# Glossary

[Docs home](../README.md) › Reference › Glossary

Terms used in the code and these pages, in alphabetical order.

| Term | Meaning |
|---|---|
| **Auto-hide** | The controls hide after a period without interaction. See [Auto-hide controls](../features/auto-hide-controls.md). |
| **Compose state** | A value made with `mutableStateOf`. Views that read it redraw when it changes. |
| **Controller** | The MVC layer that turns user actions into model changes. `PlayerController`. See [Controller](../architecture/controller.md). |
| **Controls** | The top bar and the bottom bar (seek bar and buttons), as opposed to the video. |
| **Cursor (frame stepper)** | The position, as a `Double`, the backward step counts from. See [Frame stepping](../features/frame-stepping.md). |
| **Decoder** | The component that turns compressed video into pictures. Software or hardware. |
| **Dynamic range** | SDR, HDR10 (PQ) or HLG, read from the color transfer of the video. |
| **ExoPlayer** | The Media3 player engine that plays the video. Wrapped by `ExoPlayerModel`. |
| **Fake model** | `FakePlayerModel`, the stand-in used in controller tests. See [Testing](../guides/testing.md). |
| **Fill zoom** | The zoom at which the picture covers the whole view. See [Zoom](../features/zoom.md). |
| **Hold** | A long press on the right half of the screen that plays faster. See [Speed and the hold gesture](../features/speed-and-hold-gesture.md). |
| **HUD** | Informal name for the controls overlay. |
| **Instrumented test** | A test that runs on an emulator or phone. |
| **Interaction state** | State about how the user is using the app (controls shown, dragging), as opposed to video state. Lives in the controller. |
| **Keyframe** | A frame that can be decoded alone. Seeks start decoding at one. Preview frames use the nearest. |
| **MVC** | Model-View-Controller. See [Overview](../architecture/overview.md). |
| **Pan** | How far the zoomed picture is moved from the center. |
| **Pending step** | A forward frame step that was requested but not yet shown. |
| **Preview frame** | The small picture shown above the seek bar while dragging. See [Seek bar and preview](../features/seek-bar-and-preview.md). |
| **Scrubbing** | Dragging the seek bar. |
| **Skip interval** | How many seconds the skip buttons jump. A [setting](../features/settings-and-video-info.md). |
| **Stateless component** | A composable that takes values and callbacks and holds no logic or model access. |
| **SurfaceView** | The Android view the video is drawn on. Zoom is applied to it. See [Zoom](../features/zoom.md). |
| **System bars** | The status bar (clock, battery) and the navigation bar. See [System bars and screen on](../features/system-bars-and-screen-on.md). |
| **Unit test** | A test that runs on the computer, with no device. |
| **View** | The MVC layer that draws state. See [View](../architecture/view.md). |
| **Virtual time** | Test time that advances instantly, so waiting costs nothing. See [Testing](../guides/testing.md). |

## Related

- [Docs home](../README.md), [Project structure](../architecture/project-structure.md)
