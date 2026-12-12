<div align="center">

# SuperMario

**A classic Super Mario–inspired 2D platformer for Android, written natively in Java with Android Canvas and SurfaceView.**

![Platform](https://img.shields.io/badge/platform-Android-3DDC84)
![Language](https://img.shields.io/badge/language-Java-ED8B00)
![Build](https://img.shields.io/badge/build-Gradle-02303A)
![Min SDK](https://img.shields.io/badge/minSdk-24-blue)
![License](https://img.shields.io/badge/license-not%20specified-lightgrey)

</div>

---

## Project Overview

SuperMario is a retro-styled 2D side-scrolling platformer built from scratch for Android. It is an
original, from-scratch implementation inspired by the classic Super Mario Bros. formula: run, jump,
stomp on enemies, collect coins, mind the timer and reach the flag at the end of the stage.

The game is written **entirely in Java** and draws every pixel procedurally with the Android
`Canvas` API inside a `SurfaceView`, driven by a dedicated render/update thread. There are no game
engines, no sprite sheets and no third-party runtime dependencies — the whole game is plain
Android framework code, which keeps the project small, transparent and easy to learn from.

The project is intentionally structured as a readable reference for how a real-time game loop,
tile-based collision, a scrolling camera and touch controls are assembled on Android.

### Build status

| Check | Status |
| --- | --- |
| Gradle configuration resolves | ✅ Passing |
| `./gradlew assembleDebug` | ✅ **BUILD SUCCESSFUL** — produces `app/build/outputs/apk/debug/app-debug.apk` (~28 KB) |
| Java compilation | ✅ No errors, no warnings |
| Artifact verified | ✅ `aapt2 dump badging` reports package `com.bradon.supermario`, compileSdk 36, minSdk 24, launchable `MainActivity` |
| Verified by fresh clone | ✅ A clean `git clone` of this repository builds with no `local.properties` when `ANDROID_HOME` is set |
| Run on a real device | ✅ **Verified** on a Samsung Galaxy Note 20 Ultra (SM-N981U1, Android 13 / API 33) — launches, renders, and plays |

The build is known-good; the *runtime behaviour on real hardware has not been validated yet*. The
gameplay code has not been exercised on a device, so treat the first run as a smoke test.

---

## Features

### Implemented

| Feature | Notes |
| --- | --- |
| Game loop on a dedicated thread | `SurfaceView` + `GameThread`, target ~60 FPS, delta-time based updates |
| Retro pixel-art rendering | All sprites, tiles and UI drawn with `Canvas` primitives — no external assets |
| Resolution independence | Fixed 320×240 logical viewport, letterboxed to any physical screen |
| Touch controls | Left/right walk zones plus a circular **JUMP** button, multi-touch aware |
| Running and jumping physics | Acceleration, friction, gravity, variable jump height while the button is held |
| Tile collision | Axis-separated AABB collision against the tile grid, standing / head-butting detection |
| Scrolling camera | Follows the player horizontally, clamped to the level bounds, never scrolls back |
| Enemy: Goomba | Walks, turns at walls, falls, **stompable** from above, costs a life on side contact |
| Collectible coins | Spinning animated coins worth 200 points; every 20 coins grants an extra life |
| `?` question blocks | Head-butt from below to earn a coin, block then becomes a used block |
| Scoring | Coin pickups, stomps, block hits, time bonus, floating `+200` score labels |
| Lives | 3 lives, respawn on death, temporary invulnerability with a blinking sprite |
| Stage timer | 300-unit countdown; running out costs a life and resets the timer |
| Level goal | Flag pole near the end of the stage triggers the level clear bonus |
| Game states | Title/menu, playing, paused, level clear, victory and game over, each with its own overlay |
| Safe lifecycle handling | Render thread parks on `onPause`, resumes on `onPostResume`, and shuts down cleanly on surface destruction |
| Landscape full screen | Locked landscape, immersive system-bar hiding, screen kept awake |
| Generated launcher icon | Adaptive vector icon plus a legacy fallback, no binary assets in the repo |
| Pause and resume | On-screen pause button plus hardware BACK; freezes the simulation and shows a pause menu |
| Restart | Tap on the game-over / victory screens to start a fresh run |
| Best score persistence | Highest score saved with `SharedPreferences` and shown on the menu and result screens |
| Victory screen | Reaching the flag clears the stage, awards a time bonus and shows a `YOU WIN!` summary |
| Frame-rate independent physics | Fixed 1/60 s timestep accumulator, so 60 Hz and 120 Hz panels play identically |
| Tile-edge collision snapping | The player is snapped flush to tile edges, which removes the stuck-in-wall failure mode |

### In development

- **Audio** — the game is currently silent; sound effects and background music are not implemented.
- **Level variety** — a single hand-authored stage layout exists; there is no level progression yet.
- **Enemy variety** — only the Goomba walker type exists (no Koopa-style or flying enemies).
- **Player states** — no power-ups (mushroom / fire flower style growth is not implemented).
- **Persistent high score** — the score resets every session; nothing is saved to disk.

### Planned

- Power-ups and player size states
- Additional enemy types with distinct movement patterns
- Multiple levels with a world/stage progression and level selection
- Sound effects and chiptune background music
- Parallax scrolling backgrounds and animated scenery
- Sprite-sheet based animation replacing the procedural drawing where it helps
- Persistent high scores and settings
- Options screen (control layout and sensitivity, audio toggles)
- External gamepad support
- Additional game modes (time attack, endless)

---

## Technologies

### Language and platform

| Item | Version / value |
| --- | --- |
| Language | Java (source and target compatibility **Java 17**) |
| Platform | Android |
| Min SDK | 24 (Android 7.0 Nougat) |
| Target SDK | 36 |
| Compile SDK | 36 |

### Build tooling

| Item | Version / value |
| --- | --- |
| Build system | Gradle **8.13** (via `gradlew` wrapper, checked into the repo) |
| Android Gradle Plugin | **8.13.2** (declared in the root `build.gradle`) |
| Gradle JDK | **JDK 21** (verified). Any JDK 17+ that Gradle 8.13 supports also works |
| Build tools | **36.0.0** (installed automatically alongside the platform) |

### Android APIs used

- `android.view.SurfaceView` / `SurfaceHolder` — the game surface and canvas locking
- `android.graphics.Canvas`, `Paint`, `Matrix`, `RectF` — all rendering
- `android.view.MotionEvent` — multi-touch input
- `android.os.Handler`-free threaded loop — a plain `Thread` subclass with `volatile` flags
- `WindowInsetsController` / `WindowInsets.Type` (API 30+) with a legacy `systemUiVisibility` fallback

### Third-party dependencies

**None.** The app declares no external libraries. There are no AndroidX or Jetpack runtime
dependencies — only the Android framework and the standard JDK. This keeps the APK tiny and the
build resistant to dependency drift.

---

## Architecture

The project is a single-module Android application. The package is `com.bradon.supermario`.

```
SuperMario/
├── settings.gradle              # Project name and the :app module
├── build.gradle                 # Root build file, declares the AGP plugin version
├── gradle.properties            # JVM args, parallel/caching, AndroidX flags
├── gradlew / gradlew.bat        # Gradle wrapper scripts
├── gradle/wrapper/              # Wrapper JAR + pinned Gradle 8.13 distribution
└── app/
    ├── build.gradle             # Android application config (SDK levels, Java 17)
    ├── proguard-rules.pro       # Release shrinker rules (defaults are sufficient)
    └── src/main/
        ├── AndroidManifest.xml  # Landscape, full screen, single launcher activity
        ├── java/com/bradon/supermario/
        │   ├── MainActivity.java
        │   ├── GameView.java
        │   ├── Level.java
        │   ├── Player.java
        │   ├── Goomba.java
        │   ├── Coin.java
        │   ├── Camera.java
        │   └── FloatingText.java
        └── res/
            ├── drawable/        # Vector launcher icon + adaptive foreground
            ├── mipmap-anydpi-v26/  # Adaptive icon definitions
            └── values/          # strings, theme, icon background colour
```

### Class responsibilities

| Class | Responsibility |
| --- | --- |
| [`MainActivity`](app/src/main/java/com/bradon/supermario/MainActivity.java) | Hosts the game surface. Locks full screen, keeps the screen awake, hides the system bars and forwards `onResume` / `onPause` to the view. |
| [`GameView`](app/src/main/java/com/bradon/supermario/GameView.java) | The heart of the game: owns the render thread, the game state machine, the entity lists, the update step, all rendering and all touch input. Sets up the letterbox transform between device pixels and the logical viewport. |
| [`GameThread`](app/src/main/java/com/bradon/supermario/GameView.java) | Inner `Thread` of `GameView`. Loops update → draw → pace to ~60 FPS, parks itself when the game is paused and exits cleanly when the surface is destroyed. |
| [`Level`](app/src/main/java/com/bradon/supermario/Level.java) | Holds the tile grid (200 × 15 tiles of 16 px) and the tile constants. Provides the layout builder, `tileAt` / `setTile` accessors, solidity queries and `reload()` to restore the pristine layout. |
| [`Player`](app/src/main/java/com/bradon/supermario/Player.java) | The player character. Applies input to velocity, integrates gravity with variable jump height, resolves axis-separated collisions against `Level` with tile-edge snapping, and tracks lives, coins, score, the post-hit invulnerability window and the jump edge trigger. |
| [`Goomba`](app/src/main/java/com/bradon/supermario/Goomba.java) | The walker enemy. Patrols, reverses at walls, falls under gravity, and resolves its collision with the player as either a stomp (defeated, player bounces) or a hit (player loses a life). |
| [`Coin`](app/src/main/java/com/bradon/supermario/Coin.java) | A spinning collectible. Bobs with a sine offset and disappears when it overlaps the player. |
| [`Camera`](app/src/main/java/com/bradon/supermario/Camera.java) | The horizontal follow camera. Tracks the player in both directions and clamps to `[0, levelWidth − viewportWidth]`. It deliberately does not latch forwards, so it stays with the player after a respawn. |
| [`FloatingText`](app/src/main/java/com/bradon/supermario/FloatingText.java) | A short-lived `+200` style score label that rises and fades after a reward. |

### Coordinate spaces

Everything in the game logic works in **logical pixels**: the world is
`200 × 15` tiles of `16 px` (`3200 × 240` px) and the viewport is `320 × 240`. On every frame
`GameView` computes a uniform scale (`min(width/320, height/240)`) plus a centring offset, applies it
to the canvas as a `Matrix`, and draws in logical coordinates. Touch events are converted back to
logical coordinates with the same transform. This is why the game looks correct on any screen size
or aspect ratio without a single density-dependent constant.

### Game loop

```
GameThread.run():
    while (running):
        if paused: park until notified
        delta = clamp(nanotime since last frame)
        stepSimulation(delta)   // consumes delta in fixed 1/60 s steps (inputs, physics,
                                // collisions, enemies, timer, camera) cap 5 steps/frame
        updateFloatingTexts(delta)
        canvas = holder.lockCanvas()
        drawFrame(canvas)       // sky, tiles, coins, enemies, player, HUD, controls, overlay
        holder.unlockCanvasAndPost(canvas)
        sleep the remainder of a 1/60 s budget
```

---

## Installation

### Clone the repository

```bash
git clone https://github.com/Bradon614/SuperMario.git
cd SuperMario
```

### Open in Android Studio

1. Start Android Studio (**Ladybug** or newer is recommended, so that the bundled JDK and AGP
   support match this project).
2. Choose **File ▸ Open…** and select the cloned `SuperMario` folder — the folder that contains
   `settings.gradle`, **not** the `app` subfolder.
3. Let Android Studio sync Gradle. The Gradle wrapper downloads Gradle 8.13 automatically, so no
   manual Gradle installation is required.
4. If you are prompted about the Android SDK location, accept the detected SDK, or point
   **Settings ▸ Languages & Frameworks ▸ Android SDK** at your SDK (for example
   `~/Library/Android/sdk`). Install **Android SDK Platform 36** and **Build-Tools 36.0.0** if
   they are missing.
5. Select the `app` run configuration and a device or emulator, then press **Run ▶**.

> **Note:** a `local.properties` file holding `sdk.dir=...` is generated by Android Studio and is
> intentionally git-ignored — never commit it.

### Building from the command line

```bash
# Linux / macOS
./gradlew assembleDebug

# Windows
gradlew.bat assembleDebug
```

If your default JDK is not 21, point Gradle at a suitable one for the single command:

```bash
JAVA_HOME=/path/to/jdk-21 ./gradlew assembleDebug
```

---

## Requirements

Versions below reflect the configuration that is actually checked into this repository.

| Requirement | Value | Where it is defined |
| --- | --- | --- |
| JDK | **JDK 21** (verified); JDK 17+ required by the toolchain | Bytecode target is Java 17; AGP 8.13 itself needs JDK 17 minimum |
| Gradle | **8.13** (use the wrapper) | [`gradle/wrapper/gradle-wrapper.properties`](gradle/wrapper/gradle-wrapper.properties) |
| Android Gradle Plugin | **8.13.2** | [`build.gradle`](build.gradle) |
| Android SDK Platform | **API 36** (`compileSdk` / `targetSdk`) | [`app/build.gradle`](app/build.gradle) |
| Android Build-Tools | **36.0.0** | Downloaded automatically by the Android Gradle Plugin |
| Minimum device | **API 24** (Android 7.0) | `minSdk` in [`app/build.gradle`](app/build.gradle) |
| IDE | Android Studio Ladybug or newer | — |
| Third-party libraries | None | — |

The Android SDK must be reachable either through the `ANDROID_HOME` / `ANDROID_SDK_ROOT`
environment variable or through `sdk.dir` in `local.properties`.

---

## Running the Application

1. Connect a physical Android device with **USB debugging** enabled, or start an emulator
   (API 24 or newer; a landscape-capable phone profile works best).
2. Confirm the device is visible:

   ```bash
   adb devices
   ```

3. Build and install the debug build:

   ```bash
   ./gradlew installDebug
   ```

4. Launch the game from the device launcher, or start it directly:

   ```bash
   adb shell am start -n com.bradon.supermario/.MainActivity
   ```

### How to play

| Action | Control |
| --- | --- |
| Walk left / right | Touch the **left** or **right** zone on the lower-left half of the screen |
| Jump | Touch and hold the **JUMP** button on the right, or anywhere in the right portion of the screen |
| Jump higher | Keep holding — gravity is reduced while the button is held and the player is rising |
| Start / restart | Tap anywhere on the title and game-over screens |

Hold the button longer for a higher jump; a quick tap produces a short hop.

### Game loop goal

Reach the flag pole at the end of the stage. Defeating an enemy by stomping it awards 100 points,
each coin is worth 200 points, a question block awards a coin, and clearing the stage adds
`1000 + remaining time × 10` to the score. Every 20 coins grants an extra life. Losing all lives, or
letting the timer reach zero with no lives remaining, ends the run.

---

## APK Generation

Build the debug APK:

```bash
./gradlew assembleDebug
```

A successful build produces the APK at:

```
app/build/outputs/apk/debug/app-debug.apk
```

For a release build (unsigned unless you configure signing):

```bash
./gradlew assembleRelease
# output: app/build/outputs/apk/release/app-release-unsigned.apk
```

Install a built APK directly onto a connected device:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

> The debug APK is signed with the automatic debug keystore and is intended for development and
> testing only. Configure a release keystore before publishing to any app store.

---

## Screenshots

**No screenshots are available yet.** This project has not been run on a device or emulator as part
of its initial setup, so no real captures exist. This section intentionally contains placeholders
rather than invented images.

| Screen | Placeholder |
| --- | --- |
| Title / menu screen | _screenshot to be added_ |
| Gameplay: running and jumping | _screenshot to be added_ |
| Gameplay: stomping a Goomba | _screenshot to be added_ |
| Gameplay: collecting coins and hitting a `?` block | _screenshot to be added_ |
| Level clear screen | _screenshot to be added_ |
| Game over screen | _screenshot to be added_ |

To contribute a screenshot, run the game and capture the screen:

```bash
adb exec-out screencap -p > docs/screenshots/gameplay.png
```

Then replace the corresponding placeholder row above with:

```markdown
![Gameplay](docs/screenshots/gameplay.png)
```

---

## Future Improvements

- **Power-ups** — mushrooms and fire flowers with a player size / ability state machine.
- **More enemy types** — shelled walkers, flying enemies and projectile hazards.
- **Multiple levels** — a stage progression chain, per-stage layouts and a world map.
- **Audio** — sound effects and chiptune music, ideally generated or licensed for free use.
- **Animated sprites** — replace or augment the procedural drawing with sprite-sheet animation.
- **Parallax backgrounds** — layered hills, clouds and scenery that scroll at different rates.
- **Persistent progress** — high scores and settings saved with `SharedPreferences`.
- **Pause and options menus** — resume, mute, control-layout and sensitivity options.
- **Gamepad support** — map `KeyEvent` and `MotionEvent` gamepad input in addition to touch.
- **Accessibility** — larger hit targets, alternative control layouts and adjustable game speed.
- **Unit tests** — pure-JVM tests for the collision, camera and scoring logic (the physics code has
  no Android framework dependency and is therefore easy to test).
- **CI** — a GitHub Actions workflow running `./gradlew assembleDebug` and `lint` on every push.

---

## GitHub repository topics

The following topics are **recommended** for this repository. They are documented here only —
they have **not** been applied to the GitHub repository through the API, so you will need to add
them yourself.

| # | Topic | Why |
| --- | --- | --- |
| 1 | `android` | Platform |
| 2 | `java` | Primary language |
| 3 | `android-game` | Subject area |
| 4 | `2d-platformer` | Genre |
| 5 | `super-mario-inspired` | Inspiration |
| 6 | `android-development` | Development focus |
| 7 | `canvas` | Rendering technology |
| 8 | `surfaceview` | Rendering technology |
| 9 | `pixel-art` | Visual style |
| 10 | `mobile-game` | Distribution target |

### How to apply them

**Through the GitHub website:** open the repository, click the ⚙️ gear icon next to **About**,
and add the topics listed above in the *Topics* field.

**Through the `gh` CLI:**

```bash
gh repo edit Bradon614/SuperMario \
  --add-topic android --add-topic java --add-topic android-game \
  --add-topic 2d-platformer --add-topic super-mario-inspired \
  --add-topic android-development --add-topic canvas --add-topic surfaceview \
  --add-topic pixel-art --add-topic mobile-game
```

**Through the REST API** (requires a token with `repo` scope):

```bash
curl -X PUT \
  -H "Authorization: Bearer $GITHUB_TOKEN" \
  -H "Accept: application/vnd.github+json" \
  https://api.github.com/repos/Bradon614/SuperMario/topics \
  -d '{"names":["android","java","android-game","2d-platformer","super-mario-inspired","android-development","canvas","surfaceview","pixel-art","mobile-game"]}'
```

---

## License

**No license has been specified for this project yet.**

No `LICENSE` file exists in this repository, so the project is currently **all rights reserved by
default** — the absence of a license means that nobody is granted permission to use, copy, modify or
distribute the code, even though the source is publicly visible.

If you intend the project to be open source, add a license file. **MIT** is a common, permissive
choice for small games, and **Apache-2.0** adds an explicit patent grant. Add the chosen license as
`LICENSE` in the repository root, and update this section and the badge above accordingly.

---

## Acknowledgements and legal note

This project is an **original, from-scratch learning project inspired by** classic 2D platformers.
It contains no Nintendo code, artwork, audio or other assets. "Super Mario" and all related names and
characters are trademarks of Nintendo; this project is not affiliated with, endorsed by or
sponsored by Nintendo.
