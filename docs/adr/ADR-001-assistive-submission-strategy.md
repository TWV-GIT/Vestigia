# ADR-001 — Assisted submission strategy (no API)

## Status
Accepted

## Context
The submission platform requires user authentication with eID/itsme and does not provide a public API for automated submissions.

## Decision
Adopt an assisted submission strategy:
- Android app captures and structures find data
- Browser extension prefills form fields when user is authenticated
- User remains in control and performs final submission action

## Consequences
### Positive
- Compatible with strong-auth login constraints
- Lower legal/compliance risk than full automation
- Better resilience through human confirmation

### Negative
- Not fully automatic end-to-end
- Needs maintenance when form UI changes
