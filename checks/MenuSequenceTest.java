package com.igorsusq.galacticlightsabers.client;
import java.util.*;
public class MenuSequenceTest {
    public static void main(String[] args) {
        for (int count = 1; count <= 6; count++) {
            List<String> tracks = new ArrayList<>();
            for (int i = 0; i < count; i++) tracks.add("track" + i);
            MenuSequence sequence = new MenuSequence(new Random(42));
            ArrayDeque<String> recent = new ArrayDeque<>();
            for (int i = 0; i < 10000; i++) {
                String track = sequence.next(tracks);
                if (recent.contains(track)) throw new AssertionError("Premature repetition: " + recent + " " + track);
                recent.addLast(track);
                if (recent.size() > Math.min(4, count - 1)) recent.removeFirst();
            }
        }
        MenuSequence sequence = new MenuSequence(new Random(1));
        List<String> tracks = List.of("a","b","c","d","e");
        String first = sequence.next(tracks);
        sequence.next(tracks);
        if (!first.equals(sequence.previous(tracks))) throw new AssertionError("Previous failed");
        if (sequence.next(List.of()) != null) throw new AssertionError("Empty playlist failed");
        System.out.println("60,000 randomized selections passed");
    }
}
