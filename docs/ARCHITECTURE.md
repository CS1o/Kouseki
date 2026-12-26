# How Kouseki is built

Version 1.6.1 (versionCode 8), package `io.github.cs1o.kouseki`. One activity with Jetpack Compose, no view model, no dependency injection, no network. Code comments are in German.

| Area | Choice |
|---|---|
| Language | Kotlin 2.4.10 |
| UI | Jetpack Compose (BOM 2026.08.00), Material 3 |
| Build | Gradle 9.8.2, Android Gradle Plugin 9.5.3, Java 17 |
| SDK | minSdk 29 (Android 10), targetSdk 36, compileSdk 37 |
| Libraries | AndroidX only, plus Kotlin and kotlinx.coroutines |
| Tests | JUnit 4 for gestures, trail, languages, playback position and Bluetooth drops. One walkthrough in the emulator |

## Files

```
app/src/main/java/io/github/cs1o/kouseki/
├── MainActivity.kt               entry point, full screen, picks the visible screen
├── gesture/
│   ├── GestureRecognizer.kt      pure logic: points in, gesture out
│   ├── TrailShape.kt             pure logic: points in, tapered ribbon out
│   └── MediaGestureModifier.kt   touch tracking in Compose
├── media/
│   ├── MediaControl.kt           sends media keys to the system
│   ├── MediaAccess.kt            checks and requests notification access
│   ├── NowPlaying.kt             data model, extrapolates the position
│   ├── NowPlayingSource.kt       asks the player for the current track
│   └── TrackInfoReceiver.kt      fallback: track from broadcasts
├── settings/
│   ├── SettingsStore.kt          settings and background picture files
│   ├── Languages.kt              list of languages, picks the right one
│   └── AccentColor.kt            list of colors
├── system/
│   ├── AutoCloser.kt             closes on lock or Bluetooth drop
│   └── BluetoothDropDetector.kt  pure logic: connected to disconnected
└── ui/                           screens, LightTrail (drawing), Pickers (language, color)
```

Texts are in `res/values` (English) and one `res/values-xx` folder per language.

## Language and color

`MainActivity.attachBaseContext` overrides only the locale. `Languages.resolve` picks the chosen language, else the first language of the system, else English. Without the override Android would fall back to the second language in the user's list. A change in the settings recreates the activity.

The accent color is the `primary` color of the Material theme. It comes from `AccentColor` or, with "Use the colors of the phone", from `dynamicDarkColorScheme`.

## Trail

`TrailShape.smooth` spreads the touch points evenly and smooths them. `TrailShape.outline` turns them into a ribbon that grows from 10 to 100 % width and ends in a half circle around the finger. `drawLightTrail` draws this ribbon several times, wide and faint for the glow and narrow for the core, with a gradient from the accent color to white.

## From finger to song

1. `mediaGestures` collects the path of each finger and draws the trail
2. When all fingers are up, `GestureRecognizer` decides. One finger: `classifyChevron` finds the point farthest from the line between start and end. It has to be near the middle and far enough to the left or right. Two or more fingers: `classifyMultiSwipe` checks for a common movement downwards
3. `MediaControl` sends the media key through `AudioManager.dispatchMediaKeyEvent`, like a Bluetooth remote
4. Vibration and symbol confirm it. A large movement without a result gets the "rejected" vibration

Sizes are in dp, so the gestures feel the same on every display.

## Current track and position

| | With media access | Without |
|---|---|---|
| Source | `MediaSessionManager.getActiveSessions()` | public "metachanged" broadcasts |
| Title on open | at once | after the next track change |
| Bar with song length | yes, if the player reports the length | no |

The app only listens while it is visible and asks again on every return, so an old title never stays on the screen. If several players are active, the one that is playing counts.

Players report the position only when something changes. `PlaybackProgress.positionAt()` calculates the time in between.

`MediaAccessService` is an empty `NotificationListenerService`. Android requires it before it shares the current track. The manifest turns off every notification type, which takes effect on Android 12 and newer.

## Closing by itself

`AutoCloser` follows the activity lifecycle and calls `finishAndRemoveTask()`. The music keeps playing.

- **Lock:** `ACTION_SCREEN_OFF`. A late message that arrives with the screen back on is ignored
- **Bluetooth:** `AudioDeviceCallback` watches the audio outputs (A2DP and BLE), which needs no permission. Only the change from connected to disconnected counts, after 5 seconds in the foreground or 1.5 seconds in the background

## Signing

The key is never part of the project. `app/build.gradle.kts` reads it from environment variables (`KOUSEKI_STORE_FILE`, `KOUSEKI_STORE_PW`, `KOUSEKI_KEY_ALIAS`, `KOUSEKI_KEY_PW`) or from `~/.android-keys/kouseki.properties`. Without either, use *Build > Generate Signed App Bundle or APK* in Android Studio.
