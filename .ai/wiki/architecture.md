# 🏛️ Архітектура та стек технологій

## 1. Загальні принципи архітектури

Проект побудовано за принципами Clean Architecture з чітким розділенням відповідальності та принципом спрямування залежностей **згори донизу**:

```
composeApp  --->  feature:*  --->  core:common-ui / core:network / core:data-store  --->  core:domen  --->  core:common
```

- **`composeApp`**: Точка входу в додаток (Android Application `HomeApp` / iOS Framework), ініціалізація Koin DI (`initKoin`), верхньорівнева навігація (`AppNavigation`): `LoginScreen` без сесії; після входу `SignedInNavigation` з одним `NavHost` і `DesignBottomBar`, де збираються екрани фіч.
- **`feature:*`**: Фічні модулі `login`, `home`, `inverter`, `thermostat`, `cameras`, `smartdevice`. Фічі **не залежать одна від одної**, єдиний виняток — головна фіча `feature:home`: вона залежить від `feature:inverter` і `feature:thermostat` і збирає їх композиції у загальних `OverviewScreen` і `SettingsScreen`. Жодна фіча не залежить від `feature:home`. Фічі пристроїв віддають екрани (`inverterGraph`, `thermostatGraph`, `smartDeviceGraph`) та вкладки нижньої панелі (`inverterTabs`); екран розумних пристроїв — не вкладка, його відкриває кнопка в шапці огляду; ViewModel лежить у папці свого екрана (`screens/<name>/`).
- **`core:domen`**: Чистий Kotlin-модуль без залежностей від Compose чи Ktor. Містить доменні моделі (`InverterConnection`, `InverterSnapshot`, `ThermostatSnapshot`, `ThermostatMode`, `SmartDevice`, `DeviceSchedule`, `EnergyStats`, `DailyEnergy`, `AuthSession`, `AppTheme`, `AppLanguage`, `ResultState`), інтерфейси репозиторіїв (`AuthRepository`, `InverterRepository`, `DeyeCloudRepository`, `ThermostatRepository`, `SmartDeviceRepository`, `DataStoreRepository`) та use-case'и (`AuthUseCase`, `InverterUseCase`, `ThermostatUseCase`, `SmartDeviceUseCase`, `DataStoreUseCase`); також `SmartDeviceScheduler`, що виконує графіки розеток і запускається разом із застосунком.
- **`core:network`**: Реалізація `AuthRepositoryImpl` (Firebase Auth REST API), `InverterRepositoryImpl` (Solarman V5 Modbus TCP), `DeyeCloudRepositoryImpl` (Deye Cloud OpenAPI) `ThermostatRepositoryImpl` / `TuyaCloudClient` (Engo / Tuya Cloud OpenAPI з підписом HMAC-SHA256) та `SmartDeviceRepositoryImpl` / `CozyLifeClient` (розетки CozyLife: TCP 5555 і UDP-пошук 6095).
- **`core:data-store`**: Кросплатформена реалізація локального сховища Preferences на базі AndroidX DataStore (Expect/Actual для Android та iOS).
- **`core:common-ui`**: Спільна дизайн-система Material 3 (анімована тема, перемикач мови, компоненти `AppButton`, `DateField`, `TextFieldWithLabel`, діалоги `ConfirmBottomSheet`, `ErrorContainerCard`, snackbar-и та хелпери форматування).
- **`core:resource`**: Ресурси додатка (рядки локалізації `values` / `values-uk`, іконка сплеш-екрана, кольори).
- **`core:common`**: Логер, `PlatformConfig`, `AppInfo`, криптографія (`sha256Hex`, `hmacSha256Hex`), утиліти дат та рядків.

---

## 2. Управління станом (UI State Management) та обробка помилок

