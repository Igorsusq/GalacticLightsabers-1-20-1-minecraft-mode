package com.igorsusq.galacticlightsabers.client;

public class HeatTest {
    public static void main(String[] args){
        assert HeatMath.LIFE==20*120;
        var start=HeatMath.at(0);assert start.light()==4&&start.alpha()==245;
        for(int i=1;i<=HeatMath.LIFE;i++){
            var a=HeatMath.at(i-1);var b=HeatMath.at(i);
            assert b.radius()<=a.radius()&&b.alpha()<=a.alpha()&&b.light()<=a.light();
            assert ((b.rgb()>>8)&255)<=((a.rgb()>>8)&255);
        }
        var end=HeatMath.at(2400);assert end.radius()==0&&end.alpha()==0&&end.light()==0;
        for(double d=0;d<3;d+=.01)assert HeatMath.steps(d,.065,25)<=25;
        System.out.println("Heat: 120-second independent lifetime, decreasing radius, color and emission OK");
    }
}
