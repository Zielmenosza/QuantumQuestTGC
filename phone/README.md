# Quantum Quest phone test • 0.6.2

This standalone Android 8+ test target uses the system WebView and bundled local files. Its application ID is `za.quantumquest.fracture062`. It requests no permissions and includes no network service or JavaScript bridge. It uses the original atlas and extracts 34 base card definitions from Duel.java. The JavaScript rules and AI are a separate implementation for phone testing. Bot decisions, animation, sound and UI differ from the Compose target.

## Build and test

Use Python 3 with cryptography, Node 20+ and unzip from the repository root.

```sh
python3 phone/package_android.py quest.apk
python3 phone/verify.py quest.apk
tmp=$(mktemp -d)
unzip -q quest.apk 'assets/*' -d "$tmp"
node phone/check.cjs "$tmp/assets"
```

The packager builds a minimal WebView activity, binary manifest and APK v2 signature without Gradle. It creates a new ephemeral test key on every build. This is for one-off tests only. A different test certificate prevents in-place upgrades. Removing the app deletes local campaign and deck progress. The package is independent of both native app IDs.

To check an emulator or connected Android device with current Android System WebView, use `adb install quest.apk`, then `adb shell am start -W -n za.quantumquest.fracture062/.Game`. Check that Start duel opens the three lanes, then play a card and end a turn. Keep the device in one orientation during a match. Recreating the activity restarts the current match. Exploration, deck choices, settings and campaign progress persist when WebView local storage is available.

The package checker validates the single RSA signer, digests and file structures. It does not replace Android's package manager or the Android build tools. GitHub Actions also runs apksigner and attempts an emulator launch. The original Android and offline Compose builds remain separate jobs.

## The Fracture • v0.6.2

Install **Quest Echoes** beside Quest Vault. Saves are separate. On the simulated map pick two different sites, then visit the beacon. A Rift favours cards, a Citadel heroes and a Vault relics. The beacon chooses one category at random. No GPS or accounts are required.

Collection → Unlocks lists 10 field designs. A design unlocks gameplay once. Equip one relic for exploration, choose a hero for Player 1 or swap new cards into your deck. One unlock allows up to three deck copies. Win a solo or campaign duel for 5 shards. Craft missing ordinary designs for 20 shards (Common) or 80 (Rare).

Collection → Inventory keeps each scanned or crafted edition with a save-local serial, time, sector and source. Tap a serial to star it. Duplicates also pay 3, 8 or 40 bonus shards by design group. Combat stats are independent of edition. There are no transfers, forfeits or globally unique numbers.

| Edition | Standard scan before protection | Design |
|---|---:|---|
| Common | 64.8889% | Rift Spark, Glass Tide, Iris or Echo Lens |
| Uncommon | 25% | Same as Common |
| Rare | 8% | Night Lantern, Vesper or Star Compass |
| Epic | 2% | Same as Rare |
| Legendary | 0.1% | Sun Eater, The Observer or Hourglass of Nyx |
| Mythical | 0.01% | Same as Legendary |
| Celestial | 0.001% | Same as Legendary |
| Singularity | 0.0001% | Same as Legendary |

Rare and Epic combined are 10% at normal sites, 25% at a beacon or 40% with Focus (3 shards). This moves probability from Common to Rare. Legendary and higher can appear anywhere. These three designs do not repeat until you own all three. A hit resets the protection counter. After 300 misses, Legendary gains 0.01 percentage points each scan, taken from Common. Scan 600 guarantees Legendary or higher. The three top rates always stay fixed. Average wait for Legendary or better is 337.25 scans.

Collection → Odds lab simulates 1,000 or 1,000,000 standard scans starting with zero misses, applying protection, without touching inventory or the live counter. Probability checks enumerate every ticket in the million-ticket range.

## Thorne and Quantum Echoes • phone edition

Choose **Learn with Thorne**. Follow eight highlighted moves against Rex. The opening hands are fixed, the Sentinel roll is live, and the lesson ends after Observe. Exit or replay without affecting decks, selected heroes, campaign or exploration. Your first completion awards 20 Echoes. Replays have no payout.

Open **Collection → Echo Forge**. Craft a missing Common for 20 Echoes or a Rare for 80, or exchange 10 Echoes for 3 shards. Review the remaining balance before confirming. The existing shard recipes are still available in Unlocks. Neither crafting route changes scan odds. No Legendary or higher recipes, card loss or player transfers.

Play at least one card and finish a Solo or Campaign match for 15 Echoes on victory or 10 on defeat. Solo and Campaign wins still award 5 shards. Local matches, abandoned duels and simulated scans never award Echoes. These are offline playtest values.
