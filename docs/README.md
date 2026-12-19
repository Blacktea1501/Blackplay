# Documentation

This folder is the knowledge base for Blackplay. Every page links to the pages next to it, so you can start anywhere and follow the links. The [project README](../README.md) is a short description and quick start; these pages cover everything else: setup, controls, how the code works and why.

## Where to start

| If you want to... | Read |
|---|---|
| See every control and gesture | [Controls and gestures](reference/controls-and-gestures.md) |
| Understand how the code is organized | [Architecture overview](architecture/overview.md) |
| Find the file that does something | [Project structure](architecture/project-structure.md) |
| Add a feature without breaking the structure | [Adding a feature](guides/adding-a-feature.md) |
| Set up your machine, create an emulator, build and run | [Setup](guides/setup.md) |
| Write or run tests | [Testing](guides/testing.md) |
| Build and publish a signed APK | [Releasing](guides/releasing.md) |
| Look up a word used in the code | [Glossary](reference/glossary.md) |
| Find out why something odd behaves as it does | [Known issues](reference/known-issues.md) |

## Architecture

The app follows Model-View-Controller. Read the overview first, then the layer you care about.

- [Overview](architecture/overview.md): the three layers, how data flows, the rules.
- [Model](architecture/model.md): playback state and operations, settings, frame stepping.
- [Controller](architecture/controller.md): user actions, interaction state, the background loop.
- [View](architecture/view.md): screens, components, gestures, platform glue.
- [Project structure](architecture/project-structure.md): every source file and what it is for.
- [Design decisions](architecture/decisions.md): why things are built the way they are.

## Features

Each page says what the user sees, which classes are involved and how it works.

| Feature | Page |
|---|---|
| Play, pause, loop, skip, speed menu | [Playback controls](features/playback-controls.md) |
| Audio tracks and subtitles | [Audio and subtitles](features/audio-and-subtitles.md) |
| Frame by frame stepping | [Frame stepping](features/frame-stepping.md) |
| Seek bar | [Seek bar](features/seek-bar.md) |
| Hold to play faster | [Speed and the hold gesture](features/speed-and-hold-gesture.md) |
| Pinch, drag and double tap | [Zoom](features/zoom.md) |
| Controls that hide and fade | [Auto-hide controls](features/auto-hide-controls.md) |
| Settings page and video information | [Settings and video info](features/settings-and-video-info.md) |
| Gallery of local videos, search, sort | [Library](features/library.md) |
| "Open with" and storage permission | [Open with and permissions](features/open-with-and-permissions.md) |
| Hidden system bars, screen stays on | [System bars and screen on](features/system-bars-and-screen-on.md) |
| Floating window when leaving the app | [Picture in picture](features/picture-in-picture.md) |

## Guides and reference

- [Setup](guides/setup.md): requirements, emulator, Linux, build and launch.
- [Testing](guides/testing.md): how to run the tests, what is tested, and coverage.
- [Adding a feature](guides/adding-a-feature.md): a checklist that keeps the MVC split intact.
- [Releasing](guides/releasing.md): signing key, release build, tagging and publishing an APK.
- [Controls and gestures](reference/controls-and-gestures.md): every control and gesture, with links to how each works.
- [Glossary](reference/glossary.md): terms used in the code and these pages.
- [Known issues](reference/known-issues.md): quirks of the emulator, the tools and the app.

## Keeping the docs useful

- Link to a page instead of repeating its content.
- When you change how something works, update its feature page in the same commit.
- Put a new page in the section that matches it and add it to the list above.
