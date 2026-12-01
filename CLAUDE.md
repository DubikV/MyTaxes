# CLAUDE.md

Guidance for AI assistants working in this repository.

## Project

**Home Assistant** — Kotlin Multiplatform + Compose Multiplatform app (Android, iOS).
The app monitors a Deye hybrid inverter (SUN-xK-SG04LP3): energy flow overview, battery, statistics, generator and connection settings.
After signing in the user lands on the overview (`feature:home`) with the bottom bar; signed out users only see the login (temporary).

Package root: `com.gmail.vanyadubik.homeassistant`. Android applicationId: `com.gmail.vanyadubik.homeassistant` (debug suffix `.debug`).

## Tech stack

Kotlin 2.4 · Compose Multiplatform 1.9 (Material3) · Navigation Compose · Koin (DI, `viewModelOf`) ·
Ktor client (OkHttp / Darwin) + ktor-network (raw TCP) · kotlinx.serialization · kotlinx.datetime · AndroidX DataStore (preferences) ·
Gradle version catalog (`gradle/libs.versions.toml`, type-safe project accessors `projects.core.domen`).

Firebase is used only for **authentication and the Firestore backup of the inverter history, through the REST API with Ktor** (no native Firebase SDKs, no push notifications):
- Auth: Identity Toolkit (`accounts:signInWithPassword`, `accounts:signUp`) and Secure Token (`/token` refresh).
- Config (Web API key, project id): `composeApp/.../di/FirebaseSettings.kt`.
- Firestore (`FirestoreHistoryRepository`, `core:network`): the inverter history of a signed-in user is copied to `users/{uid}/inverter/history` (totals of the days) and `users/{uid}/inverter/today` (hourly readings and battery charge of the current day); `firestore.rules` lets a user reach only their own documents. `InverterUseCase.restoreHistory()` merges the copy into the local history once for each user, `backupHistory` writes back at most every 15 minutes and only what changed. Settings and the voltage history of the last half hour are not copied.

The inverter data has two selectable sources (`InverterSource`, chosen in the inverter Settings): **Local** and **Deye Cloud**. Deye Cloud (`DeyeCloudRepositoryImpl`, `core:network`) uses the OpenAPI (`account/token` with a SHA-256 password hash, `station/list`, `station/latest`, `station/history`); the App ID / App Secret of the developer application (developer.deyecloud.com) are set at build time, not by the user: `deye.appId` / `deye.appSecret` in `local.properties` (Android, via `buildConfigField` in `core:network`) and `DEYE_APP_ID` / `DEYE_APP_SECRET` in `iosApp/Configuration/Secrets.xcconfig` (iOS, from `Secrets.xcconfig.example`, read from Info.plist); the user only enters the account email and password, refreshes every few minutes and does not provide battery voltage/current/temperature or phase voltages (those `InverterSnapshot` fields are nullable). Its field names come from a community integration and are **not verified** against the official docs.

The room thermostat **Engo Smart E20IWIFI** (`feature:thermostat`) is read and controlled through the Tuya Cloud OpenAPI (`TuyaCloudClient`, `core:network`; `tuya.clientId` / `tuya.clientSecret` in `local.properties`, `TUYA_*` in `Secrets.xcconfig`). **Known blocker:** the device must be linked to the Tuya Cloud project (Devices → Link App Account, QR scanned in Smart Life / Tuya Smart); the OEM app Engo Smart cannot be linked, so until the thermostat is paired in Smart Life every device call fails with `1106 permission deny` / `40001900 No space permission`. Known client defects not fixed yet: the command body is `{"commands": {...}}` with a string `value` (Tuya expects an array and typed values), the session cache ignores region/clientId/deviceId, missing readings fall back to made-up temperatures, and some error texts are hardcoded in `TuyaCloudClient`. Alternatives (local Tuya protocol on port 6668 with a local key, a Raspberry Pi bridge) are discussed in `.ai/wiki/feature-thermostat.md`.

Video surveillance (`feature:cameras`) talks to a local **Hikvision recorder (NVR)**: ISAPI over HTTP (Digest/Basic, `HikvisionIsapiClient` in `core:network`) for the cameras, pictures and the search of recordings, RTSP for live video and playback (Android only; iOS shows pictures). The recorder address, ports and account are entered in the camera settings and stored in DataStore (**the password in plain text**). It is written from the ISAPI/RTSP documentation and **not verified on a real recorder**; see `.ai/wiki/feature-cameras.md`.

