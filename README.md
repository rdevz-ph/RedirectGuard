<p align="center">
  <img src="icon/icon.png" alt="Redirect Guard Icon" width="128" height="128">
</p>

<h1 align="center">Redirect Guard</h1>

<p align="center">
  <a href="https://android.com"><img src="https://img.shields.io/badge/Platform-Android-34A853?style=flat-square" alt="Platform"></a>
  <a href="https://github.com/rdevz-ph/RedirectGuard/actions/workflows/release.yml"><img src="https://github.com/rdevz-ph/RedirectGuard/actions/workflows/release.yml/badge.svg" alt="Release Build"></a>
  <a href="https://github.com/rdevz-ph/RedirectGuard/releases"><img src="https://img.shields.io/badge/Version-v1.8-blue?style=flat-square" alt="Version"></a>
  <a href="https://github.com/rdevz-ph/RedirectGuard/releases"><img src="https://img.shields.io/github/downloads/rdevz-ph/RedirectGuard/total?style=flat-square" alt="Downloads"></a>
  <a href="https://developer.android.com/about/versions/nougat"><img src="https://img.shields.io/badge/Min%20SDK-24%20(Android%207.0)-0284C7?style=flat-square" alt="Min SDK"></a>
  <a href="https://developer.android.com"><img src="https://img.shields.io/badge/Target%20SDK-37-0284C7?style=flat-square" alt="Target SDK"></a>
  <a href="https://kotlinlang.org"><img src="https://img.shields.io/badge/Language-Kotlin-7F52FF?style=flat-square" alt="Language"></a>
  <a href="https://developer.android.com/jetpack/compose"><img src="https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?style=flat-square" alt="Jetpack Compose"></a>
  <a href="https://shizuku.rikka.app"><img src="https://img.shields.io/badge/Shizuku-Supported-22C55E?style=flat-square" alt="Shizuku"></a>
  <a href="https://www.virustotal.com/gui/file/a07ce3469689c8b868ef30b20ffde99c76061f1edf10b2f0d508216b5d337322"><img src="https://img.shields.io/badge/VirusTotal-0%2F68%20Clean-34A853?style=flat-square&logo=virustotal" alt="VirusTotal"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-Apache%202.0-F97316?style=flat-square" alt="License"></a>
</p>

> [!WARNING]
> Redirect Guard uses Android Accessibility Service and Shizuku to detect unwanted app launches and immediately terminate redirected processes. Because Android window detection happens after an app begins to open, a redirected app may briefly appear on screen before being closed. While Redirect Guard includes battery optimization exemptions and health monitoring to stay active, aggressive device-specific battery savers may still restrict background services. Redirect Guard serves as a practical shield against intrusive ad redirects, not as a guaranteed security solution against malware.

## Overview

Are you tired of ads instantly redirecting you to apps like Shopee or Lazada without your consent? What if you could use an Android app called Redirect Guard that asks for your permission before opening another app, giving you control over unwanted redirects?

Redirect Guard acts as a safety shield between your apps. When an ad, webpage, or link attempts to force-open an external application or deep link, Redirect Guard catches the redirect and gives you the choice to stay where you are or open the app.

<p align="center">
  <img src="docs/social_preview.png" alt="Redirect Guard Banner" width="100%">
</p>

| 1 | 2 | 3 | 4 | 5 |
| --- | --- | --- | --- | --- |
| <img src="docs/screenshots/Screenshot_1.jpg" alt="Redirect Guard Dashboard"> | <img src="docs/screenshots/Screenshot_2.jpg" alt="Redirect Guard Applications Management"> | <img src="docs/screenshots/Screenshot_3.jpg" alt="Redirect Guard Redirect Report"> | <img src="docs/screenshots/Screenshot_4.jpg" alt="Redirect Guard Logs and Activity"> | <img src="docs/screenshots/Alert-Sample.jpg" alt="Redirect Guard Alert Prompt"> |

### Feature Preview

<p align="center">
  <a href="https://youtube.com/shorts/GrSEhm5j5uE">
    <img src="https://img.youtube.com/vi/GrSEhm5j5uE/maxresdefault.jpg" alt="Redirect Guard Feature Preview" width="600">
  </a>
</p>

## Download

<p align="center">
  <a href="https://github.com/rdevz-ph/RedirectGuard/releases/latest"><img src="https://raw.githubusercontent.com/Kunzisoft/Github-badge/main/get-it-on-github.png" alt="Get it on GitHub" height="75"></a>
  <a href="https://awesome-shizuku.vercel.app/apps/redirectguard"><img src="https://awesome-shizuku.vercel.app/get-it-on-shizustore.png" alt="Get it on ShizuStore" height="75"></a>
</p>

