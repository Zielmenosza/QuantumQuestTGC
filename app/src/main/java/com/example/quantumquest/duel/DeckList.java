package com.example.quantumquest.duel;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Persist by stable card names. Never trust saved counts at match start. */
public final class DeckList {
    private DeckList() {}
    public static final int SIZE = 30, LIMIT = 3;
    public static int[] starter() {
        int[] counts = new int[Duel.Card.values().length];
        Arrays.fill(counts, 0, SIZE, 1);
        return counts;
    }

    public static String error(int[] counts) {
        Duel.Card[] cards = Duel.Card.values();
        if (counts == null || counts.length != cards.length) return "Unknown deck";
        int size = 0;
        boolean opening = false;
        for (int i = 0; i < counts.length; i++) {
            if (counts[i] < 0 || counts[i] > LIMIT) return "Use up to three of each card";
            size += counts[i];
            if (counts[i] > 0 && cards[i].cost <= 2) opening = true;
        }
        if (size != SIZE) return "Choose exactly 30 cards";
        return opening ? "" : "Include a card costing 1 or 2";
    }

    static List<Duel.Card> expand(int[] counts) {
        String problem = error(counts);
        if (!problem.isEmpty()) throw new IllegalArgumentException(problem);
        List<Duel.Card> deck = new ArrayList<>(SIZE);
        for (Duel.Card c : Duel.Card.values()) {
            for (int n = 0; n < counts[c.ordinal()]; n++) deck.add(c);
        }
        return deck;
    }

    public static String encode(int[] counts) {
        StringBuilder names = new StringBuilder();
        for (Duel.Card c : expand(counts)) names.append(c.name()).append(',');
        return names.toString();
    }

    public static int[] decode(String saved) {
        if (saved == null || saved.length() > 1024) return starter();
        int[] counts = new int[Duel.Card.values().length];
        try {
            for (String name : saved.split(",")) counts[Duel.Card.valueOf(name).ordinal()]++;
        } catch (IllegalArgumentException invalid) {
            return starter();
        }
        return error(counts).isEmpty() ? counts : starter();
    }
}
