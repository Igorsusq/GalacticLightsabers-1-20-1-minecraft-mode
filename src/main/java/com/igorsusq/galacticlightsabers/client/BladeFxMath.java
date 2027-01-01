package com.igorsusq.galacticlightsabers.client;

/** Geometry and timing shared by the visual effects and isolated tests. */
public final class BladeFxMath {
    private BladeFxMath() {}
    public static double clamp(double n) { return Math.max(0, Math.min(1, n)); }
    public static double fade(double age,double life) {
        return life>0 ? Math.pow(clamp(1-Math.max(0,age)/life),1.6) : 0;
    }
    public static double sweep(double speed) { return clamp((speed-.045)*2.5); }
    public static boolean fresh(double dt,double distanceSquared) {
        return dt>=0 && dt<=1.8 && distanceSquared<=2.25;
    }
    public record Point(double x,double y,double z) {
        public Point add(Point p){ return new Point(x+p.x,y+p.y,z+p.z); }
        public Point sub(Point p){ return new Point(x-p.x,y-p.y,z-p.z); }
        public Point scale(double s){ return new Point(x*s,y*s,z*s); }
        public double dot(Point p){ return x*p.x+y*p.y+z*p.z; }
    }
    public record Closest(Point a,Point b) {
        public double distanceSquared(){ Point d=a.sub(b); return d.dot(d); }
        public Point midpoint(){ return a.add(b).scale(.5); }
    }
    /** Samples from the same rendered frame are much more reliable than stale crossed trails. */
    public static boolean contactSamples(double now,double first,double second){
        return Math.abs(now-first)<=1.25&&Math.abs(now-second)<=1.25&&Math.abs(first-second)<=.75;
    }
    public static Closest closest(Point p,Point q,Point r,Point s) {
        Point d=q.sub(p), e=s.sub(r), w=p.sub(r);
        double a=d.dot(d), b=d.dot(e), c=e.dot(e), f=d.dot(w), g=e.dot(w);
        double u=0,v=0;
        if(a<=1e-10 && c<=1e-10) return new Closest(p,r);
        if(a<=1e-10) v=clamp(g/c);
        else if(c<=1e-10) u=clamp(-f/a);
        else {
            double det=a*c-b*b;
            if(det>1e-10) u=clamp((b*g-c*f)/det);
            v=(b*u+g)/c;
            if(v<0){v=0;u=clamp(-f/a);}
            else if(v>1){v=1;u=clamp((b-f)/a);}
        }
        return new Closest(p.add(d.scale(u)),r.add(e.scale(v)));
    }
}
