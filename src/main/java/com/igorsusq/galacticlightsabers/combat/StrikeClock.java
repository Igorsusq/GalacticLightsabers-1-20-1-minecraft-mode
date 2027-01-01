package com.igorsusq.galacticlightsabers.combat;

/** One accepted input, one contact tick, then recovery. No buffered clicks. */
public final class StrikeClock {
    private long contact = -1, ready, previous = -100;
    private int cut, opener;
    private long counterUntil = -1;
    public void parry(long now) { counterUntil=now+20; }
    private CombatForm last;
    public int begin(long now, CombatForm form) {
        if (now < ready) return 0;
        if (form!=last) opener=0;
        if (now<counterUntil) {
            cut=CombatForm.riposte(cut);
        } else if (form!=last || now-previous>24) {
            // Different entrances even when the player spaces out single attacks.
            cut=1+opener;
            opener=(opener+3)%CombatForm.CUTS;
        } else cut=cut%CombatForm.CUTS+1;
        counterUntil=-1;
        last=form;
        previous=now;
        contact=now+form.impact(cut);
        ready=now+form.duration(cut);
        return cut;
    }
    /** One standard overhead contact clock, selected only by the server's aerial gate. */
    public int beginAerial(long now){
        if(now<ready)return 0;
        return ataru(now,3);
    }
    public int beginLanding(long now){
        if(now<ready)return 0;
        return ataru(now,7);
    }
    private int ataru(long now,int move){
        last=CombatForm.ATARU;cut=move;opener=0;counterUntil=-1;previous=now;
        contact=now+last.impact(cut);ready=now+last.duration(cut);
        return cut;
    }
    public boolean bladeContact(long now){return last!=null&&now>=previous&&DuelChoreography.bladeContact(last,cut,(int)(now-previous));}
    public boolean busy(long now) { return now<ready; }
    public boolean consume(long now) {
        if (contact<0 || now<contact) return false;
        contact=-1;
        return true;
    }
    public void cancel() { contact=-1; last=null; counterUntil=-1; }
}
