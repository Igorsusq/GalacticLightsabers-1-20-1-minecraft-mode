package com.igorsusq.galacticlightsabers.combat;

/** One accepted input, one contact tick, then recovery. No buffered clicks. */
public final class StrikeClock {
    private long contact = -1, ready, previous = -100;
    private int cut;
    private CombatForm last;
    public int begin(long now, CombatForm form) {
        if (now < ready) return 0;
        cut = last != form || now-previous>24 ? 1 : cut%CombatForm.CUTS+1;
        last=form;
        previous=now;
        contact=now+form.impact(cut);
        ready=now+form.duration(cut);
        return cut;
    }
    public boolean busy(long now) { return now<ready; }
    public boolean consume(long now) {
        if (contact<0 || now<contact) return false;
        contact=-1;
        return true;
    }
    public void cancel() { contact=-1; last=null; }
}
