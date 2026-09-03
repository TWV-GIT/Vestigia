# Security Policy

## Supported versions

Vestigia is developed as a single active line. Security fixes are applied to the latest release only; please make sure you are on the most recent version before reporting.

## Reporting a vulnerability

Please **do not** open a public issue for a security problem.

Report it privately through GitHub's private vulnerability reporting:

1. Go to the [Security tab](https://github.com/TWV-GIT/Vestigia/security) of this repository.
2. Choose **Report a vulnerability**.

This creates a private advisory visible only to the maintainer. Expect an initial response within a couple of weeks — this is a spare-time project, so please be patient.

## Scope

Vestigia is an offline-first app with no backend and no user accounts. The areas most worth scrutiny are:

- Local data at rest — the Room database, stored photos, and their file permissions.
- The export path, including KML generation and the Storage Access Framework handling.
- Location handling, particularly background tracking and the foreground service.
- The browser extension prototype in `extension/`.

## A note on location data

Find coordinates are the most sensitive data this app holds — they can identify archaeologically significant sites and expose them to looting. Any issue that could cause coordinates to leak off-device, or to be embedded somewhere unexpected, is treated as a security issue rather than a plain bug.

Please do not include real find coordinates in any report; synthetic coordinates that reproduce the problem are always sufficient.
