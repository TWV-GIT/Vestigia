# Vestigia

An Android field app for metal detectorists to record finds responsibly — with photos, GPS metadata, mapped zones, offline-first local storage, and structured exports for reporting to heritage authorities.

Vestigia is built for the part of detecting that happens after the signal: recording *what* was found, *exactly where*, and *in what context*, so the information survives in a form archaeologists can actually use.

[![Android CI](https://github.com/TWV-GIT/Vestigia/actions/workflows/android-ci.yml/badge.svg)](https://github.com/TWV-GIT/Vestigia/actions/workflows/android-ci.yml)

## Features

- **Find recording** — photos, notes, categories and automatic GPS metadata captured at the moment of discovery.
- **Zones** — draw and manage search areas on the map; finds are associated with the zone they came from.
- **Track logging** — background GPS tracking of a detecting session, rendered as tracks and coverage heatmaps.
- **Offline-first** — everything is stored locally in a Room database. The app is fully usable with no network; only map tiles require connectivity.
- **Exports** — structured export of finds and tracks (including KML) for submission to heritage authorities or import into GIS tools.
- **Regional map layers** — OpenStreetMap by default, with optional base layers for Flanders and the Netherlands, and an optional MapTiler satellite overlay.

## Requirements

| | |
|---|---|
| Minimum Android | 9.0 (API 28) |
| Target Android | 16 (API 36) |
| Language | Kotlin |
| UI | Jetpack Compose + Material 3 |
| Database | Room |
| Maps | osmdroid — no Google Maps SDK required |

## Develop on Android

Open this repository's root in Android Studio (the folder containing `settings.gradle.kts`). Use JDK 17 or a compatible Android Studio bundled JDK, and install Android SDK Platform 36 when prompted. Select the `app` run configuration and press **Run** with an emulator or Android phone connected. No keys or signing setup are required for debug builds.

From the Android Studio terminal, run one command before you push:

```powershell
.\gradlew.bat verifyAndroid
```

On macOS or Linux use `./gradlew verifyAndroid`. The command builds the debug app, runs Android and shared unit tests, and checks Android lint. GitHub Actions runs it on pull requests and pushes to `main`, and also builds an unsigned release APK.

If the Windows terminal cannot find Java, set `$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'` first if Android Studio is installed there.

## Configuration

All configuration is optional — the app builds and runs without any of it.

**MapTiler satellite overlay.** To enable satellite tiles, add your own key to `local.properties` (git-ignored):

```properties
MAPTILER_API_KEY=your_key_here
```

It can also be supplied as a Gradle property. Without a key, the app simply omits the satellite layer.

**Release signing.** Only needed if you are producing signed release builds. Copy `keystore.properties.example` to `keystore.properties` and fill it in, or set the `VESTIGIA_KEYSTORE_FILE`, `VESTIGIA_KEYSTORE_PASSWORD`, `VESTIGIA_KEY_ALIAS` and `VESTIGIA_KEY_PASSWORD` environment variables. Without these, release builds are simply left unsigned — CI and fresh clones are unaffected.

## Repository layout

```
app/                  Android application (Kotlin/Compose)
  src/main/           Application code and resources
  src/test/           JVM unit tests
  src/androidTest/    Instrumentation tests
  schemas/            Exported Room schemas
shared/               Platform-independent Kotlin rules and tests
docs/                 Product spec, architecture decisions, release notes
extension/            Browser extension prototype for assisted form prefill
scripts/              Play Store publishing helper
.github/workflows/    CI
```

See [Android and iOS architecture](docs/ARCHITECTURE.md) for what belongs in `shared/` and how the first shared screen will be evaluated.

## Privacy

Vestigia stores everything on the device. There is no backend, no account, and no analytics — find locations and photos never leave the phone unless you explicitly export them.

Because find coordinates can identify archaeologically sensitive sites, treat your exports with care and share them only with the relevant heritage authority.

## Contributing

Bug reports and pull requests are welcome — see [CONTRIBUTING.md](CONTRIBUTING.md). To report a security issue, see [SECURITY.md](SECURITY.md).

## License

Vestigia is free software, licensed under the **GNU General Public License v3.0**. See [LICENSE](LICENSE) for the full text.

This means you are free to use, study, modify and redistribute it — provided that derivative works are released under the same license.