1. **ViewModel**: Кожна фіча використовує `androidx.lifecycle.ViewModel`, оголошений у `commonMain`.
2. **State Flow**: ViewModel надає незмінний `StateFlow<UiState>` (`UiState` є immutable `data class`).
3. **Compose Integration**: Екрани підписуються на стан через `collectAsState()` або `collectAsStateWithLifecycle()` (у фічах пристроїв — щоб опитування зупинялося у фоні).
4. **DI Injection**: Екрани отримують ViewModel через Koin: `koinViewModel()`.
5. **Обробка помилок завантаження даних (Load Errors)**: компонент `ErrorContainerCard` із заголовком **«Не вдалося завантажити дані»**, деталями помилки та кнопкою **«Повторити»**, яка повторно запускає завантаження. В інверторі використовується через `InverterStateGate` (заголовок «Не вдалося з'єднатися з інвертором»).
6. **Обробка помилок дій (Action Errors)**: шторка `ConfirmBottomSheet` із заголовком **«Упс, щось пішло не так»**, деталями помилки та кнопкою **«Повторити»** (`retryLastAction`).
7. **Діалоги підтвердження**: усі деструктивні дії реалізуються через `ConfirmBottomSheet` з `core:common-ui`.
8. **Структура моделей та екранів**: моделі UI-стану виносяться в окремі файли у `model/`; якщо у фічі кілька екранів, вони лежать у `screens/`.

---

## 3. Локальне сховище (DataStore)

`DataStoreRepositoryImpl` працює з `DataStore<Preferences>`. Ключі описані в `PreferenceKey`:

- Тема (`AppTheme`: System, Dark, Light) та мова (`AppLanguage`: Ukrainian, English);
- Сесія користувача (`IdToken`, `RefreshToken`, `TokenExpiresAt`, `UserId`, `UserEmail`);
- Підключення до інвертора (`InverterHost`, `InverterLoggerSerial`), тариф (`InverterTariff`) історія добових підсумків енергії (`InverterHistory`, JSON `List<DailyEnergy>`), годинні покази та заряд батареї за сьогодні (`InverterHourlyHistory`, `InverterSocHistory`), ємність батареї та мінімальна напруга мережі (`InverterBatteryCapacity`, `InverterMinGridVoltage`); історія днів, годинні покази та заряд копіюються в Firestore (`users/{uid}/inverter/...`);
- Налаштування термостата Engo (`ThermostatCloudRegionKey`, `ThermostatClientId`, `ThermostatClientSecret`, `ThermostatDeviceId`, `ThermostatCloudEmail`, `ThermostatCloudPasswordHash`);
- Список розумних пристроїв разом з графіками (`SmartDevices`, JSON `List<SmartDevice>`).

При виході з акаунта (`logout`) видаляються лише ключі сесії; `PreferenceKey.getSavedKeys()` (тема, мова, налаштування й історія інвертора та налаштування термостата) зберігаються.

---

## 4. Мережевий шар

Додаток **не використовує нативні Firebase чи Tuya SDK**. Мережа працює чотирма шляхами:

1. **Firebase Auth REST API** (Ktor HTTP Client):
   - `accounts:signInWithPassword` — вхід за паролем;
   - `accounts:signUp` — реєстрація;
   - Secure Token `/token` — оновлення сесії.
2. **Локальний зв'язок з інвертором**: сирий TCP до Wi-Fi логера (порт 8899), протокол Solarman V5 з Modbus RTU всередині — докладно в [feature-inverter.md](feature-inverter.md).
3. **Engo / Tuya Cloud OpenAPI** (потребує, щоб пристрій був прив'язаний до Cloud-проєкту; див. обмеження у feature-thermostat.md): Ktor REST HTTP запити до `openapi.tuyaeu.com` / `openapi.tuyaus.com` з використанням канонічного підпису HMAC-SHA256 (`TuyaCloudClient`) для отримання токена, статусу термостата та відправки команд — докладно в [feature-thermostat.md](feature-thermostat.md).
4. **Локальний зв'язок з розетками CozyLife**: TCP до розетки (порт 5555, JSON-рядки з `\r\n`) і UDP-розсилка пошуку на `255.255.255.255:6095` через `ktor-network` — докладно в [feature-smartdevice.md](feature-smartdevice.md).

---

## 5. Впровадження залежностей (Koin)

Ініціалізація Koin відбувається у `composeApp` за допомогою функції `initKoin()`:

```kotlin
startKoin {
    modules(
        listOf(
            appScopeModule(),
            domenModule(),
            dataStoreModule(),
            networkModule(firebaseConfig, enableNetworkLogs),
            featureLoginModule(),
            featureHomeModule(),
            featureInverterModule(),
            featureThermostatModule(),
            featureSmartDeviceModule(),
            mainModule(),
            commonUiModule(),
            commonUiPlatformModule(),
            commonModule(),
            commonPlatformModule(),
        )
    )
}
```

Кожен модуль надає власний метод `di/Module.kt` (наприклад, `featureInverterModule()`), що робить структуру модульною та легко розширюваною.

---

## 6. Конфігурація та секрети

Ключі API, ідентифікатори додатків та інші секрети **заборонено хардкодити у вихідному коді Kotlin**: їх виносять через `buildConfigField` у `build.gradle.kts` відповідного модуля і читають через згенерований `BuildConfig`.
- **Deye Cloud**: `deye.appId` та `deye.appSecret` в `local.properties` (Android) / `Secrets.xcconfig` (iOS).
- **Tuya / Engo Cloud**: `tuya.clientId` та `tuya.clientSecret` в `local.properties` (Android) / `Secrets.xcconfig` (iOS).
