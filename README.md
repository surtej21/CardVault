# Aura Vault

**A private, offline vault for your cards, logins, and passwords.**

Native Android · Kotlin · No network permission · AES-256-GCM on device

![Wallet, card details and accounts mockup](docs/design-preview.png)

Design mockup with sample data. The published release and screenshots below show the earlier interface.

Aura Vault keeps sensitive personal data in a single encrypted file on the phone. There is no account, no sync, and no `INTERNET` permission in the manifest — the app has no network path, so your data cannot leave the device.

Most password managers are cloud services with an offline mode. This is the opposite: a local vault that never had a network path to begin with.

### Reminder privacy

The notification contains no account identifier, card number, issuer or expiry date. The device scheduler can see the next reminder time. Aura stores the opt-in preference outside the encrypted vault. The Android boot permission lets the system retain a pending job after restart. Turning reminders off or restoring a backup cancels the schedule. Reminders do not unlock the vault.

## Try it

The earlier published version is available from **[Releases](https://github.com/surtej21/CardVault/releases/latest)** — `aura-vault-0.2.3.apk`, 13.7 MB, arm64-v8a.

1. Open the link on an Android 11 (API 30) or newer phone and download the APK.
2. If prompted, allow your browser or file manager to install unknown apps.
3. Open **Aura Vault**, create a master password (12+ characters), and save the recovery key shown once.

The APK is signed and installs directly; there is no Play Store listing. SHA-256:

```text
468FFB829BD6A9DCC9F5CAD7F5829B6896ECC3E0B85F70706DC21ED4D70A61B8
```

This is an early prototype — use dummy data, not real payment credentials.

## Features

- **Wallet** opens on Cards. Tap a card for details or switch to Accounts. The Vault tab contains passwords and custom items. Settings includes the security review and encrypted backups.
- **Quick actions** appear when you swipe left or hold a card. Choose View, Copy (card number), or Edit. A swipe alone never copies anything. Tap the exposed card, swipe right or press Back to close the tray.
- **Card motion** tilts the face and shifts its highlight under your finger. Tap the card in details to flip it over. The reverse keeps the number and security code masked. Turn off Android animations to skip the tilt and transitions.
- **Cards** — premium card visuals, on-device OCR scanning, masked numbers, controlled CVV reveal
- **Everything else** — bank accounts, logins and passwords, and custom items in one searchable vault
- **Expiry alerts** include expired cards and cards due this month or in the next two calendar months. Tap the warning above the card stack to review affected cards. Enter a month and year such as 09/29 or 0929. Blank dates are allowed and generate no reminders.
- **Optional reminders** are off by default. Turn on Settings → Reminders → Card expiry. Android 13 and later ask for notification permission. Android schedules one generic reminder for the next relevant month, starting two months before expiry. Unlocking or editing the vault refreshes the schedule. Android can delay delivery. Unlock after a reminder to schedule the next one.
- **Card artwork** follows an offline estimate of the payment network. Visa, Mastercard, American Express, Discover and RuPay have distinct designs. Shared or unrecognized prefixes may use a neutral card. This cannot verify an issuer or identify a particular bank product.
- **Search** uses titles, cardholder names, the last four digits of card or account numbers, login usernames and custom field names. Notes and custom values stay out of search.
- **Timed reveal** hides card numbers, CVVs, passwords, notes and custom fields again after 15 seconds.
- **Encrypted at rest** — the vault payload is sealed with AES-256-GCM
- **Two ways back in** — master password (12+ characters) plus a one-time recovery key
- **Biometric unlock** — optional, backed by an Android Keystore key that requires strong authentication
- **Encrypted backup** — export and import the vault as a sealed archive
- **Security centre** — a live score across weak passwords, reused passwords, expiring cards, and biometric state
- **Screen capture blocked in release builds** — `FLAG_SECURE` on sensitive windows
- **Sensitive clipboard** — copied values are tagged and scheduled for cleanup after 30 seconds
- **Backup disabled** — `android:allowBackup="false"`, so ADB cannot extract app data

## Previous release screenshots

| Unlock | Vault | Security centre |
|:---:|:---:|:---:|
| ![Unlock](docs/screenshots/unlock.jpg) | ![Vault](docs/screenshots/vault.jpg) | ![Security centre](docs/screenshots/security.jpg) |

## Previous release demo

A 21-second product film lives at [`docs/demo.mp4`](docs/demo.mp4). It is a motion recreation of the app's iron-and-brass vault room, not a screen recording.

## Security model

- The vault payload is encrypted with AES-256-GCM.
- A random data key is wrapped by a PBKDF2-HMAC-SHA256 master-password key and by a random recovery key.
- Optional fingerprint unlock wraps the data key with an Android Keystore key that requires strong biometric authentication.
- No `android.permission.INTERNET` is declared. There is no backend, analytics SDK, or remote configuration.
- The manifest sets `allowBackup="false"`; sensitive activities set `FLAG_SECURE`.
- The vault locks after 60 seconds of inactivity, including time spent in forms, pickers and device sleep. Save edits before stepping away. Process death requires authentication again and may interrupt an import.
- Clipboard entries are marked `EXTRA_IS_SENSITIVE`. Aura tries to clear unchanged values after 30 seconds and on lock. Android can block background clipboard access, so Aura retries when it regains focus.

## Build

Requirements: Android Studio with Android SDK 36, JDK 17+, and an Android 11 (API 30) or newer device or emulator.

```powershell
.\gradlew.bat assembleDebug
.\gradlew.bat testDebugUnitTest
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`. Prebuilt release APKs are attached to [Releases](https://github.com/surtej21/CardVault/releases).

Open the project folder in Android Studio and allow Gradle sync. To run it, enable Developer options and USB debugging on the device, connect it, then press Run.

## Project structure

```text
app/src/main/java/com/example/cardvault/
  MainActivity.kt      screens, navigation, flows
  VaultStore.kt        encryption, persistence, backup
  SecurityAudit.kt     security scoring
  VaultComponents.kt   dials, rows, vault door
  CardVisuals.kt       card artwork and account marks
  CardStack.kt         card spacing and layout
  InteractiveCard.kt   gestures, quick actions and 3D transitions
  CardMotion.kt        gesture thresholds and tilt bounds
  VaultTheme.kt        tokens, type, shapes, motion
  SessionKeeper.kt     auto-lock and session lifecycle
  VaultRuntime.kt      runtime wiring
```

## Status

This is an early prototype. It has **not** been independently security-reviewed and has not been exercised on a wide range of physical devices. Keep using dummy information until those checks are complete.

Losing both the master password and the recovery key means losing access to the vault. Changing or removing enrolled fingerprints can disable biometric unlock; the password and recovery key remain the recovery path.

## License

MIT — see [LICENSE](LICENSE).
