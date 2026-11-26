# Lumi

A minimal, fast, text-first Android launcher. Three pages: widgets on the left, home in the centre, and a Windows Phone–style app list on the right.

- **Design & architecture:** [PLAN.md](PLAN.md)
- **Roadmap:** [MILESTONES.md](MILESTONES.md)

> Status: **M1 (Skeleton & core)**. Three swipeable placeholder pages over the wallpaper (the right one is a plain list of apps you can launch), with the app repository, haptics engine and settings store in place.

## Building

Requirements: JDK 17+, Android SDK (compile SDK 37). Set `ANDROID_HOME` or create `local.properties` with `sdk.dir=…`.

```sh
./gradlew :app:installDebug          # debug build (app id: com.theoforger.lumi.debug)
./gradlew :app:assembleRelease       # R8 full-mode release build
```

Lumi only has a HOME entry point, with no app-drawer icon. After installing, press Home and choose Lumi, or run:

```sh
adb shell am start -n com.theoforger.lumi.debug/com.theoforger.lumi.MainActivity
```

### Release signing

Release builds read their signing key from environment variables:

| Variable | Meaning |
|---|---|
| `LUMI_KEYSTORE_FILE` | Path to the keystore |
| `LUMI_KEYSTORE_PASSWORD` | Keystore password |
| `LUMI_KEY_ALIAS` | Key alias |
| `LUMI_KEY_PASSWORD` | Key password |

If these aren't set, release builds are signed with the debug key. That's fine for local testing and benchmarks, but such builds must not be distributed.

## Checks

```sh
./gradlew ktlintCheck detekt :app:lintRelease testDebugUnitTest
./gradlew ktlintFormat               # auto-fix formatting
```

CI (GitHub Actions) runs all of the above plus `assembleRelease` on every PR.

## Performance tooling

Both need a connected device.

```sh
./gradlew :app:generateBaselineProfile                       # regenerate the baseline/startup profile
./gradlew :benchmark:connectedBenchmarkReleaseAndroidTest    # cold/warm start + pager swipe macrobenchmarks
```

Debug builds log every janky frame to logcat via JankStats, which also works on devices that can't record Perfetto traces:

```sh
adb logcat -s LumiJank
```

## Licence

Lumi is free software: you can redistribute it and/or modify it under the terms of the
[GNU General Public License](LICENSE) as published by the Free Software Foundation, either
version 3 of the License, or (at your option) any later version.

SPDX-License-Identifier: `GPL-3.0-or-later`
