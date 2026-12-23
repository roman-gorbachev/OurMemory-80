# План внедрения игры «Тропа памяти» в OurMemory (WebView: Android + iOS)

## Цель и архитектурный выбор

Внедрить игровой раздел **«Тропа памяти»** в мобильные приложения **«Наша память»** ([OurMemory-80](file:///Users/rgorbachev/personal/OurMemory-80) и [OurMemory-ios](file:///Users/rgorbachev/personal/OurMemory-ios)) в виде **единого офлайн-веб-приложения**, встроенного в оба клиента через локальный WebView (`WebViewAssetLoader` на Android и `WKWebView + WKURLSchemeHandler` на iOS), без каких-либо обращений к CDN.

### Разделение ответственности: Web vs Native

| Слой | Что реализуется |
|---|---|
| **Веб-приложение (`ourmemory-game`)** | Хаб «Тропа памяти», мини-игры «Узнай награду», «Лента времени», «Радист» (звук Морзе через Web Audio API), «Найди героя», «Письмо с фронта», экран итогов, звания/уровни, «Задание дня», JSON-контент, курируемый список `hero_pool.json` и локализация UI (`ru`/`be`/`en`/`zh`). |
| **Нативные клиенты (Android / iOS)** | Точка входа в экране **«Ещё»** (`MoreScreen`), контейнер WebView + локальный asset/scheme handler + JS-мост, хранение `GameProgress` (`DataStore` / `UserDefaults`), **атомарное слияние прогресса `GameProgressMerger` + пересчёт `totalScore`**, синхронизация с Firebase RTDB и Google Auth, **удаление аккаунта** (в Фазе 1 + страница в [ourmemory-site](file:///Users/rgorbachev/personal/ourmemory-site)), медиа-хендлер для портретов ветеранов из кэша Coil/Nuke, QR-сканер, нативный **«Маршрут памяти»** (Yandex MapKit + GPS + QR), нативный рейтинг игроков и жалобы (`Feedback`). |

> [!NOTE]
> **Честная граница без иллюзии «нулевого дублирования»:**
> Вся игровая механика, экраны, таймеры, Морзе, «Задание дня», UI-состояния и валидация контента существуют **в одном экземпляре (TypeScript)**.
> Единственная крошечная логика (~35 строк), которая **осознанно реализуется и на Kotlin, и на Swift** — это `GameProgressMerger.merge` + `GameScoreCalculator.totalScore`: нативу нужно сливать прогресс при входе через Google (когда WebView закрыт), при прохождении точки нативного «Маршрута памяти» и при сохранении `web:saveProgress`, а также знать `totalScore` для рейтинга.
> Чтобы реализации никогда не разошлись, в `ourmemory-game/content/progress_test_vectors.json` хранятся **общие эталонные тестовые векторы** (`merge` + `totalScore` + `level`), которые автоматически прогоняются в Vitest, JUnit (Android) и XCTest (iOS). `totalScore` сохраняется вместе с `GameProgress` и всегда пересчитывается при каждом `merge`.

### Выбор веб-стека: TypeScript + Vite + Preact

- **Сборщик и язык:** `TypeScript 5` (strict) + `Vite 6` (`base: './'`, без внешних CDN, всё собирается в статическую папку `dist/`).
- **UI-слой — Preact (~4 КБ gzipped) вместо Vanilla TS:**
  - В игре 6 интерактивных экранов с динамическим состоянием (drag-and-drop в «Ленте времени», таймер + аудио + шпаргалка + сложный режим в «Радисте», экран итогов, переключение темы/масштаба шрифта/языка на лету, `aria-live`-анонсы для VoiceOver/TalkBack).
  - На чистом Vanilla TS ручное управление DOM, pointer-events, фокусом и перерисовкой при смене локали/темы быстро приводит к утечкам слушателей и рассинхронизации UI.
  - **Preact** даёт декларативный TSX, строгую типизацию, автоматическое экранирование, совместимость с `@testing-library/preact` в Vitest и минимальный вес (~4 КБ против ~45 КБ у React).
- **Стили:** чистый CSS + CSS Custom Properties (без тяжёлых UI-фреймворков), локально встроенный шрифт `Oswald` WOFF2 (кириллица + латиница, OFL 1.1, ~18 КБ) для акцентных заголовков и системный sans-serif для текста.
- **Звук Морзе:** Web Audio API (`AudioContext` + `OscillatorNode` `700 Гц` + `GainNode` с плавной огибающей `5 мс`), разблокируется строго по первому тапу пользователя, останавливается при уходе в фон. На iOS дополнительно проверяется работа при включённом беззвучном режиме на Шаге 0.

---

## Дорожная карта и Шаг 0 (Go / No-Go прототип)

```mermaid
flowchart TD
    S0["Шаг 0: Релизный dist/ прототип «Ленты времени»<br/>на реальных Android и iPhone (Go / No-Go)"]
    S0 -->|Все критерии пройдены| P1["Фаза 1 (MVP)"]
    P1 --> P2A["Фаза 2a"]
    P2A --> P2B["Фаза 2b"]
    P2B --> P3["Фаза 3"]

    subgraph P1 [Фаза 1: MVP + удаление аккаунта]
        W1["Web: Хаб · Узнай награду · Лента времени · Радист · Итоги"]
        N1["Native: Вход в «Ещё» · Мост v1 · Merge + Storage · Удаление аккаунта (приложение + ourmemory-site)"]
    end

    subgraph P2A [Фаза 2a: Герои и облачная синхронизация]
        W2A["Web: Найди героя (курируемый hero_pool.json ~97 ID)"]
        N2A["Native: Выдача карточек по hero_pool + портреты из кэша · Users/{uid}/gameProgress"]
    end

    subgraph P2B [Фаза 2b: Нативный маршрут и рейтинг]
        N2B["Native: Маршрут памяти (MapKit + QR + удалённый режим) · Рейтинг игроков (потолок + баны + Feedback)"]
    end

    subgraph P3 [Фаза 3: Уровень 3]
        W3["Web: Письмо с фронта (открывается с 500 очков)"]
    end
```

### Шаг 0: Прототип «Ленты времени» на реальных Android и iPhone (Go / No-Go)

> [!IMPORTANT]
> Прототип Шага 0 обязан запускаться **строго как релизная сборка (`npm run build` → `dist/` → `sync:mobile`)**, а **не** с Vite dev-сервера, чтобы сразу проверить загрузку бандла через `WebViewAssetLoader` и `WKURLSchemeHandler` со строгим CSP на реальных Android и iPhone.
> В прототип входят: 1 экран «Лента времени» (1 набор из 4 событий, drag-and-drop + тап, светлая/тёмная тема, `fontScale`, `ru`/`be`, safe area, кнопка «Назад») + тестовая кнопка воспроизведения `700 Гц` сигнала Web Audio API.

#### Критерии принятия решения («идём дальше на WebView или нет»)

| Критерий | Порог «Идём дальше (Go)» | Признак «Откат / пересмотр (No-Go)» |
|---|---|---|
| **Загрузка релизного `dist/` через свою схему + CSP** | Релизный бандл открывается на реальном iPhone (`ourmemory-game://app/...`) и Android (`https://appassets.androidplatform.net/...`) без белого экрана, **0 ошибок CORS/CSP/module loading** в Safari Web Inspector и Chrome DevTools. Если `<script type="module" crossorigin>` конфликтует с `WKURLSchemeHandler`, на Шаге 0 фиксируем рабочую сборку без `crossorigin` / в classic-формате | Неустранимые ошибки загрузки скриптов/шрифтов или белый экран под строгим CSP |
| **Звук Web Audio API на iPhone в беззвучном режиме** | Тестовый сигнал `700 Гц` **чётко слышен на реальном iPhone с выключенным переключателем звонка (Silent Mode)** (проверяем с `AVAudioSession.setCategory(.playback)` и корректным восстановлением при закрытии экрана), без задержек > `150 мс` и щелчков; глохнет мгновенно при сворачивании приложения. *Запасной план, если `WKWebView` всё же глушится iOS в Silent Mode:* тон `700 Гц` проигрывается нативно через `AVAudioEngine` по команде моста `web:playMorse` — проверяем на Шаге 0 | Невозможно добиться надёжного воспроизведения Морзе при выключенном звонке без нативного обхода, либо звук залипает после возврата из фона |
| **Холодный запуск WebView** | Первый осмысленный кадр ≤ `400 мс`, **нет белой вспышки** при открытии в тёмной теме | Задержка > `800 мс` или белая вспышка при открытии |
| **Плавность Drag & Drop и жестов** | 60 fps перетаскивания карточки (`pointermove` + `translate3d`), нет конфликта со скроллом и системным edge-swipe «Назад» на iOS | Лаги, срывы касания, случайное закрытие свайпом |
| **Темы, шрифт, Safe Area, Back** | Корректное переключение темы и `fontScale` до `1.5` без обрезания кнопок и двойного зума; кнопка «Назад» на Android и safe area под Dynamic Island / gesture bar работают нативно | Обрезание текста при крупном шрифте или ломается Back |
| **Доступность (VoiceOver / TalkBack)** | Скринридер читает слоты, кнопки и `aria-live`-статус; набор полностью проходится тапами без drag-and-drop | Скринридер теряет фокус внутри WebView |
| **Вес сборки и память** | `dist/` прототипа ≤ `150 КБ` (полная Фаза 1 с 25 наградами ≤ `1.2 МБ`), нет `webContentProcessDidTerminate` при многократном открытии/закрытии | Краши WebView по памяти |

---

## 1. Единый источник веб-проекта, сборка и контроль совпадения по хэшам

### Расположение репозитория
Отдельный репозиторий-сосед в том же рабочем пространстве: **`/Users/rgorbachev/personal/ourmemory-game`**.

```text
ourmemory-game/
├── package.json
├── vite.config.ts
├── tsconfig.json
├── vitest.config.ts
├── content/
│   ├── awards_questions.json
│   ├── timeline_sets.json
│   ├── radio_words.json
│   ├── hero_pool.json                  (Фаза 2a: курируемый список ~97 veteranId)
│   ├── progress_test_vectors.json      (общие тестовые векторы merge + totalScore для TS/Kotlin/Swift)
│   └── game-content-sources.ru.md      (реестр исторических первоисточников)
├── public/
│   ├── fonts/                          (локальные Oswald WOFF2, без CDN)
│   └── rewards/                        (25 оптимизированных WebP 256×256 для «Узнай награду»)
├── src/
│   ├── domain/                         (scoreCalculator.ts, rankCalculator.ts, dailyChallenge.ts, morseAlphabet.ts, progressMerger.ts, heroQuestionBuilder.ts)
│   ├── bridge/                         (protocol.ts, nativeBridge.ts, mockBridge.ts)
│   ├── audio/                          (morseAudio.ts)
│   ├── i18n/                           (ru.json, be.json, en.json, zh.json, t.ts)
│   ├── styles/                         (tokens.css, global.css, animations.css)
│   └── screens/                        (Hub, AwardsQuiz, Timeline, RadioOperator, FindHero, FrontLetter, Result)
├── scripts/
│   ├── build-manifest.mjs
│   └── sync-mobile.mjs
└── tests/
```

### Сборка, доставка в мобильные репозитории и хэш-проверка

1. `npm run build` в `ourmemory-game`:
   - собирает релизный `dist/` (`base: './'`, без `crossorigin` на `<script>`/`<link>` ради совместимости с `WKURLSchemeHandler`, без source maps);
   - генерирует `dist/manifest.json` с `protocolVersion: 1`, `bundleVersion`, `bundleHash` и SHA-256 каждого файла.
2. `npm run sync:mobile`:
   - очищает и копирует `dist/` в:
     - `OurMemory-80/app/src/main/assets/game-web/`
     - `OurMemory-ios/OurMemory/Resources/GameWeb/`
   - копирует `content/progress_test_vectors.json` в тестовые ресурсы Android (`app/src/test/resources/game/`) и iOS (`OurMemoryTests/Resources/game/`).
3. **Проверка совпадения по хэшам:**
   - `npm run verify:sync` — сверяет побайтово `ourmemory-game/dist/`, `OurMemory-80/.../game-web/` и `OurMemory-ios/.../GameWeb/` + `progress_test_vectors.json`.
   - Автотесты `GameBundleIntegrityTest.kt` (Android) и `GameBundleIntegrityTests.swift` (iOS) пересчитывают SHA-256 файлов внутри бандла и сверяют с `manifest.json` и `protocolVersion == 1`.

### Подключение бандла в сборку платформ
- **Android ([app/build.gradle.kts](file:///Users/rgorbachev/personal/OurMemory-80/app/build.gradle.kts)):** добавить `implementation(libs.androidx.webkit)` (`1.13.0`).
- **iOS ([project.yml](file:///Users/rgorbachev/personal/OurMemory-ios/project.yml)):** подключить `OurMemory/Resources/GameWeb` строго как **folder reference** (`type: folder`), исключив из общего `OurMemory`:

```yaml
    sources:
      - path: OurMemory
        excludes:
          - App/Info.plist
          - "**/.DS_Store"
          - Resources/GameWeb
      - path: OurMemory/Resources/GameWeb
        type: folder
        buildPhase: resources
```

---

## 2. Контракт JS-моста (`protocolVersion = 1`) и безопасность

### Изоляция origin (мост доступен ТОЛЬКО локальному контенту)

- **Android:**
  - `WebViewAssetLoader` монтирует `assets/game-web/` на `https://appassets.androidplatform.net/game/` и медиа-хендлер на `https://appassets.androidplatform.net/media/`.
  - `WebViewCompat.addWebMessageListener(webView, "OurMemoryHost", setOf("https://appassets.androidplatform.net"), listener)` — движок Chromium инжектирует мост **только** на этот origin.
  - `allowFileAccess = false`, `allowContentAccess = false`, `domStorageEnabled = false`, `javaScriptCanOpenWindowsAutomatically = false`; `shouldOverrideUrlLoading` блокирует любые внешние URL.
- **iOS:**
  - `WKURLSchemeHandler` обслуживает `ourmemory-game://app/game/...` и `ourmemory-game://app/media/...` (с защитой от path traversal `../` и корректными `Content-Type` для `.html`, `.js`, `.css`, `.woff2`, `.webp`, `.json`).
  - `WKUserContentController` принимает сообщения **только** при `message.frameInfo.isMainFrame && securityOrigin.protocol == "ourmemory-game" && securityOrigin.host == "app"`.
  - `WKNavigationDelegate` отменяет (`.cancel`) любые переходы вне `ourmemory-game://app/game/*`.
- **CSP в `dist/index.html`:**
  ```html
  <meta http-equiv="Content-Security-Policy"
        content="default-src 'self'; script-src 'self'; style-src 'self' 'unsafe-inline'; img-src 'self' data:; font-src 'self'; media-src 'self'; connect-src 'none'; object-src 'none'; base-uri 'self'; frame-ancestors 'none'">
  ```

### Конверт сообщений и защита от затирания прогресса

```ts
export const BRIDGE_PROTOCOL_VERSION = 1 as const;

export interface BridgeEnvelope<TType extends string = string, TPayload = unknown> {
  readonly protocolVersion: typeof BRIDGE_PROTOCOL_VERSION;
  readonly id?: string;
  readonly type: TType;
  readonly payload: TPayload;
}

export interface BridgeError {
  readonly code:
    | 'UNSUPPORTED_VERSION'
    | 'INVALID_PAYLOAD'
    | 'UNKNOWN_MESSAGE'
    | 'STORAGE_ERROR'
    | 'UNAVAILABLE'
    | 'TIMEOUT';
  readonly message: string;
  readonly retryable: boolean;
}
```

> [!IMPORTANT]
> **Защита от затирания прогресса при `web:saveProgress`:**
> Хост **никогда не перезаписывает** сохранённый `GameProgress` объектом из WebView. При получении `web:saveProgress(incoming)` натив выполняет атомарное слияние:
> `merged = GameProgressMerger.merge(currentStored, incoming)` (с пересчётом `merged.totalScore`), сохраняет `merged` и возвращает его в `host:saveProgressResult { ok: true, progress: merged }`.
> Устаревшее состояние в WebView физически не может затереть очки нативного «Маршрута памяти» или результат облачной синхронизации.

### Каталог сообщений моста

**Web → Host:**
- `web:ready` (req) `{ bundleVersion, bundleHash }` → `host:init`
- `web:routeChanged` (event) `{ screen, canPopNative }` (управляет `interactivePopGestureRecognizer` на iOS)
- `web:saveProgress` (req) `{ progress }` → натив делает `merge(stored, incoming)`, сохраняет и возвращает `host:saveProgressResult` с объединённым `progress`
- `web:backResult` (resp на `host:backPressed`) `{ handled }`
- `web:close` (event) `{}`
- `web:haptic` (event) `{ kind: 'selection' | 'success' | 'error' }`
- `web:openMemoryRoute` (event) `{}` *(Фаза 2b)*
- `web:openLeaderboard` (event) `{}` *(Фаза 2b)*
- `web:openVeteran` (event) `{ veteranId }` *(Фаза 2a)*
- `web:requestHeroes` (req) `{ veteranIds: string[] }` *(Фаза 2a)* → `host:heroesData`

**Host → Web (`window.__ourMemoryReceive(json)`):**
- `host:init` (resp) `{ theme, fontScale, locale, safeArea, reducedMotion, features, progress }`
- `host:configChanged` (event) `Partial<{ theme, fontScale, locale, safeArea, reducedMotion }>`
- `host:progressUpdated` (event) `{ progress }` (после нативного «Маршрута памяти» или облачной синхронизации)
- `host:saveProgressResult` (resp) `{ ok: true, progress } | { ok: false, error }`
- `host:heroesData` (resp) `{ ok: true, heroes } | { ok: false, error }`
- `host:backPressed` (req) `{}` → `web:backResult` (fail-safe таймаут `300 мс`: при зависании WebView Android закрывает экран)
- `host:lifecycle` (event) `{ state: 'foreground' | 'background' }`

**Ошибки:** при таймауте `web:ready` (`5000 мс`), `onRenderProcessGone` (Android) или `webContentProcessDidTerminate` (iOS) хост показывает нативный экран ошибки с кнопкой «Повторить». При `UNSUPPORTED_VERSION` / `INVALID_PAYLOAD` возвращается структурированный `BridgeError` без падения.

---

## 3. Темы, масштаб шрифта, языки, «Назад», Safe Area, фон и доступность

1. **Светлая и тёмная темы:** `[data-theme="light" | "dark"]` с точными токенами из [Color.kt](file:///Users/rgorbachev/personal/OurMemory-80/app/src/main/java/com/gorman/ourmemoryapp/ui/theme/Color.kt). Защита от белой вспышки: нативный фон WebView окрашивается в `--bg` до первого кадра, проявление (`opacity 0 → 1`) после `web:ready`.
2. **Масштаб шрифта:** на Android `webView.settings.textZoom = 100` (исключает двойное масштабирование); обе платформы передают `fontScale` (`0.85 .. 1.6`) в `--font-scale`, вся вёрстка в `rem` с `min-height` без обрезания текста.
3. **Языки (`ru`, `be`, `en`, `zh`):** UI-строки переведены во всех 4 файлах `src/i18n/*.json`; игровой контент переведён на `ru` и `be` с фолбэком на `ru` для `en`/`zh`.
4. **Кнопка «Назад» и свайп-назад:** Android `BackHandler` → `host:backPressed` (таймаут `300 мс`); на iOS свайп с левого края включён только при `canPopNative == true` (хаб), кнопка «Назад» из хаба шлёт `web:close`.
5. **Safe Area:** edge-to-edge WebView + передача `safeArea` в `--safe-top` / `--safe-bottom` / `--safe-left` / `--safe-right`.
6. **Уход в фон:** `LifecycleEventObserver` (Android) и `scenePhase` (iOS) шлют `host:lifecycle(background)` → Web немедленно останавливает `AudioContext` и ставит таймер «Радиста» на паузу.
7. **Доступность (TalkBack / VoiceOver):** семантические теги, зоны нажатия `>= 44×44` CSS px, `aria-live="polite"`, альтернативный тап-режим в «Ленте времени» (выбор карточки → выбор слота даты), уважение `prefers-reduced-motion`.

---

## 4. Офлайн-доступ к наградам, ветеранам и портретам

1. **Награды («Узнай награду», Фаза 1 — 100% офлайн):** все 25 наград викторины лежат локально в `ourmemory-game/public/rewards/reward_{id}.webp` (`256×256`, ~300 КБ суммарно, лицензии в `game-content-sources.ru.md`) и грузятся с локального бандла `./rewards/reward_{id}.webp`.
2. **Ветераны («Найди героя», Фаза 2a — отбор строго в одном месте):**
   - Из анализа 466 карточек RTDB выявлено **97** ветеранов с портретом и нешаблонными фактами (232 с портретом, 215 с портретом и `baseInfo`).
   - **Единственное место отбора:** заранее составленный и проверенный список `ourmemory-game/content/hero_pool.json` (~97 `veteranId`, проверяемый скриптом по экспорту БД). Никакой дублирующейся эвристики фильтрации в нативе нет.
   - При открытии «Найди героя» веб шлёт `web:requestHeroes { veteranIds }` (весь список `hero_pool.json` + дистракторы с портретами), а натив просто читает нужные карточки из офлайн-кэша `VeteransRepository` и возвращает их сырые поля (`id`, `name`, `years`, `category`, `rewardIds`, `baseInfo`, `baseInfoBe`, `portraitUrl: "/media/veteran/{id}"`). Веб в `heroQuestionBuilder.ts` маскирует ФИО/инициалы (`[…]`) и собирает раунд.
3. **Портреты ветеранов (офлайн-кэш Coil / Nuke):**
   - WebView рендерит `<img src="/media/veteran/{id}">`.
   - Нативный `PathHandler` (Android) / `WKURLSchemeHandler` (iOS) ищет портрет в дисковом кэше **Coil** / **Nuke**: если есть в кэше — отдаёт мгновенно офлайн; если онлайн и ещё не кэширован — догружает через Coil/Nuke в общий кэш и отдаёт байты; если офлайн и кэша нет — отдаёт встроенный `portrait_placeholder` (HTTP 200).

---

## 5. Дизайн и анимации

- **Характер:** торжественный, сдержанный мемориальный стиль «Нашей памяти» — **без «казиношной» яркости** (никакого конфетти, неоновых эффектов, фанфар и мигания).
- **Визуальная основа:** точные цвета, скругления (`14–24 px`), обводки (`1 px`) и композиция экранов из [Игра «Тропа памяти» — экраны.html](file:///Users/rgorbachev/Downloads/Игра%20«Тропа%20памяти»%20—%20экраны.html) в светлой и тёмной темах.
- **Сдержанные анимации (`180–260 мс`):** плавный переход экранов (`12 px` + `opacity`), мягкое заполнение прогресс-бара, плавное раскрытие справки после ответа, подъём карточки при перетаскивании (`scale(1.02)`) и короткое покачивание `±4 px` при ошибке в «Ленте времени», спокойное свечение текущего сигнала Морзе в такт `700 Гц`. Отключаются при `reducedMotion`.

---

## 6. Единая таблица очков, Морзе и проверка фактов

### Таблица очков (ни одна игра в одиночку не открывает «Знаток» `500`)

| Источник | Формула очков за уникальный элемент (`id`) | Повтор того же `id` | Макс. за элемент | Потолок пула |
|---|---|---|---|---|
| **Узнай награду** (раунд 10 вопросов; пул 25 `questionId`; приоритет новым) | Верный ответ: **`10`**, ошибка: **`0`** | Уже освоен (`10`) → `+0` к званию; ранее ошибся → `+10` | `10` | `25 × 10 = 250` |
| **Лента времени** (пул 8 `setId` по 4 события) | База **`15`** + бонус «без подсказок» **`+5`** = **`20`**. Каждая подсказка снижает награду текущего раунда на **`5`**, минимум **`5`** (`0` → `20`, `1` → `15`, `2` → `10`, `3+` → `5`); общий `totalScore` никогда не уменьшается | `max(old, new)` (прирост `max(0, new - old)`) | `20` | `8 × 20 = 160` |
| **Радист** (пул 20 `wordId`, таймер `60 с` на слово) | Расшифровано вовремя: база **`5`**. Без единой ошибки во всём слове (`×2`) — **`10`**. «Сложный режим» (без шпаргалки и визуальных точек/тире, только на слух) — бонус **`+5`** (`10` с ошибкой или **`15`** без ошибок). Время вышло — **`0`** | `max(old, new)` (прирост `max(0, new - old)`) | `15` (`10` в обычном) | `20 × 15 = 300` (`200` в обычном) |
| **Задание дня** (`dateKey = "yyyy-MM-dd"`) | Выполнение условия дня (засчитывается даже на освоенном контенте): **`+50`** | Не более 1 раза за григорианскую дату `dateKey` | `50` / день | `+50` в сутки |
| **Найди героя** *(Фаза 2a, пул ~97 `veteranId`)* | Верно угаданный ветеран: **`10`**, ошибка: **`0`** | До `10` за уникальный `veteranId`, в зачёт до **`40` героев** (`< 500`) | `10` | **`400`** |
| **Маршрут памяти** *(Фаза 2b, нативно, 2×5 `stopId`)* | Точка + вопрос: **`40`** по QR на кладбище, **`20`** удалённо | Удалённо (`20`) → позже QR на месте (`40`) = `+20` | `40` | `10 × 40 = 400` |
| **Письмо с фронта** *(Фаза 3, пул 6 `letterId`)* | Без ошибок: **`30`**, с ошибками: **`15`** | `max(old, new)` по `letterId` | `30` | `6 × 30 = 180` |

**Пороги званий** (потолок базового контента: `710` в Фазе 1, `1690` во всех фазах):
- Ур. 1 **Новичок**: `0..199` · Ур. 2 **Следопыт**: `200..499` *(макет: `340 из 500 до «Знаток»`)* · Ур. 3 **Знаток**: `500..999` *(открывает «Письмо с фронта»)* · Ур. 4 **Хранитель**: `1000..1499` · Ур. 5 **Летописец памяти**: `1500+`.

### Детерминированное «Задание дня»
- Григорианская локальная дата `(year, month, day)` из JS `new Date()` → `epochDay = Math.floor(Date.UTC(year, month, day) / 86_400_000)`.
- Фиксированный пул Фазы 1 (`poolSize = 3`): `0: 'awards_streak_5'`, `1: 'timeline_no_hints'`, `2: 'radio_flawless_word'`. Индекс: `((epochDay % 3) + 3) % 3`.

### Азбука Морзе и все 20 пар слов (`ru` / `be`)
- В белорусском режиме отсутствует `И`, для **`І`** назначен международный ITU-код `I` = **`• •`** (коллизий нет). В `wordBe` запрещены `Ў` и `Ё`; в `wordRu` запрещены `Ё` и `Ъ`.
- **Все 20 пар (`wordRu` / `wordBe`, длина `4..8`):**
  1. `ПОБЕДА` / `ПЕРАМОГА` · 2. `МИНСК` / `МІНСК` · 3. `ОТВАГА` / `АДВАГА` · 4. `ГЕРОЙ` / `ГЕРОЙ` · 5. `САЛЮТ` / `САЛЮТ`
  6. `ПАМЯТЬ` / `ПАМЯЦЬ` · 7. `БРЕСТ` / `БРЭСТ` · 8. `ЗВЕЗДА` / `ЗОРКА` · 9. `ПОДВИГ` / `ПОДЗВІГ` · 10. `РОДИНА` / `РАДЗІМА`
  11. `ОРДЕН` / `ОРДЭН` · 12. `МЕДАЛЬ` / `МЕДАЛЬ` · 13. `ПАРТИЗАН` / `ПАРТЫЗАН` · 14. `СЛАВА` / `СЛАВА` · 15. `ФРОНТ` / `ФРОНТ`
  16. `ГВАРДИЯ` / `ГВАРДЫЯ` · 17. `РУБЕЖ` / `РУБЕЖ` · 18. `ШТАБ` / `ШТАБ` · 19. `ЗНАМЯ` / `СЦЯГ` · 20. `ОКОП` / `АКОП`

### Проверка исторических фактов и переводов
- Реестр первоисточников `ourmemory-game/content/game-content-sources.ru.md` (дублируется в `agents/`) фиксирует источники по каждому вопросу наград (указы Президиума ВС СССР, [reward-image-credits.md](file:///Users/rgorbachev/personal/OurMemory-80/agents/reward-image-credits.md), `awards.gov.by`) и каждому из 32 событий «Ленты времени» (`warmuseum.by`, НАРБ, энциклопедия «Беларусь у Вялікай Айчыннай вайне 1941–1945`). Белорусские тексты сверяются по официальному правопису и существующим переводам в `values-be/strings.xml`. Перед релизом Фазы 1 реестр проходит ручную вычитку редактором проекта.

---

## 7. Нативные задачи: Удаление аккаунта (Фаза 1), Синхронизация (2a), Маршрут и Рейтинг (2b)

### Удаление аккаунта — в Фазе 1 (Android + iOS + лендинг `ourmemory-site`)

> [!CAUTION]
> **Безопасный порядок удаления (повторная аутентификация ДО стирания данных):**
> 1. **Повторная аутентификация (`reauthenticate`):** после подтверждения диалога в `MoreScreen` запрашивается свежий токен Google и вызывается `currentUser.reauthenticate(credential)`. Если пользователь отменил окно или нет сети — операция прерывается, **данные не тронуты**.
> 2. **Удаление облачных данных в RTDB:** сброс флага `AccountIndexDataSource`, затем атомарный мульти-путевой `updateChildren` с `null`: `Users/{uid}` + `Accounts/{emailKey}` (+ `GameLeaderboard/{uid}` с Фазы 2b).
> 3. **Удаление пользователя Firebase Auth:** `currentUser.delete()` (токен свежий после шага 1, `requires-recent-login` исключён).
> 4. **Очистка локальных хранилищ:** `FavoritesLocalDataSource` и `GameProgressLocalDataSource`.

- **Веб-страница для Google Play:** добавить статическую страницу `/delete-account/` на лендинг [ourmemory-site](file:///Users/rgorbachev/personal/ourmemory-site) (инструкция по удалению аккаунта внутри приложения, адрес для ручного запроса удаления без установленного приложения, список удаляемых данных и сроки обработки).
- **Правила RTDB в Фазе 1 ([database.rules.json](file:///Users/rgorbachev/personal/OurMemory-80/firebase/database.rules.json), ручное слияние в Firebase Console):**
  ```json
  "Users": {
    "$uid": {
      ".read": "auth != null && auth.uid === $uid",
      ".write": "auth != null && auth.uid === $uid && !newData.exists()",
      "favorites": { ... }
    }
  },
  "Accounts": {
    ".read": "auth != null && root.child('OurMemory/SuperAdmins/' + auth.uid).exists()",
    "$emailKey": {
      ".write": "auth != null && auth.token.email != null && $emailKey === auth.token.email.toLowerCase().replace('.', ',') && (!data.exists() || data.child('uid').val() === auth.uid)",
      ".validate": "newData.child('uid').val() === auth.uid && newData.child('email').val() === auth.token.email"
    }
  }
  ```

### Синхронизация прогресса и правило записи (Фаза 2a)

- При входе через Google натив выполняет `GameProgressMerger.merge(local, remote)` (покомпонентный `max` + `union` `completedDailies` + пересчёт `totalScore`), сохраняет локально и в `OurMemory/Users/{uid}/gameProgress`, и отправляет `host:progressUpdated` в открытый WebView.
- **Правило записи `Users/$uid/gameProgress` в `database.rules.json` (Фаза 2a):**
  ```json
  "Users": {
    "$uid": {
      ".read": "auth != null && auth.uid === $uid",
      ".write": "auth != null && auth.uid === $uid && !newData.exists()",
      "favorites": { ... },
      "gameProgress": {
        ".write": "auth != null && auth.uid === $uid",
        ".validate": "newData.hasChildren(['totalScore', 'updatedAt']) && newData.child('totalScore').isNumber() && newData.child('totalScore').val() >= 0 && newData.child('totalScore').val() <= 10000 && newData.child('updatedAt').val() === now"
      }
    }
  }
  ```

### Нативный «Маршрут памяти» и «Рейтинг игроков» (Фаза 2b)

- **«Маршрут памяти»:** нативный экран с Yandex MapKit, GPS, QR-сканером (`+40`) и удалённым режимом (`+20`, с добором `+20` на месте). Обновляет `routeStopScores` через `GameProgressMerger` и шлёт `host:progressUpdated`.
- **«Рейтинг игроков» (`OurMemory/GameLeaderboard/{uid}`):**
  > [!WARNING]
  > **Честная модель угроз:** без серверного бэкенда (Cloud Functions) при прямой клиентской записи в Firebase RTDB **невозможно предотвратить накрутку счёта** модифицированным клиентом или прямым запросом с валидным токеном (триггер, просто суммирующий клиентский `gameProgress`, тоже обходится). Если защита рейтинга критична, потребуется серверный подсчёт в Cloud Functions **по проверяемым действиям/ответам игрока**.
  - Без лимита шага `<= 100`, кулдауна и ошибочного timestamp: в правилах RTDB остаётся простой потолок (`0 .. 10000`), запись только Google-пользователям (`auth.token.firebase.sign_in_provider !== 'anonymous'`) без бана (`!root.child('OurMemory/LeaderboardBans/' + $uid).exists()`), формат `displayName` (`^[А-Яа-яЁёІіЎўA-Za-z0-9 _-]{2,24}$` + `ProfanityDetector`), жалобы в существующий `OurMemory/Feedback`, ручной бан/удаление через `LeaderboardBans/$uid` (только `Admins`) и удаление `GameLeaderboard/{uid}` при удалении аккаунта.

---

## 8. План тестирования

### 1. Веб-проект (`ourmemory-game`, Vitest)
```bash
cd /Users/rgorbachev/personal/ourmemory-game
npm run typecheck && npm run lint && npm run test && npm run build && npm run verify:sync
```
- `scoreCalculator.test.ts`, `progressMerger.test.ts` (включая прогон общих векторов из `content/progress_test_vectors.json`), `rankCalculator.test.ts`, `dailyChallenge.test.ts`, `morseAlphabet.test.ts`, `contentValidation.test.ts` (25 вопросов наград + наличие 25 файлов `rewards/reward_{id}.webp`, 8 наборов ленты с ростом `isoDate`, 20 пар `radio_words.json` без `Ў`/`Ё`/`Ъ`, 4 UI-локали), `heroQuestionBuilder.test.ts`, компонентные тесты экранов и остановки аудио при `host:lifecycle(background)`.

### 2. Android ([OurMemory-80](file:///Users/rgorbachev/personal/OurMemory-80))
```bash
./gradlew detektAll
./gradlew testDebugUnitTest \
  --tests '*GameBridgeProtocolTest' \
  --tests '*GameBundleIntegrityTest' \
  --tests '*GameProgressMergerTest' \
  --tests '*VisitorAccountDeletionTest'
./gradlew assembleDebug
```
- `GameBridgeProtocolTest`: парсинг/валидация конверта, отказ при неверном `protocolVersion`, origin allowlist (`https://appassets.androidplatform.net`), слияние (а не перезапись!) при `web:saveProgress`, маршрутизация `BackHandler`.
- `GameBundleIntegrityTest`: SHA-256 всех файлов `assets/game-web/` против `manifest.json`.
- `GameProgressMergerTest`: прогон общих векторов из `progress_test_vectors.json` (гарантия паритета с TS и Swift).
- `VisitorAccountDeletionTest`: при сбое/отмене `reauthenticate` RTDB и локальные хранилища не затрагиваются; при успехе удаляются `Users/{uid}`, `Accounts/{emailKey}`, Auth-аккаунт и локальные данные.

### 3. iOS ([OurMemory-ios](file:///Users/rgorbachev/personal/OurMemory-ios))
```bash
xcodegen generate && pod install
xcodebuild -workspace OurMemory.xcworkspace -scheme OurMemory \
  -destination 'platform=iOS Simulator,name=iPhone 18 Pro' test \
  -only-testing:OurMemoryTests/GameBridgeProtocolTests \
  -only-testing:OurMemoryTests/GameBundleIntegrityTests \
  -only-testing:OurMemoryTests/GameProgressMergerTests \
  -only-testing:OurMemoryTests/VisitorAccountDeletionTests
```
- Те же проверки моста, origin-фильтра `ourmemory-game://app` + `isMainFrame`, защиты от path traversal в `WKURLSchemeHandler`, слияния при `web:saveProgress`, общих векторов `progress_test_vectors.json`, целостности `GameWeb/manifest.json` и безопасного порядка удаления аккаунта.

### 4. Ручная проверка
- **Шаг 0 (обязательный гейт):** прогон релизного `dist/` прототипа «Ленты времени» на реальных Android и iPhone по всем 7 критериям Go / No-Go (включая **выключенный переключатель звонка / Silent Mode на iPhone** и проверку консоли на 0 ошибок CORS/CSP).
- **Фаза 1:** вычитка `game-content-sources.ru.md`, прохождение всех 3 игр в авиарежиме, проверка удаления аккаунта на обоих устройствах и доступности страницы `/delete-account/` на `ourmemory-site`.
