package com.igorsusq.galacticlightsabers.item;

import java.util.WeakHashMap;

/** Server thread only. Share the sound cooldown across hilts, never across players. */
final class SwingSoundLimiter<T> {
    // At minimum playback pitch the longest swing lasts just under 16 ticks.
    private static final int INTERVAL = 16;
    private final WeakHashMap<T, Long> lastPlayed = new WeakHashMap<>();

    boolean allow(T wielder, long now) {
        Long previous = lastPlayed.get(wielder);
        if (previous != null && now >= previous && now - previous < INTERVAL) return false;
        lastPlayed.put(wielder, now);
        return true;
    }
}
