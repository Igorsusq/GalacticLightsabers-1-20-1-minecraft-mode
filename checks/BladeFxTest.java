package com.igorsusq.galacticlightsabers.client;

import static com.igorsusq.galacticlightsabers.client.BladeFxMath.*;
public final class BladeFxTest {
    private static Point p(double x,double y,double z){return new Point(x,y,z);}
    private static void near(double a,double b){assert Math.abs(a-b)<1e-8 : a+" != "+b;}
    public static void main(String[] args){
        var cross=closest(p(0,0,0),p(2,0,0),p(1,-1,0),p(1,1,0));
        near(cross.distanceSquared(),0);
        near(cross.midpoint().x(),1);
        var parallel=closest(p(0,0,0),p(2,0,0),p(0,1,0),p(2,1,0));
        near(parallel.distanceSquared(),1);
        var points=closest(p(1,0,0),p(1,0,0),p(2,0,0),p(2,0,0));
        near(points.distanceSquared(),1);
        var endpoint=closest(p(0,0,0),p(1,0,0),p(2,-1,0),p(2,1,0));
        near(endpoint.distanceSquared(),1);
        near(endpoint.a().x(),1);
        var degenerate=closest(p(1,0,0),p(1,0,0),p(0,0,0),p(3,0,0));
        near(degenerate.distanceSquared(),0);
        near(fade(0,4),1);near(fade(4,4),0);near(fade(8,4),0);
        assert fade(1,4)>fade(2,4)&&fade(2,4)>fade(3,4);
        near(sweep(0),0);near(sweep(10),1);
        assert fresh(.4,1)&&!fresh(3,1)&&!fresh(.4,5)&&!fresh(-1,0);
        assert contactSamples(20,19.5,20) && !contactSamples(20,18,20) && !contactSamples(20,19,20);
        System.out.println("Blade FX geometry and timing checks passed");
    }
}
