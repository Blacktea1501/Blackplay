# Setup

[Docs home](../README.md) › Guides › Setup

How to get the app building and running: requirements, an emulator, and the build and launch commands. For a three-command quick start see the [project README](../../README.md#quick-start).

## Requirements

- JDK 25 (`JAVA_HOME` set). A terminal can find it while an editor's terminal does not; restart the editor after installing.
- Android SDK with `ANDROID_HOME` set, including platform `37.2`, build-tools `37.0.0` and platform-tools. The project compiles against API 37.2 (`compileSdk`), targets API 36 and supports API 26 and up.
- An emulator or a phone with USB debugging enabled.

The Gradle wrapper is in the repository, so no separate Gradle install is needed.

## Emulator

Skip this if you use a phone. Run the commands in PowerShell.

Create the emulator once. Use the API 36 image: the API 37 image boot-loops on this setup (see [Known issues](../reference/known-issues.md)).

```powershell
$sdk = $env:ANDROID_HOME
& "$sdk\cmdline-tools\latest\bin\sdkmanager.bat" "emulator" "system-images;android-36;google_apis;x86_64"
"no" | & "$sdk\cmdline-tools\latest\bin\avdmanager.bat" create avd -n Pixel_API36 -k "system-images;android-36;google_apis;x86_64" -d pixel_7
```

Then raise the defaults in `%USERPROFILE%\.android\avd\Pixel_API36.avd\config.ini`, which are too small for video:

```ini
disk.dataPartition.size=8G
hw.ramSize=4096
hw.gpu.enabled=yes
hw.gpu.mode=auto
```

Start it:

```powershell
& "$env:ANDROID_HOME\emulator\emulator.exe" -avd Pixel_API36
```

On the first start, or after a boot loop, add `-wipe-data` to reset the emulator's storage.

## Linux

The commands above are for Windows. On Linux, set up and run the same things like this. These steps were run on Arch Linux; adjust paths and package names to your distribution.

1. Install JDK 25, for example Temurin through [SDKMAN](https://sdkman.io) (`sdk list java` shows the 25.x identifiers), and set `JAVA_HOME`.

2. Install the Android command-line tools and the SDK:

   ```bash
   export ANDROID_HOME="$HOME/Android/Sdk"
   mkdir -p "$ANDROID_HOME/cmdline-tools" /tmp/cmdline
   curl -L -o /tmp/cmdline.zip https://dl.google.com/android/repository/commandlinetools-linux-11076708_latest.zip
   unzip /tmp/cmdline.zip -d /tmp/cmdline
   mv /tmp/cmdline/cmdline-tools "$ANDROID_HOME/cmdline-tools/latest"
   export PATH="$PATH:$ANDROID_HOME/cmdline-tools/latest/bin:$ANDROID_HOME/platform-tools:$ANDROID_HOME/emulator"

   yes | sdkmanager --licenses
   sdkmanager "platform-tools" "platforms;android-37.2" "build-tools;37.0.0" "emulator" "system-images;android-36;google_apis;x86_64"
   ```

   Add the `export` lines to your shell profile to keep them.

3. Allow hardware acceleration for the emulator. KVM must be available: `ls -l /dev/kvm` must show a file your user can read and write. On Arch it is open to everyone. If it is not, add your user to the `kvm` group and log out and in again:

   ```bash
   ls -l /dev/kvm
   sudo usermod -aG kvm "$USER"
   ```

4. Create and start the emulator. Edit `~/.android/avd/Pixel_API36.avd/config.ini` with the same values as in the Emulator section:

   ```bash
   echo no | avdmanager create avd -n Pixel_API36 -k "system-images;android-36;google_apis;x86_64" -d pixel_7
   emulator -avd Pixel_API36
   ```

   Without a Vulkan driver for your GPU the emulator falls back to slow software rendering. On Arch with an AMD GPU, install `vulkan-radeon` (`vulkan-intel` for Intel), then start with `emulator -avd Pixel_API36 -gpu host`. If the picture is broken, try software rendering with `-gpu swangle_indirect`.

5. Build, install and start the app from the project root:

   ```bash
   ./gradlew installDebug
   adb shell am start -n dev.blacktea.videoplayer/.MainActivity
   ```

## Build and launch

Run these from the project root in PowerShell. `adb` is in `%ANDROID_HOME%\platform-tools`.

1. Start the emulator (see above), or connect a phone.

2. Build and install the debug app on the connected device:

   ```powershell
   .\gradlew.bat installDebug
   ```

3. Start the app:

   ```powershell
   & "$env:ANDROID_HOME\platform-tools\adb.exe" shell am start -n dev.blacktea.videoplayer/.MainActivity
   ```

To only build the APK, run `.\gradlew.bat assembleDebug`. It is written to `app/build/outputs/apk/debug`.

To run the tests, see [Testing](testing.md).

## Local files that are not in git

- `local.properties` holds `sdk.dir`. Gradle needs it when it cannot find the SDK from `ANDROID_HOME`; the IDE import fails without it. It is ignored by git.
- `vids/` holds test videos. It is ignored by git.

## Putting a video on the emulator

Push a file to the emulator's movies folder, then open it from the app's Open button, or send a view intent:

```bash
adb push vids/example.mp4 /sdcard/Movies/
adb shell am start -a android.intent.action.VIEW -d "file:///sdcard/Movies/example.mp4" -t video/mp4 dev.blacktea.videoplayer
```

In Git Bash, set `export MSYS_NO_PATHCONV=1` first, or Git Bash rewrites `/sdcard/...` into a Windows path.

A `file://` link needs the storage permission. Grant it once with `adb shell pm grant dev.blacktea.videoplayer android.permission.READ_MEDIA_VIDEO`. See [Open with and permissions](../features/open-with-and-permissions.md).

## Emulator tips

- After a boot loop, start with `-wipe-data`.
- Reinstalling the app clears its permission grant.

## Related

- [Project structure](../architecture/project-structure.md)
- [Known issues](../reference/known-issues.md)
