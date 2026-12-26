<p align="center">
  <img src="docs/images/logo.png" width="160" alt="Kouseki logo: a glowing finger stroke in the shape of a greater-than sign">
</p>

<h1 align="center">Kouseki</h1>

<p align="center"><b>光跡</b> · <i>the trail a moving light leaves behind</i></p>

<p align="center">Skip a song with one swipe, without looking at your phone.</p>

---

## Why this app exists

You are driving and just want to skip a song. In a normal music app that means looking down, finding a small button and hitting it. Those are seconds in which nobody is watching the road.

Newer cars solve this with buttons on the steering wheel. Many cars can't do that: **if the car radio has no Bluetooth for music**, and the phone plays through a cable, an FM transmitter or a small adapter, the steering wheel buttons usually don't reach the phone.

Kouseki turns the whole screen into one big control. Draw `›` anywhere and the next song plays. You feel a short vibration, so you know it worked, and your eyes stay on the road.

<p align="center">
  <img src="docs/images/gestures.png" width="820" alt="The gestures: draw a less-than sign for the previous track, a greater-than sign for the next track, swipe down with two fingers for play or pause, press and hold for the settings">
</p>

> **Made with AI.** The code, the texts and the logo were made by an AI (Claude by Anthropic). The idea, the features, the decisions and the testing on real devices come from people.

## Features

**Control without looking**
- Draw `‹` for the previous song and `›` for the next one, anywhere on the screen, from top to bottom or bottom to top. It doesn't have to be neat
- Swipe down with two fingers for play and pause
- Different vibrations for "done" and "not recognized", plus a large symbol on the screen
- Works with the player you already use, such as Spotify, YouTube Music or a local player. Kouseki sends the same media keys as a pair of headphones

**On the screen**
- Current song and artist, read from the player as soon as you open the app
- A bar at the bottom with the elapsed time and the length of the song
- A glowing trail that follows your finger
- OLED black or your own picture as background, with crop and dimming

**Made for the car**
- Closes by itself when you lock the phone
- Closes by itself when the Bluetooth music connection drops, for example when you switch off the car
- Keeps the screen on while the app is open
- Settings only open with a long press, so you don't end up there by accident

Title, bar, trail, the screen staying on and both ways of closing each have their own switch in the settings. The app speaks English and German and follows your phone's language.

## Privacy

- No internet permission, no ads, no tracking, no account
- Your background picture stays in the app. Location and other hidden data are removed when you import it
- **Media access is optional.** Android only tells an app what is playing if you allow "notification access". Kouseki uses it for the song title and the bar and does not read your notifications. The gestures work without it

## Install

You need Android 10 or newer.

1. Download the APK from the [latest release](https://github.com/CS1o/Kouseki/releases/latest) and open it on your phone
2. Start Kouseki, press and hold the screen to open the settings, and tap **Allow access** under *Media access*
3. Is the switch greyed out? Open the Android settings, go to **Apps → Kouseki → ⋮** and choose **Allow restricted settings**. Android does this for apps installed outside a store

To get updates automatically, add `https://github.com/CS1o/Kouseki` to [Obtainium](https://github.com/ImranR98/Obtainium).

## Please drive safely

Put the phone in a mount before you drive and don't pick it up while driving. Practice the gestures while parked. Don't read the song title on the move, and follow the traffic law where you are. You are responsible for how you use the app.

## Good to know

- The app has to be open on the screen for the gestures to work
- Without media access, the title only appears after the next song change, and only for players that announce it. The bar needs media access
- If Kouseki has been in the background for a while, Android may freeze it. It then can't close itself and just stays in the list of recent apps, doing nothing

## Build it yourself

Open the folder in Android Studio and press **Run**, or use the command line:

```
./gradlew assembleDebug
./gradlew testDebugUnitTest
```

How the app is put together: [docs/ARCHITECTURE.md](docs/ARCHITECTURE.md). What changed in each version: [CHANGELOG.md](CHANGELOG.md).

## License

[PolyForm Noncommercial 1.0.0](LICENSE.md). You may use, change and share Kouseki for free, but not for commercial purposes. The source is available, but this is not an open source license.

The app contains AndroidX, Kotlin and kotlinx.coroutines (Apache License 2.0). The license texts are in the app under *Settings → Licenses*.

Spotify and YouTube Music are trademarks of their owners. Kouseki is not connected to them.
