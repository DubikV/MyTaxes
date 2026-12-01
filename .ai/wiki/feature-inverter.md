# ⚡ Фіча "Інвертор" (:feature:inverter)

Моніторинг гібридного інвертора Deye (SUN-xK-SG04LP3) у локальній мережі та Deye Cloud. Дизайн: темна тема (бірюзово-блакитні акценти). Модуль містить лише композиції інвертора; `NavHost`, нижня панель, загальні Огляд і Налаштування живуть деінде (див. [feature-home.md](feature-home.md)).

## 1. Місце в додатку

- Без входу користувач бачить лише `LoginScreen` (тимчасово, без кнопки «назад»).
- Після входу `composeApp/.../navigation/AppNavigation.kt` (`SignedInNavigation`) має один `NavHost` і `DesignBottomBar`. `feature:inverter` не має власної навігації та нижньої панелі: він віддає екрани й вкладки.
- Що віддає `feature:inverter`:
  - `InverterOverview(onOpenGenerator, onOpenVoltage, onOpenSettings)` — картки інвертора на загальному Огляді (`feature:home`);
  - `InverterSettingsSection()` — вкладка «Інвертор» у загальних Налаштуваннях (`feature:home`);
  - `inverterGraph(onOpenSettings, onBack)` — екрани Батарея, Статистика, Генератор, Напруга (`InverterRoutes.BATTERY` / `STATS` / `GENERATOR` / `VOLTAGE`);
  - `inverterTabs` — `BottomBarTab` Батарея та Статистика для нижньої панелі.
- Екрани завжди темні (`DesignTheme`), незалежно від теми додатка.

## 2. Екрани (`screens/<name>/`)

Кожен екран лежить у своїй папці разом із ViewModel (правило проєкту).

| Папка | Вміст |
|---|---|
| `overview/InverterOverview` | Статус мережі, схема потоків енергії (сонце, мережа, батарея з динамічною іконкою заряду та кольором, будинок) з анімованими лініями, картка генератора, картка напруги L1–L3 (тап відкриває екран «Напруга»). Картка термостата та заголовок — у `feature:home` |
| `battery/BatteryScreen` | Кільце заряду (SOC), статус (заряд/розряд/очікування), напруга, струм, температура, потужність |
| `stats/StatsScreen` | Вкладки День/Тиждень/Місяць/Рік; лінійний графік трьох серій (генерація, споживання, імпорт з мережі) з легендою та сіткою; за «День» — по годинах; зум щипком (до ×8) і зсув, «Скинути масштаб»; три картки підсумків однакової висоти, експорт і економія у ₴ |
| `voltage/VoltageScreen` | Напруга мережі за останні 30 хв: окремий графік (і окрема шкала) для кожної фази, лінії мінімуму (червона) та максимуму (помаранчева) інвертора, найнижча/найвища за 30 хв і запас до меж |
| `generator/GeneratorScreen` | Заглушка: значення генератора поки не зчитуються |
| `settings/InverterSettingsSection` | Джерело (Local / Deye Cloud), параметри підключення, тариф, ємність батареї |

Спільні компоненти (`components/InverterComponents.kt`): `InverterHeader` (формат бренду `"HOME ASSISTANT / ${title.uppercase()}"`), `InverterStateGate`, `kilowatts()`. Загальні `GlassCard`, `DesignBottomBar`, `BottomBarTab` — у `core:common-ui`.

`InverterStateGate` показує стан підключення: інвертор не налаштовано → кнопка в Налаштування; **першого завантаження ще не було** → індикатор «Підключення…»; помилка → `DesignErrorCard` з кнопкою «Повторити». Якщо дані вже є, показується вміст.

**Завантаження, коли дані вже є.** `EnergyFlowDiagram` отримує `isRefreshing` (`status == Connecting`), і блок Deye малює по периметру біжучий сегмент (`perimeterLoader`, `LOADER_DURATION_MS` / `LOADER_SEGMENT`). Спінер на всю картку лишається лише для першого завантаження.

## 3. ViewModel-и

- `overview/InverterViewModel` — спільні живі дані для Огляду, Батареї та Генератора. Опитує інвертор кожні 5 с (10 с після помилки), поки екран у `STARTED` (`collectAsStateWithLifecycle`). Пам'ятає останній стан (`lastState`): коли потік перезапускається після `WhileSubscribed(5s)`, він стартує з попереднього показу (`status = Connecting`), а не з порожнього, тож дані не зникають.
- `battery/BatteryViewModel` — ємність батареї та заряд за сьогодні.
- `stats/StatsViewModel` — вибраний період та `EnergyStats`.
- `settings/SettingsViewModel` — поля підключення, збереження через `InverterUseCase`. Мова та вихід з акаунта — у `feature:home`.

Моделі UI-стану в `model/InverterUiState.kt` (`InverterUiState`, `BatteryUiState`, `StatsUiState`, `SettingsUiState`, `SettingsMessage`).

## 4. Домен (`core:domen`)

