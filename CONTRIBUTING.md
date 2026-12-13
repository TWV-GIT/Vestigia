# Contributing to Vestigia

Thanks for your interest in the project. Vestigia is a hobby project maintained in spare time, so please open an issue to discuss substantial changes before writing them — it saves everyone effort if a change is not a fit.

## Getting set up and checking changes

Follow the [Android Studio setup in the README](README.md#develop-on-android). Before opening a pull request, run `verifyAndroid` with the Gradle wrapper using the command shown there. The workflow also checks the release build.

## How agents deliver changes

1. Keep small fixes, experiments, and intermediate commits local or on a private development remote. Open a public pull request against `main` for a complete feature, a coherent batch of related fixes, or a substantial improvement that is ready to verify. Leave unrelated work out.
2. Record what you verified in the pull request. Have an independent review agent inspect the diff against the current base and check the evidence. GitHub Copilot can also review automatically when code review is available for the account.
3. Address findings, resolve review conversations, and confirm the latest commit passes the `android` GitHub check. Squash-merge only after review and checks; don't bypass branch protection. Ask the maintainer only for a product decision, device check the agent cannot perform, or a release authorization.

An automated review can miss defects. For database, backup/restore, permission, and tracking changes, report what was exercised on an emulator or device and what remains unverified.

If the project uses a private development remote, keep both remotes in the same local checkout. Create the public promotion branch from public `main` and apply only the selected changes. Review its diff and history before the first public push; keep private development branches off the public remote.

## Guidelines

- **Match the surrounding code.** Kotlin official style, as configured in `gradle.properties`. Follow the conventions of the file you are editing rather than introducing new ones.
- **Keep pull requests focused.** One concern per PR; unrelated cleanups are much easier to review separately.
- **Add tests for logic changes.** Android tests live in `app/src/test/`; platform-independent tests live in `shared/src/commonTest/`.
- **Database changes need a migration.** Room schemas are exported to `app/schemas/` and must be committed alongside any entity change.
- **Never commit secrets.** `local.properties`, `keystore.properties`, `play-service-account.json` and `.env` are git-ignored and must stay that way. API keys belong in `local.properties` or environment variables.
- **Be careful with location data.** Do not commit real find coordinates, exports, or screenshots that reveal sensitive sites.

## Publishing an Android release

After the checks pass, bump `versionCode` and `versionName` in `app/build.gradle.kts`. Build the signed bundle on Windows with `.\gradlew.bat :app:bundleRelease`, then upload it manually in Play Console or run `py -3 scripts/publish_play.py --track internal` to create an internal draft. The script requires the Play service account and its Python dependencies; see the header of [`scripts/publish_play.py`](scripts/publish_play.py). Tag the commit after confirming the release version so you can find it later.

## Reporting bugs

Useful reports include your Android version and device, what you expected, what happened instead, and steps to reproduce. If the problem involves the map, please say which base layer was active.

## License

By contributing, you agree that your contributions are licensed under the GNU General Public License v3.0, the same license as the project.
