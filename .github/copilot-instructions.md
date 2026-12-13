# Vestigia review instructions

- Prioritize correctness, data loss, and privacy over formatting. Give a concrete failing scenario and point to the changed code. Skip speculative findings.
- Treat exact find locations, photo metadata, tracks, backup archives, and credentials as sensitive. Check what leaves the device and whether any change unexpectedly exposes or deletes data.
- Check existing installs and backups when storage changes. Flag missing migrations or risky recovery behavior. For maps, location, or photo permissions, distinguish checks that passed from checks that require a device.
- Keep Android buildable on Windows and CI. Code in `shared/` must compile without Android or iOS-specific APIs, and rules there should have common tests. See `docs/ARCHITECTURE.md`.
- Never treat a green build or an AI review as proof of behavior that wasn't tested. Report actionable findings; avoid suggesting extra architecture for a small change.