- Моделі: `InverterConnection`, `InverterSnapshot`, `DailyEnergy`, `EnergyStats`, `EnergyBucket`, `StatsPeriod`.
- `InverterRepository.readSnapshot(connection)` — інтерфейс; реалізація в `core:network`.
- `InverterUseCase`:
  - `connection` — IP + серійний номер логера з DataStore;
  - `observeSnapshot()` — опитування з `ResultState` (`Inactive` — не налаштовано, `Loading`, `Success`, `Error`);
  - `observeStats(period)` — підсумки та діаграма з локальної історії;
  - історія добових підсумків (`PreferenceKey.InverterHistory`, до 400 днів) записується не частіше ніж раз на хвилину і лише коли значення змінилося;
  - годинні покази за сьогодні (`InverterHourlyHistory`): останній показ денних лічильників у кожну годину; енергія між двома показами ділиться порівну між годинами між ними (лічильники о півночі обнуляються, це показ перед першим); інвертор годинних даних не віддає;
  - заряд батареї за сьогодні (`InverterSocHistory`, 12 слотів по дві години);
  - `gridVoltageHistory` — напруга фаз за 30 хв лише в пам'яті; `minGridVoltage` — мінімум, введений вручну (запасний варіант, коли інвертор його не віддає);
  - розібрані історія, годинні покази та заряд кешуються в пам'яті (`historyCache` та ін.), запис у DataStore відбувається лише при зміні; `getPreference` має `distinctUntilChanged`.
- Ключі DataStore: `InverterHost`, `InverterLoggerSerial`, `InverterTariff`, `InverterHistory`, `InverterHourlyHistory`, `InverterSocHistory`, `InverterMinGridVoltage`, `InverterBatteryCapacity` (усі входять у `getSavedKeys`, тому переживають вихід з акаунта).
- Резервна копія у Firestore (`HistoryBackupRepository`, `FirestoreHistoryRepository`): `users/{uid}/inverter/history` (підсумки днів) і `users/{uid}/inverter/today` (годинні покази та заряд поточного дня). Відновлення (`restoreHistory`) зливає копію з локальними даними один раз для користувача, запис (`backupHistory`) — не частіше ніж раз на 15 хв і лише змінене. Правила — `firestore.rules`. Налаштування та напруга за 30 хв не копіюються.

## 5. Зв'язок з інвертором (`core:network`)

- `SolarmanV5Client` — сирий TCP (`ktor-network`) до Wi-Fi логера, порт **8899**. Кожен Modbus RTU-запит (функція 0x03) загортається в кадр **Solarman V5**: `0xA5`, довжина, контрольний код `0x4510`, лічильник, серійний номер логера (LE), корисне навантаження, контрольна сума, `0x15`. Відповідь має код `0x1510`; Modbus-кадр починається зі зміщення 14 у корисному навантаженні.
- `InverterRepositoryImpl` — карта регістрів та перетворення в `InverterSnapshot`. Один запит одночасно (`Mutex`), одне з'єднання на зчитування.

| Дані | Регістри | Одиниці |
|---|---|---|
| Добова енергія (імпорт 520, експорт 521, споживання 526, PV 529) | 514–529 | 0,1 кВт·год |
| Батарея: температура 586 (зсув 1000), напруга 587, SOC 588, потужність 590, струм 591 | 586–591 | 0,1 °C, 0,01 В, %, Вт, 0,01 А |
| Напруга мережі L1–L3 | 598–600 | 0,1 В |
| Захист мережі: максимум 185, мінімум 186 | 185–186 | 0,1 В |

Регістри 185 і 186 знайдено порівнянням дампу регістрів 0–800 із дисплеєм інвертора (265 В і 180 В). Ті самі значення є і в 350–357 (імовірно, ступені захисту), тож регістр 186 не підтверджено; 0 означає «не використовується», тоді береться значення з налаштувань. Офіційної карти регістрів немає.
| Потужність мережі 625, навантаження 653, PV 672–675 | 625–675 | Вт |

## 5a. Джерела даних: локальне та Deye Cloud

Джерело вибирається в Налаштуваннях (`InverterSource`: `Local` або `Cloud`) і зберігається в DataStore. Обидва набори параметрів зберігаються окремо, тож перемикатися можна без повторного введення. `InverterUseCase.activeConnection` віддає підключення активного джерела, `observeSnapshot()` опитує його: локальне кожні 5 с, хмару кожні 2 хв.

**Deye Cloud** (`DeyeCloudRepositoryImpl`, `core:network`):
- Регіони: `eu1-developer.deyecloud.com/v1.0` та `us1-developer.deyecloud.com/v1.0` (`CloudRegion`).
- `POST account/token?appId=` з тілом `{appSecret, email, password}`, де `password` — SHA-256 (малі hex). В додатку зберігається лише хеш (`sha256Hex`, `core:common`). Токен `accessToken` використовується як `Bearer`, кешується 25 хв; при помилці вхід повторюється один раз.
- **App ID та App Secret** задаються при збірці (`deye.appId` / `deye.appSecret` у `local.properties`).

## 6. Обмеження

- Тільки читання: режими роботи, перемикачі, розклад TOU, автозапуск і запуск генератора не реалізовані (немає запису в регістри).
- Статистика за тиждень/місяць/рік накопичується на пристрої, поки додаток опитує інвертор (опитування працює лише при відкритому Огляді), тому годинні дані мають пропуски, які розподіляються порівну.
- Для Deye Cloud напруги фаз і меж захисту немає, картка напруги там прихована.
- iOS: потрібен `NSLocalNetworkUsageDescription` (додано в `Info.plist`).
