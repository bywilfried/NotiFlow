<h1 align="center">NotiFlow</h1>

<p align="center">
  <img src="app/src/main/res/drawable-nodpi/notiflow_icon_main.png" alt="NotiFlow app icon" width="160" />
</p>
<p align="center">
  <strong>Fine-grained control over when and how Android notifications reach you.</strong>
</p>

<div align="center">

[![Latest release](https://img.shields.io/github/v/release/bywilfried/NotiFlow?label=Latest%20release)](https://github.com/bywilfried/NotiFlow/releases/latest)
[![Download APK](https://img.shields.io/badge/Download-APK-blue)](https://github.com/bywilfried/NotiFlow/releases/latest)
![Android 10+ (API 29)](https://img.shields.io/badge/Android-10%2B-3ddc84)
[![License](https://img.shields.io/badge/License-GPL--3.0-blue)](license)

[![Add to Obtainium](https://img.shields.io/badge/Obtainium-Add%20app-3949ab)](https://apps.obtainium.imranr.dev/redirect?r=obtainium://add/https://github.com/bywilfried/NotiFlow)
[![Add F-Droid / Neo Store repository](https://img.shields.io/badge/F--Droid%20%2F%20Neo%20Store-Add%20repository-287b45)](https://fdroid.link/#https://bywilfried-fdroid.netlify.app/fdroid/repo?fingerprint=45856715E3E255BF1C2347FD9AE9C6E660208785635F514634787F944B843C1F)

[Explore the source](https://github.com/bywilfried/NotiFlow/tree/main) · [Releases](https://github.com/bywilfried/NotiFlow/releases) · [Report an issue](https://github.com/bywilfried/NotiFlow/issues) · [☕ Support development](https://buymeacoffee.com/bywilfried)

[Verify APK](#apk-signature-verification) · [Privacy policy](privacy.md) · [Other apps](https://apps.bywilfried.fr)

</div>

NotiFlow is a free and open-source Android application that lets you create rules to control notifications on your device.

Instead of simply enabling or disabling notifications for an entire app, NotiFlow can identify notifications by application, title, content, regular expression, or advanced expression, then decide what should happen to them and when.

> **Project status:** NotiFlow is under active development. The `dev/next-version` branch contains the current NotiFlow development version.

## 📱 Screenshots

<p align="center">
  <img src="metadata/en-US/images/phoneScreenshots/1.png" alt="NotiFlow filter cards in dark mode" width="300" />
  &nbsp;&nbsp;
  <img src="metadata/en-US/images/phoneScreenshots/2.png" alt="Interactive weekly schedule and continuous time slots in NotiFlow" width="300" />
</p>

<p align="center"><em>Modern filter overview and interactive weekly scheduling — NotiFlow 5.0.0</em></p>

## Features

### 🎯 Flexible notification matching

Create rules for specific applications and choose how notifications should be matched:

- All notifications from an application
- Notification title
- Notification content
- Title **or** content
- Title **and** content
- Regular expressions (regex)
- Advanced logical expressions for more complex matching

This makes it possible to create anything from a simple “apply this rule to every notification from this app” rule to much more precise filters.

### ⚙️ Notification actions

When a notification matches a rule, NotiFlow can:

1. Dismiss it 🚫
2. Tap/open it ✅
3. Tap one of its action buttons 🔽️
4. Delay (snooze) it ⏳
5. Collect notifications into batches 📦
6. Debounce repeated notifications ❄️
7. Silence it 🔇
8. Play an alert 🔔
9. Disable Do Not Disturb 🔊
10. Remove it after a delay ⏲️
11. Replace it with a custom notification 📝
12. Read notification content aloud with a customizable speech template

Filters can also be run manually against current notifications, or configured with an optional cooldown. Durations can be entered in seconds, minutes or hours where supported.

### ⏰ Advanced scheduling

Visualize your entire weekly schedule at a glance with the **interactive weekly timeline**. Tap a highlighted period to edit its start and end.

- Create continuous time slots spanning multiple days.
- Automatically sort and merge adjacent or overlapping periods.
- Schedule across midnight and the Sunday-to-Monday boundary.
- See all seven days of active and inactive periods in one overview.

For example, postpone work notifications overnight and throughout the weekend:

```text
Monday 18:30 → Tuesday 08:30
Tuesday 18:30 → Wednesday 08:30
Wednesday 18:30 → Thursday 08:30
Thursday 18:30 → Friday 08:30
Friday 18:30 → Monday 08:30
```

With the “while filter is active” delay mode, notifications are snoozed until the end of the continuous active period. Existing daily ranges are automatically regrouped into continuous slots.

### 🧾 History and controls

NotiFlow keeps useful notification information locally and includes tools inherited from NotiFilter for managing filters and notification history.

Home-screen widgets can also provide quick access to filter controls and notification information.

### 📂 Import and export

Rules can be exported to JSON and imported again, making it easier to back up or transfer a NotiFlow configuration.

### 🌍 Languages

NotiFlow currently includes:

- English 🇬🇧
- French 🇫🇷
- Spanish 🇪🇸
- German 🇩🇪
- Italian 🇮🇹
- Portuguese 🇵🇹
- Dutch 🇳🇱
- Simplified Chinese 🇨🇳
- Traditional Chinese (Hong Kong 🇭🇰 and Taiwan 🇹🇼)

System language selection is available; Chinese translations may fall back to English for untranslated strings.

The language can be changed directly from the application settings.

## 🔐 Privacy

NotiFlow is designed to work locally on your Android device.

- No ads
- No subscriptions
- No in-app purchases
- No account required
- Notification processing is performed on-device
- Open-source code

Because notification rules require access to notification content, Android will ask you to grant NotiFlow **Notification Access**. This permission is essential for the application to inspect and manage notifications according to your rules.

See the privacy policy linked above for details about Android backups, diagnostics and optional external services.

## 📦 Application variants

NotiFlow uses separate Android application IDs for development and release builds, allowing them to coexist on the same device:

| Variant | Application ID | Name |
| --- | --- | --- |
| Release | `com.bywilfried.notiflow` | NotiFlow |
| Nightly / development | `com.bywilfried.notiflow.dev` | NotiFlow-dev |
| Debug | `com.bywilfried.notiflow.debug` | NotiFlow |

Development and release builds are signed independently from the original NotiFilter application and therefore do not replace an existing NotiFilter installation.

## APK signature verification

**Official release package:** `com.bywilfried.notiflow`

**SHA-256 signing certificate fingerprint:**

```text
30:59:E0:18:84:D0:E7:2E:CB:E3:8E:68:35:28:99:D3:17:6F:8E:86:6E:F3:E3:AF:5C:02:6F:83:55:99:2D:84
```

With the Android SDK Build Tools installed, check the signature of your downloaded APK (replace the example filename with its actual local filename):

```bash
apksigner verify --verbose --print-certs "app.apk"
```

Verify that the command succeeds and that the SHA-256 certificate digest matches the expected value above. The signing certificate fingerprint remains the same while the same signing key is used; the SHA-256 checksum of the APK file itself generally changes with each build. This fingerprint is for the official release package, not the F-Droid repository signing certificate. Debug builds may have different signing keys.

Reference: [Published F-Droid catalogue manifest](https://github.com/bywilfried/fdroid-repo/blob/netlify/fdroid/repo/catalog-manifest.json) (v5.0.0).

Certificate subject:

```text
CN=NotiFlow, OU=Android Release, O=NotiFlow
```

## 🛠️ Building

The project is an Android/Gradle project. GitHub Actions can build the development and release APK variants from the repository workflow.

Always verify that you are downloading official builds using the links at the top of this README.

## 🌱 About the project

NotiFlow is an independent fork of **NotiFilter**, originally created by Aditya Rajput / BURG3R5.

Original project:

**https://github.com/BURG3R5/NotiFilter**

NotiFlow keeps the powerful rule-based notification management foundation of NotiFilter while expanding it with features such as more flexible scheduling, continuous weekly time slots and interactive schedule visualization, application-wide notification matching, additional localization work, independent branding, and continued experimentation around notification control.

The original NotiFilter wiki remains a useful reference for functionality inherited from the upstream project:

**https://github.com/BURG3R5/NotiFilter/wiki**

## 📜 License

NotiFlow is free and open-source software licensed under the **GNU General Public License v3.0 (GPLv3)**, in accordance with the license of the original NotiFilter project.

Contributions and improvements are welcome.
