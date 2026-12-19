# Prefix Blocker

**Copyright 2026 Mainak Jana**

A lightweight Android application that blocks incoming calls based on configurable phone-number prefixes.

## Features

- **Prefix-based call blocking:** Block incoming calls whose phone numbers begin with user-defined prefixes.
- **Custom prefix management:** Add and remove prefixes through a simple interface.
- **Blocked call history:** View previously blocked numbers, matched prefixes and timestamps.
- **Persistent storage:** Configured prefixes and call history are stored locally on the device.
- **Indian number normalization:** Handles common Indian phone-number formats, including `+91`, `91` and leading `0`.
- **Minimal interface:** A lightweight interface without unnecessary features.

## Important limitation

Android's `CallScreeningService` does not reliably provide screening callbacks for numbers saved in the user's contacts. Consequently, Prefix Blocker is intended primarily for blocking **unsaved incoming numbers**.

The application requires the user to grant the Android Call Screening role.

## Requirements

- Android 10 (API 29) or higher.
- Android device with Call Screening support.
- Permission to become the default call-screening application.

## Installation

### Install from source

1. Clone this repository.
2. Open the project in Android Studio or another compatible development environment.
3. Build the application using Gradle.
4. Install the generated APK.
5. Open Prefix Blocker and enable its call-screening role when prompted.

### Build using Gradle

On Windows PowerShell:

```powershell
.\gradlew.bat assembleDebug
```

The debug APK is generated at:

```text
app/build/outputs/apk/debug/app-debug.apk
```

## Technology

- Kotlin
- Android SDK
- Android `CallScreeningService`
- Gradle
- SharedPreferences for local storage

## Privacy

Prefix Blocker stores configured prefixes and blocked-call history locally on the device.

The application is designed without requiring a remote server for its core functionality.

## Open-source licence

This project is distributed under the Apache License, Version 2.0. See the [LICENSE](LICENSE) file for details.

## Contributions

Contributions, bug reports and suggestions are welcome.

## Author

Mainak Jana