package com.igorsusq.galacticlightsabers.client;

/** Deterministic cinematic motion, with bounded energy per cast. */
final class LightningStyle {
    static final int COLOR=0x3c80ff;
    static double hash(long seed,int index,long time){
        long x=seed+0x9E3779B97F4A7C15L*(index+1L)+0xBF58476D1CE4E5B9L*time;
        x=(x^(x>>>30))*0xBF58476D1CE4E5B9L;
        x=(x^(x>>>27))*0x94D049BB133111EBL; x^=x>>>31;
        return ((x>>>11)*0x1.0p-53)*2-1;
    }
    static double noise(long seed,int index,double time){
        long frame=(long)Math.floor(time);double f=time-frame;f=f*f*(3-2*f);
        return hash(seed,index,frame)*(1-f)+hash(seed,index,frame+1)*f;
    }
    static double spatial(long seed,double position,double time){
        int i=(int)Math.floor(position);double f=position-i;f=f*f*(3-2*f);
        return noise(seed,i,time)*(1-f)+noise(seed,i+1,time)*f;
    }
    static double budget(int streams){return 1/Math.sqrt(Math.max(1,streams));}
    static double pulse(long seed,double t,double time){
        double wave=.5+.5*Math.sin(t*21-time*4.8+seed%17);
        return .72+.40*wave+.15*noise(seed,77,time*1.7);
    }
    static int light(int streams,double charge){
        return Math.max(0,Math.min(8,(int)Math.round((5+3*budget(streams))*Math.max(0,Math.min(1,charge)))));
    }
    static int samples(double distance){return Math.max(1,Math.min(26,(int)Math.ceil(distance/.52)));}
}
