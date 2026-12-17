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
            check(game.reveal() && !game.reveal() && game.energy() == game.capacity());
            int me = game.active(), other = 1 - me;
            check(!game.play(-1) && !game.play(game.count(me)));
            if (game.turn() <= 2) {
                check(game.count(me) == 5 && game.remaining(me) == 25);
                check(game.hand().stream().anyMatch(c -> c.cost <= 2));
            }
            while (!pass && game.winner() < 0 && !game.hand().isEmpty()) {
                int n = game.count(me), start = choices.nextInt(n);
                int energy = game.energy();
                boolean played = false;
                for (int i = 0; i < n; i++) {
                    int slot = (start + i) % n;
                    Duel.Card card = game.hand().get(slot);
                    if (card.cost > energy) {
                        check(!game.play(slot) && game.energy() == energy && game.count(me) == n);
                        continue;
                    }
                    int hp = game.hp(other), block = game.shield(other);
                    int own = game.hp(me), shield = game.shield(me);
                    check(game.play(slot));
                    check(game.hp(other) == Math.max(0, hp - Math.max(0, card.damage - block)));
                    check(game.shield(other) == Math.max(0, block - card.damage));
                    check(game.hp(me) == Math.min(100, own + card.heal));
                    check(game.shield(me) == shield + card.shield);
                    check(game.energy() == energy - card.cost && game.count(me) == n - 1);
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
        if (pass) check(game.turn() == 63 && game.winner() == 1 && game.count(0) == 8);
    }

    public static void main(String[] args) throws Exception {
        Duel game = new Duel(123);
        game.reveal();
        check(game.play(0));
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ObjectOutputStream out = new ObjectOutputStream(bytes)) { out.writeObject(game); }
        try (ObjectInputStream in = new ObjectInputStream(new ByteArrayInputStream(bytes.toByteArray()))) {
            Duel restored = (Duel) in.readObject();
            check(restored.energy() == game.energy() && restored.hand().equals(game.hand()));
            check(restored.endTurn());
        }
        match(0, true);
        for (int seed = 0; seed < 10000; seed++) match(seed, false);
        System.out.println("Passed 10000 simulated duels, pass-only fatigue and state restoration.");
    }
}
