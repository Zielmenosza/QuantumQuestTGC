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
            check(game.hp(attacker) == 100 && game.hp(1 - attacker) == (attacker == 0 ? 100 : 96));
            check(game.shield(1 - attacker) == (attacker == 0 ? 4 : 0) && !game.observe());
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
                check(seed < 1000);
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

    private static void heroesAndGate() throws Exception {
        check(Duel.Card.values().length == 34);
        for (Duel.Hero hero : Duel.Hero.values()) {
            Duel game = new Duel(41, hero, Duel.Hero.REX);
            check(!game.power() && !game.openGate() && game.reveal());
            if (hero == Duel.Hero.LUNA) check(!game.power() && game.observe());
            int shield = game.shield(0);
            check(game.power() && !game.power() && copy(game).used(0));
            switch (hero) {
                case THORNE: check(game.shield(0) == 14); break;
                case REX: check(game.hp(1) == 96); break;
                case LUNA: check(game.energy() == 2 && game.shield(0) == shield + 12); break;
                case NYX: check(game.shield(0) == 7 && game.shield(1) == 1); break;
            }
        }
        boolean defended = false, broken = false;
        for (int seed = 0; seed < 100 && !(defended && broken); seed++) {
            Duel g = new Duel(seed);
            check(g.reveal() && !g.openGate());
            while (g.turn() < 11) {
                if (g.active() == 0) {
                    for (int i = g.count(0) - 1; i >= 0; i--) {
                        if (!g.charged(0, g.hand().get(i).element)) g.play(i);
                    }
                }
                advance(g, g.turn() + 1);
            }
            if (!g.canOpen()) continue;
            check(g.openGate() && !g.openGate() && g.energy() == 0);
            advance(g, 12);
            Duel save = copy(g);
            if (save.shield(0) <= 10) {
                check(save.power() && save.gate(0) == 0 && save.charges(0) == 0);
                broken = true;
            }
            advance(g, 13);
            check(g.gate(0) == 1 && g.winner() < 0);
            advance(g, 14);
            check(g.endTurn() && g.questWin() && g.winner() == 0 && g.hp(1) > 0);
            check(!g.power() && !g.openGate() && !g.endTurn());
            defended = true;
        }
        check(defended && broken);
    }

    private static void compare(DuelBot.Level high, DuelBot.Level low) {
        int won = 0;
        for (int i = 0; i < 1200; i++) {
            Duel g = new Duel(i / 2, Duel.Hero.values()[i / 2 % 4], Duel.Hero.values()[i / 8 % 4]);
            int seat = i % 2;
            while (g.winner() < 0) {
                int turn = g.turn();
                DuelBot.takeTurn(g, g.active() == seat ? high : low);
                check(g.winner() >= 0 || (g.covered() && g.turn() == turn + 1 && turn < 80));
                verify(g);
            }
            if (g.winner() == seat) won++;
        }
        System.out.println(high + " vs " + low + ": " + won + "/1200");
    }

    private static void battlefield() throws Exception {
        int[] list = DeckList.starter();
        list[Duel.Card.EMBER.ordinal()] = 3;
        list[Duel.Card.NOVA.ordinal()] = list[Duel.Card.COMET.ordinal()] = 0;
        check(java.util.Arrays.equals(list, DeckList.decode(DeckList.encode(list))));
        check(java.util.Arrays.equals(DeckList.starter(), DeckList.decode("UNKNOWN,")));
        int[] illegal = list.clone();
        illegal[0] = 4;
        illegal[1] = 0;
        check(!DeckList.error(illegal).isEmpty());
        int[] costly = new int[list.length];
        int remaining = 30;
        for (Duel.Card c : Duel.Card.values()) {
            if (c.cost > 2 && remaining > 0) {
                costly[c.ordinal()] = 3;
                remaining -= 3;
            }
        }
        check(remaining == 0 && !DeckList.error(costly).isEmpty());
        try {
            new Duel(0, Duel.Hero.REX, Duel.Hero.LUNA, costly, list);
            throw new AssertionError("Accepted a deck without an opening play");
        } catch (IllegalArgumentException expected) {
            check(!expected.getMessage().isEmpty());
        }

        Duel.Lane forge = Duel.Lane.FORGE, nexus = Duel.Lane.NEXUS, bastion = Duel.Lane.BASTION;
        Duel game = new Duel(18, Duel.Hero.THORNE, Duel.Hero.REX, list, DeckList.starter());
        check(!game.play(0, forge) && game.owner(forge) == -1 && game.reveal());
        check(!game.play(0, null) && game.count(0) == 5);
        check(game.damage(Duel.Card.EMBER, forge) == 10);
        check(game.damage(Duel.Card.WARD, forge) == 0);
        check(game.protection(Duel.Card.WARD, bastion) == 8);
        check(game.protection(Duel.Card.EMBER, bastion) == 0);
        check(game.play(0, nexus) && game.owner(nexus) == 0);
        advance(game, 2);
        check(game.power());
        int wounded = game.hp(0);
        Duel contest = copy(game);
        check(contest.play(0, nexus) && contest.owner(nexus) == 1);
        int before = contest.hp(0);
        advance(contest, 3);
        check(contest.hp(0) == before);
        advance(game, 3);
        check(game.hp(0) == wounded + 2);
        int slot = 0;
        while (!game.canPlay(slot) && slot < game.count(0)) slot++;
        check(game.play(slot, forge) && game.held(0) == 2);
        int shield = game.shield(0);
        advance(game, 5);
        check(game.shield(0) == shield + 3);
        check(copy(game).deployed(forge) == game.deployed(forge));

        for (int seed = 0; seed < 300; seed++) {
            Duel duel = new Duel(seed, Duel.Hero.LUNA, Duel.Hero.NYX, list, DeckList.starter());
            while (duel.winner() < 0) {
                check(duel.turn() < 80);
                DuelBot.takeTurn(duel, DuelBot.Level.HARD);
                verify(duel);
                check(!duel.played(0, Duel.Card.NOVA) && !duel.played(0, Duel.Card.COMET));
            }
        }
        System.out.println("Passed lane captures, bonuses, deck validation and 300 custom duels");
    }

    private static void campaign() throws Exception {
        int[] deck = DeckList.starter();
        int cleared = 0;
        for (Campaign.Stage stage : Campaign.Stage.values()) {
            int index = stage.ordinal();
            check(Campaign.legal(deck, cleared));
            check(!Campaign.unlocked(stage.reward, cleared));
            check(Campaign.after(cleared, index, 1) == cleared);
            check(Campaign.after(cleared, index + 1, 0) == cleared);
            if (index > 0) {
                try {
                    Campaign.start(100, 0, index, Duel.Hero.LUNA, DeckList.starter());
                    throw new AssertionError("Stage skip");
                } catch (IllegalArgumentException expected) { /* Locked */ }
            }
            int wins = 0;
            for (int seed = 0; seed < 250; seed++) {
                Duel g = Campaign.start(seed, cleared, index, Duel.Hero.THORNE, deck);
                check(g.hero(1) == stage.rival && g.shield(1) == 8 + stage.armor);
                if (seed == 0) g = copy(g);
                while (g.winner() < 0) {
                    check(g.turn() < 80);
                    DuelBot.takeTurn(g, g.active() == 0 ? DuelBot.Level.HARD : stage.level);
                    verify(g);
                }
                if (g.winner() == 0) wins++;
            }
            check(wins > 0);
            System.out.println(stage.title + " player wins: " + wins + "/250");
            deck[index]--;
            deck[stage.reward.ordinal()]++;
            check(!Campaign.legal(deck, cleared));
            cleared = Campaign.after(cleared, index, 0);
            check(Campaign.after(cleared, index, 0) == cleared);
            check(Campaign.legal(DeckList.decode(DeckList.encode(deck)), cleared));
        }
        check(cleared == 4);
    }

    public static void main(String[] args) throws Exception {
        campaign();
        battlefield();
        compare(DuelBot.Level.HARD, DuelBot.Level.NORMAL);
        compare(DuelBot.Level.NORMAL, DuelBot.Level.EASY);
        heroesAndGate();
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
