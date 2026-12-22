<p align="center">
  <img src="docs/images/banner.png" alt="Gully Fielding: night cricket for your brain" width="100%">
</p>

<p align="center">
  <b>You know where every ball will go. Put your friends in the way.</b><br>
  A small, original puzzle game for Android and iOS, built with Kotlin Multiplatform.
</p>

<p align="center">
  <img alt="Kotlin 2.4.21" src="https://img.shields.io/badge/Kotlin-2.4.21-7F52FF?style=flat-square&logo=kotlin&logoColor=white">
  <img alt="Compose Multiplatform 1.13.0" src="https://img.shields.io/badge/Compose%20Multiplatform-1.13.0-4285F4?style=flat-square&logo=jetpackcompose&logoColor=white">
  <img alt="Android 8.0+" src="https://img.shields.io/badge/Android-8.0%2B-3DDC84?style=flat-square&logo=android&logoColor=white">
  <img alt="iOS 16+" src="https://img.shields.io/badge/iOS-16%2B-555555?style=flat-square&logo=apple&logoColor=white">
  <img alt="Works offline" src="https://img.shields.io/badge/Works-offline-87932A?style=flat-square">
</p>

<p align="center">
  <a href="#watch-it">Watch it</a> ·
  <a href="#how-to-play">How to play</a> ·
  <a href="#screenshots">Screenshots</a> ·
  <a href="#run-it">Run it</a> ·
  <a href="#how-it-is-built">How it is built</a> ·
  <a href="#make-your-own-level">Make a level</a> ·
  <a href="#roadmap">Roadmap</a>
</p>

> [!NOTE]
> Gully Fielding is being tested on Android now and is not on Google Play yet. The iOS app shares the same code but has not been tested.

## Watch it

<p align="center">
  <a href="https://youtu.be/TR5GIGeaONM"><img src="docs/images/video.jpg" alt="Watch the one-minute Gully Fielding video on YouTube" width="720"></a>
</p>

<p align="center"><a href="https://youtu.be/TR5GIGeaONM">▶ Watch the one-minute video on YouTube</a></p>

## How to play

<table>
<tr>
<td width="36%"><img src="docs/images/gameplay.gif" alt="Placing two friends, bowling three balls and winning the over"></td>
<td valign="top">

1. **Read the lines.** Every ball shows its path before you start.
2. **Place your friends.** Tap or drag them onto the gully.
3. **Bowl the over** and watch your plan work, or not.

**Catch it.** A dashed line is a ball in the air. Stand where it lands and the batter is out.

**Save the window.** Balls bounce off the walls. If one hits a lit window, Sharma uncle comes out and the match is over.

**Know your team**

| | |
|---|---|
| **Bunty, Raju** | Stop the ball on their own spot |
| **Pinky** | Also covers the spots on her left and right |
| **Chhotu** | The only one who can stand on the drain |

</td>
</tr>
</table>

## Screenshots

<table>
<tr>
<td width="33%"><img src="docs/images/2_field.png" alt="Two friends set to stop five balls"></td>
<td width="33%"><img src="docs/images/3_catch.png" alt="A catch, with OUT across the field"></td>
<td width="33%"><img src="docs/images/4_win.png" alt="Howzat, the win screen"></td>
</tr>
<tr>
<td align="center">Set the field</td>
<td align="center">Take the catch</td>
<td align="center">Howzat!</td>
</tr>
<tr>
<td width="33%"><img src="docs/images/5_window.png" alt="Sharma uncle behind a broken window"></td>
<td width="33%"><img src="docs/images/6_map.png" alt="Ten levels on a hopscotch court"></td>
<td width="33%"><img src="docs/images/1_home.png" alt="The home screen"></td>
</tr>
<tr>
<td align="center">Oh no, uncle</td>
<td align="center">The level map</td>
<td align="center">Home</td>
</tr>
</table>

## What is inside

