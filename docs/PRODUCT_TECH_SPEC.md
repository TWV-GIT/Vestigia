# Metal Finds — Product & Technical Spec (Jobs)

## 1. Goal
Build an Android app for metal detector users to register finds in the field via photo-first capture, including GPS/time metadata, tagging, and assisted publication to the Vlaamse meldingsomgeving.

## 2. Constraints
- No official public API for submission platform.
- User authentication at platform requires eID/itsme.
- App must not bypass identity/authentication requirements.
- Privacy/security by design (GDPR-aware).

## 3. MVP Scope (v1)
- Capture find with one main photo (+ optional extra photos)
- Auto-capture GPS (WGS84), timestamp, and device accuracy
- Add tags + notes
- Draw and validate find zone polygon (max 1 ha)
- Local offline-first storage
- Queue finds by status: draft / ready / submitted
- Export/prefill payload for assisted publication
- Browser extension MVP for form prefill support (manual final submit)

## 4. Out of Scope (v1)
- Fully autonomous background submission without user interaction
- Credential storage for eID/itsme flows
- Multi-user cloud sync (single user first)

## 5. Core Data Model
- Find
  - id (UUID)
  - createdAt, updatedAt
  - photoUris[]
  - latitude, longitude, gpsAccuracyMeters
  - foundAt (datetime)
  - tags[]
  - notes
  - zonePolygonWgs84[] (lat/lng points)
  - status (draft|ready|submitted|error)
  - submissionReference (nullable)
  - exportPayloadVersion

## 6. Architecture
- Android app: Kotlin + Jetpack Compose
- Storage: Room DB
- Geolocation: FusedLocationProvider
- Media: CameraX
- Maps/zone overview: OSM tiles via osmdroid (Mapnik), no Google API key
- Export layer: JSON payload for extension prefill
- Extension: reads payload and assists form filling in loket UI

## 7. Security & Privacy
- No storage of eID/itsme credentials
- Encrypt sensitive local data at rest where possible
- Explicit consent before publish-assist action
- Audit trail for submission attempts and outcomes

## 8. Definition of Done (MVP)
- App captures and stores complete find records offline
- Zone validation prevents >1ha polygon submission
- Assisted publish payload generated for each ready find
- Extension can prefill key form fields from payload
- QA checklist passed (functional + privacy + reliability)
