# Cinethos Android V2 — Architecture and delivery status

Date: 2026-12-29
Branch: `feature/android-v2-stage6-cloud-sync`
Base: `android-v2`

This document records the verified state of the integrated Android V2 work
package. It separates what is implemented and tested from what remains open.
No real Supabase project or real device test was performed in the work VM.

## 1. Current architecture

- **Host:** `MainActivity` still extends Capacitor `BridgeActivity`. The product
  APK currently hosts the React/WebView interface plus native Capacitor bridge.
  This is a hybrid host, not the final fully-native Compose product shell.
- **Native data layer:** Room `CinethosDatabase` v3 with explicit
  `MIGRATION_1_2` and `MIGRATION_2_3`; no destructive migration fallback.
  `Stage3RecordEntity` and `Stage3IdempotencyEntity` store opaque Stage 3
  groups and idempotency fingerprints. Missing-row recovery, authoritative
  empty groups, backup atomicity and legacy read-only recovery are protected
  by existing tests.
- **Native domain/repository/UI:** Kotlin repository and Compose screens for
  Home, Discover, Library, Search, Detail, Profile, Backup and Settings exist
  and are covered by Robolectric/Compose tests. They are not yet the APK host;
  the migration to native product UI remains an open roadmap item.
- **Native cloud:** N-06 adds Kotlin GoTrue/PostgREST gateway, Keystore session
  store, deterministic record mapper, conflict-safe planner, per-account sync
  state/outbox, atomic Room pull transaction, WorkManager scheduling and a
  native Compose cloud account screen. Details: `docs/ANDROID_N06_CLOUD_FOUNDATION.md`.
- **Supabase:** `supabase/schema.sql`, migration `202612290001` and migration
  `202612290002_cloud_records_push_rpc.sql` define composite `(user_id, id)` key,
  forced RLS, ownership policies, constraints, account export/delete RPCs and
  the optimistic-concurrency `push_cloud_records` RPC (`FOR UPDATE`, expected
  revision check, `auth.uid()`, authenticated-only execute).
- **Cloud clients:** Both React/TS and native clients use `push_cloud_records`;
  stale writes return the current server row as a conflict instead of an
  unconditional upsert. Web and native clients remain separate implementations
  of the same provider-neutral contract.

## 2. Stage 3 data-safety audit (preserved)

Verified by existing tests plus N-06 changes:

- Room group row present but empty (`savedItems: []`, default preferences,
  `favoriteActors: []`, `tombstones: {}`) is authoritative and is never filled
  from legacy localStorage or the stale profile mirror.
- Only a completely missing Room group row can be recovered from legacy data
  when meaningful legacy data exists.
- Legacy localStorage is read-only during Android recovery; corrupt legacy
  data fails closed and leaves the source unchanged.
- Missing profile-row repair inserts only missing target rows, preserves
  existing groups, validates readback and rolls back on failure.
- Backup `REPLACE_ALL`/`MERGE`, idempotency fingerprints, Stage 3 group
  isolation, concurrent write serialization and the five protected IndexedDB
  store contracts are unchanged. N-06 adds no Room migration and no change to
  those stores.
- N-06 cloud pull uses a new transaction and touches only pulled cloud
  records; it does not modify Stage 3 group tables, backup files, legacy
  storage or IndexedDB stores.

## 3. Roadmap status summary

Status follows `docs/ANDROID_NATIVE_HTML_FULL_PARITY_ROADMAP.md`; this package
does not claim the whole roadmap is complete.

| Area | Status | Notes |
|---|---|---|
| Phase 0 baseline | Done | Existing baseline docs/fixtures retained |
| Phase 1 common data contracts | Partial/Done per existing tests | Room, backup, effective state, tombstone, recovery |
| Phase 2 library/search/cards | Partial | Core flows tested; full HTML parity remains |
| Phase 3 design system/shell | Partial | Native Compose theme/components exist; hybrid host remains |
| Phase 4 home/discover | Partial | Basic flows exist; full HTML richness open |
| Phase 5 recommendation parity | Partial | Engine/selector exist; full candidate enrichment/parity open |
| Phase 6 detail/person/season | Partial | Core detail exists; full sections open |
| Phase 7 profile/identity/Wrapped | Partial | Profile stats exist; Wrapped/identity depth open |
| Phase 8 taste map | Missing/Partial | Not part of this increment |
| Phase 9 relationships | Missing | Not part of this increment |
| Phase 10 series/universes/calendar | Missing | Not part of this increment |
| Phase 11 operations/content intelligence | Missing | Not part of this increment |
| Phase 12 backup/cloud/GitHub | Partial | N-06 native cloud implemented; GitHub sync, auto-backup, CSV/XLSX exports, advanced backup parity remain open |
| Phase 13 final parity/release | Not started | Real device, performance, release hardening and full parity open |

