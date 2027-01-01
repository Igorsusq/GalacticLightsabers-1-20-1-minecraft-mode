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
    // Single hilt and staff have distinct model-space grip points and display transforms.
    static final double STAFF_GRIP_Y=10.5;
    private static final Point MODEL_GRIP = new Point(0,(-5.3-8)*.7,0).rx(-10).add(new Point(0,9.7,-.5));
    private static final Point STAFF_GRIP = new Point(0,(STAFF_GRIP_Y-8)*.7,0).rx(-10)
            .add(new Point(0,.5314398194563417,1.1166645340791215));
    private static final Point CORRECTION = new Point(0,-2,10-MAIN);

    private static float deg(double rad) { return (float)toDegrees(rad); }
    private static double clamp(double x,double low,double high) { return max(low,min(high,x)); }

    static Frame solve(Arc a, Stance s, float grip, float guard, float recoil, float age, float yaw, float pitch) {
        return solve(a,s,grip,guard,recoil,age,yaw,pitch,recoil,recoil*.65F);
    }

    static Frame solve(Arc a, Stance s, float grip, float guard, float recoil, float age, float yaw, float pitch,
                       float deflect,float reactionLift) {
        return solve(a,s,grip,guard,recoil,age,yaw,pitch,deflect,reactionLift,false);
    }

    static Frame solve(Arc a, Stance s, float grip, float guard, float recoil, float age, float yaw, float pitch,
                       float deflect,float reactionLift,boolean staff) {
        return solve(a,s,grip,guard,recoil,age,yaw,pitch,deflect,reactionLift,staff,false);
    }
    static Frame solve(Arc a, Stance s, float grip, float guard, float recoil, float age, float yaw, float pitch,
                       float deflect,float reactionLift,boolean staff,boolean articulate) {
        double focus=clamp(a.focus(),0,1);
        double reach=clamp(a.reach(),0,1.2);
        double breath=sin(age*PI/21)*(1-reach);
        double sweep=64*a.side()+20*a.wrist();
        double covered=1-clamp(a.stroke(),0,1);
        double look=clamp(yaw,-30,30), elevation=clamp(pitch,-30,30);
        double bearing=clamp(72*tanh(sweep/62)+covered*(.68*s.arm().yaw()+.36*s.blade().yaw()
                -.40*s.blade().roll()-7-18*guard)+35*deflect+.45*look,-67,67);
        double rise=clamp(covered*(48-.72*s.blade().pitch()-8*guard)
                +33*a.lift()+19*a.overhead()+23*reactionLift+2*focus-.50*elevation,-31,76);
        if(staff){
            // Staff blocks brace the hilt; a parry rotates both blades across the incoming strike.
            // Keep the rear blade across the front of the body at rest.
            double brace=covered*covered*(3-2*covered);
            bearing=clamp(bearing*(1-brace)+brace*(72-9*guard+.18*look)+34*deflect,-79,79);
            rise=clamp(rise*(1-brace)+brace*(22+23*guard-.32*elevation)+36*reactionLift,-31,73);
        }
        float turn=(float)clamp(covered*s.torso()*.94+(17+5*grip)*a.side()-15*reach-5*guard
                +12*deflect+.35*look,-32,32);
        float lean=(float)clamp(17*reach-8*a.lift()-13*recoil,-19,21);
        Point right=new Point(-5,0,0).ry(turn), left=right.mul(-1);
        if(articulate){
            // Scapular motion is independent on each side, but the grip solve below
            // uses both new pivots, so the support hand does not leave the hilt.
            double shift=.30*tanh(a.side()), drive=.36*reach;
            right=right.add(new Point(.10*guard,0,-drive-shift+.12*recoil));
            left=left.add(new Point(-.10*guard,0,-.17*reach+shift-.16*guard));
        }
        double dip=clamp(25+covered*.55*s.arm().pitch()-30*reach-30*a.lift()-14*guard+12*recoil
                +breath+.45*elevation,-42,31);
        if(staff)dip=clamp(dip-14*covered-9*reach,-42,18);
        double shoulderSweep=clamp(25*a.side()+9*a.wrist()+covered*.65*s.arm().yaw()+18*deflect,-24-14*grip,24+14*grip);
        Point preferred=FORWARD.rx(dip).ry(shoulderSweep);
        Point axis=FORWARD.rx(-rise).ry(bearing);
        Point hand=gripPoint(right,left,axis,preferred,grip,a.side());

        // Converge on the target at blade distance. Propagate the correction back to both hands.
        if (focus>0) {
            // Add a correction instead of blending away angular velocity at impact.
            Point baseline=FORWARD.rx(-2-23*reactionLift+.50*elevation).ry(35*deflect+.45*look);
            Point target=FORWARD.rx(elevation).ry(look).mul(29);
            Point sweepAxis=axis;
            for (int pass=0; pass<5; pass++) {
                Point aim=target.sub(hand).unit();
                axis=sweepAxis.add(aim.sub(baseline).mul(focus)).unit();
                hand=gripPoint(right,left,axis,preferred,grip,a.side());
            }
        }
        double roll=clamp(covered*s.arm().roll()+17*a.side()+11*a.wrist()+12*deflect,-25,25);
        Angles main=arm(hand.sub(right),-1,roll);
        // In the one-handed duelling stance the free hand covers the ribs.
        // Occupied hands are excluded by supportWeight in both renderers.
        Angles cover=new Angles(-35-16*guard-16*a.lift()+13*a.reach(),32+15*a.side(),8-12*a.side());
        Angles support=cover.toward(arm(hand.sub(axis.mul(GAP)).sub(left),1,-roll*.7),grip);
        Point local=axis.undo(main).itemBasis();
        Angles blade=align(local);
        Point supportHand=new Point(1,SECOND,0).rotate(support).add(left);
        Point elbowMain=ArticulatedRig.solve(right,hand,5.8,5.8,new Point(-1,.22*a.lift()+.25*guard,.28+.30*a.wrist())).joint();
        Point elbowSupport=ArticulatedRig.solve(left,supportHand,5.8,5.8,new Point(1,-.18*a.lift()+.22*guard,.28-.26*a.wrist())).joint();
        return new Frame(main,support,blade,grip,turn,lean,right,left,
                CORRECTION.sub((staff?STAFF_GRIP:MODEL_GRIP).rotate(blade)),hand,axis,elbowMain,elbowSupport);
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
        Point single=preferred.ry(-8+4*side).mul(sqrt(main2));
        return right.add(two.mul(grip).add(single.mul(1-grip)).unit().mul(sqrt(main2)));
    }

    // RY * RX maps the centre of a hand (+/-1,L,0) to its grip point.
    private static Angles arm(Point delta,double offset,double roll) {
        delta=delta.rz(-roll);
        double flat=max(1.01,hypot(delta.x,delta.z));
        double pitch=atan2(-sqrt(flat*flat-1),delta.y);
        double yaw=atan2(-delta.x,-delta.z)+asin(offset/flat);
        return new Angles(deg(pitch),deg(yaw),(float)roll);
    }

    // Minimal twist from -Z to local direction, then account for the model's -10 degree tilt.
    // Both renderers apply this rotation in ZYX order after the vanilla held-item transform.
    private static Angles align(Point v) {
        double k=max(1e-8,1-v.z);
        return new Angles(deg(atan2(v.y,-v.z))-80,deg(-asin(clamp(v.x,-1,1))),
                deg(atan2(-v.x*v.y,k-v.x*v.x)));
    }
}
