# SwissGuard VPN — Android App

Jetpack Compose VPN client for Android using WireGuard tunnel library.

## Requirements
- Android Studio Ladybug+
- Android SDK 34+
- Kotlin 2.0+

## Setup
1. Open project in Android Studio
2. Add wireguard-android dependency in app/build.gradle:
   `implementation 'com.wireguard.android:tunnel:1.1.1'`
3. Add kotlinx-serialization for JSON parsing
4. Build & run

## Architecture
- **data/ApiService.kt** — Controller API client
- **service/VpnTunnelService.kt** — WireGuard tunnel management
- **ui/MainActivity.kt** — Compose UI (Login + Server List)

## API
See https://status.swissguard.co/docs for full API documentation.
