# 🌡️ Фіча "Термостат Engo" (:feature:thermostat / :core:domen / :core:network)

Інтеграція та керування кімнатним термостатом **Engo Smart E20IWIFI** через Engo / Tuya Cloud OpenAPI. Окремий модуль `feature:thermostat`, не залежить від `feature:inverter`.

## 1. Огляд та архітектура

- **Доменні моделі (`core:domen`)**:
  - `ThermostatSnapshot` — поточна температура, цільова температура, статус реле `isHeating`, режим `mode`.
  - `ThermostatMode` — `Off`, `Heat`, `Auto`, `Eco`.
  - `ThermostatRepository` / `ThermostatUseCase` — статус, команди, збереження підключення (пароль хешується SHA-256).

- **Мережевий шар (`core:network`)**: `TuyaCloudClient` (Ktor, підпис HMAC-SHA256, v2.0 Thing Model API з фолбеком на v1.0), `ThermostatRepositoryImpl`.

- **Фіча (`feature:thermostat`, пакет `featurethermostat`)**:
  - `thermostatGraph(onBack, onOpenSettings)` (`ThermostatNavigation.kt`) — екран керування: `screens/thermostat/ThermostatScreen` (поточна/цільова температура, кроки ±0.5 °C, режими) + `ThermostatViewModel` (`refresh`, `adjustTargetTemperature`, `setMode`, `retryLastAction`; перечитує дані, коли змінюється підключення). Помилки завантаження — `DesignErrorCard`, помилки команд — `ConfirmBottomSheet` з «Повторити».
  - `screens/settings/ThermostatSettingsSection` + `ThermostatSettingsViewModel` — регіон, Device ID, email, пароль; секція без власного заголовка, її показує вкладка налаштувань хоста.
  - `ThermostatCard` (`components/`) — компактна картка без свого екрана: сама бере `ThermostatViewModel`, ховається, поки термостат не підключений і не прочитаний, і перечитує дані на `ON_RESUME`.
  - `model/ThermostatUiState.kt` — `ThermostatUiState`, `ThermostatSettingsUiState`.
  - DI: `featureThermostatModule()` у `di/Module.kt`, реєструється в `composeApp/.../di/KoinModules.kt`.

- **Конфігурація та секрети**: `tuya.clientId` / `tuya.clientSecret` у `local.properties` (Android) та `Secrets.xcconfig` (iOS). Користувач вводить лише дата-центр (Європа / США), Device ID (опційно), email і пароль акаунта Engo Smart.

## 2. Інтеграція в застосунок

`composeApp/.../navigation/AppNavigation.kt` після входу має один `NavHost` і нижню панель; туди підключається `thermostatGraph`. `ThermostatCard` ставить у `OverviewScreen` головна фіча `feature:home`; натискання відкриває маршрут `thermostat`. Картка й екран мають власні екземпляри `ThermostatViewModel`; картка перечитує дані, коли головна знову стає активною. Шестерня на екрані термостата переходить на вкладку Налаштування, де `ThermostatSettingsSection` стоїть окремою вкладкою.

## 3. Ключі DataStore (`PreferenceKey`)

`ThermostatCloudRegionKey`, `ThermostatClientId`, `ThermostatClientSecret`, `ThermostatDeviceId`, `ThermostatCloudEmail`, `ThermostatCloudPasswordHash`.

## 4. Відомі обмеження та стан інтеграції

**Прив'язка пристрою (блокер).** Токен проєкту (`/v1.0/token?grant_type=1`) отримується успішно, але запити до пристрою повертають `1106 permission deny` (v1.0) і `40001900 No space permission` (v2.0), поки термостат не прив'язаний до Cloud-проєкту на iot.tuya.com (Cloud → Development → проєкт → Devices → Link App Account → Add App Account, QR сканується у Smart Life / Tuya Smart). Service API проєкту авторизовані (IoT Core, Authorization Token Management, Smart Home Basic Service). Додаток **Engo Smart** — OEM з окремою базою акаунтів, QR у ньому показує «код прострочений». Тому потрібно додати E20IWIFI у Smart Life (після скидання Wi-Fi на термостаті; у Engo Smart він зникне, Device ID зміниться). Чи спарюється E20IWIFI зі Smart Life, не перевірено.

**Дефекти `TuyaCloudClient`, які ще не виправлено:**
1. `sendDeviceCommand` шле `{"commands": {...}}` з `value` як рядок; Tuya очікує `{"commands":[{"code":..,"value":..}]}` і типізоване значення (`temp_set` — число). Кнопки ± і режими, ймовірно, не працюють.
2. Email/пароль не беруть участь у авторизації (токен проєкту); email — лише ключ кешу, `passwordHash` не використовується.
3. Кеш сесії перевіряє лише email, а не регіон, `clientId` і `deviceId`.
4. Якщо у відповіді немає `temp_current` / `temp_set`, повертаються вигадані 21.5 і 22.0.
5. Евристика масштабу `raw > 100`; в повідомленні про помилку лишається лише код останнього ендпоінта (`1106`), підказка «Sync / Import Devices» застаріла, деякі рядки помилок захардкожені в клієнті.

**Альтернативи, якщо Smart Life не підійде:** локальний протокол Tuya (TCP 6668, AES; потрібні IP, Device ID і local key; local key для OEM-застосунку можна дістати перехопленням трафіку, ненадійно) або міст на Raspberry Pi. Тут Pi не знімає залежність від local key, лише вирішує, де працює код і чи є доступ ззовні.
