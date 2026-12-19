# Releasing

[Docs home](../README.md) › Guides › Releasing

How to build a signed release APK and publish it.

## One-time: create the signing key

The release APK must be signed. The key stays on your machine and is never committed (`*.jks` and `keystore.properties` are git-ignored).

```bash
keytool -genkeypair -keystore ~/.android/release/videoplayer-release.jks \
  -alias videoplayer -keyalg RSA -keysize 4096 -validity 10000
```

Then create `keystore.properties` in the repo root:

```properties
storeFile=C:/Users/you/.android/release/videoplayer-release.jks
storePassword=...
keyAlias=videoplayer
keyPassword=...
```

**Back up the `.jks` file and the passwords.** Android only installs an update if it is signed with the same key. If you lose it, users must uninstall the app before they can install a build signed with a new key.

Without `keystore.properties` the release build still works but is unsigned.

## Build

1. Raise `versionCode` (a whole number, always up) and `versionName` in [app/build.gradle.kts](../../app/build.gradle.kts).
2. Run `./gradlew assembleRelease`.
3. The APK is `app/build/outputs/apk/release/app-release.apk`.

The release build uses R8 (code shrinking) and resource shrinking. Smoke-test the APK on a device before publishing, because shrinking can break code that is called by reflection.

## Verify the signature

```bash
apksigner verify --print-certs app/build/outputs/apk/release/app-release.apk
```

`apksigner` is in `<sdk>/build-tools/<version>/`.

## Publish

1. Commit the version bump and tag it: `git tag -a v0.1.0 -m "v0.1.0"`.
2. Push: `git push origin main --tags`. The tag starts a CI run that also builds the release variant, to catch shrinking problems.
3. On GitHub, open Releases, create a release from the tag, and attach `app-release.apk`.

See also [Setup](setup.md) and [Testing](testing.md).