- **10 hand-picked levels**, each with 3 balls to earn
- **A voice story** that teaches the game the first time you open it
- **Hints** from Pinky, first in words and then on the field
- **Works offline.** Signing in is optional and only backs up your levels
- **No ad you did not ask for.** The only ad is one you choose to watch for a hint
- **Labels for screen readers**, and it respects the phone's "remove animations" setting

## Run it

You need an Android Studio that supports Android Gradle plugin 9.3, and SDK platform 37.1.

```bash
git clone https://github.com/shyakdas/GullyFielding.git
cd GullyFielding
./gradlew :androidApp:installDebug
```

| I want to | Do this |
|---|---|
| Run on Android | Open the folder in Android Studio, choose `androidApp`, press Run |
| Run on iOS | Open `iosApp/iosApp.xcodeproj` in Xcode, choose your team under Signing, press Run |
| Run the tests | `./gradlew :core:jvmTest` |

The game needs no keys and no setup. Firebase, Play Games and ads stay off until you add your own accounts.
Those steps are in **[docs/RELEASE.md](docs/RELEASE.md)**.

## How it is built

One Kotlin codebase draws every screen on both phones. There are no picture files in the game: the people,
the scooters and the gully are all drawn in code.

```mermaid
flowchart LR
    core["core<br/>rules, levels, solver, game flow"] --> shared["shared<br/>screens, art, voice, sound"]
    shared --> android["androidApp<br/>Firebase, Play Games, ads"]
    shared --> ios["iosApp<br/>small Swift shell"]
```

| Module | What it does |
|---|---|
| [`core`](core) | Pure Kotlin with no Android in it, so all 29 tests run on the JVM without a phone |
| [`shared`](shared) | Compose Multiplatform screens, drawings, fonts, voice and sound effects |
| [`androidApp`](androidApp) | The Android app, plus online saving and the optional ads |
| [`iosApp`](iosApp) | The Swift app that opens the shared screens |

**Three ideas worth a look**

- **Levels that prove themselves.** [`Solver.kt`](core/src/commonMain/kotlin/com/shyakdas/gully/core/Solver.kt) tries every way to place the team. The tests use it to show that each level can be won, that three balls are possible, and that the hint is right.
- **A ball that never stutters.** The path is worked out first, then the screen asks [`Flight.kt`](core/src/commonMain/kotlin/com/shyakdas/gully/core/Flight.kt) where the ball is for each frame.
- **A whole game in one test.** [`GameTest.kt`](core/src/commonTest/kotlin/com/shyakdas/gully/core/GameTest.kt) plays from the first launch to the end of level 10.

## Make your own level

A level is a few lines in [`Levels.kt`](core/src/commonMain/kotlin/com/shyakdas/gully/core/Levels.kt):

```kotlin
Level(
    id = "gully_002",
    number = 2,
    title = "Two balls, one Bunty",
    tip = "One friend can stop two balls if the lines cross.",
    hint = "Find the one spot where both lines meet.",
    balls = listOf(
        Ball.Ground(dx = 1),
        Ball.Ground(dx = -1),
    ),
    kids = listOf(Kid.BUNTY),
    catches = 0,
    answer = listOf(Placement(Kid.BUNTY, Spot(2, 2))),
)
```

Change it, then run `./gradlew :core:jvmTest`. If a level cannot be won, or the hint is wrong, the test tells you.
A new level also needs its number of answers in `LevelsTest` and a place in `hopscotch` in `MenuScreens.kt`.

## Roadmap

- [x] 10 levels, story, hints and saved progress
- [ ] Test on real phones and release on Google Play
- [ ] Level 11 and up, where Sharma uncle joins your team
- [ ] Online saving on iOS
- [ ] Hindi and Bengali

## Credits

- Font: [Baloo 2](https://fonts.google.com/specimen/Baloo+2), under the SIL Open Font License ([copy](FONT_LICENSE.txt))
- Voice: made with [Kokoro](https://github.com/hexgrad/kokoro), an open text-to-speech model

Made by [shyakdas](https://shyakdas.github.io), who also made **[Power Cut](https://github.com/shyakdas/PowerCut)**, a puzzle about one inverter and a family of five.
