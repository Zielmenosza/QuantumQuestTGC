# Quantum Quest v0.5 | Black Sun Gate

Choose the mode button until Campaign appears. Tap the stage button to replay an unlocked encounter. The player uses the saved first deck. Campaign opponents have fixed decks, so editing the rival deck only affects ordinary duels.

| Stage | Rival | AI | Extra shield | First clear |
| --- | --- | --- | ---: | --- |
| Glass Causeway | Rex | Easy | 0 | Rex’s Rampart |
| Starlight Spire | Luna | Normal | 0 | Luna’s Starfall |
| Prism Keep | Thorne | Normal | 6 | Thorne’s Bulwark |
| Black Sun Gate | Nyx | Hard | 24 | Nyx’s Riddle |

A win by combat or portal unlocks one card for both local deck editors. Replace another card to include the reward. Each editor retains the existing 30-card size and three-copy limit. Original cards remain available. Progress is stored on the device per application ID. Start a new match after upgrading. Old decks are read by card name.

Combat sounds can be switched off independently of the original app's background track. The 30 original cards use distinct illustrations from the generated WebP sheet. The four reward cards use their heroes' portraits.

## Debug APK

The standalone offline build starts directly in the duel setup. It shares the duel source and artwork with the original app. It omits login, the separate legacy catalogue and background music. It can be installed alongside the original app. Use JDK 17, Gradle 8.7, Android SDK 34 and platform tools.

From the repository root on Windows with a connected device or running emulator:

```powershell
gradle -p offline assembleDebug testDebugUnitTest
adb install -r .\offline\build\outputs\apk\debug\offline-debug.apk
adb shell am start -W -n com.example.quantumquest.offline/com.example.quantumquest.OfflineActivity
```

On Linux with Gradle installed:

```sh
gradle -p offline assembleDebug testDebugUnitTest
bash offline/smoke.sh
```

The branch workflow builds the original app separately. The offline job uploads the debug APK before checking installation and looking for the Start duel control on an API 34 emulator. Check the install step separately from artifact availability. Debug signing keys may differ between runners.

## Engine checks

Run the [engine commands](local-duel-v0.3.md#bot-and-calibration). Campaign tests use a Hard Thorne bot over 250 seeds per stage, with the previous stages' rewards added to its deck. Victories were 204, 156, 148 and 147 respectively. These results check reachability with a specific strategy. Human difficulty can vary. On device, verify an unlock survives relaunch, press the power control for each hero, toggle sound, and inspect both hand and collection art.
