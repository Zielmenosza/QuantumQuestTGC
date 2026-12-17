# Quantum Quest phone test • 0.5.1

This standalone Android 8+ test target uses the system WebView and bundled local files. Its application ID is `za.quantumquest.playtest`. It requests no permissions and includes no network service or JavaScript bridge. It uses the original atlas and extracts all 34 card definitions from Duel.java. The JavaScript rules and AI are a separate implementation for phone testing. Bot decisions, animation, sound and UI differ from the Compose target.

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

To check an emulator or connected Android device with current Android System WebView, use `adb install quest.apk`, then `adb shell am start -W -n za.quantumquest.playtest/.Game`. Check that Start duel opens the three lanes, then play a card and end a turn. Keep the device in one orientation during a match. Recreating the activity restarts the current match. Only deck choices, settings and campaign progress persist when WebView local storage is available.

The package checker validates the single RSA signer, digests and file structures. It does not replace Android's package manager or the Android build tools. GitHub Actions also runs apksigner and attempts an emulator launch. The original Android and offline Compose builds remain separate jobs.
