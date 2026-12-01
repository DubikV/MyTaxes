# Вікі проекту "Домашній асистент" (Home Assistant)

Ласкаво просимо до технічної вікі-документації проекту **Home Assistant** — кросплатформеного додатку для Android та iOS, розробленого на Kotlin Multiplatform (KMP) та Compose Multiplatform.

Додаток відображає роботу гібридного інвертора Deye (потоки енергії, батарею, статистику, генератор) кімнатного розумного термостата Engo Smart E20IWIFI, відеоспостереження через реєстратор Hikvision та розумних розеток CozyLife (список пристроїв, пошук у мережі, вмикання й тижневий графік). Дані інвертора зчитуються локально через Wi-Fi логер (Solarman V5 Modbus RTU) або через Deye Cloud. Дані термостата зчитуються через Engo / Tuya Cloud API. Вхід у додаток — через Firebase Authentication.

---

## 📚 Навігація по вікі

1. [🏛️ Архітектура та стек технологій](architecture.md) — шари додатку, модульна структура, DI (Koin), DataStore, мережа, HMAC-SHA256 підпис, обробка помилок.
1a. [🏠 Фіча "Головна" (:feature:home)](feature-home.md) — загальні Overview і Settings, збирають композиції фіч пристроїв; навігація і нижня панель у `composeApp`.
2. [⚡ Фіча "Інвертор" (:feature:inverter)](feature-inverter.md) — композиції інвертора (Огляд, Батарея, Статистика, Генератор, Напруга, секція налаштувань), резервна копія історії у Firestore, зв'язок з Deye через Solarman V5, карта регістрів.
3. [🌡️ Фіча "Термостат Engo" (:feature:thermostat / :core:domen / :core:network)](feature-thermostat.md) — підключення термостата Engo Smart E20IWIFI через Engo / Tuya Cloud OpenAPI.
3b. [🔌 Фіча "Розумні пристрої" (:feature:smartdevice)](feature-smartdevice.md) — розетки CozyLife в локальній мережі: список, пошук (UDP 6095), керування (TCP 5555), графік роботи на тиждень.
3a. [📹 Фіча "Камери" (:feature:cameras)](feature-cameras.md) — відеоспостереження через локальний реєстратор Hikvision (ISAPI + RTSP): живе відео, знімки, архів.
4. [👤 Фіча "Вхід" (:feature:login)](feature-login.md) — аутентифікація через Firebase REST API та сесія користувача.

---

## 🛠️ Стек технологій

- **Мова**: Kotlin 2.4 (Kotlin Multiplatform)
- **UI Фреймворк**: Compose Multiplatform 1.9 (Material 3)
- **Навігація**: Navigation Compose
- **Впровадження залежностей (DI)**: Koin 4 (`viewModelOf`, DSL)
- **Асинхронність**: Kotlin Coroutines & StateFlow / Flow
- **Мережа**: Ktor Client (OkHttp engine для Android, Darwin engine для iOS); `ktor-network` (TCP- і UDP-сокети) для локального зв'язку з інвертором і розетками CozyLife; Ktor REST HTTP для Deye Cloud та Tuya / Engo Cloud API
- **Криптографія**: Власний алгоритм SHA-256 та HMAC-SHA256 (`Sha256.kt`) для підпису запитів Tuya OpenAPI та хешування паролів
- **Локальне збереження**: AndroidX DataStore Preferences + kotlinx.serialization
- **Автентифікація**: Firebase Auth Identity Toolkit через Ktor REST API (email/password, оновлення токена)
- **Локалізація**: Українська (`values-uk`) та Англійська (`values`) через Compose Resources (`Res`).

---

## 🚀 Як зібрати проект

### Android
```shell
./gradlew :composeApp:assembleDebug
```
Згенерований APK буде доступний у `composeApp/build/outputs/apk/debug/`.

### iOS
```shell
./gradlew :composeApp:compileKotlinIosSimulatorArm64
```
Для запуску на iOS відкрийте `iosApp/iosApp.xcworkspace` в Xcode після виконання `pod install`.
