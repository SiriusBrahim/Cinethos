# Legacy browser storage migration — Stage 2

## Safety boundary

The first Stage 2 implementation is intentionally read-only. It does not:
- write to or delete from localStorage;
- create, upgrade, clear, or delete IndexedDB databases;
- write to Room;
- change application persistence routing.

Implementation: `src/services/legacy-browser-snapshot.ts` (capture) and `src/services/legacy-browser-comparison.ts` (read-only inventory/comparison).

## Snapshot contract

`captureLegacyBrowserSnapshot()` captures:
- every accessible localStorage key/value pair;
- every existing IndexedDB database returned by `indexedDB.databases()`;
- every object store in each database, including its keys and values;
- per-store, per-database, and total entry counts.

The snapshot is sorted by storage key/database/store for repeatable inspection. It has a format version and capture timestamp. A 24 MiB serialized-size ceiling is enforced; oversize snapshots fail rather than returning partial data.

IndexedDB databases are opened only after enumeration. If a database changes between enumeration and open, an implicit create/upgrade is aborted. All reads use readonly transactions. Every database connection is closed after capture.

### Serialization safety

IndexedDB uses structured cloning, not JSON serialization. A plain `JSON.stringify` pass can silently corrupt values such as `Date`, `Map`, `Set`, `Blob`, `ArrayBuffer`, typed arrays, `undefined`, non-finite numbers, or cyclic structures.

Until a versioned tagged serializer/deserializer is implemented, the snapshot deliberately accepts only finite JSON primitives, dense arrays, and plain objects. Unsupported values, symbol keys, accessors, sparse arrays, cycles, and non-plain object instances cause an `UNSERIALIZABLE_VALUE` failure. No partial snapshot is returned. This is a fail-closed boundary, not a claim that these structured-clone types do not exist in the user's data.

`createLegacyBrowserSnapshotExport()` revalidates the snapshot's format, record counts, key/value types, and JSON-safety, then creates a standalone JSON `Blob` with a deterministic filename and byte length. It rejects inconsistent counts and oversized output. `ProfileBackupTab` now exposes an explicit **Tarayıcı Verisi Snapshot İndir** action. The action captures the full read-only snapshot, validates it, starts a browser download, and reports captured counts. It does not write to browser storage or Room, and does not migrate or delete data. The user must save the downloaded file outside the source browser storage; the saved copy still needs to be supplied/verified before any migration can begin.

## Current source-of-truth map

The user profile model currently reads profile definitions from `cinetrack.profiles.v1`, active profile from `cinetrack.activeProfile.v1`, and per-profile values from localStorage keys:
- `cinetrack.profile.<profileId>.watchlist.v1`
- `cinetrack.profile.<profileId>.preferences.v1`
- `cinetrack_fav_actors_<profileId>`
- `cinetrack_deleted_keys_<profileId>`

The global `ct:cinema-kunye` document is a separate user-owned dataset and must be compared independently from profile lists. The read-only comparison now reports its source/Room keys and payload conflicts, and also reports the active-profile mapping separately. The observed source snapshot contained 455 CinemaKunye entries; this count is not proof of a completed Room transfer.

Legacy profile IDs may differ from normalized IDs. Migration must preserve the original key and ID mapping until equivalence is proven. `inspectLegacyBrowserSnapshot()` inventories raw IDs, known per-profile keys, counts, malformed records, duplicate media keys, unclassified localStorage keys, and IndexedDB store counts. It does not normalize or merge IDs.

IndexedDB depots such as `ct_profile` and `ct_user_lists` may be mirrors/fallbacks rather than the authoritative profile model. They must be inventoried and compared, not blindly merged. Derived caches, catalog stock, surfaced history, series index, and offline queue must be classified separately from user-owned profile records.

### IndexedDB classification and migration decisions

The inventory now classifies every enumerated database and object store by its exact database/store identity. The current codebase's known stores use the following policy:

