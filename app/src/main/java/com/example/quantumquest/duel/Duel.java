package com.example.quantumquest.duel;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** Local v0.2 rules. Every action is synchronous and belongs to the active seat. */
public final class Duel implements Serializable {
    private static final long serialVersionUID = 2L;
    public static final int MAX_HP = 100, HAND_LIMIT = 8, MAX_ENERGY = 10;

    public enum Element { FIRE, WATER, EARTH, ARCANE, SHADOW, QUANTUM }

    public enum Room {
        FIRE("Fire Chamber", "Fire attacks deal +3 damage"),
        AQUA("Aqua Mirage", "Water cards cost 1 less"),
        EARTH("Stone Vault", "Earth cards grant +4 shield"),
        RIFT("Quantum Rift", "Both Sentinel effects gain +4");

        public final String title, rule;
        Room(String title, String rule) {
            this.title = title;
            this.rule = rule;
        }
    }

    public enum State { PENDING, STRIKE, GUARD }

    // Separate training deck so quest/observation cards retain their original text.
    public enum Card {
        EMBER(Element.FIRE, "Ember", 1, 5, 0, 0),
        WARD(Element.EARTH, "Pixel Ward", 1, 0, 6, 0),
        BOLT(Element.ARCANE, "Arc Bolt", 2, 10, 0, 0),
        WAVE(Element.WATER, "Tidal Guard", 2, 0, 5, 5),
        SHARD(Element.WATER, "Ice Shard", 2, 6, 4, 0),
        FLARE(Element.FIRE, "Solar Flare", 3, 15, 0, 0),
        DRAIN(Element.SHADOW, "Shadow Drain", 3, 9, 0, 6),
        GOLEM(Element.EARTH, "Block Golem", 4, 10, 12, 0),
        COMET(Element.ARCANE, "Arcane Comet", 5, 26, 0, 0),
        NOVA(Element.QUANTUM, "Quantum Nova", 6, 32, 0, 0);

        public final Element element;
        public final String title;
        public final int cost, damage, shield, heal;

        Card(Element element, String title, int cost, int damage, int shield, int heal) {
            this.title = title;
            this.element = element;
            this.cost = cost;
            this.damage = damage;
            this.shield = shield;
            this.heal = heal;
        }
    }

    private static final class Seat implements Serializable {
        private static final long serialVersionUID = 2L;
        State sentinel = State.PENDING;
        int bias;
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
    private final Random random;
    private boolean linked;
    private String lastObservation = "";
    private int active, turn = 1, energy = 2, winner = -1;
    private boolean covered = true;
    private String message = "Play a card or end your turn.";

    public Duel(long seed) {
        random = new Random(seed);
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

    public int round() { return (turn + 1) / 2; }
    public int roundsLeft() { return 3 - (round() - 1) % 3; }
    private Room roomAt(int offset) {
        Room[] rooms = Room.values();
        return rooms[((round() - 1) / 3 + offset) % rooms.length];
    }
    public Room room() { return roomAt(0); }
    public Room nextRoom() { return roomAt(1); }

    public int cost(Card card) {
        return room() == Room.AQUA && card.element == Element.WATER
                ? Math.max(1, card.cost - 1) : card.cost;
    }

    public int damage(Card card) {
        return card.damage + (room() == Room.FIRE && card.element == Element.FIRE ? 3 : 0);
    }

    public int protection(Card card) {
        return card.shield + (room() == Room.EARTH && card.element == Element.EARTH ? 4 : 0);
    }

    public int strike() { return room() == Room.RIFT ? 16 : 12; }
    public int guard() { return room() == Room.RIFT ? 12 : 8; }
    public State state(int seat) { return seats[seat].sentinel; }
    public boolean linked() { return linked; }
    public String lastObservation() { return lastObservation; }

    // Opposite outcomes require complementary odds, regardless of who observes.
    public int strikeChance(int seat) {
        if (state(seat) != State.PENDING) return state(seat) == State.STRIKE ? 100 : 0;
        int bias = seats[seat].bias;
        if (linked) bias -= seats[1 - seat].bias;
        return 50 + Math.max(-40, Math.min(40, bias));
    }

    public boolean canEntangle() {
        return !covered && winner < 0 && !linked
                && state(0) == State.PENDING && state(1) == State.PENDING;
    }

    public boolean entangle() {
        if (!canEntangle()) return false;
        linked = true;
        message = "Linked. Either player can observe the pair.";
        return true;
    }

    public boolean canObserve() {
        return !covered && winner < 0 && energy >= 1 && state(active) == State.PENDING;
    }

    private int hit(Seat target, int amount) {
        int blocked = Math.min(target.shield, amount);
        target.shield -= blocked;
        int lost = Math.min(target.hp, amount - blocked);
        target.hp -= lost;
        return lost;
    }

    public boolean observe() {
        if (!canObserve()) return false;
        energy--;
        boolean attack = random.nextInt(100) < strikeChance(active);
        int attacker = attack ? active : 1 - active;
        int defender = 1 - attacker;
        boolean hasGuard = linked || !attack;
        boolean hasStrike = linked || attack;
        linked = false;
        // Resolve the shield first so a linked pair cannot produce two lethal hits.
        String result = "Turn " + turn + ": ";
        if (hasGuard) {
            seats[defender].sentinel = State.GUARD;
            seats[defender].shield += guard();
            result += "P" + (defender + 1) + " gained " + guard() + " shield. ";
        }
        if (hasStrike) {
            seats[attacker].sentinel = State.STRIKE;
            int lost = hit(seats[defender], strike());
            result += "P" + (attacker + 1) + " struck for " + strike() + " (" + lost + " HP lost).";
            if (hp(defender) == 0) winner = attacker;
        }
        lastObservation = result;
        message = winner >= 0 ? result : "Observation resolved.";
        return true;
    }

    private void enterRoom() {
        // Unobserved Sentinels keep their bias and any existing link. No stacking.
        for (Seat seat : seats) {
            if (seat.sentinel != State.PENDING) {
                seat.sentinel = State.PENDING;
                seat.bias = 0;
            }
        }
    }

    public boolean canPlay(int slot) {
        Seat self = seats[active];
        return !covered && winner < 0 && slot >= 0 && slot < self.hand.size()
                && cost(self.hand.get(slot)) <= energy;
    }

    public boolean play(int slot) {
        if (!canPlay(slot)) return false;
        Seat self = seats[active], target = seats[1 - active];
        Card card = self.hand.remove(slot);
        self.discarded++;
        energy -= cost(card);
        if (self.sentinel == State.PENDING) {
            int shift = card.element == Element.FIRE ? 20 : card.element == Element.WATER ? -20 : 0;
            self.bias = Math.max(-40, Math.min(40, self.bias + shift));
        }
        int blocked = Math.min(target.shield, damage(card));
        int lost = hit(target, damage(card));
        self.shield += protection(card);
        int restored = Math.min(MAX_HP - self.hp, card.heal);
        self.hp += restored;
        message = card.title + "  •  " + lost + " damage, " + blocked + " blocked, +"
                + protection(card) + " shield, +" + restored + " HP";
        if (target.hp == 0) winner = active;
        return true;
    }

    public boolean endTurn() {
        if (covered || winner >= 0) return false;
        active = 1 - active;
        turn++;
        if ((turn - 1) % 6 == 0) enterRoom();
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
