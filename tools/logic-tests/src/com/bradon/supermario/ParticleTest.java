package com.bradon.supermario;

/** Verifies the particle pool's life cycle and bounds without any rendering. */
public class ParticleTest {
    private static int pass, fail;
    static void check(String n, boolean ok, String d) {
        if (ok) { pass++; System.out.println("  PASS  " + n); }
        else { fail++; System.out.println("  FAIL  " + n + " -> " + d); }
    }
    public static void main(String[] a) {
        System.out.println("=== particles ===");
        ParticlePool pool = new ParticlePool();

        check("pool starts empty", count(pool) == 0, "count=" + count(pool));
        pool.coinBurst(100f, 100f);
        check("coin burst emits particles", count(pool) > 0, "count=" + count(pool));
        int afterCoin = count(pool);
        pool.stompBurst(200f, 200f);
        int afterStomp = count(pool);
        check("stomp burst adds more", afterStomp > afterCoin, afterStomp + " vs " + afterCoin);

        // Everything must expire on its own.
        for (int i = 0; i < 300; i++) pool.update(1f / 60f);
        check("all particles expire", count(pool) == 0, "count=" + count(pool));

        // A heavy burst must not grow the pool or throw.
        for (int i = 0; i < 50; i++) pool.victoryBurst(100f, 100f);
        int peak = count(pool);
        check("pool is bounded under a heavy burst", peak <= 96, "peak=" + peak);
        check("heavy burst still emits", peak > 0, "peak=" + peak);
        for (int i = 0; i < 300; i++) pool.update(1f / 60f);
        check("heavy burst drains", count(pool) == 0, "count=" + count(pool));

        // clear() must empty immediately (used on level change).
        pool.hurtBurst(1f, 1f);
        pool.blockBurst(1f, 1f);
        pool.clear();
        check("clear() empties the pool", count(pool) == 0, "count=" + count(pool));

        // A very large delta must not leave anything alive.
        pool.landDust(1f, 1f);
        pool.update(100f);
        check("a huge delta retires particles", count(pool) == 0, "count=" + count(pool));

        System.out.println("\npassed=" + pass + " failed=" + fail);
        if (fail > 0) throw new IllegalStateException("particle checks failed");
        System.out.println("PARTICLE CHECKS PASSED");
    }
    static int count(ParticlePool pool) {
        return pool.liveCount();
    }
}
