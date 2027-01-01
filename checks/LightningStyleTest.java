package com.igorsusq.galacticlightsabers.client;
public final class LightningStyleTest {
    public static void main(String[] args){
        assert LightningStyle.budget(1)==1;
        for(int i=1;i<=8;i++){
            assert LightningStyle.budget(i+1)<LightningStyle.budget(i);
            assert LightningStyle.light(i,1)<=8;
            assert LightningStyle.light(i,0)==0;
            assert LightningStyle.light(i+1,1)<=LightningStyle.light(i,1);
        }
        assert LightningStyle.samples(0)==1;
        assert LightningStyle.samples(12)>=23;
        assert LightningStyle.samples(100)==26;
        for(int i=0;i<1000;i++){
            double pulse=LightningStyle.pulse(42,i/1000.,i*.17);
            assert pulse>=.56&&pulse<=1.28;
        }
        assert Math.abs(LightningStyle.noise(42,4,1.999999)-LightningStyle.noise(42,4,2.000001))<.00001;
        System.out.println("Lightning brightness, motion and sample limits passed");
    }
}
