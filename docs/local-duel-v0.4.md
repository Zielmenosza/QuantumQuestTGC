# Quantum Quest v0.4 | Three lanes

Choose a mode and heroes as in [v0.3](local-duel-v0.3.md). Start a fresh duel after updating because the saved match format has changed.

## Collection and decks

Open either player's deck from setup. All 30 duel cards are available immediately. Remove a copy before adding another when the deck is full. Save a 30-card deck with up to three copies per type and at least one card costing one or two energy. Reset restores the starter list in the editor. Cancel discards the draft. The two saved lists are local to this device and the rival list also applies to the AI.

## Battlefield

Tap a lane, swipe horizontally through the hand and play a card. The hand shows current room and selected lane adjustments. The last card played in a lane claims it immediately. Cards resolve once and enter the discard count. The emblem left behind marks control and does not attack again. The lane choice returns to Nexus each turn.

| Lane | Effect |
| --- | --- |
| Forge | Add 2 damage to damaging cards |
| Nexus | Recover 2 HP if still held at the start of your next turn |
| Bastion | Add 2 shield to cards that grant shield |

Holding two or more lanes at the start of your turn gives 3 shield. These bonuses apply before drawing. Portal victory resolves first. Powers and observation do not capture lanes. Open **Sentinels · Hero power · Portal** to use those actions. The public rival summary records deployments. Local card plays and observations trigger transient visual effects. The AI resolves its entire turn together.

## Verification

Run the [JDK checks](local-duel-v0.3.md#bot-and-calibration) and the debug build with Gradle 8.7, JDK 17 and Android SDK 34. Use the following command from the repository root.

```sh
gradle --no-daemon :app:assembleDebug :app:testDebugUnitTest
```

Seeded v0.4 self-play with the starter decks produced 53.1% first-player wins and 24.2% portal victories over 4,800 games. Hard won 724 of 1,200 against Normal. Normal won 918 of 1,200 against Easy. These are bot results. Human playtesting should check first-player advantage and whether Normal is too hard a step up from Easy.

For device verification, edit both lists, relaunch, confirm persistence, contest each lane, observe an entangled pair, rotate with an open hand, and check handoff privacy. Confirm controls remain reachable with large system text.
