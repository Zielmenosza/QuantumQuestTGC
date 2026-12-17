package com.example.quantumquest.duel;

import java.util.List;

/** A bounded offline turn. Uses the active hand and public board, never the draw pile. */
public final class DuelBot {
    private DuelBot() {}
    public enum Level { EASY, NORMAL, HARD }

    public static void takeTurn(Duel g, Level level) {
        if (g.winner() >= 0 || !g.covered() || !g.reveal()) return;
        int me = g.active(), foe = 1 - me;
        if (level == Level.EASY) {
            for (int i = 0; i < g.count(me); i++) {
                if (g.play(i)) break;
            }
            if (g.round() % 2 == 0) {
                for (int i = 0; i < g.count(me); i++) if (g.play(i)) break;
            }
            if (g.turn() >= 9) g.power();
            g.observe();
            g.openGate();
        } else {
            boolean hard = level == Level.HARD;
            if (g.hero(me) == Duel.Hero.THORNE || g.shield(foe) >= 8
                    || g.hp(foe) <= 12 || g.gate(foe) > 0) g.power();
            if (hard && g.canEntangle() && g.strikeChance(foe) >= 70
                    && g.strikeChance(me) >= 50 && g.hp(me) > 4) g.entangle();
            if (g.gate(foe) == 0 && (!hard || g.hp(foe) + g.shield(foe) > 6 * g.energy())) {
                g.openGate();
            }
            if (!g.linked() || g.strikeChance(me) >= 50) g.observe();
            for (int step = 0; step < Duel.HAND_LIMIT + 1 && g.winner() < 0; step++) {
                if (g.hero(me) == Duel.Hero.LUNA && g.capacity() - g.energy() >= 3) g.power();
                int slot = best(g, hard);
                if (slot >= 0) {
                    g.play(slot);
                    if (!hard && step >= 1) break;
                } else if (g.hero(me) != Duel.Hero.LUNA || !g.power()) {
                    break;
                }
            }
            if (g.hero(me) != Duel.Hero.LUNA && (g.round() >= 4 || g.shield(foe) >= 5)) g.power();
            if (!g.linked() || g.strikeChance(me) >= 50) g.observe();
            g.openGate();
        }
        if (g.winner() < 0) g.endTurn();
    }

    // Hard compares at most 255 subsets. Normal chooses one card at a time.
    private static int best(Duel g, boolean hard) {
        List<Duel.Card> cards = g.hand();
        int me = g.active(), foe = 1 - me, choice = -1, bestScore = -1;
        for (int mask = 1; mask < (1 << cards.size()); mask++) {
            if (!hard && Integer.bitCount(mask) > 1) continue;
            int cost = 0, damage = 0, shield = 0, heal = 0, elements = 0;
            for (int i = 0; i < cards.size(); i++) {
                if ((mask & (1 << i)) == 0) continue;
                Duel.Card c = cards.get(i);
                cost += g.cost(c);
                if (cost > g.energy()) break;
                damage += g.damage(c);
                shield += g.protection(c);
                heal += c.heal;
                if (!g.charged(me, c.element)) elements |= 1 << c.element.ordinal();
            }
            if (cost > g.energy()) continue;
            int value = shield + Math.min(heal, Duel.MAX_HP - g.hp(me));
            int score = 10 * damage + (g.gate(me) > 0 ? 14 : 8) * value;
            if (hard) {
                if (g.charges(me) < 3) score += 25 * Integer.bitCount(elements);
                if (g.gate(foe) > 0) score += 20 * damage;
                if (damage >= g.hp(foe) + g.shield(foe)) score += 10000;
            }
            if (score > bestScore) {
                bestScore = score;
                choice = Integer.numberOfTrailingZeros(mask);
            }
        }
        return choice;
    }
}