| Database / store | Classification | Decision |
|---|---|---|
| `cinetrack-user-lists-db/ct_user_lists` | User-data mirror | Verify against localStorage; never import twice |
| `cinetrack-profile-db/ct_profile` | User-data mirror | Verify against localStorage; never import twice |
| `cinetrack-offline-queue-db/cinetrack_offline_queue_store` | Offline/sync queue | Preserve separately; any records block migration |
| `cinetrack-discovery-history-db/ct_discovery_history` | Unmapped user state | Preserve separately; any records block migration |
| `cinetrack-surfaced-db/ct_surfaced` | Unmapped user state | Preserve separately; any records block migration |
| `cinetrack-skip-log-db/ct_skip_log` | Unmapped user state | Preserve separately; any records block migration |
| `cinetrack-ui-prefs-db/ct_ui_prefs` | Unmapped user state | Preserve separately; any records block migration |
| `cinetrack-stock-db/ct_stock` | Rebuildable catalog cache | Do not import |
| `cinetrack-candidate-pool-db/ct_candidate_pool` | Rebuildable recommendation cache | Do not import |
| `cinetrack-series-index-db/ct_series_index` | Derived index | Do not import |
| `cinetrack-actor-credits-db/ct_actor_credits` | Rebuildable lookup cache | Do not import |
| `cinetrack-encodings-db/ct_encodings` | Derived cache | Do not import |
| `cinetrack-relationship-cache/graphs, features, edges` | Derived relationship cache | Do not import |
| `cinetrack-poster-lru-db/ct_poster_lru` | System cache metadata | Do not import |
| `cinetrack-sw-poster-meta/poster_lru` | System cache metadata | Do not import |
| `workbox-expiration/cache-entries` | Service-worker cache metadata | Do not import |

Unknown stores and databases with no enumerated object stores block migration, even when empty. Non-empty offline queues, discovery/surfaced history, skip logs, or UI preference stores also block migration until a preservation destination is defined. This classification is based on repository storage implementations; it does not assert that every known store exists on every device.

New snapshots retain the complete IndexedDB database-name list, including databases with no object stores. Older snapshots that lack this list remain exportable for inspection, but are not migration-ready because empty databases cannot be classified.

### Empty Room export semantics

There are two intentionally different export contracts:

- The native bridge `exportDocument()` is a read-only Room state snapshot used for inspection and source/target comparison. If every backup-owned table is empty, it returns a marked empty state snapshot (`snapshotKind: room-state-snapshot`, `importable: false`) and does not create a profile. If profile-dependent rows or global backup data exist without a profile, it fails instead of returning a partial document.
- `JsonBackupService.exportTo()` creates a normal portable v4 backup. The v4 codec requires at least one profile, so an empty Room database returns `INVALID_DOCUMENT` with “Dışa aktarılacak profil yok.” and writes no file.

Both paths read the Room data they export under a single transaction. The empty bridge snapshot is deliberately not a portable import document.

## Read-only Room comparison

`compareLegacySnapshotToRoomDocument()` accepts only a full v4 Room backup document. It compares each exact raw profile ID against the matching Room profile and reports missing keys, extra keys, payload conflicts, and preference equality separately for saved items, favorite actors, and tombstones. It also compares the active-profile ID and global CinemaKunye entries independently. A raw ID that only resembles a Room ID after case/whitespace normalization is reported as `unresolved-id-mapping`; the tool never guesses that they are equivalent. Malformed source data is surfaced as an inventory issue. The report always sets `migrationReady: false`: equality in this preliminary comparison is not authorization to import or delete browser data.

Tests cover exact matches, missing/extra/conflicting records, unresolved IDs, duplicate source keys, rejection of legacy v1-v3 documents as an incomplete comparison baseline, JSON-safe snapshot export, and rejection of inconsistent export counts.

## Observed snapshot baseline — 2026-12-09

The supplied read-only snapshots establish the following baseline (counts only; no user payload is committed):

| Dataset | Browser source | Room export |
|---|---:|---:|
| Profile definitions | 2 | 1 |
| Main profile saved items | 900 | 0 |
| Saved-item statuses | 445 watchlist / 453 completed / 2 watching | 0 |
| Main profile disliked preferences | 19 | 0 |
| Favorite actors | 0 | 0 |
| Tombstones | 0 | 0 |
| Global CinemaKunye entries | 455 | 0 |

