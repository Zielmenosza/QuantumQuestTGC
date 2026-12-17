package com.example.quantumquest.duel;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** Local v0.1 rules. Every action is synchronous and belongs to the active seat. */
public final class Duel implements Serializable {
    private static final long serialVersionUID = 1L;
    public static final int MAX_HP = 100, HAND_LIMIT = 8, MAX_ENERGY = 10;

    // Separate training deck so quest/observation cards retain their original text.
    public enum Card {
        EMBER("Ember", 1, 5, 0, 0),
        WARD("Pixel Ward", 1, 0, 6, 0),
        BOLT("Arc Bolt", 2, 10, 0, 0),
        WAVE("Tidal Guard", 2, 0, 5, 5),
        SHARD("Ice Shard", 2, 6, 4, 0),
        FLARE("Solar Flare", 3, 15, 0, 0),
        DRAIN("Shadow Drain", 3, 9, 0, 6),
        GOLEM("Block Golem", 4, 10, 12, 0),
        COMET("Arcane Comet", 5, 26, 0, 0),
        NOVA("Quantum Nova", 6, 32, 0, 0);

        public final String title;
        public final int cost, damage, shield, heal;

        Card(String title, int cost, int damage, int shield, int heal) {
            this.title = title;
            this.cost = cost;
            this.damage = damage;
            this.shield = shield;
            this.heal = heal;
        }
    }

    private static final class Seat implements Serializable {
        private static final long serialVersionUID = 1L;
        int hp = MAX_HP, shield, fatigue, discarded;
        final ArrayList<Card> deck = new ArrayList<>();
        final ArrayList<Card> hand = new ArrayList<>();

        Seat(Random random) {
            for (int i = 0; i < 3; i++) Collections.addAll(deck, Card.values());
            Collections.shuffle(deck, random);
            // Guarantee a legal opening play without creating an extra card.
            for (int i = 0; i < deck.size(); i++) {
                if (deck.get(i).cost <= 2) {
                    Collections.swap(deck, i, deck.size() - 1);
                    break;
                }
            }
            for (int i = 0; i < 5; i++) draw();
        }

        String draw() {
            if (deck.isEmpty()) {
                fatigue += 5;
                hp = Math.max(0, hp - fatigue);
                return "Empty deck. Lost " + fatigue + " HP to fatigue.";
            }
            Card card = deck.remove(deck.size() - 1);
            if (hand.size() == HAND_LIMIT) {
                discarded++;
                return "Hand full. Discarded " + card.title + ".";
            }
            hand.add(card);
            return "Drew " + card.title + ".";
        }
    }

    private final Seat[] seats;
    private int active, turn = 1, energy = 2, winner = -1;
    private boolean covered = true;
    private String message = "Play a card or end your turn.";

    public Duel(long seed) {
        Random random = new Random(seed);
        seats = new Seat[]{new Seat(random), new Seat(random)};
    }

    public int active() { return active; }
    public int turn() { return turn; }
    public int energy() { return energy; }
    public int capacity() { return Math.min(MAX_ENERGY, 2 + (turn - 1) / 2); }
    public int winner() { return winner; }
    public boolean covered() { return covered; }
    public int hp(int seat) { return seats[seat].hp; }
    public int shield(int seat) { return seats[seat].shield; }
    public int remaining(int seat) { return seats[seat].deck.size(); }
    public int discarded(int seat) { return seats[seat].discarded; }
    public int count(int seat) { return seats[seat].hand.size(); }
    public String message() { return covered ? "" : message; }

    public List<Card> hand() {
        if (covered || winner >= 0) return Collections.emptyList();
        return Collections.unmodifiableList(seats[active].hand);
    }

    public boolean reveal() {
        if (!covered || winner >= 0) return false;
        covered = false;
        return true;
    }

    public boolean canPlay(int slot) {
        Seat self = seats[active];
        return !covered && winner < 0 && slot >= 0 && slot < self.hand.size()
                && self.hand.get(slot).cost <= energy;
    }

    public boolean play(int slot) {
        if (!canPlay(slot)) return false;
        Seat self = seats[active], target = seats[1 - active];
        Card card = self.hand.remove(slot);
        self.discarded++;
        energy -= card.cost;
        int blocked = Math.min(target.shield, card.damage);
        target.shield -= blocked;
        int lost = Math.min(target.hp, card.damage - blocked);
        target.hp -= lost;
        self.shield += card.shield;
        int restored = Math.min(MAX_HP - self.hp, card.heal);
        self.hp += restored;
        message = card.title + "  •  " + lost + " damage, " + blocked + " blocked, +"
                + card.shield + " shield, +" + restored + " HP";
        if (target.hp == 0) winner = active;
        return true;
    }

    public boolean endTurn() {
        if (covered || winner >= 0) return false;
        active = 1 - active;
        turn++;
        energy = capacity();
        covered = true;
        // Both players start with five. First extra draw is on their second turn.
        message = turn <= 2 ? "Play a card or end your turn." : seats[active].draw();
        if (hp(active) == 0) {
            winner = 1 - active;
            covered = false;
        }
        return true;
    }
}
