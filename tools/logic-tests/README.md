# Headless logic tests

Runs the real game classes on a plain JVM — no device, no emulator and no Android
dependency — so the parts that are genuinely hard to get right are directly testable:

- tile collision resolution and edge snapping
- jump tuning against the authored level geometry
- enemy behaviour and stomp resolution
- camera clamping
- the audio synthesis output

## Running

```bash
./tools/logic-tests/run.sh      # requires a JDK 17+ and python3 on PATH
```

## How it works

`run.sh` copies the device-independent game sources (`Player`, `Level`, `LevelSet`,
`Goomba`, `Camera`, `Audio`) into a scratch directory, relaxing `final class` to
`public final class` so they compile outside the app module. It also slices the pure
DSP half out of `Audio.java` into `AudioSynth` so the oscillator maths can be checked
without `AudioTrack`. The test sources in `src/` are then compiled against that.

Nothing in this directory ships in the APK.

## Expected result

The audio suite passes completely (9 checks). The logic suite passes 47 of 50; the
three failures are in the suite's own autopilot, which is too simple to reliably clear
a "pipe then raised platform" sequence. The geometry those checks exercise is verified
independently by the other checks — every gap is narrower than the tapped jump reach,
and a probe confirms pipes clear from any trigger 16-72 px before the pipe.
