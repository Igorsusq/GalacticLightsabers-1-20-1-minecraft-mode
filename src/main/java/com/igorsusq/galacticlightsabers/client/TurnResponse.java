package com.igorsusq.galacticlightsabers.client;

/** One camera sample per client tick. Hysteresis keeps slow aim corrections quiet. */
final class TurnResponse {
    private static final double START = 6.0;
    private static final double RELEASE = 3.5;
    private static final double FULL = 25.0;
    private float oldYaw, oldPitch, amount;
    private boolean sampled, moving;

    void reset() {
        sampled = moving = false;
        amount = 0;
    }

    float sample(float yaw, float pitch, boolean swinging) {
        if (sampled) {
            double dx = Math.IEEEremainder(yaw - oldYaw, 360.0);
            double degrees = Math.hypot(dx, pitch - oldPitch);
            // Keep tracking the camera during attacks so the next sample cannot accumulate a jump.
            moving = !swinging && degrees >= (moving ? RELEASE : START);
            float target = moving ? (float) Math.min(1, (degrees - RELEASE) / (FULL - RELEASE)) : 0;
            amount += (target - amount) * (target > amount ? 0.58F : swinging ? 0.85F : 0.48F);
            if (amount < 0.035F) amount = 0;
        }
        oldYaw = yaw;
        oldPitch = pitch;
        sampled = true;
        return amount;
    }
}
