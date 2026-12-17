package com.example.quantumquest.duel;

/** Progress is the number of first clears. A replay can never skip or duplicate a reward. */
public final class Campaign {
    private Campaign() {}
    public enum Stage {
        CAUSEWAY("Glass Causeway", Duel.Hero.REX, DuelBot.Level.EASY, Duel.Card.RAMPART, 0),
        SPIRE("Starlight Spire", Duel.Hero.LUNA, DuelBot.Level.NORMAL, Duel.Card.STARFALL, 0),
        KEEP("Prism Keep", Duel.Hero.THORNE, DuelBot.Level.NORMAL, Duel.Card.BULWARK, 6),
        GATE("Black Sun Gate", Duel.Hero.NYX, DuelBot.Level.HARD, Duel.Card.SPHINX, 24);

        public final String title;
        public final Duel.Hero rival;
        public final DuelBot.Level level;
        public final Duel.Card reward;
        public final int armor;
        Stage(String title, Duel.Hero rival, DuelBot.Level level, Duel.Card reward, int armor) {
            this.title = title;
            this.rival = rival;
            this.level = level;
            this.reward = reward;
            this.armor = armor;
        }
    }

    public static int clamp(int cleared) { return Math.max(0, Math.min(cleared, Stage.values().length)); }

    public static int after(int cleared, int stage, int winner) {
        int old = clamp(cleared);
        return stage == old && winner == 0 ? clamp(old + 1) : old;
    }

    public static boolean unlocked(Duel.Card card, int cleared) {
        for (Stage s : Stage.values()) if (card == s.reward) return cleared > s.ordinal();
        return true;
    }

    public static boolean legal(int[] list, int cleared) {
        if (!DeckList.error(list).isEmpty()) return false;
        for (Duel.Card card : Duel.Card.values()) {
            if (list[card.ordinal()] > 0 && !unlocked(card, cleared)) return false;
        }
        return true;
    }

    public static Duel start(long seed, int cleared, int stage, Duel.Hero hero, int[] list) {
        if (stage < 0 || stage >= Stage.values().length || stage > clamp(cleared) || !legal(list, cleared))
            throw new IllegalArgumentException("Locked stage or deck");
        Stage encounter = Stage.values()[stage];
        int[] enemy = DeckList.starter();
        for (int i = 0; i < stage; i++) {
            enemy[Duel.Card.values()[i + 10].ordinal()]--;
            enemy[Stage.values()[i].reward.ordinal()]++;
        }
        Duel duel = new Duel(seed, hero, encounter.rival, list, enemy);
        duel.addBossArmor(encounter.armor);
        return duel;
    }
}