The browser active profile is `PROFILE-DEFAULT`; the Room snapshot contains a separately generated empty profile ID. This is consistent with the native `ensureDefaultProfile()` path creating a new Room profile before any legacy import. It is not evidence that browser data was deleted.

The browser `ct_user_lists` main-profile mirror was verified against all 900 localStorage media keys and statuses with no missing IDs or status mismatches. The `ct_profile` preference mirror also matched the localStorage preferences. These IndexedDB records are mirrors for this baseline and must not be imported as a second copy. The 455 `ct:cinema-kunye` entries are a separate global dataset and are currently absent from Room.

No migration has been executed. The read-only document builder is now implemented in `src/services/legacy-browser-migration.ts` as `buildLegacyBrowserMigrationDocument()`. It constructs a v4 document from authoritative localStorage keys, preserves exact profile IDs and the active profile, includes global CinemaKunye, and rejects malformed/duplicate records, non-default unmapped UI preferences, and unknown localStorage keys.

The builder treats IndexedDB `ct_user_lists` and `ct_profile` as consistency mirrors only. It verifies list keys/statuses and preference equality without importing those records twice. The `ct_profile` theme is preserved in the Room profile preference JSON; its derived taste DNA is deliberately not imported because it can be recomputed from the migrated history. A non-default `cinetrack_hide_listed_items` setting is a hard stop until its native UI-preference destination is defined.

`JsonBackupService` now verifies a full v4 `REPLACE_ALL` import against exact Room contents across profiles, saved items, favorite actors, tombstones, CinemaKunye and metadata/active-profile ID. Rollback verification uses the same exact comparison, rather than checking only profile and item counts. A Robolectric test covers a multi-profile full replacement, all backup-owned tables, and repeating the same replacement idempotently. A synthetic browser fixture covers two profiles and the observed 900-item / 19-preference / 455-CinemaKunye shape.

The builder is now exposed through the versioned Capacitor bridge. The Android backup panel captures a fresh browser snapshot, builds the v4 document, asks Room for a preview, and requires a separate explicit confirmation before `REPLACE_ALL`. It fingerprints the Room snapshot around preview generation and re-captures both browser source and Room target immediately before import; if either changed after preview, the pending confirmation is invalidated. After import, the UI exports Room again and compares profile IDs, active profile, item/favorite/tombstone payloads, preferences, theme and CinemaKunye entries. The import bridge uses the exact transactional verification described above. No migration has been executed by development automation; Stage 2 remains open until the user runs this flow in the app and the post-import comparison passes. Browser data must remain untouched. The app's live screens continue reading browser storage until Stage 3 routes persistence to Room.

## Next acceptance gates

1. Run the new snapshot download action on the source device and verify that the complete JSON file was actually saved outside the source browser storage.
2. Parse and normalize the snapshot without mutating it.
3. Produce deterministic source key sets and per-profile counts for profiles, saved items, favorite actors, preferences, and tombstones.
4. Compare those sets and payload digests with Room export; report missing, extra, and conflicting keys.
5. Add an idempotent, transactional import path that refuses unresolved conflicts.
6. Re-run comparison after import and prove equality.
7. Test rollback and interrupted/repeated import behavior.
8. Only after explicit verification may a later stage consider changing browser reads/writes. Browser data deletion is not part of this stage.

A snapshot that cannot enumerate IndexedDB, contains unsupported structured-clone values, or exceeds the size limit is incomplete and must not be treated as migration-ready.

## Second review — protected IndexedDB user-state contracts

The following schemas were checked against their production read/write implementations, not inferred from store names:

