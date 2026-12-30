package com.igorsusq.galacticlightsabers.combat;

public final class TelekinesisTest {
    public static void main(String[] args){
        assert TelekinesisRules.MAX_BLOCKS==7;
        assert TelekinesisRules.damage(0)==0;
        assert TelekinesisRules.damage(7)==11;
        assert TelekinesisRules.damage(100)==11;
        for(int i=0;i<TelekinesisRules.MAX_BLOCKS;i++){
            double last=0;
            for(double age=-1;age<22;age+=.1){
                double p=TelekinesisRules.gather(age,i);
                assert p>=0&&p<=1&&p>=last;
                last=p;
            }
            assert last==1;
            double x=TelekinesisRules.offset(i,0),y=TelekinesisRules.offset(i,1),z=TelekinesisRules.offset(i,2);
            assert Math.sqrt(x*x+y*y+z*z)+.63*Math.sqrt(3)/2<TelekinesisRules.RADIUS+.02;
        }
        for(double speed=0;speed<3;speed+=.01)
            assert speed/TelekinesisRules.steps(speed)<=.270000001;
        System.out.println("Telekinesis: bounded cluster, damage, gather and swept collision steps OK");
    }
}
