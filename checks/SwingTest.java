package com.igorsusq.galacticlightsabers.item;

public class SwingTest {
    public static void main(String[] args) {
        SwingSoundLimiter<Object> limiter = new SwingSoundLimiter<>();
        Object a = new Object(), b = new Object();
        assert limiter.allow(a, 100);
        assert !limiter.allow(a, 100);
        assert limiter.allow(b, 100);
        for (long tick = 101; tick < 116; tick++) assert !limiter.allow(a, tick);
        assert limiter.allow(a, 116);
        assert limiter.allow(b, 117);
        assert limiter.allow(a, 0);
        int sounds = 1;
        for (long tick = 1; tick < 100; tick++) if (limiter.allow(a, tick)) sounds++;
        assert sounds == 7;
        System.out.println("Per-player cooldown OK, 7 starts in 100 ticks under continuous input.");
    }
}
