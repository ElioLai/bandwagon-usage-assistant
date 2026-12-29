# Bandwagon Usage Assistant

> [!IMPORTANT]
> **Free for personal and internal business use.** You may charge for your own work, such as testing and reports. Without written permission, you may not sell the original or modified versions, charge for downloads or access, or bundle their features into paid products or services. Keep attribution, the project URL and the [full license](LICENSE) when sharing for free.
>
> **个人和企业内部均可免费使用。** 可以用它开展收费业务，例如检测并交付报告。未经书面授权，禁止出售原版或改版、收取下载或使用费，或将其功能打包进付费产品或服务。免费分享时请保留署名、项目链接和[完整许可](LICENSE)。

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

See the [Free Use and No Paid Distribution License](LICENSE). Third-party materials retain their own terms.