N-06 closes the planned native cloud foundation gap (auth, profile/account
mapping, Room↔cloud mapping, conflict/tombstone sync, offline pending retry,
WorkManager, native UI) at code/test level. It does not close live Supabase
verification, real device validation, or non-cloud roadmap phases.

## 4. Test and CI strategy

- JS/TS: `npm test`, `npm run lint`, `npm run build`; CI workflow `ci.yml`.
- Android: `.github/workflows/android.yml` builds with JDK 21, validates
  Supabase public-only config, assembles debug APK, verifies Room schemas
  1/2/3 and cloud security contract, runs all Robolectric/unit tests, runs
  `:app:lintDebug`, runs live TMDB only when secret exists, and uploads the
  APK.
- Android checks were run on a temporary JDK 21 + Android SDK 35 setup in the
  VM and in GitHub Actions. Delivery evidence is the workflow run on the exact
  final commit SHA. A Maven download failure is not a test pass and must be
  reported as such.

## 5. External Supabase installation package (for ChatGPT/user)

The repository cannot and must not connect to a real Supabase project from
this VM. Perform these steps outside the repo; do not place secrets in git.

1. Create the project and record `Project URL` and public `anon`/publishable
   key. Never use/reserve `service_role`, `supabase_admin` or `sb_secret_*` for
   the Android client.
2. SQL Editor: run `supabase/schema.sql` on a fresh project, or run
   `supabase/migrations/202612290001_cloud_records_account_isolation.sql` once
   on an existing pre-N-06 project. Verify:
   - table `public.cloud_records` has primary key `(user_id, id)`;
   - `relrowsecurity = true` and `relforcerowsecurity = true`;
   - select/insert/update/delete policies exist for role `authenticated` with
     `auth.uid() = user_id`;
   - `anon` has no table privileges;
   - RPCs `export_my_data()` and `delete_my_account()` exist and are executable
     only by `authenticated` (not public/anon).
3. Auth dashboard: enable Email provider and Confirm email; configure Site URL
   and Redirect URLs for production/dev; configure SMTP if real verification
   and reset emails are required. (Native reset currently relies on Supabase
   Site URL; a future deep-link target is a device/integration task.)
4. Optional Android build secrets: `SUPABASE_URL`, `SUPABASE_ANON_KEY`. Also
   set `TMDB_API_KEY` / `TMDB_READ_TOKEN` separately for catalog/live checks.
5. Run two-account RLS test and two-device sync test from
   `docs/CLOUD_SETUP.md` §5–§6 using temporary accounts. Do not use real user
   data for verification.
6. Report the live results and any dashboard deviations separately; until then
   live cloud is **NOT VERIFIED**.

## 6. Remaining issues and device-test debts

- Live Supabase setup/RLS/two-device tests: not run (no project/keys).
- Real Android device/emulator tests: not run (no device or `/dev/kvm` in the
  VM; local and CI checks are JVM/Robolectric only). Must verify on a device:
  Keystore session write/read across process death,
  token refresh near expiry, WorkManager periodic retry/backoff with offline
  and Doze transitions, conflict UI on small/large screens and TalkBack,
  sign-out clearing session/sync state while keeping Room library data, and
  update from an installed previous Stage 3 APK without data loss.
- Hybrid host: `MainActivity` still uses Capacitor WebView; fully native
  Compose product migration across all roadmap modules is open. The native
  Compose cloud screen is prepared and tested but is only reachable when the
  native Compose shell is hosted.
- Non-cloud roadmap gaps listed in §3 remain open (taste, relationships,
  series/universes, operations, GitHub sync, exports, full parity, release).
- Cloud scope is profile preferences/favorite actors + library items/tombstones
  for linked profiles; other opaque Stage 3 groups are not cloud-synced in
  this first increment.
- Room schema remains v3; future Room changes require an explicit tested
  migration, schema export update and CI schema check update.
