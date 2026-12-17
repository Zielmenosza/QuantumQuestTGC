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
                if (g.play(i, Duel.Lane.values()[g.turn() % 3])) break;
            }
            if (g.round() % 2 == 0) {
                for (int i = 0; i < g.count(me); i++) if (g.play(i, Duel.Lane.values()[g.turn() % 3])) break;
            }
            if (g.turn() >= 9) g.power();
            g.observe();
            g.openGate();
        } else {
            boolean hard = level == Level.HARD;
            if (g.hero(me) == Duel.Hero.THORNE || g.shield(foe) >= 8
                    || g.hp(foe) <= 12 || g.gate(foe) > 0) g.power();
            // Finish guaranteed lethal before spending energy on a random outcome.
            if (hard && g.winner() < 0) {
                for (int i = 0; i < g.count(me); i++) {
                    Duel.Card card = g.hand().get(i);
                    if (g.canPlay(i) && g.damage(card, Duel.Lane.FORGE) >= g.hp(foe) + g.shield(foe)) {
                        g.play(i, Duel.Lane.FORGE);
                        return;
                    }
                }
            }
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
                    g.play(slot, chooseLane(g, g.hand().get(slot), hard));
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

    static Duel.Lane chooseLane(Duel g, Duel.Card card, boolean hard) {
        int me = g.active(), foe = 1 - me;
        if (g.damage(card, Duel.Lane.FORGE) >= g.hp(foe) + g.shield(foe)) return Duel.Lane.FORGE;
        if (!hard && g.owner(Duel.Lane.NEXUS) != me && g.hp(me) < 100) return Duel.Lane.NEXUS;
        if (!hard) return card.damage > 0 ? Duel.Lane.FORGE : Duel.Lane.BASTION;
        int best = Integer.MIN_VALUE;
        Duel.Lane choice = Duel.Lane.NEXUS;
        for (Duel.Lane lane : Duel.Lane.values()) {
            int score = (g.damage(card, lane) - g.damage(card)) * (g.gate(foe) > 0 ? 8 : 2)
                    + (g.protection(card, lane) - g.protection(card)) * (g.gate(me) > 0 ? 6 : 2);
            if (g.owner(lane) != me) {
                if (g.held(me) == 1) score += 5;
                if (g.owner(lane) == foe && g.held(foe) == 2) score += 7;
                if (lane == Duel.Lane.NEXUS && (g.hp(me) < 100 || g.hp(foe) < 100)) score += 5;
            }
            if (score > best) {
                choice = lane;
                best = score;
            }
        }
        return choice;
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
                damage += g.damage(c, Duel.Lane.FORGE);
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
