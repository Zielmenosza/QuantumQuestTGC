package com.example.quantumquest.duel;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.EnumSet;
import java.util.Random;

/** Local v0.5 rules. Every action is synchronous and belongs to the active seat. */
public final class Duel implements Serializable {
    private static final long serialVersionUID = 5L;
    public static final int MAX_HP = 100, HAND_LIMIT = 8, MAX_ENERGY = 10;

    public enum Lane { FORGE, NEXUS, BASTION }
    private final int[] owners = {-1, -1, -1};
    private final Card[] deployed = new Card[3];

    public int owner(Lane lane) { return owners[lane.ordinal()]; }
    public Card deployed(Lane lane) { return deployed[lane.ordinal()]; }
    public int held(int seat) {
        int count = 0;
        for (int owner : owners) if (owner == seat) count++;
        return count;
    }

    public enum Hero {
        THORNE("Thorne", "Gain 14 shield"),
        LUNA("Luna", "Gain 12 shield and recover up to 3 energy"),
        REX("Rex", "Strike for 12 damage"),
        NYX("Nyx", "Steal up to 7 shield");

        public final String title, power;
        Hero(String title, String power) {
            this.title = title;
            this.power = power;
        }
    }

    public static final int GATE_COST = 7, BREAK_DAMAGE = 2;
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
        NOVA(Element.QUANTUM, "Quantum Nova", 6, 32, 0, 0),
        SPARK(Element.FIRE, "Spark Trail", 2, 8, 2, 0),
        PHOENIX(Element.FIRE, "Phoenix Wing", 4, 15, 0, 5),
        METEOR(Element.FIRE, "Meteor Shower", 5, 24, 0, 0),
        MIST(Element.WATER, "Mist Veil", 1, 0, 3, 2),
        SURGE(Element.WATER, "Deep Surge", 4, 14, 0, 6),
        FORT(Element.EARTH, "Stone Fortress", 3, 0, 17, 0),
        QUAKE(Element.EARTH, "Fault Line", 5, 18, 8, 0),
        ROOT(Element.EARTH, "Root Snare", 2, 4, 7, 0),
        GLYPH(Element.ARCANE, "Glyph Pulse", 1, 3, 2, 0),
        AEGIS(Element.ARCANE, "Arcane Aegis", 4, 8, 14, 0),
        STAR(Element.ARCANE, "Star Bloom", 3, 7, 4, 4),
        FANG(Element.SHADOW, "Night Fang", 2, 7, 0, 3),
        VEIL(Element.SHADOW, "Eclipse Veil", 4, 12, 6, 3),
        CURSE(Element.SHADOW, "Hollow Curse", 5, 20, 0, 6),
        WISP(Element.SHADOW, "Dusk Wisp", 1, 4, 0, 1),
        ECHO(Element.QUANTUM, "Echo Beam", 2, 9, 1, 0),
        SHIFT(Element.QUANTUM, "Phase Shift", 3, 8, 8, 0),
        PRISM(Element.QUANTUM, "Prism Core", 4, 16, 4, 0),
        VORTEX(Element.QUANTUM, "Void Vortex", 5, 19, 4, 3),
        TIDE(Element.WATER, "Tidal Current", 3, 10, 6, 0),
        RAMPART(Element.EARTH, "Rex’s Rampart", 3, 6, 12, 0),
        STARFALL(Element.ARCANE, "Luna’s Starfall", 4, 18, 0, 5),
        BULWARK(Element.QUANTUM, "Thorne’s Bulwark", 5, 10, 18, 0),
        SPHINX(Element.SHADOW, "Nyx’s Riddle", 6, 24, 6, 4);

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
        private static final long serialVersionUID = 5L;
        State sentinel = State.PENDING;
        int bias;
        int hp = MAX_HP, shield, fatigue, discarded;
        final ArrayList<Card> deck = new ArrayList<>();
        final ArrayList<Card> hand = new ArrayList<>();

        final Hero hero;
        final EnumSet<Element> elements = EnumSet.noneOf(Element.class);
        final EnumSet<Card> played = EnumSet.noneOf(Card.class);
        boolean used;
        int gate, damageTaken;

