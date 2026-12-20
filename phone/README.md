# Quantum Quest phone test • 0.6.0

This standalone Android 8+ test target uses the system WebView and bundled local files. Its application ID is `za.quantumquest.fracture`. It requests no permissions and includes no network service or JavaScript bridge. It uses the original atlas and extracts 34 base card definitions from Duel.java. The JavaScript rules and AI are a separate implementation for phone testing. Bot decisions, animation, sound and UI differ from the Compose target.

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

To check an emulator or connected Android device with current Android System WebView, use `adb install quest.apk`, then `adb shell am start -W -n za.quantumquest.fracture/.Game`. Check that Start duel opens the three lanes, then play a card and end a turn. Keep the device in one orientation during a match. Recreating the activity restarts the current match. Exploration, deck choices, settings and campaign progress persist when WebView local storage is available.

The package checker validates the single RSA signer, digests and file structures. It does not replace Android's package manager or the Android build tools. GitHub Actions also runs apksigner and attempts an emulator launch. The original Android and offline Compose builds remain separate jobs.

## The Fracture • phone edition 0.6

Install **Quest Fracture** alongside 0.5.1. The new app starts with separate data. The map is simulated and local. No GPS, steps, accounts, online trading or global scarcity. This feature lives in the phone build only.

Choose **Explore the Fracture**. Pick two sites per sector, one at a time, then visit the beacon. Rifts favour cards, Citadels favour heroes and Vaults favour relics. Observe is free. Focus spends 3 shards and raises the conditional rare chance to 40% from 10% (25% at the beacon). Both give the same super-rare roll first. A new sector shuffles sites and rolls the beacon category.

Every observation gives at least one shard. Duplicates give 3, 8 or 40 additional shards by tier. Win a campaign or solo duel for 5. In Collection, craft field finds for 20 and rare finds for 80. Select a hero for Player 1 or equip one relic. In My deck, remove a card before adding a discovery. New cards are at the bottom. The phone pool now has 38 cards and seven heroes.

### Super-rare schedule

Each scan independently draws against the current chance. On a hit, randomly choose an unowned Sun Eater (card), The Observer (hero) or Hourglass of Nyx (relic), with equal weights. After all three, repeats convert to shards. Only a hit resets the counter. Progress is saved locally across sectors and restarts where storage is available.

* Scans 1 through 300 have a 0.10% chance each, about 1 in 3,000 for a particular first prize.
* From scan 301 through 599, add 0.01 percentage points per attempt. Scan 600 always succeeds.
* Multiply the miss probabilities through scan N and subtract from 1 to obtain the chance of at least one hit. The test harness evaluates the live odds function.

| Scans per player | First hit by then | Expected players with a hit per 1,000 |
|---:|---:|---:|
| 10 | 0.996% | 10 |
| 100 | 9.521% | 95 |
| 300 | 25.929% | 259 |
| 379 | 50.160% | 502 |
| 490 | 90.155% | 902 |
| 600 | 100% | 1,000 |

At 100 scans each, expect about 10 of 100 testers, 952 of 10,000 players or 9,521 of 100,000 players to have found at least one. These are hypothetical cohorts, not measured users. Established adjacent Android games [Orna](https://play.google.com/store/apps/details?id=playorna.com.orna) and [Card Crawl](https://play.google.com/store/apps/details?id=com.tinytouchtales.cardcrawl) both list 1M+ lifetime downloads. That gives little evidence about early active players for a new game.

Mean wait is 344.79 scans per prize. All three take about 1,034 scans on average and at most 1,800 scans. At 10 scans daily, the median first find takes 38 days. No daily limit applies. Test actual scans per session before tuning for walking. Rapid tapping will compress this schedule. Offline saves are for playtesting, not a trusted competitive economy.
