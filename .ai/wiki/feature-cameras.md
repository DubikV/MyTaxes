# 📹 Фіча "Камери" (:feature:cameras / :core:domen / :core:network)

Відеоспостереження через локальний реєстратор **Hikvision** (NVR): список камер, живе відео, знімки, архів записів. Усе по локальній мережі, без хмари Hikvision.

## 1. Інтерфейси реєстратора

- **ISAPI** (HTTP, Digest- або Basic-авторизація; `HikvisionIsapiClient`, `core:network`, Ktor `Auth`):
  - список камер: `GET /ISAPI/ContentMgmt/InputProxy/channels`, а якщо ресурсу немає (аналоговий реєстратор) — `GET /ISAPI/Streaming/channels` (потоки `N01`);
  - знімок: `GET /ISAPI/Streaming/channels/{N}02/picture` (малий потік, запасний — `{N}01`);
  - пошук записів: `POST /ISAPI/ContentMgmt/search` (`CMSearchDescription`, сторінки по 200, до 1000 записів).
  - XML розбирається регулярними виразами (потрібні лише кілька тегів).
- **RTSP** (відтворює застосунок): живе відео `rtsp://user:pass@host:554/Streaming/Channels/{N}01` (основний) та `{N}02` (малий потік); запис `rtsp://…/Streaming/tracks/{N}01?starttime=…Z&endtime=…Z` (час UTC). Обліковий запис кодується (`%`) у адресі, тому адреси з паролем не можна показувати чи логувати.

## 2. Шари

- **`core:domen`**: `NvrConnection`, `NvrChannel`, `RecordingSegment`, `StreamQuality`, `NvrRepository`, `NvrUseCase` (підключення з DataStore, кеш списку камер, адреси потоків, збереження налаштувань). Ключі `PreferenceKey.NvrHost`, `NvrHttpPort`, `NvrRtspPort`, `NvrUsername`, `NvrPassword`, `NvrSelectedChannel` (переживають вихід з акаунта). **Пароль зберігається в DataStore відкритим текстом**, захищеного сховища в проєкті немає.
- **`core:network`**: `HikvisionIsapiClient`, `NvrRepositoryImpl`.
- **`feature:cameras`** (пакет `featurecameras`):
  - `ChannelsViewModel` — спільна база: камери реєстратора, вибрана камера (`NvrSelectedChannel`), `liveUrl`, `snapshot`; перезавантажується при зміні підключення. Екрани розширюють її своїми ViewModel у папках екранів.
  - `components/preview/CameraPreviewCard` (+ `CameraPreviewViewModel`) — картка на головній: жива картинка вибраної камери, перемикач камер, «Усі камери»; натискання на картинку відкриває `Live`. Ховається, поки реєстратор не підключений.
  - `screens/cameras/CamerasScreen` — сітка знімків усіх камер.
  - `screens/live/LiveScreen` — вибрана камера в повній якості, перемикач, перехід до записів.
  - `screens/playback/PlaybackScreen` (+ `PlaybackViewModel`) — вибір камери та дня; плеєр з кнопкою Play по центру (натиснути → перший запис дня; тап по картинці — пауза/продовження) і під ним `components/RecordingTimeline` — шкала доби з годинами, яку прокручують під нерухомим маркером, з Відміченими періодами запису. Після зупинки прокрутки плеєр грає запис у цій точці, а в проміжку без запису — наступний; коли запис закінчився, починається наступний. Шкала йде за відтворенням. Під плеєром є вибір швидкості (1×, 2×, 4×, 8×). **`MediaPlayer.rate` у VLC не використовується:** реєстратор Hikvision віддає архів лише в реальному часі (швидше він дає лише за заголовком RTSP `Scale` у `PLAY`, який VLC і Media3 не надсилають), тому зміна `rate` давала секунду швидкого відео (з буфера) і зависання. Тепер вища швидкість — стрибки: `PlaybackViewModel.onPosition` після 1.5 с відтворення стартує нову RTSP-сесію далі на `speed × (1.5 + 1) − 1.5` с (1 с — оцінка часу старту сесії). Повноцінна швидкість потребує власного RTSP-клієнта з `Scale`. Шкалу масштабують щипком двома пальцями (від початкового масштабу 90.dp на годину до ~1200.dp, з підписами півгодин); центр масштабування — маркер (шкала після зміни масштабу стає на `playhead`). Для цього `RtspPlayer` віддає `onPosition` (час від початку запису) і `onEnded`, приймає `paused`.
  - `screens/settings/CamerasSettingsSection` — адреса, HTTP- та RTSP-порти, користувач, пароль.
  - `CamerasNavigation.kt` — `camerasGraph(…)`, `camerasTab`, маршрути `CamerasRoutes` (`cameras`, `cameras/live`, `cameras/playback`; підмаршрути лишають вкладку підсвіченою).
  - DI: `featureCamerasModule()`.

## 3. Відео на платформах

`player/RtspPlayer.kt`: `expect val isRtspSupported` і `expect fun RtspPlayer(url, modifier)`.
- **Android**: LibVLC (`org.videolan.android:libvlc-all`, `VLCVideoLayout` у `AndroidView`), RTP через TCP, буфер 300 мс, без звуку (`--no-audio`), пауза у фоні, один `LibVLC` на весь процес. **Чому не Media3:** на реєстраторі Hikvision він відмовлявся відтворювати: `missing attribute fmtp` для живого потоку (H.265/AAC без `fmtp` в SDP) і `SDP format error` для архіву (`a=range:clock=…`). Цей вибір збільшує APK (нативні бібліотеки всіх ABI), в `composeApp/proguard-rules.pro` є `-keep class org.videolan.**`.
- **iOS**: `AVPlayer` не відтворює RTSP, тому `isRtspSupported = false`: живе відео замінюють знімки раз на ~1 с (`SnapshotView`), а відтворення архіву показує повідомлення, що воно ще не підтримується. Варіанти для iOS: MobileVLCKit або проксі `go2rtc` на Raspberry Pi.

