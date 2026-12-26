// External changelogs data source (preserves index.html cleanliness and file:// offline support)
window.CHANGELOGS_TEXT = `## Version 1.9 | Latest Release | December 26, 2026
### Fixed
- Redirects to Already Opened Apps: Fixed an issue where ad redirects to a guarded app (such as Shopee or TikTok) bypassed protection if the app had already been opened from the home screen earlier.
- Allow & Open Near Countdown End: Fixed an issue where tapping Allow & Open with only a few seconds left on the confirmation countdown still force-stopped the app when the timer finished by cancelling the countdown immediately when a button is tapped.
- Stay in App Loop Without Shizuku: Fixed a prompt loop when Shizuku is not running (such as after a device reboot) by bringing the originating app back to the front when tapping Stay in App.
- Duplicate Counts in Redirect Report: Fixed an issue where prompted redirects were counted twice by updating the existing record in place when you respond.
- Sharing Text to Guarded Apps: Excluded Android Share intents from interception so shared text and media are not lost when intentionally sharing to a guarded app.
### Changed
- Optional Notifications and Battery Exemption in Setup: Made Notifications and Battery Exemption optional steps in the Setup Wizard so you can enter Redirect Guard once the three required permissions are configured.
- Disabled Cloud Backup of Redirect History: Disabled Android Auto Backup and excluded app preferences from cloud backup rules so saved redirect link history stays strictly on your device.

## Version 1.8 | December 22, 2026
- Redirect Report Leaderboard: Added a new Report page accessible from the floating bottom navigation bar that ranks apps by how many ad redirects they triggered.
- Per-App Redirect History and Uninstall: Tapping an app on the leaderboard opens its ad redirect history with a button to copy a summary report and an Uninstall App button with a confirmation dialog.
### Fixed
- Setup Requirements Stuck After App Updates: Fixed an issue where opening Redirect Guard after installing an update could leave the Setup & Requirements screen showing 5 of 5 steps completed with a disabled button until manually refreshed.
- Empty and Missing Redirect Record Handling: Hardened redirect history loading and the Report page against empty lists, missing fields, and duplicate entries so the app stays stable when no records exist yet.
### Changed
- Expanded Redirect History Limit: Increased stored redirect history capacity from 50 to 200 records for more accurate leaderboard reporting.

## Version 1.7 | November 6, 2026
- Automatic Accessibility Toggle on Pause: Added an automatic toggle that disables the accessibility service via Shizuku when protection is paused, allowing banking apps to open without accessibility warnings, and re-enables it automatically when protection is resumed.
### Optimized
- Source App Task Restoration: Optimized source app restoration after an auto-kill by focusing the active task ID through Shizuku shell to preserve video playback and active screens without resetting child activities (#2).
- Home Screen Focus Guard: Added a focus guard in the accessibility service to catch and redirect unwanted launcher focus back to the originating app after an auto-kill.

## Version 1.6 | November 3, 2026
- Direct Launch for Redirect Tester: Added an Open Redirect Tester button in the About dialog when the companion Redirect Tester app is already installed so you can launch it immediately.
- Companion Video Player Ad Redirect Test: Added a full-screen video player test in the companion Redirect Tester app with playback position saving to verify that video progress is preserved when redirects are blocked.
### Fixed
- Preserved App State on Blocked Redirects: Fixed an issue where returning from a blocked redirect reset the source app back to its home screen or reloaded media players by allowing the system window manager to return to the active task state naturally (#1).
- Landscape Scrolling in Applications View: Fixed an issue where the search bar and filter controls remained pinned to the screen and blocked scrolling in landscape orientation by unifying the view into a single scrollable layout.

## Version 1.5 | November 1, 2026
- Browser Presets Filter: Added presets and a dedicated filter for popular mobile browsers in the Applications view because web browsers are the most common source of redirect ads.
- Chrome Excluded from System Whitelist: Excluded Google Chrome from the system apps whitelist so ad redirects originating from preinstalled Chrome are intercepted properly.
- Official Website Shortcut: Added a direct button and link to the official project website in the About dialog.

## Version 1.4 | October 29, 2026
- Dedicated How It Works Dialog: Moved the detailed explanation of how Redirect Guard works, Android security limitations, and the role of Shizuku into a separate dialog accessible through a button in the About screen.
- Companion Redirect Tester Link: Added a direct button in the About dialog to download the companion Redirect Tester tool from GitHub releases.
- Direct Donate and Privacy Links: Added direct buttons in the About dialog to open the donation page and privacy policy on the official website.
### Fixed
- Confirmation Dialog Button Visibility: Fixed red button text color visibility in dark mode on the redirect confirmation dialog.

## Version 1.3 | October 29, 2026
- Dedicated Applications View: Added a dedicated Applications screen accessible directly from the bottom navigation bar to manage individual guard and whitelist protection for all installed apps.
- App Management Navigation Tab: Added an Applications tab to the floating navigation bar with a badge counter displaying the number of installed guarded apps.
- App Search and Filter Chips: Added instant search by app name or package identifier, along with filter chips for All, Guarded, Whitelisted, Shopping Presets, User Apps, and System Apps.
- Safety Confirmation Warnings: Added confirmation dialogs before turning on Guard All External Apps and before turning off Whitelist System Apps to prevent accidental disruptions.
- Synchronized Global Toggles: Global protection switches now automatically stay in sync with the app list when apps are turned on or off.
- Automatic Conflict Prevention: Added automatic conflict handling so guarding an app removes it from the whitelist, and whitelisting an app removes it from the guarded list.
- Shopping Presets Restoration: Added automatic restoration of installed shopping presets whenever Guard All External Apps is turned off.
- Installed App Verification: Configured preset lists and badge counters to only count and display applications that are actually installed on the device.
- Streamlined Main Dashboard: Moved global protection toggles to the Applications view and limited the dashboard whitelist card to user-installed external apps.

## Version 1.2 | October 28, 2026
- Material 3 Expressive Floating Toolbar: Added a floating pill toolbar at the bottom of the screen with animated tab switching between the main dashboard and the logs view.
- Dedicated Logs and Debug View: Moved interception records into a dedicated logs view that records live app events, debug logs (Log.d), error logs (Log.e), and warning logs (Log.w).
- Log Filter Toggles: Added filter chips to independently toggle redirects, debug logs, error logs, and warning logs.
- Persistent Log Filters: The app now saves your chosen log filter preferences across restarts and stops recording disabled log levels into memory.
- Log Search and Export: Added a real-time search field to filter logs by text, package, or link, along with a copy button that formats all visible logs with timestamps to your clipboard.
- Crash Handler and Reporter: Added an automated crash reporter running in an isolated process that displays exception details and provides a direct shortcut to open an issue on GitHub.
- Readable Stack Traces: Configured release build rules to preserve source file names and line numbers so crash stack traces remain readable.

## Version 1.1 | October 28, 2026
- Dedicated Setup Wizard: Added a guided first-launch setup wizard that checks and verifies all required permissions before entering the main dashboard.
- One-Tap Permission Setup via Shizuku: Added automated one-tap granting for notifications, overlay display, and battery optimization exemption through Shizuku.
- Setup Wizard Re-entry: Added an option on the main dashboard to reopen the setup wizard at any time.
### Fixed
- Recent Apps Guard Bypass: Fixed an issue where switching back to an app through Recent Apps allowed subsequent redirects to bypass the guard due to trailing launcher animation events.
- Immediate Prompt Dismissal on Complex Apps: Fixed a race condition where apps with rapid multi-activity launches, such as Shopee, caused the source app to be brought to the front over the confirmation dialog.
- Background Event Filtering: Added active window verification so background and closing window events from exiting apps do not trigger unintended redirect prompts.
- Normal App Switch Guard Invalidation: Fixed an issue where normal app switches from the home screen, app drawer, or sidebar were intercepted by invalidating the guard when a launch does not contain a deep link URL.

## Version 1.0 | Initial Release | October 27, 2026
- Initial Release: Initial official release of Redirect Guard for Android.
- Permission Confirmation Prompt: Added a prompt asking whether to stay in your current app or proceed to the target app when a redirect happens.
- Deep Link Interception: Added detection and blocking of unauthorized deep links from ads and external web pages.
- Process Kill Interception: Added automated termination of redirected target apps using Shizuku to keep you in your browser.
- Interception Modes: Added the ability to choose between asking for confirmation and instant auto-return.
- Smart Launcher Whitelist: Added automatic whitelisting for home screen launchers and system utilities to prevent false positives when launching apps normally.
- Guarded App Configuration: Added configurable presets for shopping apps alongside an option to guard all external apps.
- Activity Log: Added a log that records intercepted redirect events with timestamps, source app names, and target app names.
- Accessibility Health Monitoring: Added automated detection for killed or desynced accessibility service states, with options to force stop the app to clear stuck states, enable the service with one tap through Shizuku, and open system accessibility settings directly.
`;

