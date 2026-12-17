# Quantum Quest v0.2 | Local duel

Start a new duel and reveal your hand. Both players have a Quantum Sentinel in addition to the existing 30-card deck. Its state is public, while the hand stays private. You can leave your Sentinel unresolved across turns.

## Observation

Spend one energy to resolve your Sentinel once. Strike deals 12 damage through the normal shield rules. Guard adds 8 shield. Each starts at 50%. Playing Fire shifts your pending Sentinel 20 percentage points toward Strike. Water shifts it 20 toward Guard. Each player's accumulated shift is capped at ±40 points. Resolved Sentinels cannot reroll or collect new shifts.

## Entanglement

When both Sentinels are pending, either player can link them for free. The link lasts until either player observes. Subtract the rival's shift from your own, add 50, and clamp the Strike chance to 10–90%. Your rival has the complementary chance. A single roll resolves both. One player guards before the other strikes. The observing player can lose the duel.

For example, play Ember and entangle before observing. Against an unchanged rival you have a 70% chance to strike. If you wait and they play Fire too, the odds return to 50%. With no prior shields a linked strike removes 4 HP after guard, compared with 12 for an independent strike.

## Shared rooms

A round is one turn per player. Each room lasts three rounds and affects both players. Current card values include room adjustments.

| First cycle | Room | Rule |
| --- | --- | --- |
| 1–3 | Fire Chamber | Fire attacks deal 3 extra damage |
| 4–6 | Aqua Mirage | Water cards cost 1 less, minimum 1 |
| 7–9 | Stone Vault | Earth cards grant 4 extra shield |
| 10–12 | Quantum Rift | Strike deals 16 and Guard grants 12 |

The cycle repeats. Resolved Sentinels refresh at 50% on room entry. Pending Sentinels retain their shifts and any link without stacking extra copies. Other elements retain their printed effects.

## Checks

Run the [v0.1 test commands](local-duel-v0.1.md#verification). The suite now covers room rotation, linked and independent observation, handoff, elemental shifts, restoration and simulated duels. For device testing, rotate after linking, check the same odds after handoff, observe as the second player and confirm both actions lock until the next room. Check the updated Water price on turn 7.