Smart devices (`feature:smartdevice`) are sockets of the **CozyLife** family in the local network (the plug BSD33 was the one at hand). The user keeps a list of devices (name + IP address, `PreferenceKey.SmartDevices`, JSON, kept after logout) and each one has an on/off switch and a weekly schedule. `CozyLifeClient` (`core:network`, ktor-network) talks to a plug over TCP port 5555 with one JSON object per line ended with `\r\n` (`{"pv":0,"cmd":N,"sn":"<ms time>","msg":{…}}`; cmd 0 info, 2 query `attr:[0]`, 3 set `{"attr":[1],"data":{"1":255|0}}`) and finds devices by a UDP broadcast of the info command to `255.255.255.255:6095` (the answer has `msg.did` / `msg.ip`). The protocol comes from the open source CozyLife integrations for Home Assistant and is **not verified on a real BSD33**: with a fixed old `sn` the plug answered every command with `"res":23` (meaning unknown); `sn` is now the current time in ms, which has not been confirmed to help. Everything sent and received is logged with the tag `CozyLife`. Power, voltage and energy readings are not read yet. The schedule (`DeviceSchedule`, per day of the week any number of periods in 15 minute steps, copy of a day to all days) is run by `SmartDeviceScheduler` (`core:domen`, started with the app in `domenModule`, checks every 20 s): it is **not a background service**, so nothing is switched when the system has stopped the app. See `.ai/wiki/feature-smartdevice.md`.

The local source is read **without Firebase**: `SolarmanV5Client` (`core:network`, ktor-network raw TCP) talks to the inverter's Wi-Fi data logger on port 8899 and wraps Modbus RTU frames in Solarman V5 frames. `InverterRepositoryImpl` holds the register map (daily energy 514–529, live values 586–675); the addresses are from Deye's protocol document and are **not yet verified on a device**. The connection (logger IP + serial number) and tariff are stored in DataStore and edited in the inverter Settings screen. Inverter settings and the generator are read-only for now (no Modbus writes). The grid protection limits are read from holding registers 185 (maximum voltage) and 186 (minimum voltage), 0.1 V; found by comparing a dump of registers 0–800 with the display (265 V / 180 V), the same values are also in 350–357 (probably protection stages), so 186 is not certain; the minimum can also be entered by hand in the settings and is used when the inverter does not report it (Deye Cloud). The hourly statistics of the day are not given by the inverter: `InverterUseCase` keeps the last reading of the daily counters of each hour (`InverterHourlyHistory`) and shares the energy between two readings evenly over the hours between them (the app reads the inverter only while the overview is open); the grid voltage of the last 30 minutes is kept in memory only (`gridVoltageHistory`).

## Module layout and dependency rules

```
composeApp            app entry points, Koin start, navigation, MainViewModel, splash
feature:login         LoginScreen + LoginViewModel (sign in / sign up with email and password)
feature:home          main feature: general `OverviewScreen` and `SettingsScreen` (language, account) that put together the composables of `feature:inverter` and `feature:thermostat`; `homeOverviewTab` / `homeSettingsTab`
feature:inverter      inverter composables only: `InverterOverview`, `InverterSettingsSection`, `inverterGraph` (Battery, Stats, Generator, Voltage) + `inverterTabs`
feature:cameras       Hikvision NVR video surveillance: `CameraPreviewCard`, `camerasGraph` (cameras grid, live, recordings) + `camerasTab`, `CamerasSettingsSection`; `RtspPlayer` is expect/actual (LibVLC on Android, pictures on iOS; Media3 was dropped because it rejects the SDP of the recorder)
feature:smartdevice   smart devices (CozyLife sockets): `smartDeviceGraph` (list of devices: switch, add / change / delete, search of the network, schedule sheets); a screen that is not a tab, the overview opens it with a button in its header
feature:thermostat    thermostat composables only: `ThermostatCard`, `thermostatGraph` (control screen), `ThermostatSettingsSection` (Engo E20IWIFI, Tuya Cloud)
core:domen            pure Kotlin domain: models, repository interfaces, use cases (no Ktor/Compose)
core:network          Ktor client, DTOs, Firebase Auth repository, Solarman V5 client + inverter repository
core:data-store       DataStore implementation of DataStoreRepository (expect/actual per platform)
core:common           platform helpers (logger, PlatformConfig, AppInfo, date utils) + `commonPlatformModule`
core:common-ui        theme (animated light/dark switch), shared components (`GlassCard`, `DesignBottomBar` + `BottomBarTab`, `DesignErrorCard`), dialogs, formatting helpers
core:resource         compose resources (strings) and colors; `Res` class in `com.gmail.vanyadubik.homeassistant.resource`
```

Dependencies flow downwards: `composeApp → feature:* → core:common-ui / core:network / core:data-store → core:domen → core:common`. Features never depend on each other, with one exception: the main feature `feature:home` depends on the device features (`feature:inverter`, `feature:thermostat`, `feature:cameras`) to assemble its overview and settings screens; nothing depends on `feature:home` except the app module. Domain code must not depend on network/UI. Repository **interfaces live in `core:domen`**, implementations in `core:network` / `core:data-store`.

## Conventions

