<p align="center">
  <img src="https://raw.githubusercontent.com/shreyansh-deb/Inhabit/main/assets/hero-banner.jpg" alt="Inhabit (Cadence v2)" width="100%" />
</p>

<h1 align="center">Inhabit (Cadence v2)</h1>

<p align="center">
  An offline Android habit, hydration, and focus app with full-screen Lockdown reminders, app shields, sleep and class Quiet Windows, and shareable rhythm posters.
</p>

<p align="center">
  <a href="https://github.com/shreyansh-deb/Inhabit/releases/latest">Release v1.3.0</a> · Android 8.0 to 15 · Kotlin &amp; Compose · <a href="LICENSE">MIT License</a>
</p>

---

Most habit apps fail for one simple reason: you can swipe a notification away in half a second and keep scrolling. **Inhabit (Cadence v2)** replaces Cadence with a rebuilt visual system, G2 continuous squircle geometry, snooze-aware Daily/Weekly/Monthly reports, and a high-resolution Story Share Studio.

Everything stays local on your phone using Room and DataStore. No accounts, no cloud sync, no ads, and no subscriptions.

## Screenshots

| Today & Hydration | Weekly Reports | Story Share Studio |
| :---: | :---: | :---: |
| <img src="https://raw.githubusercontent.com/shreyansh-deb/Inhabit/main/fastlane/metadata/android/en-US/images/phoneScreenshots/1.png" width="230" alt="Today and Hydration" /> | <img src="https://raw.githubusercontent.com/shreyansh-deb/Inhabit/main/fastlane/metadata/android/en-US/images/phoneScreenshots/2.png" width="230" alt="Weekly Reports" /> | <img src="https://raw.githubusercontent.com/shreyansh-deb/Inhabit/main/fastlane/metadata/android/en-US/images/phoneScreenshots/3.png" width="230" alt="Story Share Studio" /> |

| Routines | Focus Shields | Settings & Liquid Glass |
| :---: | :---: | :---: |
| <img src="https://raw.githubusercontent.com/shreyansh-deb/Inhabit/main/fastlane/metadata/android/en-US/images/phoneScreenshots/4.png" width="230" alt="Routines" /> | <img src="https://raw.githubusercontent.com/shreyansh-deb/Inhabit/main/fastlane/metadata/android/en-US/images/phoneScreenshots/5.png" width="230" alt="Focus Shields" /> | <img src="https://raw.githubusercontent.com/shreyansh-deb/Inhabit/main/fastlane/metadata/android/en-US/images/phoneScreenshots/6.png" width="230" alt="Settings and Liquid Glass" /> |

## Core Systems

<p align="center">
  <img src="https://raw.githubusercontent.com/shreyansh-deb/Inhabit/main/assets/feature-pillars.jpg" alt="Inhabit core features" width="100%" />
</p>

* **Hydration & Linked Routines**: Set interval water windows (for example 09:00 to 23:00 with custom glass sizes), daily habits, and weekday-specific routines grouped by Morning, Afternoon, Evening, and Night. Rolling timers anchor the next reminder to when you actually drank or finished, linked habits fire automatically after a parent completes, and a 2-second hold prevents accidental check-offs.
* **Three Reminder Tiers**: Choose **Gentle** (quiet notification with Done and Snooze actions), **Alarm** (looping chime on the alarm stream), or **Lockdown** (full-screen overlay pinned over other apps until you hold 3 seconds to complete or 1 second to snooze for 10 minutes).
* **Focus Shields**: Block distracting apps with **Quiet Hours** schedules, **Daily Cap** usage budgets, or **Earn Unlock** rules tied to completing a habit. Hold 3 seconds on the block screen for an emergency 5-minute Grace Pass (up to 2 per day).
* **Quiet Schedules & Ringer Freeze**: Turn on **Sleep** (`Drop`) or **College** (`Hold & Resume`) schedules, use a quick manual **Pause Reminders** switch with optional timer, and let Inhabit hold reminders while your phone is on Silent or Vibrate.
* **Themes, Glass & Sound**: Five theme modes (`OLED`, `Dark`, `Dusk`, `Light`, `System`), five palettes (`Iris`, `Ocean`, `Forest`, `Sunset`, `Rose`) plus Material You dynamic colors, three surface styles (`Solid`, `Translucent`, `Liquid Glass` with micro-blur slider), G2 continuous squircles across every card and icon, four font options with tabular numerals, and three synthesized WAV sound banks (`Droplet`, `Wood`, `Glass`) paired with haptics.

## Reports & Story Share Studio

<p align="center">
  <img src="https://raw.githubusercontent.com/shreyansh-deb/Inhabit/main/assets/story-studio.jpg" alt="Story Share Studio posters" width="100%" />
</p>

Inhabit tracks actual completion times, midnight-wrapped wake/sleep drift, per-day snooze counts, and individual hydration timestamps. Switch between **Daily**, **Weekly**, and **Monthly** views to see your weighted Rhythm Score, floating sleep-wake band chart, hydration pacing strip, weekly dot matrix, and monthly squircle heatmap.

Open **Share Story** to export crisp `1080x1920` (9:16) or `1080x1350` (4:5) PNG posters straight to Instagram Stories, WhatsApp Status, or your Gallery:

* **Three Layouts**: **Editorial** (open state-first layout with hairline strip), **Bento** (borderless 60/40 tonal tiles with vertical hydration bar), and **Minimal** (full-bleed backdrop with compact telemetry pills).
* **Four Aesthetics**: **Obsidian**, **Glass**, **Paper**, and **Tonal** (derived from your active app palette or Material You color).
* **Privacy Toggle**: Turn off **Show task names** to keep all scores and charts while hiding personal habit titles.

## Install

Download the signed `Inhabit-v1.3.0.apk` from [GitHub Releases](https://github.com/shreyansh-deb/Inhabit/releases/latest) for Android 8.0 through Android 15 (API 26 to 35).

Inhabit uses the package ID `com.inhabit.app`, so it installs alongside older `com.cadence.routine` builds without overwriting them.

### Sideloading on Android 13+: Allow Restricted Settings

Android restricts **Display Over Apps** and **Usage Access** for manually installed APKs. Open **Settings -> Permissions** in Inhabit for a step-by-step helper, or allow it manually:

1. Open **Settings -> Apps -> Inhabit** (*App Info*).
2. Open the three-dot menu in the top-right corner and tap **Allow restricted settings**.
3. Return to Inhabit and grant **Display Over Apps** and **Usage Access**.

## Tech Stack

* Kotlin 2, Jetpack Compose, Material 3, G2 Continuous Curvature shapes
* Room (KSP, versioned schema exports), Jetpack DataStore, WorkManager, Jetpack Glance
* Custom AGSL RuntimeShaders (Android 13+) and Haze backdrop blur
* Synthesized 44.1 kHz PCM WAV audio via SoundPool and AudioTrack (`USAGE_ALARM`)
* Pure Android Canvas high-resolution Story PNG renderer with `FileProvider` and `MediaStore`

## Build From Source

```bash
git clone https://github.com/shreyansh-deb/Inhabit.git
cd Inhabit
./gradlew testDebugUnitTest
./gradlew assembleDebug
```

Release builds load `keystore.properties` if present in the project root, or fall back to the local Android debug keystore for personal testing.

## License

Licensed under the [MIT License](LICENSE).