### Альбомна орієнтація та вибір камери

Застосунок лишається портретним за замовчуванням, але в альбомній (`LocalWindowLayout.current.isLandscape`) екрани камер мають свою розкладку: сітка камер — адаптивні колонки (`GridCells.Adaptive(200.dp)`); «Наживо» і «Записи» — відео ліворуч на всю висоту (у «Записах» зі шкалою під ним), а вибір камери, дня й швидкості — у правій панелі шириною 260.dp. Вибір камери (`ChannelSelector`) і швидкості — це `DesignChipGroup` (`FlowRow`), що переноситься на наступний рядок, а не горизонтальний список. Це не перевірено на пристрої.

### Повний екран

Кнопка `FullscreenToggle` є в куті відео на екранах «Наживо» і «Записи» та у `CameraPreviewCard` на Головній (вона відкриває маршрут `CamerasRoutes.LIVE_FULLSCREEN`, де вихід з повного екрана повертає назад на Головну, а не на сторінку «Наживо»). У повному екрані відео заповнює весь екран, приховані нижня панель, відступ застосунку та системні панелі (повертаються свайпом); **орієнтація пристрою не змінюється**. У повноекранному архіві поверх відео знизу є `RecordingTimeline`, яку можна сховати і показати кнопкою зверху (`OverlayIconButton`). Системна кнопка «назад» спочатку виходить з повного екрана (`BackHandler`).

**Поворот відео.** Для портретного застосунку у повному екрані є кнопка «повернути відео» (0° → 90° → 270° → 0°): `Modifier.turned(degrees)` (`TurnedContent.kt`) міряє вміст з підміненими шириною й висотою і повертає його (`placeWithLayer { rotationZ }`) — разом з кнопками та шкалою. `SurfaceView`, який VLC використовує за замовчуванням, не повертається разом з Compose, тому в повному екрані `RtspPlayer(useTextureView = true)` (`attachViews(..., useTextureView)`). Це не перевірено на пристрої (можливі мерехтіння або більше навантаження, ніж у `SurfaceView`). Як це збирається:
- `core:common-ui` (`ui/fullscreen/Fullscreen.kt`): `FullscreenController` + `LocalFullscreenController`, `FullscreenRequest(enabled)` (екран просить хоста) і `expect FullscreenEffect(enabled)` (Android: `WindowInsetsControllerCompat.hide(systemBars)`, при виході панелі повертаються; iOS: нічого).
- `SignedInNavigation` тримає `fullscreen` (`rememberSaveable`), не малює `DesignBottomBar` і `statusBarsPadding` під час повного екрана і викликає `FullscreenEffect`.
- `MainActivity` в маніфесті має `android:configChanges="orientation|screenSize|…"`, бокова зміна орієнтації не перестворює Activity.
- Плеєр запису при переході між сторінкою і повним екраном створюється знову, тому `PlaybackViewModel.restartAtPlayhead()` продовжує з досягнутого моменту (пауза лишається).

## 4. Інтеграція в застосунок

`feature:home` залежить від `feature:cameras`: `OverviewScreen` ставить `CameraPreviewCard`, `SettingsScreen` має вкладку «Камери» (`CamerasSettingsSection`). `SignedInNavigation` додає `camerasTab` у нижню панель і `camerasGraph(…)` у `NavHost`.

## 5. Обмеження, не перевірене на пристрої

- **HTTP без шифрування.** ISAPI реєстратора працює по `http://`. Android блокує такий трафік (`CLEARTEXT communication … not permitted`), тому в `composeApp/.../AndroidManifest.xml` стоїть `android:usesCleartextTraffic="true"` (діє на весь застосунок; Firebase, Deye та Tuya і так ходять по HTTPS). На iOS для цього в `iosApp/iosApp/Info.plist` є `NSAppTransportSecurity` → `NSAllowsLocalNetworking`, який дозволяє HTTP лише в локальну мережу.

- Усе написано за документацією ISAPI/RTSP, **на реєстраторі не перевірено**: формати відповідей, `searchResultPostion`, час запису та відтворення з `starttime/endtime` можуть відрізнятися залежно від прошивки.
- Час запитів пошуку — UTC за межами дня за часовим поясом телефона; якщо годинник реєстратора налаштований інакше, межі можуть зсунутися.
- **Перемотування архіву.** Кожна прокрутка шкали стартує нову RTSP-сесію (`starttime=момент`, `endtime=кінець запису`), тому плеєр на мить перестворюється. Позиція для шкали рахується як `момент початку + час від плеєра` (VLC `TimeChanged`); що цей час рахується від початку сесії, а не від абсолютного часу запису, не перевірено на реєстраторі (якщо ні, шкала буде стрибати). Кодек H.265 залежить від апаратного декодера пристрою; для сітки й картки береться малий потік.
- Знімки для прев'ю на iOS і в сітці опитують реєстратор кожні 1–4 с; багато камер збільшує навантаження.