- Each module has `commonMain`, `androidMain`, `iosMain` where needed; platform differences use `expect/actual`.
- Each module exposes a Koin module function in `di/Module.kt` (`domenModule()`, `networkModule(...)`, `featureLoginModule()`, `featureInverterModule()` …). Register new modules in `composeApp/.../di/KoinModules.kt` (`initKoin`).
- UI state: ViewModel exposes `StateFlow<UiState>` (immutable data class); screens use `collectAsState()` / `collectAsStateWithLifecycle()` and `koinViewModel()`. Screens take navigation callbacks as parameters.
- **Model and Screen File Structure**: UI state models MUST be extracted into a separate file under `model/` (e.g. `featureinverter/model/InverterUiState.kt`). If a feature contains 2+ screens, group screen files into a `screens/` subdirectory.
- **Error Handling & Retry Rules**:
  - **Data Load Failures**: Render `ErrorContainerCard` (error icon `ErrorOutline`, title "Failed to load data" / "Не вдалося завантажити дані", error message, and "Retry" / "Повторити" button with `Refresh` icon that re-triggers data loading).
  - **Action / Submission Failures**: Render `ConfirmBottomSheet` with title "Oops, something went wrong" / "Упс, щось пішло не так", error message, confirm button "Retry" / "Повторити" (re-executes failed action via `retryLastAction`), and cancel button.
- **Confirmation Dialogs**: All confirmation dialogs for destructive actions MUST be implemented using `ConfirmBottomSheet` from `core:common-ui`.
- **No Hardcoded Keys or Secrets in Code**: Never hardcode Firebase keys, App IDs, API keys, or environment secrets directly in Kotlin source files. Always configure them via `buildConfigField` in `build.gradle.kts` and access via generated `BuildConfig`.
- **Navigation**: `composeApp/.../navigation/AppNavigation.kt` shows `LoginScreen` when signed out; when signed in, `SignedInNavigation` owns the one `NavHost` and the `DesignBottomBar`. Features only offer screens (`inverterGraph`, `thermostatGraph`, `smartDeviceGraph`, `OverviewScreen`, `SettingsScreen`) and tabs (the smart devices screen is not a tab: `OverviewScreen` has a button for it in its `HomeHeader`, `trailing` slot, and gets its callback `onOpenSmartDevices` from `SignedInNavigation`); a screen that shows content of other features (overview, settings) lives in `feature:home` and uses their composables (`InverterOverview`, `ThermostatCard`, `InverterSettingsSection`, `ThermostatSettingsSection`) directly. `SignedInNavigation` only registers the screens and passes navigation callbacks.
- **Landscape / wide windows** (portrait stays the default): `SignedInNavigation` provides `LocalWindowLayout` (`isLandscape = width > height`, `core:common-ui/ui/adaptive`) and shows the tabs as `DesignNavigationRail` at the side in landscape instead of `DesignBottomBar` (the NavHost stays in the same place, so screens keep their state). Screens choose their layout by `LocalWindowLayout.current.isLandscape` (overview: inverter left, thermostat/cameras right; cameras grid: adaptive columns; live and playback: video on the left, choices in a 260.dp pane on the right). Every destination is wrapped in `AdaptiveContent(maxWidth)`, which centers it and limits its width (600.dp for columns of cards, 1000.dp for the overview and cameras); a screen with a full screen video is not limited (`FullscreenController.isActive`). The orientation of the device is never changed by the app.
- **Choices wrap, they do not scroll**: a choice among a few options (cameras, kinds of settings, speeds) uses `DesignChipGroup` (`FlowRow`), not a horizontally scrolling row.
- **ViewModel placement**: a ViewModel lives in the same folder as the screen or section that uses it (`screens/<name>/`), e.g. `screens/battery/BatteryScreen.kt` + `BatteryViewModel.kt`.
- Localization: English (`values/`) and Ukrainian (`values-uk/`) in `core:resource`; add every new string to both files (the two files must have the same keys, and a Ukrainian value must not be left in English). Strings go to `strings.xml`, accessed with `stringResource(Res.string.x)`. **No user-visible text in code**, including `contentDescription`. The data layers (`core:domen`, `core:network`) know nothing about resources, so an error is reported as `ResultState.Error(code = ErrorCode.X, args = [...])` (and `ApiException(code, args)`), with an English `message` only for the log; the ViewModel turns it into text with `ResultState.Error.localizedMessage()` (`core:common-ui`, maps the code to `error_*` strings). Add a new error as a code in `ErrorCode`, a string in both files and a branch in `ErrorText.kt`. An error without a code (a message of a server) is shown as it came.
- Numbers are shown with `Double.formatNumber()` (`core:common-ui/utils/Format.kt`), dates with `LocalDate.formatDate()`.

## Commands

```shell
./gradlew :composeApp:assembleDebug                     # build Android debug APK
./gradlew :composeApp:compileKotlinIosSimulatorArm64    # verify iOS compilation
```

iOS: open `iosApp/iosApp.xcworkspace` after `pod install`; the Xcode project embeds the `ComposeApp` framework.
