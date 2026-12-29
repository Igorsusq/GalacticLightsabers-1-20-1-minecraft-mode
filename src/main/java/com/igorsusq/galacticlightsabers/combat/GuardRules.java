package com.igorsusq.galacticlightsabers.combat;

final class GuardRules {
    private GuardRules() {}

    // Horizontal 120-degree sector, so looking up/down does not expose a player's front.
    static boolean inFront(float yawDegrees, double dx, double dz) {
        double yaw = Math.toRadians(yawDegrees);
        double length = Math.hypot(dx, dz);
        return length > 1.0e-5 && dz * Math.cos(yaw) - dx * Math.sin(yaw) >= 0.5 * length;
    }

    static boolean canParry(int heldTicks, long tick, Long lastSuccess) {
        return heldTicks >= 0 && heldTicks < 4
                && (lastSuccess == null || tick < lastSuccess || tick - lastSuccess >= 20);
    }

    static double pushStrength(double distance, double alignment) {
        if (distance<=0 || distance>8 || alignment<Math.cos(Math.toRadians(35))) return 0;
        return 1.65-.1*distance;
    }

    static float reducedDamage(float damage) {
        return damage * 0.35F;
    }
}

