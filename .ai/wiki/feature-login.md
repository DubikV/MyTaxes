# 👤 Фіча "Вхід" (:feature:login)

Екран входу та реєстрації за email і паролем через Firebase Authentication (REST API, Ktor).

## 1. Поведінка

- `AppNavigation` показує `LoginScreen`, поки в DataStore немає активної сесії (тимчасово — інших екранів для гостя немає). Після входу відкривається `InverterFlow`.
- Режими «Вхід» / «Реєстрація» перемикаються кнопкою внизу екрана (`LoginViewModel.toggleMode`).
- У верхньому правому куті — перемикач мови (`LanguageSwitchButton`) та анімована зміна теми (`ThemeSwitchButton`).

## 2. Компоненти

- `LoginScreen` / `LoginContent` — поля email та пароль із валідацією на порожні значення, кнопка з індикатором завантаження.
- `LoginViewModel` — `StateFlow<LoginUiState>`; викликає `AuthUseCase.signIn` / `signUp`; при помилці показує `ConfirmBottomSheet` з кнопкою «Повторити» (`retryLastAction`).
- `LoginUiState` (`model/LoginUiState.kt`): `isRegister`, `isLoading`, `emailError`, `passwordError`, `actionError`, `errorMessage`.

## 2a. Вхід через Google (Android та iOS)

- `rememberGoogleSignIn` (`expect/actual`, `GoogleSignIn.kt`): на Android показує вибір акаунта через Credential Manager (`GetGoogleIdOption`) і повертає Google ID token. Без налаштованого client ID повертає `null`, тоді кнопка «Продовжити з Google» не показується. На iOS вибір акаунта робить Swift (`iosApp/iOSApp.swift`, пакет GoogleSignIn через CocoaPods) і передає результат у Kotlin через `registerGoogleSignIn` (`composeApp/iosMain`) та `GoogleSignInBridge` (`feature:login/iosMain`).
- `LoginViewModel.signInWithGoogle` → `AuthUseCase.signInWithGoogle` → `AuthRepositoryImpl.signInWithGoogle`: токен обмінюється на сесію Firebase через `accounts:signInWithIdp` (`postBody=id_token=…&providerId=google.com`).
- Налаштування: у Firebase console увімкнути провайдер Google, скопіювати **Web client ID** у `gradle.properties` (`googleWebClientId=`), додати SHA-1 підпису (debug і release) для Android-додатка `com.gmail.vanyadubik.homeassistant` (+ `.debug`).
- iOS: у `iosApp/Configuration/Config.xcconfig` заповнити `GOOGLE_IOS_CLIENT_ID`, `GOOGLE_WEB_CLIENT_ID`, `GOOGLE_REVERSED_CLIENT_ID` (iOS OAuth client із bundle id `com.gmail.vanyadubik.homeassistant`); порожній `GOOGLE_IOS_CLIENT_ID` ховає кнопку. Після зміни Podfile виконати `pod install`.

## 3. Сесія

`AuthUseCase` (`core:domen`) зберігає в DataStore `IdToken`, `RefreshToken`, `TokenExpiresAt`, `UserId`, `UserEmail`. `isLoggedIn` — це наявність `UserId` та `RefreshToken`. `requireSession()` оновлює прострочений токен через Secure Token API; якщо сесія недійсна (`SESSION_EXPIRED`), виконується вихід.

Вихід (`AuthUseCase.logout` → `DataStoreRepository.logout`) очищає ключі сесії, але зберігає тему, мову та налаштування інвертора (`PreferenceKey.getSavedKeys`). Кнопка виходу знаходиться в Налаштуваннях інвертора.

## 4. Мережа

`AuthRepositoryImpl` (`core:network`) викликає Firebase REST API: `accounts:signInWithPassword`, `accounts:signUp`, `securetoken.googleapis.com/v1/token`. Ключ API та id проєкту — у `composeApp/.../di/FirebaseSettings.kt` (`FirebaseConfig`).
