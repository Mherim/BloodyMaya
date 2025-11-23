# BloodyMaya

Android companion app that bridges Dexcom Follow blood glucose notifications to Huawei GT6 smartwatch.

## Overview

BloodyMaya captures blood glucose readings from the Dexcom Follow app on your Android phone and displays them on a Huawei GT6 smartwatch. This provides continuous glucose monitoring on the watch for users whose family members use Dexcom CGM systems.

## Features

- **Real-time Glucose Monitoring**: Captures Dexcom Follow notifications automatically
- **Trend Tracking**: Displays glucose trends (rising, falling, stable) with visual indicators
- **Data Persistence**: Stores readings locally with automatic deduplication
- **Watch Integration**: Sends glucose data to Huawei GT6 via Wear Engine (requires Huawei Developer account)
- **Clean UI**: Collapsible sections, settings management, and reading history

## Requirements

### Hardware
- Android phone (Android 8.0 / API 26 or higher)
- Huawei GT6 smartwatch
- Dexcom G6 CGM system with Dexcom Follow app installed

### Software
- Dexcom Follow app (region-specific version, e.g., `com.dexcom.follow.region1.mmol`)
- Notification permissions enabled for BloodyMaya
- Huawei Health app (for watch pairing)

## Installation

1. Download the APK from releases
2. Install on your Android phone
3. Grant notification access permissions when prompted
4. Enable the background service
5. Pair your Huawei GT6 watch via Huawei Health app

## Setup

### First-Time Configuration

1. **Enable Notification Access**:
   - Open BloodyMaya
   - Tap the settings cogwheel (bottom-right)
   - Tap "Enable Notification Access"
   - Enable BloodyMaya in system settings

2. **Start Background Service**:
   - Tap "Start Background Service"
   - Grant battery optimization exceptions if prompted

3. **Wait for Readings**:
   - Ensure Dexcom Follow app is receiving notifications
   - BloodyMaya will automatically capture and display readings

### Watch Connection

**Note**: Watch integration requires completing Huawei Developer account verification and configuring the Wear Engine SDK. This is currently in development.

## Architecture

### Components

- **DexcomNotificationListener**: Listens for Dexcom Follow notifications
- **BgForegroundService**: Keeps app running in background
- **BgSampleRepository**: Manages glucose reading storage with JSON persistence
- **DexcomNotificationParser**: Extracts glucose values and trends from notifications

### Data Model

```kotlin
data class BgSample(
    val id: Long,
    val timestamp: Long,
    val bgMmol: Double,
    val trend: String,
    val patientName: String
)
```

### Deduplication

Readings within 5 seconds with identical values, trends, and patient names are automatically filtered to prevent duplicates.

## Development

### Build

```bash
./gradlew assembleDebug
```

### Install

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

### Configuration

- **Package**: `com.bgbridge`
- **Application ID**: `com.bgbridge.bm`
- **Min SDK**: 26 (Android 8.0)
- **Target SDK**: 34 (Android 14)
- **Language**: Kotlin

### Tech Stack

- Kotlin 2.2.20
- Android Gradle Plugin 8.11.1
- Gradle 8.14
- AndroidX libraries
- Kotlinx Serialization (for JSON persistence)
- Kotlinx Coroutines
- Material Design Components

## Roadmap

- [x] Dexcom notification capture
- [x] Data persistence and deduplication
- [x] UI with collapsible sections
- [x] Trend arrow display
- [ ] Huawei Wear Engine SDK integration
- [ ] Watch app (HarmonyOS)
- [ ] Customizable alerts
- [ ] Data export functionality

## Troubleshooting

### No Readings Captured

1. Verify Dexcom Follow app is receiving notifications
2. Check notification access is enabled for BloodyMaya
3. Ensure background service is running
4. Check logs: `adb logcat | grep BloodyMaya`

### Watch Not Connecting

1. Ensure Huawei Health app is installed and watch is paired
2. Verify Wear Engine SDK is configured (developer account required)
3. Check watch status in app header

## License

TBD

## Credits

Created for BloodyMaja's Huawei GT6 smartwatch to enable Dexcom Follow glucose monitoring.
