package com.igorsusq.galacticlightsabers.client;
import static com.igorsusq.galacticlightsabers.client.BladeFxMath.Point;
public final class TrailHistoryTest {
    static TrailHistory.Sample sample(double t,double x,double angle){
        var root=new Point(x,0,0);
        return new TrailHistory.Sample(root,root.add(new Point(Math.sin(angle),Math.cos(angle),0)),t);
    }
    public static void main(String[] args){
        for(TrailStyle style:TrailStyle.values()){
            TrailHistory h=new TrailHistory();
            assert h.update(style,sample(0,0,0),false).isEmpty();
            assert h.update(style,sample(.5,.2,0),false).isEmpty(); // movement without swing
            assert h.update(style,sample(1,.2,.9),false).isEmpty()==(style==TrailStyle.OFF);
            assert h.update(style,sample(1.5,20,1),false).isEmpty(); // teleport
            assert h.update(style,sample(20,20,0),false).isEmpty(); // frame gap
            assert h.update(style.next(),sample(20.3,20,1),false).isEmpty(); // changing mode
        }
        assert TrailStyle.RAZOR.life<TrailStyle.CLASSIC.life;
        assert TrailStyle.CINEMATIC.life>TrailStyle.CLASSIC.life;
        assert TrailStyle.OFF.alpha(0,1)==0;
        System.out.println("Trail styles, movement, swing, teleport, stale frame and switching checks passed");
    }
}