> [!NOTE]
> If installation is blocked by Google Play Protect, this is normal for apps distributed outside the Google Play Store. It is recommended to install the app via [ShizuStore](https://shizustore.com/apps/redirectguard), or tap "More details" and choose "Install anyway".

> [!TIP]
> **Want to test or verify the app functionality?**
> Please use **Redirect Tester** (`RedirectGuardTester-*-release.zip`): An optional companion tool packaged as a ZIP archive to prevent app store indexers from mistaking it for the main app. Extract the ZIP to install the companion tester APK and verify Redirect Guard safely.

## Features

- **Dedicated Setup Wizard**: Guides first-time setup with an interactive checklist to verify requirements before entering the main dashboard, with one-tap configuration via Shizuku.
- **Permission Confirmation Prompt**: Displays an alert asking whether you want to continue to the target app or remain in your current app, complete with a safety countdown timer.
- **Deep Link Interception**: Stops unauthorized deep links from automatically loading before you grant permission.
- **Process Termination via Shizuku**: Force-stops the target app process using Shizuku shell to terminate background tasks and cancel deep links completely.
- **Interception Modes**:
  - **Ask Confirmation**: Shows a prompt with app icons and names so you can confirm or block each redirect.
  - **Instant Auto-Return**: Automatically terminates the redirected app immediately without displaying a prompt.
- **Smart Launcher and System App Whitelist**: Distinguishes between accidental redirects and intentional user actions. Launching apps from your home screen, app drawer, recent apps screen, or system utilities is never blocked.
- **Dedicated Applications Management**: Search, filter, and customize guard and whitelist settings for individual user and system applications, complete with automatic preset restoration and conflict prevention.
- **Guarded App Selection**: Guard specific shopping and external apps using built-in presets, or turn on full protection to guard against redirects to any external application.
- **Redirect Report Leaderboard**: Ranks apps by the number of ad redirects they trigger, lets you inspect each app's redirect history and copy a report, and provides a confirmation dialog to uninstall suspicious apps.
- **Activity Log**: Keep track of intercepted redirects, showing timestamps, source apps, target apps, and actions taken.
- **Accessibility Service Health Checker**: Automatically detects if Android has stopped or desynced the background accessibility service, allowing you to force stop the app to clear stuck states, enable it with one tap through Shizuku, or open system accessibility settings directly.

## How It Works

1. **Detection**: Redirect Guard monitors window transitions using Android Accessibility Service.
2. **Analysis**: When a transition to a guarded app occurs, Redirect Guard checks the source. If the launch came from an ad, webpage, or external app rather than your home screen launcher or system UI, it is identified as an unauthorized redirect.
3. **Interception**: Redirect Guard terminates the target app process using Shizuku shell to abort deep link execution.
4. **User Choice**: In confirmation mode, a dialog asks if you want to allow the app to open. If you select "Stay in App" or let the timer expire, you remain safely in your original application.

## Prerequisites and Permissions

- **Accessibility Service (Required)**: Needed to detect when apps transition to another application.
- **Shizuku (Required)**: Needed to terminate redirected apps and stop persistent deep links.
- **Display Over Other Apps (Required)**: Needed to show the confirmation prompt over the originating app.
- **Notifications (Android 13+)**: Required for service status indicators and alerts.
- **Ignore Battery Optimizations (Optional)**: Helps prevent Android from stopping the background accessibility service.

## Building and Installation

### Prerequisites

- Android Studio Ladybug or newer
- JDK 17 or newer
- Android SDK with platform 37

### Build Steps

1. Clone the repository:
   ```bash
   git clone https://github.com/rdevz-ph/RedirectGuard.git
   ```
2. Open the project in Android Studio or compile using the Gradle wrapper:
   ```bash
   ./gradlew assembleDebug
   ```
3. Install the application on your connected Android device:
   ```bash
   ./gradlew installDebug
   ```

### Building the Tester Companion App

The repository includes an optional companion app in the `:tester` module. It allows you to test Redirect Guard safely without needing to visit ad-heavy websites or trigger accidental app redirects.

The tester companion app allows you to:
- Test redirects to common shopping apps (Shopee, Lazada, TikTok, and Amazon) using both web URLs and custom app schemes.
- Run a 3-second delayed ad simulator to test background detection.
- Test full-screen video player playback with an automatic ad redirect after 3 seconds to verify that video progress is saved and restored when a redirect is blocked.
- Check if Redirect Guard is installed and whether its accessibility service is active.
- Test custom deep links and package intents.

To compile and install the tester companion app:

1. Build the tester debug APK:
   ```bash
   ./gradlew :tester:assembleDebug
   ```
2. Or install it directly on your connected device:
   ```bash
   ./gradlew :tester:installDebug
   ```

## Frequently Asked Questions (FAQ)

### Why was this app built if ad blockers exist?
Mobile browsers and ad networks frequently trigger non-consensual deep links that launch external shopping apps (such as Shopee or Lazada). While ad blockers stop some scripts, they cannot intercept native intent transitions once initiated. Redirect Guard acts as an immediate post-launch checkpoint, restoring user control over app switching.

### How does it handle legitimate deep links?
Redirect Guard gives you full control through multiple layers:
- **Confirmation Mode**: Shows an instant dialog displaying the source app, target app, and deep link URL. You can proceed to the target app with one tap or choose "Always allow redirects from this app".
- **Applications & Whitelist Management**: You can whitelist trusted source apps or exclude specific target apps directly from the Applications tab.
- **Normal Launch Protection**: The service detects standard home screen launcher intents so that opening your apps normally from your launcher or app drawer is never blocked.

### Is this secure?
Yes, Redirect Guard is designed with strict security and privacy standards:
- **No Internet Access**: The app does not request the `INTERNET` permission in its AndroidManifest. Android physically prevents the app from accessing the network or transmitting data.
- **100% Offline**: All event checks, logs, and settings operate entirely on your device with zero telemetry or data collection.
- **Fully Open Source**: The entire codebase is open source and reproducible, allowing anyone to inspect the source code and verify build integrity.

### Why is an app guarded but Redirect Guard does not trigger?
If an app is on your guarded list but redirects are not being intercepted, check the following:
- **Source App Whitelist**: Verify that the source app where the redirect begins (such as Google Chrome) is not whitelisted in the Applications tab. Whitelisted source apps are completely exempt from interception.
- **Accessibility Service Health**: Check that Android background battery restrictions have not stopped or killed the Accessibility Service. You can check service health on the dashboard and re-enable it if needed.

## Privacy Policy

Redirect Guard for Android operates completely offline. It does not collect, monitor, or transmit any personal data. You can read the full policy at [Privacy Policy](https://rdevz-ph.github.io/RedirectGuard/privacy.html).

## License

This project is licensed under the Apache License 2.0. See the [LICENSE](LICENSE) file for details.
