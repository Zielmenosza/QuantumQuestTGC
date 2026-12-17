package com.example.quantumquest.duel;

import java.util.Locale;

/** Seeded self-play calibration. Swap seats to separate turn order from hero pairings. */
public final class BalanceLab {
    private static final Duel.Hero[] HEROES = Duel.Hero.values();
    private static final Duel.Card[] CARDS = Duel.Card.values();

    private static int run(int limit, int games, boolean report) {
        int first = 0, portals = 0, turns = 0, breaks = 0;
        int[] plays = new int[CARDS.length], wins = new int[CARDS.length];
        int[] heroGames = new int[4], heroWins = new int[4];
        for (int i = 0; i < games; i++) {
            int pair = i / 2;
            int a = pair % 4, b = (a + 1 + pair / 4 % 3) % 4;
            Duel g = new Duel(pair, HEROES[i % 2 == 0 ? a : b], HEROES[i % 2 == 0 ? b : a], limit);
            DuelBot.Level level = pair % 5 < 2 ? DuelBot.Level.NORMAL : DuelBot.Level.HARD;
            int actions = 0;
            while (g.winner() < 0) {
                if (++actions > 80) throw new AssertionError("Stalled game " + i);
                DuelBot.takeTurn(g, level);
            }
            turns += actions;
            if (g.winner() == 0) first++;
            if (!g.gateEvent().isEmpty()) breaks++;
            if (g.questWin()) portals++;
            else if (g.hp(1 - g.winner()) != 0) throw new AssertionError();
            for (int seat = 0; seat < 2; seat++) {
                int hero = g.hero(seat).ordinal();
                heroGames[hero]++;
                if (g.winner() == seat) heroWins[hero]++;
                for (Duel.Card c : CARDS) {
                    if (!g.played(seat, c)) continue;
                    plays[c.ordinal()]++;
                    if (seat == g.winner()) wins[c.ordinal()]++;
                }
            }
        }
        System.out.printf(Locale.ROOT, "%d HP | %d games | %.1f%% P1 | %.1f%% portal | %d with breaks | %.1f turns%n",
                limit, games, first * 100.0 / games, portals * 100.0 / games, breaks, turns * 1.0 / games);
        if (report) {
            for (Duel.Hero h : HEROES) System.out.printf(Locale.ROOT, "%s %.1f%%%n", h.title,
                    100.0 * heroWins[h.ordinal()] / heroGames[h.ordinal()]);
            for (Duel.Card c : CARDS) {
                int n = plays[c.ordinal()];
                double rate = wins[c.ordinal()] * 100.0 / Math.max(1, n);
                System.out.printf(Locale.ROOT, "%s | %d plays | %.1f%% won when played%s%n", c.title,
                        n, rate, n >= 200 && Math.abs(50 - rate) > 8 ? " | review" : "");
            }
        }
        return Math.abs(4 * portals - games);
    }

    public static void main(String[] args) {
        int best = Integer.MAX_VALUE, selected = 0;
        for (int limit = 2; limit <= 22; limit += 2) {
            int distance = run(limit, 1200, false);
            if (distance < best) {
                best = distance;
                selected = limit;
            }
        }
        System.out.println("Closest to 25% portal wins: " + selected);
        run(Duel.BREAK_DAMAGE, 4800, true);
    }
}
