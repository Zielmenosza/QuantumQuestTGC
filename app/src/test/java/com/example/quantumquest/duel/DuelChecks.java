package com.example.quantumquest.duel;

import java.io.*;
import java.util.Random;

/** Run from JUnit or directly with a JDK. */
public final class DuelChecks {
    private static void check(boolean ok) {
        if (!ok) throw new AssertionError();
    }

    private static void verify(Duel game) {
        for (int seat = 0; seat < 2; seat++) {
            check(game.hp(seat) >= 0 && game.hp(seat) <= 100 && game.shield(seat) >= 0);
            check(game.count(seat) <= 8 && game.remaining(seat) >= 0);
            check(game.count(seat) + game.remaining(seat) + game.discarded(seat) == 30);
        }
        check(game.capacity() == Math.min(10, (game.turn() - 1) / 2 + 2));
        check(game.energy() >= 0 && game.energy() <= game.capacity());
    }

    private static void match(int seed, boolean pass) {
        Duel game = new Duel(seed);
        Random choices = new Random(seed + 99L);
        while (game.winner() < 0) {
            verify(game);
            check(game.turn() <= 65 && game.covered() && game.hand().isEmpty());
            check(!game.play(0) && !game.endTurn() && game.message().isEmpty());
            check(!game.observe() && !game.entangle());
            check(game.reveal() && !game.reveal() && game.energy() == game.capacity());
            int me = game.active(), other = 1 - me;
            check(!game.play(-1) && !game.play(game.count(me)));
            if (game.turn() <= 2) {
                check(game.count(me) == 5 && game.remaining(me) == 25);
                check(game.hand().stream().anyMatch(c -> c.cost <= 2));
            }
            if (!pass && seed % 2 == 0) {
                if (choices.nextBoolean()) game.entangle();
                if (game.linked()) check(game.strikeChance(0) + game.strikeChance(1) == 100);
                if (choices.nextBoolean() && game.canObserve()) {
                    int before = game.energy();
                    check(game.observe() && game.energy() == before - 1);
                    check(!game.observe() && !game.linked() && !game.entangle());
                }
            }
            while (!pass && game.winner() < 0 && !game.hand().isEmpty()) {
                int n = game.count(me), start = choices.nextInt(n);
                int energy = game.energy();
                boolean played = false;
                for (int i = 0; i < n; i++) {
                    int slot = (start + i) % n;
                    Duel.Card card = game.hand().get(slot);
                    if (game.cost(card) > energy) {
                        check(!game.play(slot) && game.energy() == energy && game.count(me) == n);
                        continue;
                    }
                    int hp = game.hp(other), block = game.shield(other);
                    int own = game.hp(me), shield = game.shield(me);
                    check(game.play(slot));
                    check(game.hp(other) == Math.max(0, hp - Math.max(0, game.damage(card) - block)));
                    check(game.shield(other) == Math.max(0, block - game.damage(card)));
                    check(game.hp(me) == Math.min(100, own + card.heal));
                    check(game.shield(me) == shield + game.protection(card));
                    check(game.energy() == energy - game.cost(card) && game.count(me) == n - 1);
                    verify(game);
                    played = true;
                    break;
                }
                if (!played) break;
            }
            if (game.winner() < 0) check(game.endTurn() && game.active() == other);
        }
        verify(game);
        check(game.hp(1 - game.winner()) == 0 && game.hp(game.winner()) > 0);
        check(!game.reveal() && !game.endTurn() && !game.play(0));
        check(!game.observe() && !game.entangle());
        if (pass) check(game.turn() == 63 && game.winner() == 1 && game.count(0) == 8);
    }

    private static Duel copy(Duel game) throws Exception {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ObjectOutputStream out = new ObjectOutputStream(bytes)) { out.writeObject(game); }
        try (ObjectInputStream in = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))) {
            return (Duel) in.readObject();
        }
    }

    private static void advance(Duel game, int turn) {
        while (game.turn() < turn) check(game.endTurn() && game.reveal());
    }

    private static void rooms() {
        Duel game = new Duel(11);
        check(game.reveal() && game.room() == Duel.Room.FIRE && game.roundsLeft() == 3);
        check(game.damage(Duel.Card.EMBER) == 8 && game.damage(Duel.Card.BOLT) == 10);
        check(game.observe() && !game.observe());
        check(game.state(1) == Duel.State.PENDING && !game.canEntangle());
        advance(game, 6);
        check(game.room() == Duel.Room.FIRE && game.nextRoom() == Duel.Room.AQUA);
        check(game.state(0) != Duel.State.PENDING);
        advance(game, 7);
        check(game.canEntangle() && game.damage(Duel.Card.EMBER) == 5);
        check(game.cost(Duel.Card.SHARD) == 1 && game.cost(Duel.Card.BOLT) == 2);
        advance(game, 13);
        check(game.cost(Duel.Card.SHARD) == 2 && game.protection(Duel.Card.WARD) == 10);
        check(game.entangle());
        advance(game, 19);
        check(game.linked() && game.strike() == 16 && game.guard() == 12);
        check(game.observe());
        advance(game, 25);
        check(game.room() == Duel.Room.FIRE && game.canEntangle());
    }

    private static void quantum() throws Exception {
        int strikes = 0;
        for (int seed = 0; seed < 1000; seed++) {
            Duel game = new Duel(seed);
            check(game.reveal() && game.strikeChance(0) == 50);
            check(game.entangle() && !game.entangle() && game.energy() == 2);
            advance(game, 2);
            Duel restored = copy(game);
            check(restored.linked() && restored.hand().equals(game.hand()));
            check(game.observe() && restored.observe());
            check(game.lastObservation().equals(restored.lastObservation()));
            int attacker = game.state(0) == Duel.State.STRIKE ? 0 : 1;
            if (attacker == 0) strikes++;
            check(game.state(1 - attacker) == Duel.State.GUARD);
            check(game.hp(attacker) == 100 && game.hp(1 - attacker) == 96);
            check(game.shield(1 - attacker) == 0 && !game.observe());
            advance(game, 3);
            check(!game.observe() && !game.entangle());
        }
        check(strikes > 400 && strikes < 600);
        for (Duel.Card card : new Duel.Card[]{Duel.Card.EMBER, Duel.Card.WAVE}) {
            int seed = 0;
            Duel game;
            do {
                game = new Duel(seed++);
                game.reveal();
                check(seed < 100);
            } while (!game.hand().contains(card));
            check(game.play(game.hand().indexOf(card)));
            int expected = card == Duel.Card.EMBER ? 70 : 30;
            check(game.strikeChance(0) == expected && game.strikeChance(1) == 50);
            check(game.entangle() && game.strikeChance(1) == 100 - expected);
            if (card == Duel.Card.WAVE) check(!game.observe());
            advance(game, 7);
            check(game.strikeChance(0) == expected && game.linked());
        }
    }

    public static void main(String[] args) throws Exception {
        rooms();
        quantum();
        Duel game = new Duel(123);
        game.reveal();
        check(game.play(0));
        Duel restored = copy(game);
        check(restored.energy() == game.energy() && restored.hand().equals(game.hand()));
        check(restored.endTurn());
        match(0, true);
        for (int seed = 0; seed < 10000; seed++) match(seed, false);
        System.out.println("Passed room cycle, element shifts, 1000 linked pairs, 10000 simulated duels, pass-only fatigue and state restoration.");
    }
}
