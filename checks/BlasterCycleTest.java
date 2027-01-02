package com.igorsusq.galacticlightsabers.entity;
public final class BlasterCycleTest {
    public static void main(String[] args){
        var gun=new BlasterCycle();
        for(int i=1;i<=46;i++){
            assert gun.ready()&&!gun.reloading();
            gun.fired();
            boolean last=i%15==0;
            int ticks=last?36:i%3==0?28:6;
            for(int t=0;t<ticks;t++){
                assert !gun.ready()&&gun.reloading()==last;
                gun.tick();
            }
            assert gun.ready()&&!gun.reloading();
            if(last)for(int lost=0;lost<50;lost++)gun.tick();
        }
        System.out.println("Blaster: 46 shots, 3 complete reloads, reacquisition OK");
    }
}
