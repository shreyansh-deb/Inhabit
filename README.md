<p align="center">
  <img src="https://raw.githubusercontent.com/shreyansh-deb/Inhabit/main/assets/icon.png" width="96" alt="Inhabit app icon" />
</p>

<h1 align="center">Inhabit</h1>

<p align="center">
  An offline Android habit tracker, hydration timer, focus app blocker, and rhythm report app.
</p>

<p align="center">
  <a href="https://github.com/shreyansh-deb/Inhabit/releases/latest">Release v1.4.0</a> · Android 8.0 to 15 · Kotlin &amp; Compose · <a href="LICENSE">MIT License</a>
</p>

## Overview

Most habit apps let you swipe away a notification in half a second and move on. Inhabit gives you adjustable friction so important routines stay visible, while keeping everything local on your device with no accounts, cloud sync, ads, or subscriptions.

<p align="center">
  <img src="https://raw.githubusercontent.com/shreyansh-deb/Inhabit/main/fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" width="220" alt="Today and hydration screen" />
  <img src="https://raw.githubusercontent.com/shreyansh-deb/Inhabit/main/fastlane/metadata/android/en-US/images/phoneScreenshots/2.png" width="220" alt="Reports screen" />
  <img src="https://raw.githubusercontent.com/shreyansh-deb/Inhabit/main/fastlane/metadata/android/en-US/images/phoneScreenshots/3.png" width="220" alt="Story share studio" />
</p>

<p align="center">
  <img src="https://raw.githubusercontent.com/shreyansh-deb/Inhabit/main/fastlane/metadata/android/en-US/images/phoneScreenshots/4.png" width="220" alt="Routines screen" />
  <img src="https://raw.githubusercontent.com/shreyansh-deb/Inhabit/main/fastlane/metadata/android/en-US/images/phoneScreenshots/5.png" width="220" alt="Focus shields screen" />
  <img src="https://raw.githubusercontent.com/shreyansh-deb/Inhabit/main/fastlane/metadata/android/en-US/images/phoneScreenshots/6.png" width="220" alt="Settings and themes screen" />
</p>

## Features

- **Habits and rolling hydration:** Track interval water windows (for example 09:00 to 23:00), daily habits, and weekday-specific routines grouped by Morning, Afternoon, Evening, and Night. Rolling timers calculate the next alert from when you actually finish or snooze.
- **Linked routines and hold-to-complete:** Chain a habit to fire automatically after another habit finishes, and use a 2-second hold gesture on Today so scrolling never marks a habit done by mistake.
- **Three reminder tiers:** Pick **Gentle** (standard notification with Done and Snooze actions), **Alarm** (looping sound on the alarm stream), or **Lockdown** (full-screen overlay that stays pinned until you hold 3 seconds to complete or 1 second to snooze for 10 minutes).
- **Quiet Windows and Silent Freeze:** Add recurring **Sleep** (Drop) or **College** (Hold & Resume) schedules, toggle manual **Pause Reminders** with an optional timer, and hold alerts while your phone is on Silent or Vibrate until you switch back to Ringing.
- **Focus Shields:** Block distracting apps using **Quiet Hours**, **Daily Cap** usage budgets, or **Earn Unlock** rules linked to a habit. Hold 3 seconds on the blocker screen for an emergency 5-minute Grace Pass (up to 2 per day).
- **Reports and Story posters:** View Daily, Weekly, and Monthly reports with sleep and wake drift, snooze counts, hydration pacing, a weekly dot matrix, and a monthly heatmap. Export `1080x1920` (9:16) or `1080x1350` (4:5) PNG posters across Bento, Editorial, and Minimal layouts, with a toggle to hide personal task names.
- **Themes, audio, and curiosities:** Choose from five themes (OLED, Dark, Dusk, Light, System), five color palettes plus Material You, three surface styles (Solid, Translucent, Liquid Glass), four font options with tabular numbers, three synthesized sound banks (Droplet, Wood, Glass), a home screen hydration widget, and a few hidden interactions to discover along the way.

## Permissions Explained

Every special permission in Inhabit is optional and requested only for the features that need it:

- **Notifications (`POST_NOTIFICATIONS`):** Delivers gentle habit reminders, alarm controls, and optional update alerts.
- **Exact Alarms (`SCHEDULE_EXACT_ALARM`):** Fires reminders on the exact minute instead of letting Android defer them.
- **Full-Screen Intents (`USE_FULL_SCREEN_INTENT`):** Wakes the screen for Lockdown reminders when the phone is locked.
- **Display Over Apps (`SYSTEM_ALERT_WINDOW`):** Keeps Lockdown reminders and Focus Shield blockers pinned over other apps.
- **Usage Access (`PACKAGE_USAGE_STATS`):** Detects when a shielded app opens and counts usage toward Daily Cap limits.
- **Unrestricted Battery (optional):** Prevents the system from pausing scheduled alarms, Lockdown, or Focus Shields in the background.

### Android 13+ Restricted Settings

When installing an APK outside Google Play, Android blocks **Display Over Apps** and **Usage Access** until you allow restricted settings:

1. Open **Settings -> Apps -> Inhabit**.
2. Tap the three-dot menu in the top-right corner and select **Allow restricted settings**.
3. Return to Inhabit and grant the permissions you want under **Settings -> Permissions**.

## Offline Backup & Privacy

Inhabit stores all habits, completion logs, hydration timestamps, snooze events, quiet schedules, focus shields, and settings locally in Room and DataStore. There is no account system, analytics SDK, or cloud server.

Open **Settings -> Updates & Guide -> Backup & Restore** to export your data as a local JSON file through Android's system file picker, or restore from a previous backup after previewing what will be replaced.

Network access is used only if you check for new releases under **Settings -> Updates & Guide** (or enable quiet update notifications).

## Building from Source

```bash
git clone https://github.com/shreyansh-deb/Inhabit.git
cd Inhabit
./gradlew testDebugUnitTest
./gradlew assembleDebug
```

Release builds read `keystore.properties` from the project root when present, or fall back to the local Android debug keystore for personal testing.

## Releases

Download the signed `Inhabit-v1.4.0.apk` from [GitHub Releases](https://github.com/shreyansh-deb/Inhabit/releases/latest) for Android 8.0 through Android 15 (API 26 to 35).

Licensed under the [MIT License](LICENSE).
