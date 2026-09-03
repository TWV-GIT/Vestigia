# Metal Finds Browser Extension (MVP)

## Purpose
Assist users in pre-filling the loket form with data captured in the Android app.

## Current Status

The extension is a Manifest V3 prototype. The manifest and host permission exist, and the content script currently injects a small badge on the target loket page. It does not yet import payloads or fill form fields.

## Principles
- No login bypass
- No automatic final submit
- No credential storage
- User confirmation before field injection

## Local Development

1. Open Chromium or Chrome.
2. Go to `chrome://extensions`.
3. Enable Developer mode.
4. Choose **Load unpacked** and select the `extension/` folder.
5. Visit `https://loket.onroerenderfgoed.be/archeologie/metaaldetectievondstmeldingen`.

## Missing Before MVP Use

1. Payload import parser with schema/version checks.
2. Field mapping for the current loket form.
3. Robust fallback selectors and change-detection notes for loket markup changes.
4. Confirmation UI before any field injection.
5. Tests or documented manual checks for selector behavior.
6. Clear handoff between Android export payloads and the extension import flow.
