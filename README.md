# EOTC Management App

An Android application for the Ethiopian Orthodox Tewahedo Church (EOTC) Central Management System. The project includes screens and data models for church structure, members, announcements, events, attendance, and user accounts.

## Technology

- Java
- Android SDK (compile SDK 37; minimum SDK 24)
- AndroidX and Material Components
- Room for local data storage
- Gradle build system

## Getting started

1. Install Android Studio with the Android SDK platform for API 37.
2. Clone this repository and open the project folder in Android Studio.
3. Allow Gradle to sync and download the required dependencies.
4. Run the `app` configuration on an emulator or connected Android device.

You can also build a debug APK from PowerShell in the project folder:

```powershell
.\gradlew.bat assembleDebug
```

Run the local unit tests with:

```powershell
.\gradlew.bat test
```

## Project layout

- `app/src/main/java/` — application, UI, and data source code
- `app/src/main/res/` — Android resources and layouts
- `gradle/libs.versions.toml` — dependency and plugin versions

Local Android SDK configuration is kept in `local.properties` and should not be committed.
