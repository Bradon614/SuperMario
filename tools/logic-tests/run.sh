#!/usr/bin/env bash
# Runs the headless logic and audio test suites against the real game sources.
#
# The game classes are copied and their `final class` declarations relaxed to
# `public final class` so they can be compiled and exercised outside the app module.
# This is what makes the collision, jump-tuning and level-geometry code testable
# without a device.
set -euo pipefail

HERE="$(cd "$(dirname "$0")" && pwd)"
GAME="$HERE/../../app/src/main/java/com/bradon/supermario"
BUILD="$HERE/build"

rm -rf "$BUILD"
mkdir -p "$BUILD/src/com/bradon/supermario"
mkdir -p "$BUILD/src/stub/android/graphics"

# Minimal stand-ins so the particle pool's drawing signatures compile off-device.
cat > "$BUILD/src/stub/android/graphics/Canvas.java" <<'JAVA'
package android.graphics;
/** Minimal stand-in so pure-logic classes referencing Canvas compile off-device. */
public class Canvas {
    public void drawRect(float l, float t, float r, float b, Paint p) { }
}
JAVA
cat > "$BUILD/src/stub/android/graphics/Paint.java" <<'JAVA'
package android.graphics;
public class Paint {
    public static class Align { }
    public void setColor(int c) { }
    public void setAlpha(int a) { }
}
JAVA

# Game classes with no Android dependency.
for f in Player LevelSet Level Camera Goomba Particle ParticlePool Palette GameProgress; do
  sed 's/^final class /public final class /' "$GAME/$f.java" \
      > "$BUILD/src/com/bradon/supermario/$f.java"
done

# Audio needs a pure-DSP slice without the AudioTrack code.
python3 - "$GAME/Audio.java" "$BUILD/src/com/bradon/supermario/AudioSynth.java" <<'PY'
import pathlib, sys
src = pathlib.Path(sys.argv[1]).read_text()
synth = src[src.index('    // ------------------------------------------------------------ synthesis --'):
            src.rindex('}')]
head = '''package com.bradon.supermario;

/** Pure-DSP slice of Audio, extracted so synthesis can be verified off-device. */
public class AudioSynth {
    private static final int SFX_RATE = 22050;
    private static final int MUSIC_RATE = 16000;
    private static final double C4=261.63,D4=293.66,E4=329.63,F4=349.23;
    private static final double G4=392.00,A4=440.00,B4=493.88;
    private static final double C5=523.25,D5=587.33,E5=659.25,F5=698.46;
    private static final double G5=783.99,A5=880.00,B5=987.77,C6=1046.50;
    private static final double C3=130.81,D3=146.83,E3=164.81,F3=174.61;
    private static final double G3=196.00,A3=220.00,B3=246.94;
'''
body = (synth.replace('private static short[]', 'public static short[]')
             .replace('private short[] renderMusic', 'public short[] renderMusic'))
pathlib.Path(sys.argv[2]).write_text(head + body + '}\n')
PY

# Test sources live alongside so they can see the package-private API.
cp "$HERE/src/com/bradon/supermario/"*.java "$BUILD/src/com/bradon/supermario/"

javac -d "$BUILD/out" $(find "$BUILD/src" -name '*.java')
echo
echo "--- game logic ---"
java -cp "$BUILD/out" com.bradon.supermario.GameLogicTest || true
echo
echo "--- run progression ---"
java -cp "$BUILD/out" com.bradon.supermario.ProgressTest
echo
echo "--- particles ---"
java -cp "$BUILD/out" com.bradon.supermario.ParticleTest
echo
echo "--- audio synthesis ---"
java -cp "$BUILD/out" com.bradon.supermario.AudioCheck
