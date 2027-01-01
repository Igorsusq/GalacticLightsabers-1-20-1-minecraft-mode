package com.igorsusq.galacticlightsabers.client;

/** Two-bone inverse kinematics used by the articulated upper/lower limb renderer. */
final class ArticulatedRig {
    private ArticulatedRig() {}

    /** Rounded hinge with a straight attachment at both ends; grip stays on the vanilla axis. */
    static float bend(float t,float end){
        if(t<=0||t>=end)return 0;
        float u=t<=6?t/6:(end-t)/(end-6);
        return u*u*(3-2*u);
    }
    static float slope(float t,float end){
        if(t<=0||t>=end)return 0;
        float u=t<=6?t/6:(end-t)/(end-6);
        return 6*u*(1-u)*(t<=6?1f/6:-1f/(end-6));
    }
    // Rotate the shoe round the ankle, gradually countering shin tilt.
    // The ankle centre stays fixed and the toe follows the leg during a kick.
    static SaberRig.Point ankle(SaberRig.Point point,float t,float pitch,float roll){
        float w=CombatPose.smooth((t-8.5F)/3.5F);
        var pivot=new SaberRig.Point(0,10,0);
        return point.sub(pivot).rz(-w*Math.max(-16,Math.min(16,roll)))
                .rx(-w*Math.max(-22,Math.min(22,pitch))).add(pivot);
    }

    static float twist(float t){
        float u=Math.max(0,Math.min(1,(t-7.5f)/3.5f));
        return u*u*(3-2*u);
    }
    /** Chest follows the shoulders. The lower rings progressively return to the hip frame.
     * Return local coordinates because ModelPart already applies the full body rotation. */
    static SaberRig.Point spine(SaberRig.Point local,CombatPose.Angles chest,float t){
        float hip=CombatPose.smooth((t-1)/11F);
        var section=chest.toward(new CombatPose.Angles(0,0,0),hip);
        var centre=new SaberRig.Point(0,t,0);
        var edge=local.sub(centre).rotate(section);
        var curved=centre.rotate(chest).mul(1-hip).add(centre.mul(hip));
        return curved.add(edge).undo(chest);
    }
    record Limb(SaberRig.Point root, SaberRig.Point joint, SaberRig.Point end) {}

    /**
     * Finds the joint on the circle shared by two bone-length spheres. The pole
     * selects the bend direction, so the elbow stays on a stable side of the arm
     * instead of flipping when the hand crosses the shoulder plane.
     */
    static Limb solve(SaberRig.Point root, SaberRig.Point end, double upperLength,
                      double lowerLength, SaberRig.Point pole) {
        if (upperLength <= 0 || lowerLength <= 0) throw new IllegalArgumentException("Bone lengths must be positive");
        SaberRig.Point delta = end.sub(root);
        double distance = delta.length();
        
        double minimum = Math.abs(upperLength - lowerLength) + 1.0e-5;
        double maximum = upperLength + lowerLength - 1.0e-5;
        SaberRig.Point direction = distance < 1.0e-7 ? new SaberRig.Point(0,1,0) : delta.mul(1.0 / distance);
        distance = Math.max(minimum, Math.min(maximum, distance));
        end = root.add(direction.mul(distance));
        double along = (upperLength * upperLength - lowerLength * lowerLength + distance * distance)
                / (2.0 * distance);
        double height = Math.sqrt(Math.max(0.0, upperLength * upperLength - along * along));
        SaberRig.Point bend = pole.sub(direction.mul(pole.dot(direction)));
        if (bend.length() < 1.0e-7) {
            SaberRig.Point fallback = Math.abs(direction.y()) < .9
                    ? new SaberRig.Point(0, 1, 0) : new SaberRig.Point(0, 0, 1);
            bend = fallback.sub(direction.mul(fallback.dot(direction)));
        }
        SaberRig.Point joint = root.add(direction.mul(along)).add(bend.unit().mul(height));
        return new Limb(root, joint, end);
    }
}
