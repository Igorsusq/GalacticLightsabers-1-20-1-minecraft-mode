package com.igorsusq.galacticlightsabers.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Random selection without repeating any of the four most recent tracks. */
final class MenuSequence {
    private final Random random;
    private final List<String> recent = new ArrayList<>();
    private final List<String> history = new ArrayList<>();
    private int cursor = -1;
    MenuSequence(Random random) { this.random = random; }

    String next(List<String> available) {
        if (available.isEmpty()) return null;
        int exclude = Math.min(4, available.size() - 1);
        List<String> choices = new ArrayList<>(available);
        for (int i = recent.size() - 1; i >= 0 && exclude > 0; i--) {
            if (choices.remove(recent.get(i))) exclude--;
        }
        // Always leave one eligible option when fewer than five files are installed.
        if (choices.isEmpty()) choices.addAll(available);
        String chosen = choices.get(random.nextInt(choices.size()));
        while (history.size() > cursor + 1) history.remove(history.size() - 1);
        history.add(chosen);
        cursor = history.size() - 1;
        if (history.size() > 256) { history.remove(0); cursor--; }
        remember(chosen);
        return chosen;
    }

    String previous(List<String> available) {
        for (int i = cursor - 1; i >= 0; i--) {
            String name = history.get(i);
            if (available.contains(name)) {
                cursor = i;
                remember(name);
                return name;
            }
        }
        return current();
    }

    String current() { return cursor < 0 ? null : history.get(cursor); }

    private void remember(String track) {
        recent.remove(track);
        recent.add(track);
        if (recent.size() > 4) recent.remove(0);
    }
}
