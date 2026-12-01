# 🏠 Фіча "Головна" (:feature:home)

Головна фіча: загальні екрани `OverviewScreen` і `SettingsScreen`, які збирають композиції з фіч пристроїв. Залежить від `feature:inverter`, `feature:thermostat` і `feature:cameras` (єдиний виняток із правила «фічі не залежать одна від одної»); від `feature:home` залежить лише `composeApp`. `NavHost` і нижня панель живуть у `composeApp` (`SignedInNavigation`).

## 1. Структура

- `screens/overview/OverviewScreen` — заголовок, `InverterOverview` (з `feature:inverter`) і `ThermostatCard` (з `feature:thermostat`; ховається, поки термостат не підключений і не прочитаний). Картка сама бере свій `ThermostatViewModel`. Далі `CameraPreviewCard` (з `feature:cameras`; жива картинка вибраної камери, ховається, поки реєстратор не підключений) з колбеками `onOpenCameras` і `onOpenCameraLive`. У шапці є кнопка розумних пристроїв (іконка `Devices`, колбек `onOpenSmartDevices`); сам екран живе у `feature:smartdevice`, а `feature:home` від нього не залежить.
- `screens/settings/SettingsScreen` + `SettingsViewModel` — вкладки `SettingsTab`: Загальні (мова, вихід з акаунта), Інвертор (`InverterSettingsSection`), Термостат (`ThermostatSettingsSection`), Камери (`CamerasSettingsSection`).
- `components/HomeHeader` — заголовок екранів; необов'язковий слот `trailing` ставить кнопки екрана в кінець заголовка.
- `model/HomeModel.kt` — `HomeRoutes`, `homeOverviewTab` / `homeSettingsTab` (`BottomBarTab`), `SettingsTab`, `SettingsUiState`.
- DI: `featureHomeModule()`.

## 2. Як збирається застосунок

`composeApp/.../navigation/AppNavigation.kt` → `SignedInNavigation`: один `NavHost` і `DesignBottomBar` (з `core:common-ui`). Він реєструє екрани й передає колбеки навігації:

| Звідки | Що |
|---|---|
| `feature:home` | `OverviewScreen`, `SettingsScreen`, вкладки `homeOverviewTab`, `homeSettingsTab` |
| `feature:inverter` | `inverterGraph(…)` (Батарея, Статистика, Генератор), `inverterTabs` |
| `feature:thermostat` | `thermostatGraph(…)` (екран керування) |
| `feature:cameras` | `camerasGraph(…)` (камери, наживо, записи), `camerasTab` |
| `feature:smartdevice` | `smartDeviceGraph(…)` (список розеток і графіки); не вкладка, відкривається кнопкою в шапці огляду |

Вкладки нижньої панелі: Головна, Батарея, Статистика, Камери, Налаштування.

## 3. Правило розміщення ViewModel

ViewModel лежить у папці свого екрана або секції: `screens/<name>/<Name>Screen.kt` + `<Name>ViewModel.kt` (так у `feature:home`, `feature:inverter`, `feature:thermostat`).