| Database / object store | Observed key contract | Stored payload contract | User meaning |
|---|---|---|---|
| `cinetrack-discovery-history-db/ct_discovery_history` | `cinetrack_taste_map_<profileId>` | `PersistentTasteMapData`: profileId/signatures, updatedAt, active and archived `TasteMapEntry` maps, lastRecommendedKeys, lastBatchTimestamp, optional profile snapshot/summary/engine metadata | Profile-specific recommendation/taste learning and impression history; not disposable cache |
| `cinetrack-offline-queue-db/cinetrack_offline_queue_store` | `latest_offline_snapshot` | `QueuedSyncSnapshot`: queuedAt, baseRevision, complete DataDocument payload, optional profileRef, attempts, lastAttemptAt | Pending offline synchronization work; may contain user library changes not yet sent |
| `cinetrack-surfaced-db/ct_surfaced` | `surfaced_entries`, legacy `surfaced_keys` | `SurfacedEntry[]` with key/surfacedAt; legacy string-key array | FIFO recommendation exposure history and recycle cooldown |
| `cinetrack-skip-log-db/ct_skip_log` | `skip:<profileId>` | `SkipLogEntry[]` with key, skippedAt, count | Explicit per-profile skip feedback and seven-day cooldown |
| `cinetrack-ui-prefs-db/ct_ui_prefs` | `ui_prefs:<profileId>` | `UiPrefsRecord`: profileId, selectedType, selectedSort, selectedGenre, hideListedItems, forYouSubTab, updatedAt | Per-profile interface and recommendation-view choices |

### Preservation sidecar

`src/services/legacy-browser-preservation.ts` adds a separate versioned archive contract for those five stores. It preserves each enumerated key and payload verbatim, records database/store presence and record counts, and adds a deterministic corruption checksum. The checksum is not a security signature; restore also compares the complete key/payload set.

Restore is deliberately conservative:
- It never creates a missing database or object store.
- It writes only into an already-existing empty object store.
- An exact existing match is treated as an idempotent restore.
- A non-empty conflicting target fails closed without overwriting it.
- Each database restore is transactional independently; if a later database fails, retrying is safe because earlier stores are exact-match idempotent.
- The archive also preserves localStorage fallback values for `cinetrack_taste_map_<profileId>`, `cinetrack_offline_sync_queue_v1`, and `cinetrack_hide_listed_items`. localStorage conflicts are preflighted before any localStorage archive value is written. The archive can be downloaded from the backup panel through **Korunan Kullanıcı Verisi Arşivi İndir**; the full browser snapshot remains a separate export. The archive does not write to Room and is not a migration destination.

Tests in `tests/legacy-browser-preservation.test.mjs` verify exact keys and payloads for all five stores, localStorage fallback round-trip, counts, successful restore, idempotent repeat restore, and rejection of a conflicting non-empty target.

**Important: this archive does not remove the migration blockers.** The five stores remain `preserve-separately` and any non-empty protected store continues to block import until a native destination or a separately approved archival workflow is accepted. In particular, the observed `ct_discovery_history` record must not be skipped, cleared, or reclassified as a cache.

### Snapshot consistency refinement

`readDatabase()` now opens one readonly transaction spanning every object store in that database. All key/value requests are issued before awaiting; the returned store snapshots are emitted only after every request and the transaction complete successfully. Request failure, transaction error, or abort rejects the entire database read.

Because localStorage and separate IndexedDB databases have no shared browser transaction, capture performs a second complete pass over localStorage, the database-name inventory, and every database's stores. A difference rejects the snapshot with `SOURCE_CHANGED`; it is never returned as a valid partial snapshot. This detects ordinary concurrent changes, but no browser API can provide a single global atomic snapshot or detect an adversarial write-and-restore (ABA) that leaves byte-identical state at both verification passes. That residual limitation is explicit and is why device validation remains mandatory.

Tests in `tests/legacy-browser-snapshot.test.mjs` assert one multi-store readonly transaction per pass and run a controlled concurrent writer against paired stores; a returned snapshot must contain one generation only, otherwise capture must fail closed.

### Shared migration acceptance contract

`validateLegacyMigrationTarget()` is now the common acceptance function for the proposed migration document, the import preflight, and the post-import Room snapshot. It combines exact source/target equality (profile metadata, active profile, item keys/status/payloads, favorite actors, preferences/theme, tombstones and CinemaKunye) with inventory blockers (unknown/unclassified state and every non-empty protected store). The UI no longer reconstructs a second set of post-import equality predicates. A mismatch or blocker cannot produce a successful migration message.

The preview remains read-only. A preview that cannot pass the proposed-document contract is rejected before confirmation; no Browser Storage or Room write is performed by preview generation. After an approved import, the UI captures Browser Storage again and the shared validator compares its data inventory against the pre-import capture (ignoring capture timestamps), so source changes during import cannot be reported as success.
