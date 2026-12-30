package com.igorsusq.galacticlightsabers.client;

public class MotionTest {
    public static void main(String[] args) {
        var r = new TurnResponse();
        assert r.sample(179, 0, false) == 0;
        assert r.sample(-179, 0, false) == 0;
        for (int i=1;i<=30;i++) assert r.sample(-179+5*i, 0, false)==0;
        float start = r.sample(-29, 7, false);
        assert start > 0 && start < .15;
        assert r.sample(-29, 12, false) > 0;
        float fast = r.sample(-29, 45, false);
        assert fast > start && fast <= 1;
        for (int i=0;i<6;i++) r.sample(-29, 45, false);
        assert r.sample(-29, 45, false) == 0;
        for (int i=1;i<=6;i++) assert r.sample(-29+30*i, 45, true)==0;
        assert r.sample(151, 45, false) == 0;
        r.reset();
        assert r.sample(-80, -70, false) == 0;
        System.out.println("Quiet aim, yaw wrap, fast turns, attack suppression, fade and reset OK.");
    }
}
