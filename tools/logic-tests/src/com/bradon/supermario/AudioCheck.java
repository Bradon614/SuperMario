package com.bradon.supermario;
import java.lang.reflect.*;
public class AudioCheck {
    static int pass, fail;
    static void check(String n, boolean ok, String d){ if(ok){pass++;System.out.println("  PASS  "+n);} else {fail++;System.out.println("  FAIL  "+n+" -> "+d);} }
    public static void main(String[] a) throws Exception {
        AudioSynth s = new AudioSynth();
        Method sweep = AudioSynth.class.getDeclaredMethod("sweep", double.class,double.class,double.class,Class.forName("com.bradon.supermario.AudioSynth$Wave"),double.class,double.class,double.class);
        sweep.setAccessible(true);
        Class<?> wave = Class.forName("com.bradon.supermario.AudioSynth$Wave");
        Object SQUARE = Enum.valueOf((Class<Enum>)wave, "SQUARE");
        Object TRI = Enum.valueOf((Class<Enum>)wave, "TRIANGLE");

        short[] jump = (short[]) sweep.invoke(s, 0.16, 420.0, 980.0, SQUARE, 0.55, 0.01, 0.05);
        check("jump effect has expected length", jump.length == (int)(0.16*22050), "len="+jump.length);
        check("jump effect is audibly non-silent", peak(jump) > 3000, "peak="+peak(jump));
        check("jump effect does not clip", peak(jump) <= 32767, "peak="+peak(jump));
        short[] hurt = (short[]) sweep.invoke(s, 0.55, 720.0, 150.0, SQUARE, 0.5, 0.01, 0.25);
        check("hurt effect has expected length", hurt.length == (int)(0.55*22050), "len="+hurt.length);

        Method seq = AudioSynth.class.getDeclaredMethod("sequence", double[][].class, wave, double.class);
        seq.setAccessible(true);
        short[] coin = (short[]) seq.invoke(s, new double[][]{{987.77,0.055},{1046.50,0.11}}, SQUARE, 0.5);
        check("coin effect is non-silent", peak(coin) > 3000, "peak="+peak(coin));

        short[] music = s.renderMusic();
        double secs = music.length / 16000.0;
        check("music loop is a sensible length", secs > 4 && secs < 30, secs+"s");
        check("music is non-silent", peak(music) > 2000, "peak="+peak(music));
        check("music does not clip", peak(music) <= 32767, "peak="+peak(music));
        check("music starts and ends near silence (no click at the loop point)",
                Math.abs(music[0]) < 2000 && Math.abs(music[music.length-1]) < 2000,
                "first="+music[0]+" last="+music[music.length-1]);
        System.out.println("\npassed="+pass+" failed="+fail);
        if (fail>0) throw new IllegalStateException("audio checks failed");
        System.out.println("AUDIO SYNTHESIS CHECKS PASSED");
    }
    static int peak(short[] x){ int p=0; for(short v:x) p=Math.max(p,Math.abs(v)); return p; }
}
