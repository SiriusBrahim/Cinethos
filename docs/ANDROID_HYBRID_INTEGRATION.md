# Cinethos Hybrid Android Integration

Target branch: `android-v2`

## Goal and non-negotiable constraint

Keep the existing Cinethos React/TypeScript interface visually and behaviorally unchanged in the first integration phase. Replace or delegate background services incrementally to the stronger native Kotlin implementation. Do not rewrite screens in Compose during this work.

## Repository reality

- `android_v1/` is the legacy Capacitor Android host. Its `MainActivity.java` is only a `BridgeActivity`; it does not contain the product UI.
- The actual interface rendered by that host is the repository-root Vite/React application (`src/App.tsx`, `src/components/**`, `style.css`, and related modules). The web assets are built into `dist/` and packaged by Capacitor.
- `android/` is a separate native Kotlin/Jetpack Compose application. Its screens are a second UI implementation; its data/network/domain packages are the reusable native backend candidate.
- Therefore the intended result is a hybrid Android host: existing React UI in a Capacitor WebView, with a typed Capacitor bridge to Kotlin services backed by Room. Compose screens are not the first-stage UI.

## Comparative assessment

| Capability | Existing React app / Capacitor v1 | Native Kotlin app | First-stage decision |
|---|---|---|---|
| User interface | Full, mature Cinethos experience with existing navigation, cards, taste views, profile flows and styling | Separate Compose screens with a narrower presentation surface | Keep React UI; do not port or restyle screens |
| Local persistence | localStorage + multiple IndexedDB stores; mature browser fallback and persistence scheduling | Room database, DAO, repository, profile state and explicit schema migration | Room is the preferred Android source of truth after a compatibility adapter and migration tests exist |
| Data contract | Rich web `DataDocument`, profile/list/preferences/favorite actor/tombstone data | Room entities retain raw item JSON and have tested web-backup import/export compatibility | Preserve the web JSON contract at the bridge boundary; never silently drop unknown fields |
| Backup/restore | Web JSON/CSV/XLSX flows and server backup/sync | `JsonBackupService`, `CinethosBackupCodec`, transactional Room apply/rollback and SAF gateway | Prefer native JSON backup core on Android; keep the current UI's preview/confirmation flow |
| TMDB | Existing API service uses local/server API origin, cache headers, timeout/shape validation and broad endpoints | `TmdbApi` + `TmdbCatalogRepository` provide typed errors, offline cache and catalog mapping | Native TMDB service is a strong Android candidate, but endpoint/response parity must be mapped before switching calls |
| Recommendations | Rich web engine, candidate pools, taste metrics, actor/genre/semantic/relationship features and stock replenishment | Native `RecommendationEngineV3` ports weighted scoring, but its own header documents `lovedSim` as neutral pending feature-vector migration | Keep web recommendation engine authoritative initially; do not claim native recommendation parity |
| Series/universe and relationship graph | Extensive web modules and data indexes | No equivalent full native feature set found in the inspected package tree | Keep web domain logic until a deliberate port and parity suite exist |
| Cloud sync | Existing Supabase/server sync, merge/conflict and offline queue flows | Native local-first repository; no equivalent full cloud sync implementation identified in the inspected native package | Keep existing sync until an explicit native sync port is proven |
| Reliability tests | Existing TS unit/e2e/lint/build suites | Native Room, backup, repository, mapper, resilience and UI contract tests; real web-backup fixture tests | Run both suites; add bridge contract tests before routing production calls through it |

## Native code candidates

Prefer these existing implementations rather than rewriting them:

- `CinethosDatabase` and `CinethosDao`: Room schema v2, explicit v1→v2 migration, no destructive fallback.
- `CinethosLocalRepository`: profile/list/status/rating/special-preference operations, duplicate handling and tombstone-aware writes.
- `TmdbApi` and `TmdbCatalogRepository`: typed network errors, timeouts, rate-limit handling and seven-day cache.
- `JsonBackupService` and `CinethosBackupCodec`: canonical JSON backup codec, bounded input, transactional import/rollback, merge/replace semantics.
- `RecommendationEngineV3`: useful native port, but incomplete relative to the web engine; retain as experimental until parity gaps close.

## Integration architecture

1. **Hybrid host** — run the root Vite build inside the Android Capacitor WebView. Keep the app ID/package identity and existing React entry points.
2. **Native application lifecycle** — initialise the existing `CinethosApplication` and one Room database instance; the Capacitor activity must not create a second database.
3. **Typed bridge** — add a small Capacitor plugin (versioned contract) for native platform capability, local profile/library operations, TMDB operations and backup operations. Do not expose DAO/entity internals directly to JavaScript.
4. **Compatibility adapter** — add a TypeScript service that implements the current web-facing contracts and maps bridge DTOs to existing `Profile`, `SavedItem`, `DataDocument` and TMDB types. Existing components should not know whether data came from Room or browser storage.
5. **Data migration** — on first Android launch, detect existing browser profile data, create a canonical JSON snapshot, import it into Room with the already-tested codec, verify counts/IDs/preferences/favorites/tombstones, then mark migration complete. Never overwrite the only copy before verification.
6. **Incremental cutover** — first route local profile/library reads and writes through Room; next backup; then TMDB/catalog. Keep IndexedDB for auxiliary caches that have no native equivalent. Cloud sync and advanced recommendation/series/relationship modules remain on their current web implementations until parity is demonstrated.
7. **Verification** — run native unit/Robolectric tests, web lint/unit/build tests, bridge contract tests, APK build, and manual Android device checks. Compare exported JSON before/after migration for semantic equality.

## Data safety and UI invariants

- Do not delete `android_v1/`; it remains a rollback/reference copy.
- Do not change React components, CSS, navigation, copy, layout, or visual tokens in the initial integration.
- Do not dual-write the same canonical user data to Room and IndexedDB after Room cutover; define one source of truth per data category.
- Preserve profile IDs, item IDs, custom items, ratings, watch progress, independent hidden/disliked preferences, favorite actors, cinema metadata, and tombstones.
- MERGE and REPLACE_ALL must retain their tested meanings. REPLACE_ALL must require explicit user confirmation.
- Unknown fields in raw item payloads must survive round-trip backup/import.
- Keep secrets out of source, JS bundles, BuildConfig exposed to WebView, and logs. Native TMDB credentials must remain in the Android process and be invoked through the bridge.

## Initial implementation sequence

- [x] Inspect branch layout and compare old Capacitor host, root web UI and native Kotlin implementation.
- [x] Identify native/web parity gaps and choose the React UI + native service bridge architecture.
- [x] Add Capacitor host support to the current `android/` project without deleting Compose/backend sources.
- [x] Add a versioned native bridge plugin and capability/health contract (read-only first increment).
- [x] Add typed TypeScript bridge adapter; bridge contract tests remain pending.
- [ ] Implement verified browser-data → Room migration.
- [ ] Cut over local profiles/library, backup, and TMDB in separate tested increments.
- [ ] Build APK and verify UI parity on a physical Android device.

## Current status

The hybrid host and read-only bridge foundation are now present on `android-v2`. The APK workflow has successfully completed the web build and Capacitor sync; the Gradle/APK build is still being validated. The React component and CSS files have not been changed. The native bridge currently exposes capability information and a canonical read-only v4 data snapshot; production writes and browser-to-Room migration are not yet enabled.
