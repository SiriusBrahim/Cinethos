# Cinethos Android Bridge Contract

Status: **v1 — read-only foundation**  
Target branch: `android-v2`

## Boundary rules
- React remains the UI; browser/PWA persistence is unchanged.
- Only the registered Capacitor plugin `CinethosNative` crosses into Kotlin.
- JavaScript never receives Room entities, DAO objects, credentials, or exception internals.
- Every method returns the same versioned response envelope.
- Every request carries a caller-generated `requestId`; native code echoes it.
- Version mismatch, malformed payload, or request-ID mismatch is a hard contract error.
- Native application errors are typed failures, not ambiguous success-shaped objects.
- v1 is read-only: no migration, Room writes, dual writes, or browser-data deletion.

## Envelope
Success: `{ contractVersion: 1, requestId, ok: true, data }`  
Failure: `{ contractVersion: 1, requestId, ok: false, error: { code, message, retryable } }`

Messages must not contain secrets, SQL, stack traces, or raw provider responses.

## v1 methods
### `getCapabilities({ requestId })`
Returns `bridgeVersion`, `platform`, `databaseReady`, `databaseSchemaVersion`, `tmdbConfigured`, and `features`.
Feature identifiers: `local.room`, `local.snapshot.export`, `tmdb.catalog`. Recommendation parity is intentionally not advertised.

### `exportDocument({ requestId })`
Returns `bridgeVersion`, canonical web-compatible `json`, `profileCount`, and `itemCount`.
Failures: `NATIVE_SERVICES_UNAVAILABLE`, `NO_PROFILES`, `SNAPSHOT_EXPORT_FAILED`.

## Compatibility
- Adding optional fields is backward-compatible.
- Removing/renaming fields, changing semantics, or changing envelope rules requires a new contract version.
- Clients reject unknown versions; they must not guess.
- Future write methods require dedicated DTOs, validation, idempotency semantics, and migration safety tests.
- Capabilities describe availability, not feature parity or quality.

## Verification
TypeScript tests cover envelope parsing, version checks, request correlation, and typed errors. Kotlin unit tests verify envelope serialization. v1 remains read-only.

## Native file save

- `saveTextFile` accepts a validated filename, JSON MIME type, and UTF-8 text content.
- Android 10+ writes to the public Downloads collection under `Downloads/Cinethos` using MediaStore; older Android versions use the app-specific Downloads directory.
- The response includes the saved URI/path and byte length. Failures return a typed `FILE_SAVE_FAILED` error.
- This method is used for explicit legacy-browser snapshot export. It does not import, modify, or delete browser or Room data.
