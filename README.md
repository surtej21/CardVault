# Aura Vault

**An offline Android wallet for cards, bank accounts, logins and private records.**

Version 0.2.5 · Android 11+ · ARM64 · Kotlin

![Aura Vault showing the card stack, quick actions and account list](docs/design-preview.png)

[Watch the v0.2.5 walkthrough](docs/demo.mp4) · [Explore the screens](#screens) · [Build the app](#build)

Aura keeps the vault in an encrypted file on your phone. The app has no internet permission. You choose when to copy a value, share a record or export an encrypted backup.

> **Prototype** — Use fictional data while testing. Aura has not had an independent security review.

## Try it

The screenshots and walkthrough show the **v0.2.5 source on this branch**. To try this version, [build it locally](#build). The [GitHub Releases page](https://github.com/surtej21/CardVault/releases) lists separately published APKs. Check the version before installing.

On first launch, create a master password of at least 12 characters and store the recovery key somewhere safe outside your phone. Tap **+** to add a sample card or account.

## Features

- **Wallet** opens on Cards. Tap a card for details or switch to Accounts. The Vault tab contains passwords and custom items. Settings includes the security review and encrypted backups.
- **Quick actions** appear when you swipe left or hold a card. Choose View, Copy (card number), or Edit. A swipe alone never copies anything. Tap the exposed card, swipe right or press Back to close the tray.
- **Card motion** tilts the face and shifts its highlight under your finger. Tap the card in details to flip it over. The reverse keeps the number and security code masked. Turn off Android animations to skip the tilt and transitions.
- **Cards** — on-device OCR scanning, masked numbers, controlled CVV reveal
- **Everything else** — bank accounts, logins and passwords, and custom items in one searchable vault
- **Expiry alerts** include expired cards and cards due this month or in the next two calendar months. Tap the warning above the card stack to review affected cards. Enter a month and year such as 09/29 or 0929. Blank dates are allowed and generate no reminders.
- **Optional reminders** are off by default. Turn on [Settings → Reminders → Card expiry](docs/screenshots/settings.jpg). Android 13 and later ask for notification permission. Android schedules one generic reminder for the next relevant month, starting two months before expiry. Unlocking or editing the vault refreshes the schedule. Android can delay delivery. Unlock after a reminder to schedule the next one.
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
- **Android backup disabled** — the manifest sets `android:allowBackup="false"`

## Screens

These screens show the v0.2.5 debug build rendered with Robolectric on Android 16 using fictional data. The walkthrough is a slideshow of these renders. Card corners, fonts and spacing can differ on a phone. The security screen shows debug capture permissions. Release builds block screenshots.

| Unlock | Wallet | Quick actions |
|:---:|:---:|:---:|
| ![Master password unlock and recovery key option](docs/screenshots/unlock.jpg) | ![Three cards stacked in Wallet](docs/screenshots/wallet.jpg) | ![Swipe left for View, Copy and Edit](docs/screenshots/actions.jpg) |

| Card details | Card reverse | Expiry alerts |
|:---:|:---:|:---:|
| ![Masked card number and security code](docs/screenshots/card.jpg) | ![Back of a card with a masked security code](docs/screenshots/reverse.jpg) | ![An expiring card marked in the stack](docs/screenshots/expiry.jpg) |

| Accounts | Vault | Security |
|:---:|:---:|:---:|
| ![Bank accounts with masked numbers](docs/screenshots/accounts.jpg) | ![Saved logins in the Vault tab](docs/screenshots/vault.jpg) | ![Password and expiry review](docs/screenshots/security.jpg) |

## Security model

- The vault payload is encrypted with AES-256-GCM.
- A random data key is wrapped by a PBKDF2-HMAC-SHA256 master-password key and by a random recovery key.
- Optional fingerprint unlock wraps the data key with an Android Keystore key that requires strong biometric authentication.
- No `android.permission.INTERNET` is declared. There is no backend, analytics SDK, or remote configuration.
- The manifest sets `allowBackup="false"`. Release builds set `FLAG_SECURE` on sensitive windows.
- The vault locks after 60 seconds of inactivity, including time spent in forms, pickers and device sleep. Save edits before stepping away. Process death requires authentication again and may interrupt an import.
- Clipboard entries are marked `EXTRA_IS_SENSITIVE`. Aura tries to clear unchanged values after 30 seconds and on lock. Android can block background clipboard access, so Aura retries when it regains focus.

### Reminder privacy

Notifications contain no account identifier, card number, issuer or expiry date. Android can see the next reminder time. Aura stores the opt-in preference outside the encrypted vault. The boot permission lets Android retain a pending job after restart. Turning reminders off or restoring a backup cancels the schedule.

## Build

Requirements: Android Studio with Android SDK 36, JDK 17+, and an Android 11 (API 30) or newer device or emulator.

```powershell
.\gradlew.bat assembleDebug
.\gradlew.bat testDebugUnitTest
```

The debug APK is written to `app/build/outputs/apk/debug/app-debug.apk`. Run `assembleRelease` for the optimized APK. Both variants currently use the local debug signing key. Back up the encrypted vault before switching builds. Android requires matching signatures for an in-place update.

Open the project folder in Android Studio and allow Gradle sync. To run it, enable Developer options and USB debugging on the device, connect it, then press Run.

## Project structure

```text
app/src/main/java/com/example/cardvault/
  MainActivity.kt      screens, navigation, flows
  VaultStore.kt        encryption, persistence, backup
  SecurityAudit.kt     security scoring
  VaultComponents.kt   shared controls and score ring
  CardVisuals.kt       card artwork and account marks
  ExpiryReviewJob.kt   optional Android reminders
  VaultCollection.kt   expiry, search and save helpers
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
