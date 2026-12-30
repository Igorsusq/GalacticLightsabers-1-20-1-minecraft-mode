package com.igorsusq.galacticlightsabers.client;

/** Two-bone inverse kinematics used by the articulated upper/lower limb renderer. */
final class ArticulatedRig {
    private ArticulatedRig() {}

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
        if (distance < 1.0e-7) throw new IllegalArgumentException("Limb endpoints must be distinct");
        double minimum = Math.abs(upperLength - lowerLength) + 1.0e-5;
        double maximum = upperLength + lowerLength - 1.0e-5;
        if (distance < minimum || distance > maximum)
            throw new IllegalArgumentException("Limb target outside reachable range: " + distance);

        SaberRig.Point direction = delta.mul(1.0 / distance);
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
