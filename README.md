# Bandwagon Usage Assistant

> [!IMPORTANT]
> **[MIT + Commons Clause 1.0](LICENSE)**
>
> Free to use, modify and share, including for internal business use. **No direct resale or rebranding for sale.** You may integrate this software into commercial products, but you may not charge for products or services whose value derives entirely or substantially from its functionality. Include the copyright and full license notices, including the Commons Clause, in copies or substantial portions.
>
> 个人和企业均可免费使用、修改和分享。**禁止直接转售或换名出售**，也不得对价值全部或主要来自本软件功能的产品或服务收费。可以集成到有独立价值的商业产品中，前提是其价值并非全部或主要来自本软件。分发副本或实质性部分时，请保留版权声明和完整许可（含 Commons Clause）。

Bandwagon Usage Assistant is a small Android app for checking BandwagonHost / KiwiVM traffic usage through the KiwiVM API.

It focuses on one simple job: open the app, tap refresh, and see current monthly traffic usage without logging into the web control panel.

## Use Case

This app is useful when you only want to check usage and basic service status quickly. KiwiVM APIs can support more advanced operations such as rebooting or reinstalling a VPS, but this app intentionally keeps the scope small and read-oriented.

## Features

- Save KiwiVM VEID and API Key locally in the app.
- Query `getLiveServiceInfo`.
- Show used, total, remaining traffic, usage percentage, reset date, and update time.
- Show basic service status such as running state, IP, SSH port, OS, disk, RAM, and swap.
- Home screen widget for quick traffic status.
- Usage threshold notifications.
- Automatically follow the system light/dark mode by default, without an in-app theme switch.
- No reboot, shutdown, reinstall, or other destructive VPS operations.

## Latest Update — v0.1.1

- Added automatic system theme following for the Jetpack Compose UI.
- Added dark-mode colors for the background, cards, text, fields, progress indicators, status pills, and system bars.
- API behavior and local credential storage are unchanged. No real VEID, API key, server IP, account data, or device-specific path is included in the repository.

## Build

Requirements:

- JDK 17
- Android SDK
- Gradle wrapper included in this repository

Build debug APK:

```bash
./gradlew :app:assembleDebug
```

The debug APK will be generated under:

```text
app/build/outputs/apk/debug/
```

## Main Source

```text
app/src/main/java/com/agentos/bandwagonusage/
```

## Privacy

Do not commit a real VEID, API Key, server IP, SSH port, or account information. Credentials should stay only in the installed app's private storage.

## License

See the [MIT License with Commons Clause 1.0](LICENSE). Third-party materials retain their own terms.
