package com.igorsusq.galacticlightsabers.client;

public class ComboTest {
    public static void main(String[] args) {
        var p=new CombatPose();
        assert p.clip()==0;
        for(int i=0;i<12;i++) {
            int move=i%12+1;
            p.tick(false,0);
            assert p.clip()==move && p.started();
            for(int t=1;t<13;t++) {
                p.tick(false,t<6?t:-1);
                assert !p.started();
                assert p.clip()==(t<CombatPose.duration(move)?move:0);
                assert p.progress(.5F)>0 && p.progress(.5F)<=1;
            }
        }
        p.tick(false,0); assert p.clip()==1;
        p.tick(true,1); assert p.clip()==13 && p.guard(1)==.5F;
        p.tick(true,-1); assert p.clip()==13 && p.guard(1)==1;
        p.tick(false,-1);p.tick(false,-1);assert p.guard(1)==0;
        p.tick(false,0);assert p.clip()==1;
        for(int i=0;i<24;i++)p.tick(false,-1);
        p.tick(false,0);assert p.clip()==1;
        p.tick(false,1);p.tick(false,2);p.tick(false,0);assert p.clip()==1 && !p.started();
        var synced=new CombatPose();
        synced.tick(false,-1,true,3);
        synced.synchronizeStrikeAge(3);assert synced.clip()==3 && !synced.started();
        float phase=synced.progress(0);synced.synchronizeStrikeAge(1);assert synced.progress(0)==phase;
        synced.synchronizeStrikeAge(100);assert synced.clip()==0;
        System.out.println("Combo order, recovery, timeout and guard reset OK");
    }
}

