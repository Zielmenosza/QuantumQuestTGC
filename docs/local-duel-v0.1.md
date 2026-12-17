# Quantum Quest v0.1 local duel

Choose Start New Game. Two people share one device. Hand it over before pressing Reveal my hand. The original card catalogue is available during handoff. The duel uses ten separate training cards so the future quest and quantum rules can evolve independently.

Each player starts with 100 HP, a shuffled deck of three copies of each training card and five cards in hand. One affordable card is guaranteed. Play any number of affordable cards or end the turn. Energy resets to two on each player's first turn and increases by one each round up to ten.

Shields persist and absorb damage before HP. Healing stops at 100 HP. Each player draws from their second turn onward. A ninth card is discarded. Empty draws cost 5 HP, then 10, then 15 and so on, ignoring shields. Zero HP ends play immediately. New duel deals fresh hands.

## Verification

Run the Android unit test with `./gradlew :app:testDebugUnitTest --tests com.example.quantumquest.duel.DuelTest` or run the engine checks independently with JDK 17 from the repository root.

```sh
javac -d build/duel app/src/main/java/com/example/quantumquest/duel/Duel.java app/src/test/java/com/example/quantumquest/duel/DuelChecks.java
java -cp build/duel com.example.quantumquest.duel.DuelChecks
```

On Android, verify opening the catalogue and returning, playing a card, rotating the device, handing over with no cards visible, and starting a new duel after victory. The native C++ demo is separate from the Android duel.
