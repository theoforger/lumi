# Lumi — Project Plan

A minimal, fast Android launcher inspired by [OLauncher](https://github.com/tanujnotes/olauncher).
Text-first, distraction-free, and built so every interaction feels instant, smooth and physically "right".

---

## 1. Guiding Principles

Every design decision is checked against these, in order:

1. **Performance:** The launcher is the most-opened app on the phone. It must never be the reason a frame drops or a press feels slow.
2. **Simplicity:** Few features, each done well. If a setting isn't clearly useful, leave it out. Defaults should be good enough that most users never open settings.
3. **Smooth animations:** Every transition is interruptible, physics-based (springs, not fixed durations), and holds the display's refresh rate (60/90/120 Hz).
4. **Good haptic feedback:** Haptics are meaningful, crisp and sparse. Each one confirms something the user did. No buzzing, no haptics for their own sake.

### Non-goals (for v1)

- Icon packs, folders, app grids, notification badges/dots
- A news feed or "Discover"-style page
- Themes store, live wallpapers, gesture customization beyond a small fixed set
- Analytics, crash reporting SDKs, ads, accounts
- Tablet/foldable-specific layouts (it should *work* there, but it isn't optimized for them)

---

## 2. Screen Layout

Three horizontally swipeable pages. The app always opens on, and returns to, the **centre** page.

```
┌──────────────┬──────────────┬──────────────┐
│     LEFT     │    CENTRE    │    RIGHT     │
│   Widgets    │     Home     │   App List   │
│              │              │              │
│ ┌──────────┐ │  12:45       │ [ search… ]  │
│ │ widget   │ │  Thu, 26 Nov │              │
│ └──────────┘ │  ☁ 4°  ·     │  NEW         │
│ ┌──────────┐ │  Standup 14h │   Some App   │
│ │ widget   │ │              │  [a]         │
│ │          │ │  Phone       │   Alarm      │
│ └──────────┘ │  Messages    │   Authy      │
│              │  Browser     │  [b]         │
│   + add      │  Music       │   Bank       │
│              │              │   …          │
│              │ ◯  ◯  ◯  ◯   │              │
└──────────────┴──────────────┴──────────────┘
```

### 2.1 Centre — Home

From top to bottom:

**Clock slot (built-in, customizable)**
- Time, date, and optional next alarm.
- **Upcoming calendar events:** next *N* events (default 2) in the next 24 h, read via `CalendarContract.Instances`. All-day events shown separately. Updates live through a `ContentObserver`.
- **Weather:** current condition and temperature, optional high/low. Opt-in (see §5.4).
- Customization is a small set of **presets** (e.g. *Large*, *Stacked*, *Minimal*) plus toggles: 12/24 h, show seconds (off by default), date format, alignment, size, and show/hide each of date, alarm, events and weather.
- Tap targets: time → clock app, date → calendar app, event → that event, weather → weather app or forecast (configurable).

**Favorites list**
- Text-only app labels, no icons. Up to 8 by default, configurable up to ~12.
- Rename per favorite, alignment (left/centre/right), text size.
- Long-press to reorder by drag, with haptics on pickup and on each slot change.

**Dock (optional, off by default)**
- Horizontal row of icon-only shortcuts, 0–5 apps.
- Uses system adaptive icons. Uses the monochrome/themed variant on Android 13+ if the user turns that on.

**Home gestures (small fixed set, each one a toggle)**
- Swipe down → notification shade
- Double-tap → lock screen (needs the Accessibility service, opt-in)
- Long-press empty space → launcher settings

### 2.2 Left — Widgets

- A vertical, scrollable stack of standard Android App Widgets, hosted through `AppWidgetHost`.
- Add widget → picker (grouped by app) → bind permission flow → widget's own configure activity, if it has one.
- Long-press a widget for **remove**, **resize height**, and **reorder** (drag).
- Widgets get the full page width, and the height the user chose, snapped to grid steps.
- Empty state: a single "Add widget" affordance.

### 2.3 Right — App List (Windows Phone–style)

**Search bar (top)**
- Filters as you type. Matching ranks: label prefix > word prefix > initials (`gm` → *Google Maps*) > substring > fuzzy.
- Matching ignores accents and case (`é` == `e`).
- Option: **auto-launch** when exactly one app matches (off by default).
- Option: **auto-open keyboard** when entering this page (off by default).
- Option: **swipe down at top of list opens keyboard** (on by default). It only triggers when the list is already scrolled to the top. Haptic tick when the pull crosses the threshold.
- The query clears when you leave the page.

**"New" section**
- Pinned above the alphabetical groups.
- An app is *new* if it was installed after Lumi's first run, hasn't been launched yet, and was installed less than 7 days ago. On first run, Lumi records a baseline time so existing apps aren't all marked new.

**Alphabetical groups**
- Apps are grouped under letter headers (`#`, `a`…`z`, plus locale-specific buckets).
- Grouping uses `android.icu.text.AlphabeticIndex` so non-Latin scripts (CJK, Cyrillic, Greek…) bucket correctly. Sorting uses a locale-aware `Collator`.
- Optional small icons next to labels (see Open Questions).

**Jump grid**
- Tapping any letter header opens a full-screen grid of every bucket. Letters with no apps are dimmed and can't be tapped.
- Tapping a letter closes the grid and scrolls that header to the top, with a confirm haptic.
- Back gesture (predictive back on Android 14+) or tapping outside the grid closes it.

**Per-app actions (long-press)**
- Add to/remove from favorites, add to dock, rename, hide, app info, uninstall.
- Work-profile apps are shown with a small badge. Paused work profile → its apps are shown dimmed.
- Hidden apps are managed from Settings.

### 2.4 Settings

- Opened by long-pressing the home screen, or from the launcher's entry in system Settings.
- One flat, scrollable screen with a few sections: Home, Clock, App list, Widgets, Gestures, Haptics, About.
- Settings can be exported and imported as a JSON file through the Storage Access Framework.

---

## 3. Technical Stack

| Area | Choice | Rationale |
|---|---|---|
| Language | Kotlin | Standard |
| UI | Jetpack Compose (Material 3 *foundation only*, custom components) | Spring animations, gesture handling and interruptibility are much easier than with Views. Startup cost is handled by Baseline Profiles + R8. |
| Widgets | `AppWidgetHostView` embedded with `AndroidView` | App widgets are Views; there's no way around this |
| Min / target SDK | **minSdk 29** (Android 10), target latest stable | Android 10 brings gesture nav, `RoleManager` (home role) and system dark theme. Haptics degrade gracefully on 29. |
| Persistence | Jetpack DataStore with kotlinx.serialization (single typed `Settings` object + small `AppMetadata` store) | No Room or SQL. The dataset is tiny and this keeps startup fast. |
| DI | Manual (a single `AppContainer`) | No Hilt/Dagger: less startup cost, less magic |
| Concurrency | Coroutines + Flow | Standard |
| Networking (weather only) | `HttpURLConnection` or a minimal Ktor/OkHttp client | Keeps the dependency count low. Pick whichever is smaller after R8. |
| Build | Gradle KTS, version catalog, R8 full mode | Standard |
| Perf tooling | Baseline Profiles, Macrobenchmark, JankStats, Perfetto | Performance is priority #1 and has to be measured |

### 3.1 Module layout

```
lumi/
├── app/                      # Single app module, organized by feature package
│   └── src/main/java/…/lumi/
│       ├── core/
│       │   ├── apps/         # AppRepository (LauncherApps), launching, icons
│       │   ├── haptics/      # Haptics engine (§4)
│       │   ├── settings/     # DataStore, Settings model, import/export
│       │   └── ui/           # Theme, typography, motion specs, shared components
│       ├── home/             # Clock, calendar, weather, favorites, dock
│       ├── applist/          # List, grouping, search, jump grid
│       ├── widgets/          # AppWidgetHost, picker, layout
│       ├── settings/         # Settings UI
│       └── MainActivity.kt   # Single activity, hosts the pager
├── baselineprofile/          # Baseline profile generator
└── benchmark/                # Macrobenchmarks (startup, pager, list fling)
```

Start with one app module. Only split into Gradle modules if build times start to hurt.

### 3.2 Key Android APIs

- **App enumeration:** `LauncherApps.getActivityList()` for every `UserHandle` in `UserManager.getUserProfiles()`. `LauncherApps.Callback` for install/remove/change events.
- **Launching:** `LauncherApps.startMainActivity()` with source bounds and an `ActivityOptions` reveal animation, so the system app-open animation starts from the tapped label.
- **Install time:** `PackageManager.getPackageInfo().firstInstallTime`.
- **Home intent:** activity with `CATEGORY_HOME` + `CATEGORY_DEFAULT`, `launchMode="singleTask"`, and `onNewIntent` handling so pressing Home animates back to the centre page.
- **Wallpaper:** `windowShowWallpaper` theme, edge-to-edge, and `WallpaperManager.setWallpaperOffsets` for parallax across the 3 pages. Text colour adapts to `WallpaperColors` hints.
- **Notification shade:** `StatusBarManager.expandNotificationsPanel` via reflection with `EXPAND_STATUS_BAR` (the same approach OLauncher uses). Falls back to the Accessibility service if that fails.
- **Lock screen:** `AccessibilityService.performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)`, opt-in only.
- **Calendar:** `CalendarContract.Instances` + `ContentObserver`. Needs the runtime `READ_CALENDAR` permission, asked for only when the user turns events on.
- **IME:** `WindowInsets.ime` / `WindowInsetsAnimation` so the list resizes in sync with the keyboard animation, without jumping.

---

## 4. Haptics Design

One `Haptics` object. UI code never calls the vibrator directly; it calls *semantic* events:

| Event | When | Preferred (API 34+) | Fallback (API 30–33) | Fallback (API 29) |
|---|---|---|---|---|
| `PageSnap` | Pager settles on a new page | `SEGMENT_TICK` | `CLOCK_TICK` | `CLOCK_TICK` |
| `ThresholdCross` | Pull-to-keyboard / drag passes its threshold | `GESTURE_THRESHOLD_ACTIVATE` | `CONTEXT_CLICK` | `CONTEXT_CLICK` |
| `ThresholdRelease` | Pull goes back below threshold | `GESTURE_THRESHOLD_DEACTIVATE` | `CLOCK_TICK` | none |
| `LongPress` | Context menu / drag pickup | `LONG_PRESS` / `DRAG_START` | `LONG_PRESS` | `LONG_PRESS` |
| `ReorderStep` | Dragged item swaps slot | `SEGMENT_FREQUENT_TICK` | `CLOCK_TICK` | `CLOCK_TICK` |
| `Confirm` | Jump-grid selection, drop, setting applied | `CONFIRM` | `CONFIRM` | `VIRTUAL_KEY` |
| `Reject` | Tap on disabled letter, invalid drop | `REJECT` | `REJECT` | none |
| `Toggle` | Switches in settings | `TOGGLE_ON` / `TOGGLE_OFF` | `CONTEXT_CLICK` | `CONTEXT_CLICK` |

Rules:
- Always go through `View.performHapticFeedback`. It respects the system's haptic setting and needs no `VIBRATE` permission. Use `VibrationEffect.Composition` primitives only where a richer effect clearly helps, and only after checking `Vibrator.areAllPrimitivesSupported()`.
- User setting: **Off / Subtle / Full**. *Subtle* drops `PageSnap` and `ReorderStep`.
- On devices with poor actuators (no primitive support, `hasAmplitudeControl() == false`), *Subtle* is the default. A soft "tick" is better than a muddy buzz.
- Don't repeat the same event faster than its debounce interval (e.g. 30 ms for ticks), so fast flings don't buzz continuously.
- Fire the haptic on the **same frame** as the visual change, never after the animation ends.

---

## 5. Performance Strategy

### 5.1 Budgets (reference device: Pixel 6a–class mid-range; low-end check: an Android Go device)

| Metric | Target (mid-range) | Target (low-end) |
|---|---|---|
| Cold start TTID (`timeToInitialDisplay`) | ≤ 250 ms | ≤ 600 ms |
| Warm return to home (Home press) | ≤ 80 ms | ≤ 200 ms |
| Pager swipe & app list fling | 0 frames over budget at P95, < 1 % janky overall | < 5 % janky |
| Search keystroke → results updated | ≤ 1 frame | ≤ 2 frames |
| Memory (PSS, no widgets) | ≤ 60 MB | ≤ 60 MB |
| Release APK size | ≤ 6 MB | — |

Track these in CI with Macrobenchmark on an emulator to catch trends, and check them manually on real hardware before each release.

### 5.2 Techniques

- **Cache everything for instant first frame:** keep a serialized snapshot of the app list (labels, components, users, install times). Show it right away on cold start, then reconcile with `LauncherApps` in the background.
- **No icon loading on the critical path:** the home screen is text-only, except for up to 5 dock icons. Icons go into a small in-memory LRU and load off the main thread. App-list icons (if enabled) load lazily per visible row.
- **Precompute search keys:** normalize each label once (lowercase, accents stripped, initials, word starts). Filtering a few hundred apps then costs microseconds.
- **Stable Compose state:** `@Immutable` models, `ImmutableList`, keys on every lazy item. Read scroll/pager offsets in `graphicsLayer {}`/`drawBehind {}` lambdas, never in composition. The clock ticks recompose only the time `Text`.
- **Baseline + startup profiles** generated from a real user journey: cold start → swipe right → search → open app → home → swipe left.
- **R8 full mode**, no reflection-heavy libraries, minimal dependencies.
- **No background work** unless the user enables a feature that needs it. Weather refreshes on resume when the data is stale, not on a timer.
- **Widgets:** `AppWidgetHost.startListening()` only while the activity is started. The left page isn't composed until the user first swipes near it.

### 5.3 Animation spec

- All motion goes through a shared `Motion` object (spring stiffness/damping presets). No fixed `tween` durations, except for opacity crossfades.
- Pager: native fling physics, snaps with a slightly underdamped spring. Wallpaper offset follows the pager offset every frame.
- Jump grid: scale 1.08 → 1.0 + fade in, tiles staggered by ~12 ms per row. Reverse when closing. Predictive back scrubs it.
- App launch: system reveal from the tapped label's bounds. Returning home: the list fades/translates slightly instead of the default slide.
- Keyboard: the list's bottom padding follows `WindowInsets.ime` frame by frame.
- Respect the system "Remove animations" setting: springs become instant, and haptics stay on.

### 5.4 Weather & privacy

- Weather is the **only** feature that needs network access, and it's **off by default**.
- Provider: [Open-Meteo](https://open-meteo.com/) (free, no API key, no account). Location comes from a manual city search (Open-Meteo geocoding) by default. Using device location is optional (coarse only, one-shot).
- Responses are cached on disk. Refresh happens when home is shown and the data is more than 30 min old. If offline, the last value is shown with its age.
- No other data ever leaves the device.

---

## 6. Data Model (sketch)

```kotlin
@Serializable data class Settings(
    val home: HomeSettings,          // favorites: List<AppKey>, dock: List<AppKey>, alignment, textSize…
    val clock: ClockSettings,        // preset, toggles, tap actions
    val weather: WeatherSettings,    // enabled, location, units
    val appList: AppListSettings,    // autoKeyboard, pullForKeyboard, autoLaunch, showIcons
    val widgets: List<WidgetEntry>,  // appWidgetId, heightDp, order
    val gestures: GestureSettings,
    val haptics: HapticsLevel,
)

@Serializable data class AppKey(val packageName: String, val activity: String, val userSerial: Long)

@Serializable data class AppMetadata(          // keyed by AppKey
    val customLabel: String? = null,
    val hidden: Boolean = false,
    val launchedOnce: Boolean = false,
)
```

---

## 7. Quality & Testing

- **Unit tests:** grouping/sorting across locales, search ranking, "new app" rules, settings migrations.
- **Compose UI tests:** pager navigation, jump grid, favorites reorder, search + keyboard options.
- **Macrobenchmarks:** startup (cold/warm), pager swipe, app-list fling, search typing.
- **Accessibility:** TalkBack labels and actions (custom actions instead of long-press-only features), font scale up to 200 %, contrast on light and dark wallpapers, 48 dp touch targets.
- **Device matrix:** Pixel (stock), Samsung One UI, one low-end/Go device, and one device with work profile.
- **CI:** GitHub Actions running lint, detekt/ktlint, unit tests, build release, and a benchmark trend job.

---

## 8. Distribution

- F-Droid (reproducible build) and GitHub Releases first. Google Play later.
- Onboarding asks to become the default home app with `RoleManager.createRequestRoleIntent(ROLE_HOME)`. If that fails, it falls back to `Settings.ACTION_HOME_SETTINGS`.

---

## 9. Open Questions

1. ~~**Licence:**~~ **Decided: GPL-3.0-or-later.** (OLauncher is GPL-3.0 too, so reusing its code later stays possible.)
2. **App list icons:** default on (closer to Windows Phone) or off (closer to OLauncher, faster)? Proposal: **off** by default, a toggle in settings.
3. **minSdk 29 vs 26:** 26 would reach a few more (mostly old) devices but adds haptics/inset fallbacks. Proposal: stay at 29.
4. **Left page:** built-in Lumi widgets (e.g. a notes or a big-calendar card) in addition to system widgets? Proposal: system widgets only for v1.
5. **Compose vs Views:** settled on Compose. Revisit only if M1 benchmarks miss the cold-start budget even with baseline profiles.
