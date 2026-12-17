# Quantum Quest v0.3 | Solo and local duels

Choose Start New Game, cycle the mode and both heroes, then start a duel. Solo defaults to Normal and runs the opponent's turn locally when you end yours. Pass and play keeps the handoff screen. The [Sentinel and room rules](local-duel-v0.2.md) still apply.

Both decks contain one copy of each of 30 duel cards, five per element. Each player draws five with an affordable opening play. Player 2 begins with eight shield. The original six-card catalogue remains separate.

## Hero powers

Each hero can act once per duel without spending energy.

| Hero | Effect |
| --- | --- |
| Thorne | Gain 14 shield |
| Luna | Recover up to 3 spent energy and gain 12 shield. Spend energy first. |
| Rex | Deal 12 damage against shield first |
| Nyx | Transfer up to 7 opposing shield to yourself. Requires opposing shield. |

## Portal race

Play cards of three distinct elements. Spend seven energy to open the portal, then defend it through two enemy turns. Losing at least two HP to attacks during a single enemy turn breaks the portal and clears its charges. Shielded damage does not count. The damage counter resets between enemy turns. Rebuild using three elements to try again. A defended portal wins before the next draw. Reducing the opponent to zero HP still wins immediately.

## Bot and calibration

Easy follows hand order and can play a second card on even rounds. Normal scores individual cards and plays up to two. Hard compares affordable subsets of up to eight cards, scores lethal damage and portal threats, and can entangle. All levels use the same legal actions and have no access to opposing hands through the bot interface.

From the repository root with JDK 17, run

```sh
javac -d build/duel app/src/main/java/com/example/quantumquest/duel/*.java app/src/test/java/com/example/quantumquest/duel/{DuelChecks,BalanceLab}.java
java -cp build/duel com.example.quantumquest.duel.DuelChecks
java -cp build/duel com.example.quantumquest.duel.BalanceLab
```

BalanceLab compares 11 damage thresholds using 1,200 seeded duels each. It recommends the threshold nearest 25% quest wins and reports per-card and hero results at the configured setting. It never edits the live game. The 4,800-game report reuses calibration seeds and swaps hero seats. Normal plays Normal and Hard plays Hard. These simulations measure bot behaviour and need human playtesting.

At two HP, Player 1 won 51.9%, portals decided 26.5%, and games averaged 22.1 turns. At least one portal broke in 4,745 matches. Arcane Comet, Quantum Nova and Fault Line exceeded the 58% win-when-played review threshold. Finishing cards can have high conditional rates because they are played in winning positions.

On Android, check all four modes, rotate after using a power, verify the AI hand stays hidden, and try both winning routes. Start a fresh duel when upgrading from v0.2 because the serialized match format changed.