        Seat(Random random, Hero hero, int[] list) {
            this.hero = hero;
            deck.addAll(DeckList.expand(list));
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

    private final int threshold;
    private boolean questWin;
    private String gateEvent = "";
    private String actions = "", previous = "";

    public Duel(long seed) { this(seed, Hero.THORNE, Hero.REX); }

    public Duel(long seed, Hero first, Hero second) {
        this(seed, first, second, BREAK_DAMAGE);
    }

    Duel(long seed, Hero first, Hero second, int threshold) {
        this(seed, first, second, threshold, DeckList.starter(), DeckList.starter());
    }

    public Duel(long seed, Hero first, Hero second, int[] one, int[] two) {
        this(seed, first, second, BREAK_DAMAGE, one, two);
    }

    private Duel(long seed, Hero first, Hero second, int threshold, int[] one, int[] two) {
        this.threshold = threshold;
        random = new Random(seed);
        seats = new Seat[]{new Seat(random, first, one), new Seat(random, second, two)};
        seats[1].shield = 8;
    }

    void addBossArmor(int amount) { seats[1].shield += amount; }

    public Hero hero(int seat) { return seats[seat].hero; }
    public boolean used(int seat) { return seats[seat].used; }
    public boolean played(int seat, Card card) { return seats[seat].played.contains(card); }
    public int charges(int seat) { return seats[seat].elements.size(); }
    public boolean charged(int seat, Element e) { return seats[seat].elements.contains(e); }
    public int damageTaken(int seat) { return seats[seat].damageTaken; }
    public int gate(int seat) { return seats[seat].gate; }
    public boolean questWin() { return questWin; }
    public String gateEvent() { return gateEvent; }
    public String previous() { return previous; }

    private void record(String action) {
        actions += (actions.isEmpty() ? "" : " · ") + action;
    }

    public boolean canPower() {
        if (covered || winner >= 0 || used(active)) return false;
        if (hero(active) == Hero.LUNA) return energy < capacity();
        return hero(active) != Hero.NYX || shield(1 - active) > 0;
    }

    public boolean power() {
        if (!canPower()) return false;
        Seat self = seats[active], enemy = seats[1 - active];
        self.used = true;
        record(self.hero.title + " power");
        switch (self.hero) {
            case THORNE: self.shield += 14; break;
            case LUNA: self.shield += 12; energy = Math.min(capacity(), energy + 3); break;
            case REX: hit(enemy, 12); break;
            case NYX:
                int taken = Math.min(7, enemy.shield);
                enemy.shield -= taken;
                self.shield += taken;
                break;
        }
        if (enemy.hp == 0) winner = active;
        message = self.hero.title + " · " + self.hero.power;
        return true;
    }

    public boolean canOpen() {
        return !covered && winner < 0 && gate(active) == 0
                && charges(active) >= 3 && energy >= GATE_COST;
    }

    public boolean openGate() {
        if (!canOpen()) return false;
        energy -= GATE_COST;
        seats[active].gate = 2;
        record("Opened portal");
        message = "Defend your portal for two enemy turns.";
        return true;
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
        record("Entangled");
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
        if (target != seats[active] && target.gate > 0) {
            target.damageTaken += lost;
            if (target.damageTaken >= threshold) {
                target.gate = 0;
                target.elements.clear();
                gateEvent = "Turn " + turn + ": P" + (2 - active) + " portal broken.";
                record("Broke portal");
            }
        }
        return lost;
    }

    public boolean observe() {
        if (!canObserve()) return false;
        record("Observed");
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

    public int damage(Card card, Lane lane) {
        return damage(card) + (lane == Lane.FORGE && card.damage > 0 ? 2 : 0);
    }

    public int protection(Card card, Lane lane) {
        return protection(card) + (lane == Lane.BASTION && card.shield > 0 ? 2 : 0);
    }

    public boolean play(int slot) { return play(slot, Lane.NEXUS); }

    public boolean play(int slot, Lane lane) {
        if (lane == null || !canPlay(slot)) return false;
        Seat self = seats[active], target = seats[1 - active];
        Card card = self.hand.remove(slot);
        self.elements.add(card.element);
        self.played.add(card);
        owners[lane.ordinal()] = active;
        deployed[lane.ordinal()] = card;
        record(card.title + " → " + lane);
        self.discarded++;
        energy -= cost(card);
        if (self.sentinel == State.PENDING) {
            int shift = card.element == Element.FIRE ? 20 : card.element == Element.WATER ? -20 : 0;
            self.bias = Math.max(-40, Math.min(40, self.bias + shift));
        }
        int blocked = Math.min(target.shield, damage(card, lane));
        int lost = hit(target, damage(card, lane));
        self.shield += protection(card, lane);
        int restored = Math.min(MAX_HP - self.hp, card.heal);
        self.hp += restored;
        message = card.title + "  •  " + lost + " damage, " + blocked + " blocked, +"
                + protection(card, lane) + " shield, +" + restored + " HP";
        if (target.hp == 0) winner = active;
        return true;
    }

    public boolean endTurn() {
        if (covered || winner >= 0) return false;
        previous = actions.isEmpty() ? "Passed" : actions;
        actions = "";
        active = 1 - active;
        Seat returning = seats[active];
        returning.damageTaken = 0;
        if (returning.gate > 0 && --returning.gate == 0) {
            winner = active;
            questWin = true;
            message = "Portal defended for two enemy turns.";
            return true;
        }
        // Captures pay off only after the opponent had a chance to contest them.
        if (owner(Lane.NEXUS) == active) returning.hp = Math.min(MAX_HP, returning.hp + 2);
        if (held(active) >= 2) returning.shield += 3;
        turn++;
        if ((turn - 1) % 6 == 0) enterRoom();
        energy = capacity();
        covered = true;
        // Both players draw from their second turn.
        message = turn <= 2 ? "Play a card or end your turn." : seats[active].draw();
        if (hp(active) == 0) {
            winner = 1 - active;
            covered = false;
        }
        return true;
    }
}
