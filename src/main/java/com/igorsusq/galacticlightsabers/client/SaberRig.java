package com.igorsusq.galacticlightsabers.client;

import static com.igorsusq.galacticlightsabers.client.CombatPose.*;
import static java.lang.Math.*;

/** Minecraft model pixels. Right is negative X, up negative Y and forward negative Z.
 * Solve the two grip points first. No dependency on Minecraft in the solver. */
final class SaberRig {
    private SaberRig() {}
    record Point(double x, double y, double z) {
        Point add(Point p) { return new Point(x+p.x,y+p.y,z+p.z); }
        Point sub(Point p) { return new Point(x-p.x,y-p.y,z-p.z); }
        Point mul(double n) { return new Point(n*x,n*y,n*z); }
        double dot(Point p) { return x*p.x+y*p.y+z*p.z; }
        double length() { return sqrt(dot(this)); }
        Point unit() { return mul(1/max(1e-8,length())); }
        Point rx(double deg) {
            double c=cos(toRadians(deg)), s=sin(toRadians(deg));
            return new Point(x,c*y-s*z,s*y+c*z);
        }
        Point ry(double deg) {
            double c=cos(toRadians(deg)), s=sin(toRadians(deg));
            return new Point(c*x+s*z,y,c*z-s*x);
        }
        Point rz(double deg) {
            double c=cos(toRadians(deg)), s=sin(toRadians(deg));
            return new Point(c*x-s*y,c*y+s*x,z);
        }
        Point rotate(Angles a) { return rx(a.pitch()).ry(a.yaw()).rz(a.roll()); }
        Point undo(Angles a) { return rz(-a.roll()).ry(-a.yaw()).rx(-a.pitch()); }
        // Vanilla held item basis Rx(-90) Ry(180), its own inverse.
        Point itemBasis() { return new Point(-x,-z,-y); }
    }

    static final double MAIN = 9.0, SECOND = 8.6, GAP = .7*5.0;
    private static final Point FORWARD = new Point(0,0,-1);
    // All four models use the same display transform and a hilt from y=-13 to 0.
    private static final Point MODEL_GRIP = new Point(0,(-5.3-8)*.7,0).rx(-10).add(new Point(0,9.7,-.5));
    private static final Point CORRECTION = new Point(0,-2,10-MAIN);

    private static float deg(double rad) { return (float)toDegrees(rad); }
    private static double clamp(double x,double low,double high) { return max(low,min(high,x)); }

    static Frame solve(Arc a, Stance s, float grip, float guard, float recoil, float age, float yaw, float pitch) {
        double focus=clamp(a.focus(),0,1);
        double reach=clamp(a.reach(),0,1.2);
        double breath=sin(age*PI/21)*(1-reach);
        // Keep the edge in front of the chest. Let the point travel much wider than the hands.
        double sweep=45*a.side()+14*a.wrist();
        double covered=1-clamp(a.stroke(),0,1);
        double look=clamp(yaw,-30,30), elevation=clamp(pitch,-30,30);
        double bearing=clamp(65*tanh(sweep/58)+covered*(.53*s.arm().yaw()-.35*s.blade().roll()
                -7-25*guard)+recoil*9+.45*look,-65,65);
        double rise=clamp(covered*(49-.52*s.blade().pitch()-9*guard)
                +26*a.lift()+14*a.overhead()+recoil*13+2*focus-.50*elevation,-32,76);
        float turn=(float)clamp(covered*s.torso()*.62+(9+3*grip)*a.side()-12*reach-5*guard+.35*look,-23,23);
        float lean=(float)clamp(9*reach-3*a.lift()-6*recoil,-9,12);
        Point right=new Point(-5,0,0).ry(turn), left=right.mul(-1);
        double dip=clamp(27+covered*.37*s.arm().pitch()-22*reach-20*a.lift()-11*guard+6*recoil+breath+.45*elevation,-33,26);
        Point preferred=FORWARD.rx(dip);
        Point axis=FORWARD.rx(-rise).ry(bearing);
        Point hand=gripPoint(right,left,axis,preferred,grip,a.side());

        // Converge on the target at blade distance. Propagate the correction back to both hands.
        if (focus>0) {
            // Add a correction instead of blending away angular velocity at impact.
            Point baseline=FORWARD.rx(-2-13*recoil+.50*elevation).ry(9*recoil+.45*look);
            Point target=FORWARD.rx(elevation).ry(look).mul(29);
            Point sweepAxis=axis;
            for (int pass=0; pass<2; pass++) {
                Point aim=target.sub(hand).unit();
                axis=sweepAxis.add(aim.sub(baseline).mul(focus)).unit();
                hand=gripPoint(right,left,axis,preferred,grip,a.side());
            }
        }
        Angles main=arm(hand.sub(right),-1);
        // In the one-handed duelling stance the free hand covers the ribs.
        // Occupied hands are excluded by supportWeight in both renderers.
        Angles cover=new Angles(-42-13*guard+6*a.reach(),29+5*a.side(),4);
        Angles support=cover.toward(arm(hand.sub(axis.mul(GAP)).sub(left),1),grip);
        Point local=axis.undo(main).itemBasis();
        Angles blade=align(local);
        return new Frame(main,support,blade,grip,turn,lean,right,
                CORRECTION.sub(MODEL_GRIP.rotate(blade)),hand,axis);
    }

    private static Point gripPoint(Point right,Point left,Point axis,Point preferred,float grip,double side) {
        // With a rigid hilt, the primary grip lies on two spheres. Project the intended
        // swing plane onto their intersection circle, keeping both hands on the same line.
        Point span=left.add(axis.mul(GAP)).sub(right);
        double d=span.length(), main2=MAIN*MAIN+1, second2=SECOND*SECOND+1;
        Point normal=span.mul(1/d);
        double u=(main2-second2+d*d)/(2*d);
        Point radial=preferred.sub(normal.mul(preferred.dot(normal))).unit();
        Point two=normal.mul(u).add(radial.mul(sqrt(max(0,main2-u*u))));
        Point single=preferred.ry(-18+9*side).mul(sqrt(main2));
        return right.add(two.mul(grip).add(single.mul(1-grip)).unit().mul(sqrt(main2)));
    }

    // RY * RX maps the centre of a hand (+/-1,L,0) to its grip point.
    private static Angles arm(Point delta,double offset) {
        double flat=max(1.01,hypot(delta.x,delta.z));
        double pitch=atan2(-sqrt(flat*flat-1),delta.y);
        double yaw=atan2(-delta.x,-delta.z)+asin(offset/flat);
        return new Angles(deg(pitch),deg(yaw),0);
    }

    // Minimal twist from -Z to local direction, then account for the model's -10 degree tilt.
    // Both renderers apply this rotation in ZYX order after the vanilla held-item transform.
    private static Angles align(Point v) {
        double k=max(1e-8,1-v.z);
        return new Angles(deg(atan2(v.y,-v.z))-80,deg(-asin(clamp(v.x,-1,1))),
                deg(atan2(-v.x*v.y,k-v.x*v.x)));
    }
}
