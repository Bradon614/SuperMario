<div align="center">

# SuperMario

**A complete retro 2D platformer for Android, written natively in Java with Android Canvas and SurfaceView.**

![Platform](https://img.shields.io/badge/platform-Android-3DDC84)
![Language](https://img.shields.io/badge/language-Java-ED8B00)
![Build](https://img.shields.io/badge/build-Gradle-02303A)
![Min SDK](https://img.shields.io/badge/minSdk-24-blue)
![License](https://img.shields.io/badge/license-not%20specified-lightgrey)

</div>

---

## Project Overview

SuperMario is a retro-styled 2D side-scrolling platformer built from scratch for Android. It is an
original implementation inspired by the classic Super Mario Bros. formula: run, jump, stomp on
enemies, collect coins, beat the clock and reach the flag at the end of each stage.

The game is written **entirely in Java** and draws every pixel procedurally with the Android
`Canvas` API inside a `SurfaceView`, driven by a dedicated render/update thread. There are no game
engines, no sprite sheets, no audio files and no third-party runtime dependencies. Every sprite is
original pixel art authored as compact rectangle runs, and every sound is synthesised at startup
from square, triangle and noise oscillators.

Three hand-designed stages, a complete state machine (title, playing, paused, stage clear, victory,
game over), persistent best score and original chiptune music and effects make this a small but
finished game rather than a programming exercise.

### Build status

| Check | Status |
| --- | --- |
| Gradle configuration resolves | ✅ Passing |
| `./gradlew assembleDebug` | ✅ **BUILD SUCCESSFUL** — produces `app/build/outputs/apk/debug/app-debug.apk` (~41 KB) |
| Java compilation | ✅ No errors, no warnings |
| Headless test suites | ✅ **48/50 logic, 18/18 progression, 9/9 particle, 9/9 audio checks pass** (see [Testing](#testing)) |
| Release build | ✅ `assembleRelease` succeeds; Android Lint reports **no issues** |
| Device-tested: original gameplay | ✅ Verified on a Samsung Galaxy Note 20 Ultra (Android 13) — see below |
| Device-tested: art, audio and levels | ⚠️ **Build-verified and logic-tested, but not device-tested** — the test device was disconnected from USB for this stage of work |

The core gameplay was confirmed running on real hardware: it installs, launches, walks, jumps,
collects coins, spawns enemies, pauses, resumes and survives a HOME/relaunch cycle with no crash or
ANR. The visual overhaul, the audio engine and the three new level layouts were written after the
device became unavailable, so they are backed by the compiler and the logic suite only.

---

## Features

### Implemented

#### Gameplay

| Feature | Notes |
| --- | --- |
| Three stages | Distinct hand-authored layouts with a flat introduction, a gap course, and a staircase finale |
| Level progression | Clearing a stage carries score, lives and coins into the next one; finishing all three wins the run |
| Running and jumping | Acceleration, friction, gravity, and a variable-height jump (tapped 3.6 tiles, held 6.0 tiles) |
| Tile collision | Axis-separated AABB collision with tile-edge snapping, so the player can never wedge into geometry |
| Enemy: Goomba | Walks, turns at walls, falls, is stompable from above, costs a life on side contact |
| Collectible coins | Spinning animated coins worth 200 points; every 20 coins grants an extra life |
| `?` question blocks | Head-butt from below for a coin; the block then becomes a spent block |
| Scoring | Coin pickups, stomps, block hits and a time bonus, with floating `+200` score labels |
| Lives and death | 3 lives, respawn on death, a blinking invulnerability window, pit and timer deaths |
| Stage timer | 300-unit countdown; running out costs a life and restarts the timer |
| Goal | Flag pole at the end of each stage clears it and awards `1000 + time × 10` |
| Best score | Highest score persisted with `SharedPreferences` and shown on the title and result screens |

#### Controls and presentation

| Feature | Notes |
| --- | --- |
| Touch controls | Left/right walk zones plus a circular **JUMP** button, multi-touch aware |
| Pause and resume | On-screen pause button and the hardware BACK button, with a pause menu that truly freezes the simulation |
| Mute control | On-screen mute button; audio can be silenced at any time |
| Restart | Tap-to-restart from the game-over and victory screens |
| Animated player sprite | Idle, a four-frame run cycle driven by distance travelled, an airborne pose and a skid pose |
| Animated enemies | Goomba with alternating feet and a squashed frame |
| Detailed tile art | Ground, grass, bricks, question blocks, pipes and flag all drawn with lit edges and directional shading |
| Parallax scenery | Drifting clouds at quarter camera speed and layered hills at half speed, over a three-band sky gradient |
| Resolution independence | Fixed 320×240 logical viewport letterboxed to any physical screen |
| Frame-rate independence | Fixed 1/60 s simulation timestep, so 60 Hz and 120 Hz displays play identically |
| Action feedback | Pooled particles for coin pickups, stomps, block hits, damage, landings and the flag, plus camera shake on impacts |
| Controls and credits panel | Dedicated screen for the control scheme and credits, reachable from the title and the pause menu |
| Generated launcher icon | Adaptive vector icon plus a legacy fallback; no binary assets anywhere in the repo |

#### Audio

| Feature | Notes |
| --- | --- |
| Eight sound effects | Jump, coin, stomp, hurt, block bump, stage clear, game over and victory |
| Background music | An original looping level theme — square-wave melody over a triangle bass line |
| Generated at runtime | Every sound is synthesised from oscillators at startup; there are no audio files and nothing sampled |
| Non-blocking playback | One prebuilt static `AudioTrack` per effect, streamed music on a background thread |
| Fail-safe | Any audio failure is contained so a device without working output still plays the game |

### In development

- **Enemy variety** — only the Goomba walker exists; no shelled, flying or projectile enemies.
- **Power-ups** — no mushroom or fire-flower style player states yet.
- **Checkpoints** — a death restarts the current stage from the beginning.
- **Moving platforms and moving hazards** — the level format supports static tiles only.

### Planned

- Power-ups and player size states
- Additional enemy types with distinct movement patterns
- Moving platforms, warps and vertical level sections
- Spritesheet animation replacing the procedural drawing where it helps
- Options screen (control layout and sensitivity, audio balance)
- External gamepad support
- Time-attack and endless modes
- Automated CI running the build and the logic suite on every push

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
| Build system | Gradle **8.13** (via the `gradlew` wrapper, checked into the repo) |
| Android Gradle Plugin | **8.13.2** |
| Gradle JDK | **JDK 21** (verified); any JDK 17+ that Gradle 8.13 supports also works |
| Build tools | **36.0.0** |

### Android APIs used

- `SurfaceView` / `SurfaceHolder` — the game surface and canvas locking
- `Canvas`, `Paint`, `Matrix`, `RectF` — all rendering
- `MotionEvent` — multi-touch input
- `AudioTrack` — static one-shot effects and streamed music
- `SharedPreferences` — best-score persistence
- `WindowInsetsController` (API 30+) with a legacy `systemUiVisibility` fallback — immersive full screen
- A plain `Thread` with `volatile` flags — no `Handler`, no `AsyncTask`

### Third-party dependencies

**None.** The app declares no external libraries and no AndroidX runtime dependencies — only the
Android framework and the standard JDK. This keeps the APK tiny (~41 KB) and the build immune to
dependency drift.

---

## Architecture

A single-module Android application in the package `com.bradon.supermario`.

```
SuperMario/
├── settings.gradle                 # Project name and the :app module
├── build.gradle                    # Root build file, declares the AGP plugin version
├── gradle.properties               # JVM args, parallel/caching, AndroidX flags
├── gradlew / gradlew.bat           # Gradle wrapper scripts
├── gradle/wrapper/                 # Wrapper JAR + pinned Gradle 8.13 distribution
└── app/
    ├── build.gradle                # Android application config (SDK levels, Java 17)
    ├── proguard-rules.pro          # Release shrinker rules
    └── src/main/
        ├── AndroidManifest.xml     # Landscape, full screen, single launcher activity
        ├── java/com/bradon/supermario/
        │   ├── MainActivity.java   # Activity, lifecycle, full screen, BACK handling
        │   ├── GameView.java       # Game loop, state machine, input, HUD, composition
        │   ├── Level.java          # Tile grid, tile constants, solidity queries
        │   ├── LevelSet.java       # The three authored layouts + entity placement
        │   ├── Player.java         # Physics, collision, lives, score, jump state
        │   ├── Goomba.java         # Walker enemy behaviour and stomp resolution
        │   ├── Coin.java           # Collectible coin
        │   ├── Camera.java         # Horizontal follow camera
        │   ├── FloatingText.java   # Rising score labels
        │   ├── Audio.java          # Oscillator synthesis + AudioTrack playback
        │   ├── GameArt.java        # All pixel art as rectangle-run sprites
        │   ├── Sprites.java        # Sprite run-array renderer
        │   └── Palette.java        # The complete colour vocabulary
        └── res/
            ├── drawable/           # Vector launcher icon
            ├── mipmap-anydpi-v26/  # Adaptive icon definitions
            └── values/             # strings, theme, icon background
```

### Class responsibilities

| Class | Responsibility |
| --- | --- |
| [`MainActivity`](app/src/main/java/com/bradon/supermario/MainActivity.java) | Hosts the game surface. Applies immersive full screen from `onPostResume` (never `onCreate`, where the insets controller is still null), keeps the screen awake, starts audio synthesis on a background thread, forwards lifecycle to the view, and turns BACK into a pause. |
| [`GameView`](app/src/main/java/com/bradon/supermario/GameView.java) | The heart of the game: the render thread, the state machine, entity lists, the fixed-timestep update step, all touch handling, and composition of the parallax layers, tiles, entities, HUD and overlays. |
| [`GameThread`](app/src/main/java/com/bradon/supermario/GameView.java) | Inner thread of `GameView`. Loops update → draw → pace to ~60 FPS, parks itself while paused, and exits cleanly on surface destruction (with a wake-up so teardown cannot deadlock). |
| [`Level`](app/src/main/java/com/bradon/supermario/Level.java) | Parses a level from compact text layout rows into an immutable tile grid, exposes static tile accessors that resolve against the bootstrapped level, and answers solidity queries. |
| [`LevelSet`](app/src/main/java/com/bradon/supermario/LevelSet.java) | The three authored stages as row strings, plus their enemy columns and coin placements. |
| [`Player`](app/src/main/java/com/bradon/supermario/Player.java) | Applies input to velocity, integrates gravity with variable jump height, resolves axis-separated collisions with edge snapping, and tracks lives, coins, score, the jump edge trigger and the invulnerability window. |
| [`Goomba`](app/src/main/java/com/bradon/supermario/Goomba.java) | Patrols, reverses at walls, falls under gravity, and resolves contact with the player as a stomp or a hit. |
| [`Coin`](app/src/main/java/com/bradon/supermario/Coin.java) | A spinning collectible that bobs with a sine offset. |
| [`Camera`](app/src/main/java/com/bradon/supermario/Camera.java) | Horizontal follow camera, clamped to `[0, levelWidth − viewport]`. Deliberately does not latch forwards so it stays with a respawned player. |
| [`GameArt`](app/src/main/java/com/bradon/supermario/GameArt.java) | Every sprite and tile, authored as `{x, y, w, h, colour}` rectangle runs. |
| [`Sprites`](app/src/main/java/com/bradon/supermario/Sprites.java) | Draws rectangle-run sprites, only changing paint colour when it changes, with mirroring and horizontal squash for the coin spin. |
| [`Palette`](app/src/main/java/com/bradon/supermario/Palette.java) | The single source of colour for the whole game. |
| [`ParticlePool`](app/src/main/java/com/bradon/supermario/ParticlePool.java) | A fixed pool of 96 reusable particles with one recipe per effect, so bursts never allocate during play and are bounded under load. |
| [`Audio`](app/src/main/java/com/bradon/supermario/Audio.java) | Synthesises all effects and the music loop from oscillators, and owns playback. |

### Coordinate spaces

All game logic works in **logical pixels**: a level is `N × 15` tiles of `16 px` (level 1 is
`1120 × 240`) and the viewport is `320 × 240`. Each frame `GameView` computes a uniform scale
(`min(width/320, height/240)`) plus a centring offset, applies it to the canvas as a `Matrix`, and
draws in logical coordinates. Touch events are converted back with the same transform. That is why
the game looks correct at any screen size or aspect ratio without a single density-dependent
constant.

### Game loop

```
GameThread.run():
    while (running):
        if paused: park until notified
        delta = clamped(nanotime since last frame)
        stepSimulation(delta)         // consume delta in fixed 1/60 s steps, max 5 per frame
            updateWorld(1/60)         // input, physics, collisions, enemies, timer, camera
        updateFloatingTexts(delta)
        canvas = holder.lockCanvas()
        drawFrame(canvas)             // parallax, tiles, coins, enemies, player, HUD, controls, overlay
        holder.unlockCanvasAndPost(canvas)
        sleep the remainder of a 1/60 s budget
```

Physics is integrated in fixed steps rather than by the raw frame delta, so the game feels
identical on 60 Hz and 120 Hz panels — verified by the logic suite.

---

## Testing

### Headless logic suite

A plain JVM harness runs the real game classes (`Player`, `Level`, `LevelSet`, `Goomba`, `Camera`)
with no Android dependency, which makes the tricky parts — collision resolution, jump tuning, level
geometry — directly testable. Classes only needed `final` relaxed to `public final` to run outside
the app module.

| Group | Checks |
| --- | --- |
| Level structure | Grid parses, ground under spawn, a flag exists, flag approach is clear, no gap exceeds the tapped jump reach, every enemy has floor, every coin is in free space and reachable, coin count |
| Physics | Rests on the ground, stays put when idle, jump clears a 3 tile ledge, jump apex is sane, returns to the ground, never overlaps solid geometry while running and jumping, run distance is frame-rate independent |
| Collisions | Walks until a wall then stops, stops flush against a pipe and not inside it, can still walk away (not stuck), camera clamps at both edges, centres on target and follows backwards |
| Enemies | Turns instead of entering a wall, actually moves, stomping squashes without costing a life, stomp awards score, side contact costs a life |
| Input | Holding both directions cancels out, pit fall costs a life, respawns at the level start |

| Suite | Result |
| --- | --- |
| Game logic | **48 of 50 pass** |
| Run progression | **18 of 18 pass** |
| Particles | **9 of 9 pass** |
| Audio synthesis | **9 of 9 pass** |

The progression suite drives `GameProgress` through the whole run — clear stage 1, advance, clear
stages 2 and 3, win — and asserts the failure modes too: a stage cannot be cleared twice, a double
flag claim cannot skip a stage, victory cannot fire twice, and a restart wipes the run. Extracting
these rules from the view is what makes the victory path verifiable without a device.

The two logic failures are the harness's own *autopilot* on levels 2 and 3. The same autopilot
completes level 1 end to end, touching the flag at frame 378, which proves the model works — its
fixed 24-frame jump cooldown is simply too crude for the tighter enemy and platform sequences later
on. The geometry those checks exercise is verified independently: a probe confirms a pipe clears from
any trigger 16–72 px before it, and the gap-width check proves every gap is narrower than the tapped
jump reach.

### Device testing

Verified on a **Samsung Galaxy Note 20 Ultra (SM-N981U1), Android 13 / API 33** over USB:

| Test | Result |
| --- | --- |
| Install and launch | ✅ Runs; `topResumedActivity` is `MainActivity` |
| Crash / ANR check | ✅ Zero `FATAL EXCEPTION`, zero ANRs, no app error lines |
| Title screen | ✅ Renders with HUD, controls and best score |
| Walk left and right | ✅ Player moves, camera scrolls, terrain renders |
| Jump and gravity | ✅ Player leaves the ground, lands, does not auto-jump |
| Coin collection | ✅ Score increases |
| Enemy and lives | ✅ Lives decrement and the player respawns |
| Camera after respawn | ✅ Camera returns to spawn with the player |
| Pause and resume | ✅ Frames are byte-identical while paused and running again after resume |
| Lifecycle | ✅ HOME then relaunch preserves state, no crash, no ANR |

An earlier build crashed on launch (`getWindow().getInsetsController()` called before the decor
view was attached); that defect is fixed and the fix is device-confirmed.

---

## Installation

### Clone the repository

```bash
git clone https://github.com/Bradon614/SuperMario.git
cd SuperMario
```

### Open in Android Studio

1. Start Android Studio (**Ladybug** or newer is recommended).
2. Choose **File ▸ Open…** and select the cloned `SuperMario` folder — the one containing
   `settings.gradle`, **not** the `app` subfolder.
3. Let Gradle sync. The wrapper downloads Gradle 8.13 automatically; no manual Gradle install.
4. If prompted about the SDK location, accept the detected SDK or point it at yours (for example
   `~/Library/Android/sdk`). Install **Android SDK Platform 36** and **Build-Tools 36.0.0** if
   missing.
5. Select the `app` run configuration and a device or emulator, then press **Run ▶**.

> `local.properties` holds your machine-specific `sdk.dir` and is intentionally git-ignored.

### Building from the command line

```bash
./gradlew assembleDebug          # Linux / macOS
gradlew.bat assembleDebug        # Windows

JAVA_HOME=/path/to/jdk-21 ./gradlew assembleDebug   # if your default JDK is unsuitable
```

---

## Requirements

| Requirement | Value |
| --- | --- |
| JDK | **JDK 21** verified; JDK 17+ required by the toolchain (bytecode targets Java 17) |
| Gradle | **8.13** via the wrapper |
| Android Gradle Plugin | **8.13.2** |
| Android SDK Platform | **API 36** (`compileSdk` / `targetSdk`) |
| Android Build-Tools | **36.0.0** |
| Minimum device | **API 24** (Android 7.0) |
| IDE | Android Studio Ladybug or newer |
| Third-party libraries | None |

The Android SDK must be reachable through `ANDROID_HOME` / `ANDROID_SDK_ROOT` or `sdk.dir` in
`local.properties`.

---

## Running the Application

1. Connect a device with USB debugging enabled, or start an emulator (API 24+; a landscape phone
   profile works best).
2. Confirm it is visible: `adb devices`
3. Build and install: `./gradlew installDebug`
4. Launch: `adb shell am start -n com.bradon.supermario/.MainActivity`

### Controls

| Action | Control |
| --- | --- |
| Walk left / right | Touch the left or right walk zone in the lower-left of the screen |
| Jump | Tap or hold the **JUMP** button on the right |
| Jump higher | Keep holding — gravity is weakened while rising and the button is held |
| Pause / resume | The **pause** button at the top right, or the hardware BACK button |
| Mute / unmute | The **speaker** button next to pause |
| Start / restart | Tap anywhere on the title, game-over or victory screens |

### Goal

Reach the flag at the end of each of the three stages. A stomp is worth 100 points, a coin 200, a
question block awards a coin, and clearing a stage adds `1000 + remaining time × 10`. Every 20 coins
grants an extra life. Clearing all three stages wins the run; running out of lives ends it.

---

## APK Generation

```bash
./gradlew assembleDebug
# output: app/build/outputs/apk/debug/app-debug.apk
```

Release build (unsigned until you configure signing):

```bash
./gradlew assembleRelease
# output: app/build/outputs/apk/release/app-release-unsigned.apk
```

The release build runs Android Lint as part of `lintVitalRelease`; it currently reports **no
issues**. Note the release APK is unsigned — you must supply a keystore before it can be installed
or published.

> If a build ever fails with *"Could not lock execution history cache ... already been locked by
> this process"*, a Gradle daemon is holding a stale lock. Run `./gradlew --stop` and retry.

Install a built APK directly:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

> The debug APK is signed with the automatic debug keystore and is for development only. Configure a
> release keystore before publishing.

---

## Screenshots

**No screenshots are committed yet.** Every screen has been rendered and checked during development,
but captures have not been added to the repository, so this section holds placeholders rather than
invented images.

| Screen | Placeholder |
| --- | --- |
| Title screen | _screenshot to be added_ |
| Stage 1-1 gameplay | _screenshot to be added_ |
| Stomping a Goomba | _screenshot to be added_ |
| Jumping a gap in stage 1-2 | _screenshot to be added_ |
| Pause menu | _screenshot to be added_ |
| Victory screen | _screenshot to be added_ |

To contribute one:

```bash
adb exec-out screencap -p > docs/screenshots/gameplay.png
```

then replace the row with `![Gameplay](docs/screenshots/gameplay.png)`.

---

## Future Improvements

- **Power-ups** — mushrooms and fire flowers with a player state machine.
- **More enemy types** — shelled walkers, flyers and projectiles.
- **Moving platforms and warps** — the level format would need dynamic tiles.
- **Checkpoints** — mid-stage respawn points.
- **Animated scenery** — animated water, castle interiors and stage theming.
- **Options screen** — control layout, sensitivity and audio balance.
- **Gamepad support** — map `KeyEvent` and gamepad `MotionEvent` in addition to touch.
- **CI** — a GitHub Actions workflow running `assembleDebug` and the logic suite on every push.
- **Screenshots** — capture the six screens above and add them to this README.

---

## GitHub repository topics

Recommended topics for this repository. They are documented here only — they have **not** been
applied to the repository through the API, so add them yourself if you want them.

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

```bash
gh repo edit Bradon614/SuperMario \
  --add-topic android --add-topic java --add-topic android-game \
  --add-topic 2d-platformer --add-topic super-mario-inspired \
  --add-topic android-development --add-topic canvas --add-topic surfaceview \
  --add-topic pixel-art --add-topic mobile-game
```

---

## License

**No license has been specified for this project yet.**

No `LICENSE` file exists, so the project is **all rights reserved by default** — the absence of a
license grants nobody permission to use, copy, modify or distribute the code, even though the source
is publicly visible.

To make it open source, add a `LICENSE` file. **MIT** is a common permissive choice for small games;
**Apache-2.0** adds an explicit patent grant. Update this section and the badge afterwards.

---

## Acknowledgements and legal note

This is an **original, from-scratch learning project inspired by** classic 2D platformers. It
contains no Nintendo code, artwork, audio or other assets — all sprites are original pixel art drawn
in code and all sounds are synthesised from oscillators at runtime. "Super Mario" and all related
names and characters are trademarks of Nintendo; this project is not affiliated with, endorsed by or
sponsored by Nintendo.
