# Cinethos Android Bridge Contract

Status: **v1 — typed snapshot, previewed backup import and file-save bridge**  
Target branch: `android-v2`

## Boundary rules
- React remains the UI; browser/PWA persistence is unchanged.
- Only the registered Capacitor plugin `CinethosNative` crosses into Kotlin.
- JavaScript never receives Room entities, DAO objects, credentials, or exception internals.
- Every method returns the same versioned response envelope.
- Every request carries a caller-generated `requestId`; native code echoes it.
- Version mismatch, malformed payload, or request-ID mismatch is a hard contract error.
- Native application errors are typed failures, not ambiguous success-shaped objects.
- Room writes are permitted only through the typed backup import method after a successful preview and explicit user confirmation. The import service validates the complete document, applies it transactionally, verifies exact full-replacement equality, and verifies rollback. No dual writes or browser-data deletion are performed.

## Envelope
Success: `{ contractVersion: 1, requestId, ok: true, data }`  
Failure: `{ contractVersion: 1, requestId, ok: false, error: { code, message, retryable } }`

Messages must not contain secrets, SQL, stack traces, or raw provider responses.

## v1 methods
### `getCapabilities({ requestId })`
Returns `bridgeVersion`, `platform`, `databaseReady`, `databaseSchemaVersion`, `tmdbConfigured`, and `features`.
Feature identifiers: `local.room`, `local.snapshot.export`, `local.backup.inspect`, `local.backup.import`, `tmdb.catalog`. Recommendation parity is intentionally not advertised.

### `exportDocument({ requestId })`

### Empty Room export semantics

There are two intentionally different export contracts:

- The native bridge `exportDocument()` is a read-only Room state snapshot used for inspection and source/target comparison. If every backup-owned table is empty, it returns a marked empty state snapshot (`snapshotKind: room-state-snapshot`, `importable: false`) and does not create a profile. If profile-dependent rows or global backup data exist without a profile, it fails instead of returning a partial document.
- `JsonBackupService.exportTo()` creates a normal portable v4 backup. The v4 codec requires at least one profile, so an empty Room database returns `INVALID_DOCUMENT` with “Dışa aktarılacak profil yok.” and writes no file.

Both paths read the Room data they export under a single transaction. The empty bridge snapshot is deliberately not a portable import document.


Returns `bridgeVersion`, canonical web-compatible `json`, `profileCount`, and `itemCount`.
Failures: `NATIVE_SERVICES_UNAVAILABLE`, `NO_PROFILES`, `SNAPSHOT_EXPORT_FAILED`.

### `inspectBackupDocument({ requestId, content, fileName, mode })`
Accepts an in-memory JSON document and `MERGE` or `REPLACE_ALL` mode. It returns the validated v4 version, active profile, profile/item/favorite/tombstone/CinemaKunye counts, current Room counts, change counts, and conflict details. It does not write to Room.
Failures: `INVALID_BACKUP_REQUEST`, `BACKUP_TOO_LARGE`, `BACKUP_INSPECT_FAILED`.

### `importBackupDocument({ requestId, content, fileName, mode, confirmed })`
Requires `confirmed: true`; the UI must only send this after displaying the preview and obtaining explicit user confirmation. The service re-reads and validates the exact in-memory document, applies the import in a Room transaction, verifies all backup-owned tables and metadata for full v4 `REPLACE_ALL`, and restores the previous snapshot if post-apply verification fails. It then synchronizes the active profile with Room metadata and SharedPreferences.
Failures: `CONFIRMATION_REQUIRED`, `INVALID_BACKUP_REQUEST`, `BACKUP_TOO_LARGE`, `BACKUP_IMPORT_FAILED`.

## Compatibility
- Adding optional fields is backward-compatible.
- Removing/renaming fields, changing semantics, or changing envelope rules requires a new contract version.
- Clients reject unknown versions; they must not guess.
- Write methods require dedicated DTOs, strict validation, explicit confirmation, idempotency semantics, transaction rollback, and migration safety tests.
- Capabilities describe availability, not feature parity or quality.

## Verification
TypeScript tests cover envelope parsing, version checks, request correlation, and typed errors. Kotlin unit tests verify envelope serialization, backup preview, exact full-replacement verification, idempotence, and rollback.

## Native file save

- `saveTextFile` accepts a validated filename, JSON MIME type, and UTF-8 text content.
- Android 10+ writes to the public Downloads collection under `Downloads/Cinethos` using MediaStore; older Android versions use the app-specific Downloads directory.
- The response includes the saved URI/path and byte length. Failures return a typed `FILE_SAVE_FAILED` error.
- This method is used for explicit legacy-browser snapshot export. It does not import, modify, or delete browser or Room data.


## Native TMDB requests

`fetchTmdb` routes bundled Android WebView catalog reads through the native TMDB client. The path and scalar query parameters are validated; credentials are supplied only by native build configuration and are never accepted from JavaScript. Successful raw JSON responses are marked `source: live`.

## Stage 3 opaque persistence records (contract v1 additive methods)

The v1 envelope remains unchanged. The following additive methods use a typed schemaVersion: 1 payload and preserve the original JSON payload without normalization:

- readStage3Records({ requestId, group, scopeId })
- writeStage3Records({ requestId, group, scopeId, recordsJson })
- deleteStage3Records({ requestId, group, scopeId, recordKey })

recordsJson is a JSON array of { key: string, payloadJson: string }. Writes are true upserts: only the supplied records are written, and other records in the same (group, scopeId) stay intact. All records, the optional profile changes and the idempotency row commit in one Room transaction. deleteStage3Records removes only the named record; other records in the scope stay intact, also in one transaction. Replaying the same request id, operation and payload returns the stored response without writing again. Reusing an idempotency key for a different operation or a different payload returns IDEMPOTENCY_CONFLICT. The React adapter applies a 12-second timeout and never falls back to Browser Storage on Android errors.

Supported groups: preferences, favoriteActors, tombstones, cinemaKunye, uiPreferences, offlineQueue, surfacedHistory, skipLog, discoveryHistory, tasteMap, candidatePoolUserData, stockUserData, seriesIndexUserData, and appSettings.

Profile-scoped groups require an existing profile id. A profile-scoped read for an existing profile id fails with PROFILE_NOT_FOUND when the matching Room `profiles` row is missing, even if group rows exist; callers that repair a missing row must request `includeMissingProfile: true` to inspect existing group rows without overwriting them. Legacy WebView recovery only fills a group when Room has no Stage 3 row for that group at all; an existing row with an empty payload ([], {}, or empty preferences) is authoritative and is never overwritten from legacy data. cinemaKunye, offlineQueue, surfacedHistory, and appSettings are global-only. Flexible groups (uiPreferences, candidate/stock/series user data) accept either a global scope or an existing profile scope. Surfaced History therefore retains its existing global scope.

These APIs provide Room storage and lossless payload transport. They do not read or import the five protected IndexedDB stores, do not run a migration, and do not authorize Browser Storage cleanup. A migration preview and explicit user-confirmed import remain separate operations.
