# Lumi — Milestones

Each milestone ends with a **usable build** and an **exit checklist**. Performance budgets from [PLAN.md §5.1](PLAN.md#51-budgets-reference-device-pixel-6aclass-mid-range-low-end-check-an-android-go-device) are checked from M1 onwards. A milestone isn't done if it causes a budget regression.

| # | Milestone | Outcome |
|---|---|---|
| M0 | Foundation | Empty launcher that can be set as default, CI green |
| M1 | Skeleton & core | 3-page pager, app repository, haptics engine, settings store |
| M2 | App list (right) | Fully working Windows Phone–style list, search, jump grid |
| M3 | Home basics (centre) | Basic clock, favorites, dock |
| M4 | Smart clock | Calendar events, weather, clock customization |
| M5 | Widgets (left) | System App Widgets hosted, add/remove/resize/reorder |
| M6 | System integration | Gestures, wallpaper parallax, work profile, predictive back |
| M7 | Polish | Animation & haptics tuning, accessibility, perf hardening |
| M8 | Release 1.0 | Onboarding, backup/restore, store listings |

The order is deliberate: the app list (M2) comes before home (M3) because the favorites/dock picker reuses the list's components.

---

## M0 — Foundation

**Goal:** A buildable project that Android recognizes as a home app, with tooling in place before any features.

- [x] Gradle KTS project, version catalog, `minSdk 29`, target latest stable SDK
- [x] Compose BOM, Kotlin serialization, DataStore, coroutines. Nothing else yet.
- [x] `MainActivity` with `CATEGORY_HOME`/`CATEGORY_DEFAULT`, `singleTask`, `excludeFromRecents`, wallpaper theme, edge-to-edge
- [x] R8 full mode on release, signing config via env vars
- [x] `baselineprofile` and `benchmark` modules, each with one placeholder startup benchmark
- [x] ktlint/detekt, Android lint with `warningsAsErrors` for perf/correctness categories
- [x] GitHub Actions: lint + unit tests + assembleRelease on every PR
- [x] Choose a licence (see PLAN Open Question 1); add `LICENSE` and `README.md`

**Exit:** Install → press Home → pick Lumi → see a blank, transparent screen over the wallpaper. CI passes.

---

## M1 — Skeleton & Core

**Goal:** The architecture everything else plugs into, measured from day one.

### Pager
- [x] Horizontal 3-page pager, starts on centre, no wrap-around
- [x] Home press while Lumi is in front → spring back to centre (`onNewIntent`). Home press while already on centre → no-op.
- [x] Back on any side page → return to centre
- [x] Left and right pages composed lazily (only when first approached)

### App repository
- [x] `AppRepository` built on `LauncherApps` covering all user profiles
- [x] `LauncherApps.Callback` → reactive `StateFlow<List<AppInfo>>`
- [x] On-disk snapshot of the app list, shown immediately on cold start and reconciled in the background
- [x] Launch via `startMainActivity` with source-bounds reveal animation
- [x] Record `firstInstallTime` and Lumi's first-run baseline time

### Haptics engine
- [x] `Haptics` with semantic events and per-API fallback table (PLAN §4)
- [x] Level setting (Off / Subtle / Full), with default chosen from actuator capability
- [x] Debouncing per event type
- [x] `PageSnap` wired to the pager as the first consumer

### Settings & motion
- [x] Typed `Settings` in DataStore, with a versioned schema and a migration hook
- [x] `AppContainer` (manual DI)
- [x] `Motion` object holding shared spring specs; respects "Remove animations"
- [x] Theme: typography, text colour that adapts to `WallpaperColors`

### Measurement
- [x] Macrobenchmarks: cold start, warm start, pager swipe (`FrameTimingMetric`)
- [x] First baseline profile generated and checked in
- [x] JankStats logging in debug builds

**Exit:** Swiping between three placeholder pages holds the refresh rate on the reference device, with a tick on each snap. Cold start meets the TTID budget. Unit tests cover the repository and the snapshot.

**Exit status (2026-11-26):**
- Unit tests: 31 passing (repository, snapshot, settings serializer/migrations/store, haptics policy and fallback table).
- `lumi_atd37` emulator (trend only, not comparable to hardware): cold TTID 109 ms without AOT, 96 ms with the baseline profile; warm TTID 18 ms.
- Checked on the emulator: pager, Back to centre, Home to centre, app list, launch, and return-to-centre after launching an app.
- Pixel 7 (Android 17, 90 Hz), release build with the baseline profile applied:
  - Pager swipe: 0.62 % janky frames, P95 5 ms, P99 12–15 ms over 483 frames (`dumpsys gfxinfo`, 20 swipes, two runs). Meets the < 1 % / P95 budget.
  - Cold start: `am start -W` reports 460–550 ms, but ~315 ms of that is the OS forking the process (`Start proc` → `Zygote: Process created`). The same gap shows up for OLauncher and Settings, so it's this phone's OS build. Fork → first draw is ~120 ms, and fork → `Displayed` ~137 ms, which is within the 250 ms budget. OLauncher's fork → `Displayed` is ~205 ms on the same phone.
  - Removing the EmojiCompat startup initializer saved only 2–3 ms (noise), so it stays.
- Still to check: the snap tick (by feel). `PagerBenchmark` needs a device with Perfetto frame timelines; neither the emulator nor this phone has one.

---

## M2 — App List (Right Page)

**Goal:** The complete Windows Phone–style app list. This is the most-used surface after home.

### List
- [ ] Bucketing with `AlphabeticIndex` and sorting with a locale-aware `Collator` (unit-tested with en, de, fr, ru, ja, zh locales)
- [ ] Sticky letter headers, stable keys, no recomposition while scrolling
- [ ] "New" section pinned at top (installed after baseline, < 7 days old, never launched)
- [ ] Optional per-row icons (default off), loaded lazily into an LRU cache
- [ ] Hidden apps excluded; custom labels applied

### Jump grid
- [ ] Tap header → full-screen letter grid; empty buckets dimmed
- [ ] Tap letter → close grid, scroll header to top, `Confirm` haptic
- [ ] Tap dimmed letter → `Reject` haptic, nothing else
- [ ] Open/close animation (scale + fade + row stagger). Interruptible.
- [ ] Back closes the grid

### Search
- [ ] Search bar pinned at top
- [ ] Precomputed normalized keys per app; ranking: prefix > word-prefix > initials > substring > fuzzy
- [ ] Optional auto-launch on a single match
- [ ] Optional: auto-open keyboard on page enter. Triggers as the pager *starts settling*, so the keyboard animates in with the page.
- [ ] Optional: pull down at top of list → open keyboard, with `ThresholdCross`/`ThresholdRelease` haptics and a visual pull indicator
- [ ] Keyboard "Go/Enter" launches the top result
- [ ] List insets follow `WindowInsets.ime` frame by frame
- [ ] Query and keyboard cleared on leaving the page

### App actions (long-press menu)
- [ ] Add/remove favorite, add to dock, rename, hide, app info, uninstall
- [ ] `LongPress` haptic on open

**Exit:** You can find and launch any app in two taps or a couple of keystrokes. Fling, jump grid and search all meet the frame budgets. Search keystroke latency ≤ 1 frame with 300+ apps installed.

---

## M3 — Home Basics (Centre Page)

**Goal:** The daily-driver home screen, minus the "smart" parts of the clock.

### Clock (basic)
- [ ] Time + date, 12/24 h following the system setting by default
- [ ] Minute-aligned ticking that recomposes only the time text
- [ ] Optional next alarm (`AlarmManager.getNextAlarmClock`)
- [ ] Tap time → clock app; tap date → calendar app

### Favorites
- [ ] Text-only list, default max 8 (configurable)
- [ ] App picker that reuses the M2 list and search components
- [ ] Rename, remove, alignment (left/centre/right), text size
- [ ] Long-press drag-to-reorder with `LongPress` on pickup, `ReorderStep` per slot, `Confirm` on drop

### Dock
- [ ] Optional (off by default), 0–5 icon-only apps pinned to the bottom above the nav bar inset
- [ ] Optional themed/monochrome icons on Android 13+
- [ ] Long-press to edit/reorder

### Settings screen v1
- [ ] Reached via long-press on empty home space
- [ ] Sections for Home, App list and Haptics, with all M1–M3 options

**Exit:** Lumi can replace the stock launcher for everyday use. Cold start still meets budget with favorites and dock set.

---

## M4 — Smart Clock

**Goal:** The clock slot shows what's next today: events and weather.

### Calendar
- [ ] Opt-in toggle → `READ_CALENDAR` request with a clear rationale
- [ ] Next *N* events in the next 24 h via `CalendarContract.Instances`. All-day events handled. Declined events and hidden calendars excluded.
- [ ] Calendar selection in settings
- [ ] Live updates via `ContentObserver`; rolls over correctly at event end and at midnight
- [ ] Tap event → opens it in the calendar app

### Weather
- [ ] Opt-in toggle (adds the network feature; default off)
- [ ] City search via Open-Meteo geocoding. Optional one-shot coarse device location.
- [ ] Current temperature + condition, optional high/low; °C/°F
- [ ] Disk cache. Refresh on home-visible if > 30 min stale. Shows the data's age when offline.
- [ ] Minimal monochrome condition glyphs, matching the text-first style
- [ ] Tap → user-chosen weather app, or none

### Clock customization
- [ ] 3 presets (*Large*, *Stacked*, *Minimal*), live preview in settings
- [ ] Toggles: seconds, date format, alignment, size, and show/hide per element (date, alarm, events, weather)

**Exit:** With everything enabled, the home screen shows time, date, next 2 events and weather, all updating correctly. No background work or wakeups when Lumi isn't in front. Cold start budget still met, with weather shown from cache.

---

## M5 — Widgets (Left Page)

**Goal:** Reliable system App Widget hosting.

- [ ] `AppWidgetHost` lifecycle: start listening in `onStart`, stop in `onStop`; handle host ID reset after Lumi's data is cleared
- [ ] Widget picker: grouped by app, with preview images (`previewLayout` on Android 12+, falling back to `previewImage`)
- [ ] Bind flow: `bindAppWidgetIdIfAllowed`, falling back to `ACTION_APPWIDGET_BIND`. Then the configure activity if the widget declares one. Cancel at any step → allocated ID cleaned up.
- [ ] Vertical stack layout, full width, user-chosen height snapped to steps; report sizes via `updateAppWidgetSize`
- [ ] Long-press: remove, resize height (drag handle with `ReorderStep` ticks), reorder
- [ ] Gesture arbitration: vertical scrolling widgets (lists) must not break the horizontal pager swipe
- [ ] Empty state with a single "Add widget" action
- [ ] Widgets persist across reboots, Lumi updates and widget provider updates

**Exit:** Can add, configure, resize, reorder and remove widgets from 5+ popular apps (clock, calendar, weather, music, notes) without crashes or orphaned IDs. Swiping onto the left page holds frame rate with 4 widgets.

---

## M6 — System Integration

**Goal:** Make Lumi feel native to the OS.

- [ ] Swipe down on home → notification shade (reflection approach, with Accessibility fallback)
- [ ] Double-tap on home → lock screen via opt-in Accessibility service, with a clear explanation screen
- [ ] Wallpaper parallax: `setWallpaperOffsets` follows the pager every frame; toggle in settings
- [ ] Predictive back (Android 14+) for jump grid, menus and settings
- [ ] Work profile: badge on apps, paused-profile state, quick toggle in the app list
- [ ] Return-to-home animation: list/home content animates in rather than the default slide
- [ ] Handle config changes (dark mode, locale, font scale, display size) without losing state or the scroll position
- [ ] Respond correctly to app updates, uninstalls and SD-card apps while running

**Exit:** All gestures work on stock Pixel and Samsung One UI. Work-profile apps launch correctly. No state loss across config changes.

---

## M7 — Polish

**Goal:** Shift the focus from "works" to "feels great".

### Animation & haptics
- [ ] Animation review of every transition: interruptible, springs only, nothing teleports
- [ ] Haptics review on 3+ devices (good actuator, average, poor). Tune *Subtle* vs *Full* and check debounce intervals.
- [ ] Check for haptic spam during fast flings, drags and repeated jump-grid use

### Accessibility
- [ ] TalkBack: every long-press feature also exposed as a custom accessibility action
- [ ] Font scale 200 %, display size max: no clipping, list remains usable
- [ ] Contrast checked against very light, very dark and busy wallpapers. Optional text shadow/scrim.
- [ ] Touch targets ≥ 48 dp

### Performance hardening
- [ ] Regenerate baseline profile from the final user journey
- [ ] Full benchmark pass on reference and low-end devices; fix every miss
- [ ] Memory: no leaks (LeakCanary in debug); PSS within budget
- [ ] APK size audit (≤ 6 MB)
- [ ] Strict mode clean in debug (no disk/network on main thread)

**Exit:** All PLAN §5.1 budgets met on both device tiers. No open accessibility blockers.

---

## M8 — Release 1.0

**Goal:** Ship it.

- [ ] First-run onboarding: 2–3 screens max. Ask for the home role (`RoleManager`), pick favorites, optionally enable clock extras.
- [ ] Settings export/import (JSON via Storage Access Framework)
- [ ] About screen: version, licence, source link, privacy statement ("no data leaves the device except optional weather requests to Open-Meteo")
- [ ] Reproducible release build; F-Droid metadata; GitHub Releases with changelog
- [ ] Store assets: screenshots of the three pages, short description
- [ ] Crash-free on the device matrix for one week of daily use (dogfooding)

**Exit:** 1.0 tagged and published.

---

## Post-1.0 Backlog (unscheduled, keep it small)

- Built-in Lumi cards for the left page (e.g. agenda, quick note)
- Per-app gesture shortcuts on home (swipe left/right to open an app)
- Notification dots on favorites (needs a Notification Listener; opt-in)
- Tablet/foldable layout tuning
- Google Play release
