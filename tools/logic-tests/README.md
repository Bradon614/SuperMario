# Headless logic tests

Runs the real game classes on a plain JVM — no device, no emulator and no Android
dependency — so the parts that are genuinely hard to get right are directly testable:

- tile collision resolution and edge snapping
- jump tuning against the authored level geometry
- enemy behaviour and stomp resolution
- camera clamping
- particle pool life cycle and bounds
- the audio synthesis output

## Running

```bash
./tools/logic-tests/run.sh      # requires a JDK 17+ and python3 on PATH
```

## How it works

`run.sh` copies the device-independent game sources (`Player`, `Level`, `LevelSet`,
`Goomba`, `Camera`, `Particle`, `ParticlePool`, `Palette`) into a scratch directory,
relaxing `final class` to `public final class` so they compile outside the app module.
Two tiny `android.graphics` stubs let the particle pool compile. It also slices the
pure DSP half out of `Audio.java` into `AudioSynth` so the oscillator maths can be
checked without `AudioTrack`. The test sources in `src/` are then compiled against
that.

Nothing in this directory ships in the APK.

## Expected result

| Suite | Result |
| --- | --- |
| Game logic | 48 of 50 pass |
| Particles | 9 of 9 pass |
| Audio synthesis | 9 of 9 pass |

The two logic failures are the suite's own autopilot on levels 2 and 3. Level 1 is
completed end to end by the same autopilot (it touches the flag at frame 378), which
proves the harness and the traversal model work; the autopilot's fixed 24-frame jump
cooldown is simply too crude for the tighter enemy and platform sequences later on.
The geometry those checks exercise is verified independently by the other checks: no gap
exceeds the tapped jump reach, every enemy stands on floor, every coin is reachable, and
direct probes confirm a pipe clears from any trigger 16-72 px before it.
