# Contributing to Vestigia

Thanks for your interest in the project. Vestigia is a hobby project maintained in spare time, so please open an issue to discuss substantial changes before writing them — it saves everyone effort if a change is not a fit.

## Getting set up

You need JDK 17 and the Android SDK. No API keys are required for a debug build.

```bash
./gradlew :app:assembleDebug
```

## Before opening a pull request

Please make sure these pass:

```bash
./gradlew :app:testDebugUnitTest :app:lintDebug
```

CI runs the same checks, plus a release assembly, on every push.

## Guidelines

- **Match the surrounding code.** Kotlin official style, as configured in `gradle.properties`. Follow the conventions of the file you are editing rather than introducing new ones.
- **Keep pull requests focused.** One concern per PR; unrelated cleanups are much easier to review separately.
- **Add tests for logic changes.** Unit tests live in `app/src/test/`.
- **Database changes need a migration.** Room schemas are exported to `app/schemas/` and must be committed alongside any entity change.
- **Never commit secrets.** `local.properties`, `keystore.properties`, `play-service-account.json` and `.env` are git-ignored and must stay that way. API keys belong in `local.properties` or environment variables.
- **Be careful with location data.** Do not commit real find coordinates, exports, or screenshots that reveal sensitive sites.

## Reporting bugs

Useful reports include your Android version and device, what you expected, what happened instead, and steps to reproduce. If the problem involves the map, please say which base layer was active.

## License

By contributing, you agree that your contributions are licensed under the GNU General Public License v3.0, the same license as the project.
