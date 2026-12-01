# Home Assistant

Kotlin Multiplatform (Android + iOS) app that monitors a Deye hybrid inverter: energy flow overview, battery, statistics,
generator and connection settings. Data is read locally from the inverter's Wi-Fi data logger (Solarman V5 over TCP, port 8899).
The UI is available in English and Ukrainian (selectable in the app). Users sign in with Firebase Authentication (email/password).

## Setup

1. Create a Firebase project and enable **Authentication → Email/Password**.
2. Put the Web API key and project id into `composeApp/src/commonMain/kotlin/com/gmail/vanyadubik/homeassistant/di/FirebaseSettings.kt`.
3. In the app open **Settings** and enter the logger's IP address and serial number (phone and logger must be on the same network).
4. iOS: run `pod install` in `iosApp` (the Pods project is regenerated), then open `iosApp.xcworkspace`.

## Build

```shell
./gradlew :composeApp:assembleDebug                     # Android
./gradlew :composeApp:compileKotlinIosSimulatorArm64    # iOS compilation check
```

See [CLAUDE.md](./CLAUDE.md) for the architecture description.
