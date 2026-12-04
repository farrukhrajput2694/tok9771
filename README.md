# TOK//9771

[![Latest release](https://img.shields.io/github/v/release/farrukhrajput2694/tok9771?label=latest&color=00e5ff)](https://github.com/farrukhrajput2694/tok9771/releases/latest)

**[Download the latest APK](https://github.com/farrukhrajput2694/tok9771/releases/latest)** ·
**[All releases](https://github.com/farrukhrajput2694/tok9771/releases)**

An Android app that automates the "next token" flow for SMS short code **9771**:

1. Listens for an incoming SMS from **9771**.
2. Finds the token date and its expiry time — for example **08:17 05-Nov**.
3. Reminds you **1 hour and 15 minutes before** the token expires.
4. Sends the SMS **`TOK`** to **9771** automatically **3 minutes after** the expiry time, so a new token is requested without replacing the still-valid one.

The app works fully offline. It only needs the phone's SMS permission.

## The app

The UI is a dark neon / HUD-style Compose dashboard (Material 3 under the hood) with three
tabs, a persistent `TOK//9771` brand bar and a floating glass navigation bar. The launcher
name is **TOK 9771** and the adaptive icon uses the new glowing hex `T` mark, which also
appears on the branded cold-start splash:

- **Home** — a HUD hero card with the token date, a live monospace countdown to expiry (or
  to the auto-send), a circular window gauge, a neon progress bar, and chips for the token
  number, vehicle number and relief amount. "Send TOK now", "Scan inbox" and "Change date"
  are one tap away. Below it are the day's schedule, recent activity and the **Update
  center** panel.
- **Settings** — auto-send, "Follow the time in the SMS", fallback times, reminder
  editing, the next token date, permission status with one-tap fixes, a test notification,
  and the automatic update-check toggle.
- **Activity** — the full, timestamped event log with **Share** and clear actions.

When a newer build is known, a persistent **update ready** banner sits under the brand bar
on every tab and a green badge marks the Home tab; tapping either jumps to the Update center.
On first launch a short onboarding explains the flow and asks for the permissions. The
app is intentionally dark-only with cyan/violet/green neon accents, cut-corner cards, HUD
brackets and a glowing grid backdrop so the brand and status always read at a glance.

## The real message

```text
آپ ٹوکن نمبر 4193130321 سے سواری نمبر AVT2691 کے لیے 500 روپے کا فیول ریلیف حاصل کر سکتے ہیں۔
یہ ٹوکن ‎08:17 05-Nov‏ تک قابلِ استعمال ہے۔
```

From this the app reads:

- **Date:** 05-Nov (year inferred)
- **Expiry time:** 08:17
- **Auto-send:** 08:20 (3 minutes after expiry)
- **Reminders:** 07:17 and 08:02 on 05-Nov

The 10-digit token number and the vehicle number are ignored, so they cannot be mistaken for a date. Both Latin (`08:17`) and Urdu/Persian digits (`۰۸:۱۷`) are understood.

## Install

A ready debug APK is built at:

```
app/build/outputs/apk/debug/app-debug.apk
```

Two helper scripts are included:

- `build-apk.bat` — builds the APK (finds a JDK automatically).
- `install-apk.bat` — installs it with `adb`.

Or install manually on a phone connected with USB debugging:

```powershell
adb install -r "app\build\outputs\apk\debug\app-debug.apk"
```

Or copy `app-debug.apk` to the phone and tap it (allow "Install unknown apps" for the file manager).

### First run

Grant these when the app asks:

- **Receive SMS** — to see the 9771 message.
- **Read SMS** — to find a 9771 message that arrived before the app was installed.
- **Send SMS** — to send `TOK`.
- **Notifications** — for reminders and results.
- **Alarms & reminders** (Android 12+) — so the send is punctual. On Android 14+ this is normally off by default; tap **Allow exact alarms** in the app.
- **Install unknown apps** — only needed when installing an app update; Android asks the first time you tap install in the update card.

On Xiaomi / Redmi / POCO, Huawei, Oppo, Vivo, Realme and Samsung, also open the app's battery settings and choose **No restrictions / Allow background activity**. Otherwise the system may delay the send.

## How it behaves

| Event | What happens |
|---|---|
| SMS from 9771 arrives | Date and expiry time are parsed and saved, alarms are scheduled, a confirmation notification is shown. |
| Token day | Reminders fire 1 hour and 15 minutes before the expiry time. |
| Reminder | Notification with the expiry time and a **Send TOK now** action. |
| 3 minutes after expiry | `TOK` is sent to `9771` automatically; result is logged and notified. |
| SMS has no time in it | The app uses the time configured in the app (default **23:58**). |
| "Follow the time in the SMS" turned off | The app uses the fixed times chosen in the app instead of the SMS expiry time. |
| Already sent for that date | The automatic send is skipped to avoid duplicates. A manual send within 5 minutes also suppresses it. |
| Phone was off at the send time | If the app runs later the same day, the send is retried within a few seconds. |
| Reboot / timezone change | Alarms are rebuilt. |
| New app version published | A persistent **update ready** banner appears on every tab, a card with an **Install update** button appears on Home, and the **Updates** tab has the full release details. |

## Updating the app

Updates ship through **GitHub Releases**:
<https://github.com/farrukhrajput2694/tok9771/releases>. The app is pre-linked to the stable
manifest URL
`https://github.com/farrukhrajput2694/tok9771/releases/latest/download/update.json`, which
always resolves to the newest published release — so a fresh install finds updates with no
manual setup.

To publish a new version:

1. Bump `versionCode` and `versionName` in `app/build.gradle.kts`.
2. Update the `notes` text in `update.json` (it becomes the release notes).
3. Commit, then push a tag that matches the version:

   ```powershell
   git commit -am "Release 1.8"
   git tag v1.8
   git push origin main --tags
   ```

4. The **Publish release** workflow builds and tests the APK, then creates the `v1.8`
   release with `tok9771-1.8.apk` and a generated `update.json` attached.

GitHub's `releases/latest/download/...` link always points at the newest non-prerelease
release, so the in-app URL never changes. With **Automatic update check** on (default), the
app checks quietly about every 15 minutes when it opens (and while it stays open); you can
also tap **Check for updates** in the Updates tab.

When a newer `versionCode` is found, a persistent banner appears under the brand bar on every
tab and an **Update ready** card appears near the top of Home. Tap **Install update** once:
the app downloads the APK, verifies its version and signing certificate, and opens the Android
installer. The first time, Android asks you to allow installs from TOK//9771; after you grant
that, the app opens the installer automatically when you return. Android always shows its own
final confirmation, which cannot be skipped for a sideloaded app.

If the URL is not reachable (or you downloaded the APK another way), **Install APK file**
lets you pick a downloaded APK from the phone and install it directly.

The update keeps your settings, token date and logs only if it is signed with the same key.
The release workflow signs with the same debug keystore used for local builds (stored as the
`DEBUG_KEYSTORE_BASE64` Actions secret), so signatures match across machines. Keep that secret
in sync with `~/.android/debug.keystore` when you move to a new computer.

The manifest is a small JSON file and can also be hosted anywhere with HTTPS:

```json
{
  "versionCode": 12,
  "versionName": "1.11",
  "apkUrl": "tok9771-1.11.apk",
  "notes": "What changed in this version"
}
```

`apkUrl` can be a full `https://` link or a file name relative to `update.json`.

## The date year is inferred

When the SMS omits it, a date that has already passed relative to the message is treated as next year. A message that arrives up to **2 days late** stays in the current year instead of jumping a year ahead, so a delayed SMS is handled sensibly.

Supported date forms: `05-Nov`, `5 Nov`, `5th November`, `5-Nov-2026`, `2026-11-05`, `05/11/2026`, and Urdu month names such as `05 نومبر`. If the message contains no recognizable date, the app notifies you and you can set the date manually.

### Token SMS not detected?

**Scan inbox** looks through the 80 most recent inbox messages, not just the newest one, and
accepts token messages from alphanumeric sender IDs (such as `FIRS`) when the text talks about
a token/fuel relief and contains a date. If the scan still fails:

1. Check **Settings → Permissions** — **Read SMS inbox** must be granted for the scan (and
   **Receive SMS** for automatic detection).
2. Open **Activity** and read the newest scan entry. It now records the sender and body of the
   9771 message (or the senders of recent messages) so the reason is visible.
3. If the message uses a date format the parser does not know, set the token date manually
   with **Change date** on Home and please share the message text so support can be added.

## Customising

| What | Where |
|---|---|
| Target number and message | `app/src/main/java/com/example/tok9771/AutoSendReceiver.kt` (`TARGET_NUMBER`, `MESSAGE`) |
| Send delay after expiry and reminder offsets | `app/src/main/java/com/example/tok9771/SendTiming.kt` (`EXPIRY_DELAY_MINUTES`, `REMINDERS_BEFORE_EXPIRY`) |
| Fallback send time and reminder times | `app/src/main/java/com/example/tok9771/Prefs.kt` (`DEFAULT_SEND_MINUTE`, `DEFAULT_REMINDERS`) |
| Date/time formats | `app/src/main/java/com/example/tok9771/SmsParser.kt` + tests in `app/src/test/.../SmsParserTest.kt` |

Everything is also editable at runtime in the app: auto-send on/off, "follow the SMS time" on/off, fallback send time, reminders on/off, fallback reminder times. The date can be set or changed manually.

## Build

```powershell
$env:JAVA_HOME = "C:\Program Files\Eclipse Adoptium\jdk-21.0.13.9-hotspot"
.\gradlew.bat :app:assembleDebug
.\gradlew.bat :app:testDebugUnitTest
```

Requirements: JDK 17+ (JDK 21 is installed here), Android SDK with platform 35. The Gradle wrapper downloads Gradle 8.11.1 on first use.

### Tests

```powershell
.\gradlew.bat :app:testDebugUnitTest
```

30 unit tests cover the real Urdu message (including RTL marks and Urdu digits), date parsing (year roll-over, several dates in one message, late delivery), send/reminder timing and update-manifest version comparison.

## Troubleshooting

- **The date was not found in the SMS.** The app tells you and lets you set it manually. If the wording changes, send the new text so the parser can be extended.
- **"Scan inbox" finds nothing.** Make sure the app has *Read SMS* permission. Only received (inbox) messages are considered, so the app's own outgoing `TOK` messages are ignored.
- **The send happened late or not at all.** Allow *exact alarms*, remove battery restrictions, and check that the phone was on and had signal at the send time. The activity log records what happened.
- **The send time looks wrong.** Check "Follow the time in the SMS" in the app. When on, the expiry time from the SMS wins; when off, the fixed time is used.
- **Nothing happens after reinstalling.** Open the app once so it can rebuild its alarms.

## Project layout

```
app/src/main/java/com/example/tok9771/
  MainActivity.kt      Hosts the tabs, permissions and onboarding
  SmsReceiver.kt       Receives SMS and filters sender 9771
  SmsParser.kt         Extracts the token date, expiry time and token details
  SendTiming.kt        Turns the expiry time into send/reminder times
  SenderFilter.kt      Recognises the 9771 short code
  SmsInbox.kt          Scans received SMS for the last 9771 message
  Prefs.kt             Stored date, expiry, settings, logs
  Scheduler.kt         Exact alarms for reminders and the auto-send
  ReminderReceiver.kt  Shows the reminder notification
  AutoSendReceiver.kt  Sends TOK to 9771
  SmsSentReceiver.kt   Reports the network result
  BootReceiver.kt      Rebuilds alarms after reboot/time changes
  Notifier.kt          Notification channels and helpers
  Updater.kt           Checks the update manifest, downloads/installs the APK
  ui/
    Theme.kt           Neon dark colour scheme, typography and cut-corner shapes
    Components.kt      HUD background, brand bar, chips, buttons, pickers
    HomeScreen.kt      HUD hero countdown, schedule and recent activity
    UpdateCard.kt      System update panel (manifest check, download, install)
    SettingsScreen.kt  Automation, date, permissions, notifications
    ActivityScreen.kt  Full timestamped log
    OnboardingScreen.kt First-run walkthrough
```

## Limitations

- **Android only.** iOS does not allow apps to send SMS automatically in the background.
- Google Play restricts `SEND_SMS` to a small set of app categories, so this app is intended for personal sideloading, not Play Store distribution.
- If the user **force-stops** the app, Android cancels its alarms; open the app again to restore them.
- Without the exact-alarm permission the send can be delayed (the app shows a warning).
- The phone needs network coverage to deliver the SMS; the app hands it to the mobile network and logs the result.
- The sender must appear as `9771` (or a number ending in 9771). If the operator uses a different short code, change the filter in `SenderFilter.kt`.
- Only English/transliterated month names (`Nov`, `November`) are recognised. An Urdu month name such as `نومبر` is not yet supported.
