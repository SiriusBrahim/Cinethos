# Android N-06 — Native Supabase cloud sync

## 1. Scope and architecture

N-06 adds optional native Android cloud authentication and local-first library
sync. Repo/state sync is built on Kotlin, OkHttp, Room, WorkManager and Compose.
The WebView/React cloud panel remains a separate implementation; the native
Compose screen lives in `ui/screens/CloudAccountScreen.kt`.

Data rules:

- Room is the local source of truth. Supabase is a sync copy, never the
  primary store.
- The app works without Supabase configuration. `CloudGatewayFactory.createOrNull()`
  returns null when `SUPABASE_URL` or `SUPABASE_ANON_KEY` is blank, and no
  network call is made.
- No Room schema change was made by N-06. The database stays at schema v3;
  `stage3_records`, Stage 3 idempotency, backup codec and empty-group protection
  are untouched.
- Tokens are stored only in Android Keystore-backed encrypted preferences.
  Password, token and email values are never logged.

### Components

| File | Responsibility |
|---|---|
| `data/cloud/CloudModels.kt` | Session/auth/record/conflict/plan/report models, `CloudGateway` boundary, safe error types |
| `data/cloud/SupabaseCloudGateway.kt` | GoTrue auth + PostgREST pull/upsert/RPC adapter |
| `data/cloud/SecureCloudSessionStore.kt` | Keystore encrypted session store + JSON codec |
| `data/cloud/CloudGatewayFactory.kt` | Optional BuildConfig-based gateway creation |
| `data/cloud/CloudRecordMapper.kt` | Deterministic Room ↔ cloud record conversion and validation |
| `data/cloud/CloudSyncPlanner.kt` | Pure conflict-safe plan/resolve logic |
| `data/cloud/CloudSyncStateStore.kt` | Per-account linked profiles, base snapshot, pending IDs, conflicts |
| `data/cloud/CloudSyncCoordinator.kt` | Auth orchestration + transactional pull/apply/push/resolve flow |
| `data/cloud/CloudSyncWorker.kt` | WorkManager worker, scheduler and lazy session-store wrapper |
| `data/cloud/CloudAccountGateway.kt` | UI-facing snapshot/actions boundary and unavailable fallback |
| `ui/screens/CloudAccountScreen.kt` | Native Compose account/sync/conflict screen |
| `data/local/dao/CinethosDao.kt` | Added atomic `applyCloudPull` Room transaction |
| `CinethosApplication.kt` | Wires coordinator, scheduler and optional gateway |
| `ui/CinethosApp.kt`, `ui/screens/SettingsScreen.kt` | Native cloud route from Settings |

## 2. Authentication

Implemented native flows:

- Sign-up with email and password (`POST /auth/v1/signup`). If Supabase requires
  email confirmation and returns no session, the user sees a verification
  message and can resend verification (`POST /auth/v1/resend`).
- Sign-in with password (`POST /auth/v1/token?grant_type=password`).
- Transparent session refresh before expiry (`grant_type=refresh_token`).
  Refreshed session keeps the existing user id/refresh token when the response
  omits them. Permanent 400/401/403 refresh failures clear the local session
  and require a new sign-in; network/5xx failures keep the session for retry.
- Sign-out calls `/auth/v1/logout` best-effort and always clears the local
  session and sync state, so logout works offline.
- Password reset (`POST /auth/v1/recover`).
- Email verification resend (`POST /auth/v1/resend` with `type=signup`).
- Account deletion RPC remains available in the gateway (`delete_my_account`).

Input validation: email format and 8–128 character password are checked before
any network request. Error messages from the server are shortened to 180
characters and JWT/email patterns are redacted.

### Session and backup security

`SecureCloudSessionStore` uses `EncryptedSharedPreferences` with
`MasterKey` AES-256-GCM. `CloudSessionCodec` rejects blank user/token fields and
returns null for malformed stored JSON. Session init is lazy so local-only
startup and tests do not touch Android Keystore.

Backup rules exclude both files:

- `cinethos_cloud_session.xml` — encrypted tokens
- `cinethos_cloud_sync_state.xml` — per-account base/conflict/pending state

See `res/xml/backup_rules.xml` and `res/xml/data_extraction_rules.xml`.

## 3. Room ↔ Supabase data mapping

Records use the deterministic id `<profileId>:<kind>:<key>`. The primary key on
the server is composite `(user_id, id)`, so two accounts can use the same local
profile id without collision.

| Record | `kind` | `key` | Payload |
|---|---|---|---|
| Profile/account link | `profile` | `preferences` | `id`, `name`, `createdAt`, `preferences` object, `favoriteActors` array, `isDemo`, `sourceSchemaVersion` |
| Library item | `item` | `movie:<id>` or `tv:<id>` | Saved item JSON plus `title`, `status`, `personal_rating`, `updatedAt` |
| Deleted item | `item` | `movie:<id>` or `tv:<id>` | `deleted_at` set, `payload = null` |

`profileId` must match `[A-Za-z0-9_-]{1,100}`; item keys must match
`^(movie|tv):[^\\s:]{1,180}$`. Invalid remote records fail the sync closed and
are not applied.

Room apply is a single `@Transaction` method, `CinethosDao.applyCloudPull`:

1. upsert pulled profiles (new remote profiles are created in Room),
2. replace favorite actors only when the remote profile payload includes them,
3. delete items for pulled tombstones and upsert tombstones,
4. clear tombstones for pulled live items,
5. upsert pulled live items,
6. set `activeProfileId` metadata when Room has no active profile.

Any missing profile/FK or validation error rolls back the complete pull batch.
The remote profile id is linked to the signed-in account's local mapping only
after the transaction commits.

## 4. Local-first sync algorithm

`CloudSyncCoordinator.sync()` runs under a mutex and returns a report instead
of throwing for expected sync failures.

1. Read gateway/session, refresh the session if it expires within 60 seconds.
2. Load the account's linked local profiles; only on the first sign-in (no
   stored profile selection yet) link the active local profile (or first
   profile). Other local profiles stay local until the user explicitly links
   them. Unlinking every profile is persisted and is not re-defaulted.
3. Build local records for linked profiles only from Room.
4. Pull all RLS-visible records for the user in pages, validate every row, and
   keep only records that belong to linked profiles. Unlinked profiles are
   never applied to Room. Remote profile discovery is a separate explicit
   choice (`discoverRemoteProfiles` / `importRemoteProfile`).
5. Plan with `CloudSyncPlanner.plan(local, remote, base)`:
   - remote-only → pull,
   - local-only → push,
   - local changed, remote unchanged → push,
   - remote changed, local unchanged → pull,
   - both changed or delete/edit race → conflict (no automatic overwrite),
   - remote tombstone newer than local live record → pull tombstone,
   - unchanged/equivalent → no work.
6. Apply `plan.pull` atomically to Room; update base only after success.
7. Push `plan.push` in batches (default 100, max 200) through the
   `push_cloud_records` RPC with each record's expected server revision. The
   database locks the row (`SELECT ... FOR UPDATE`), rejects stale revisions,
   and returns the current server row as a conflict. There is no unconditional
   upsert. `auth.uid()` is the only user identity.
8. Persist base only for records the RPC accepted; rejected records become
   conflicts and unresolved ids stay in the persisted pending outbox. A failed
   push never marks a record as synced. Repeating the same revision and payload
   is idempotent. A corrupt state fails closed (no pull/push/overwrite) until
   the user signs out to reset only the cloud mapping.

The base snapshot and linked-profile map are keyed by authenticated `user_id`.
Account A's base/conflicts/pending ids are never reused for account B. Sign-in,
sign-out, profile link changes and conflict resolution share the sync mutex, so
an old session cannot write into a new session's state or start new network
writes after sign-out. On sign-out, that user's local sync state is cleared;
Room library data stays.

### Conflict resolution

Conflicts are stored as `CloudSyncConflict` in the per-account state and shown
in the Compose screen. Nothing is overwritten until the user chooses:

- **Keep local (`keepLocal = true`)**: push a new revision
  `max(local.revision, remote.revision) + 1` with local payload; if local is a
  tombstone, its `deleted_at` is moved to the decision timestamp so the same
  conflict cannot loop.
- **Use remote (`keepLocal = false`)**: apply the remote record atomically to
  Room and update the base.

Both choices clear the conflict only after the operation succeeds.

### Offline behavior and WorkManager

- Offline pull/push failures return `retryable = true` (HTTP 0/408/429/5xx or
  network error). Local Room data is never lost or rolled back by a server
  failure.
- Failed pushes persist pending record ids; status shows `Bekleyen işlem`.
- `CloudSyncWorker` runs only when configured and signed in. It returns
  `Result.retry()` for retryable failures and never retries permanent failures
  in a tight loop.
- `CloudSyncScheduler` uses unique periodic work (15 minutes, network
  `CONNECTED`, exponential backoff) with `ExistingPeriodicWorkPolicy.KEEP`,
  plus unique immediate work with `ExistingWorkPolicy.KEEP` on sign-in.
- Sign-out cancels both unique work names. The coordinator mutex plus unique
  work names prevent concurrent sync rounds in the same process.

## 5. Supabase SQL, RLS and migrations

Files:

- `supabase/schema.sql` — fresh project schema
- `supabase/migrations/202612290001_cloud_records_account_isolation.sql` —
  upgrades the earlier schema to composite primary key `(user_id, id)`

Fresh schema highlights:

- table `public.cloud_records`:
  `user_id uuid`, `id text`, `profile_id text`, `kind text`, `record_key text`,
  `revision integer`, `updated_at timestamptz`, `deleted_at timestamptz`,
  `device_id text`, `payload jsonb`
- primary key `(user_id, id)` and checks for id format, profile format, key
  format, device length, payload size ≤ 1 MB, and null payload on tombstones
- `force row level security`; policies for select/insert/update/delete require
  `(select auth.uid()) = user_id`
- `revoke all ... from public` and `revoke all ... from anon`; `grant select,
  insert, update, delete ... to authenticated`
- RPC `export_my_data()` and `delete_my_account()` are `security definer` with
  `set search_path = public`, reject `auth.uid() is null`, and revoke execute
  from public/anon then grant authenticated

Profile-account mapping is represented by the account's `kind='profile'`
record plus the local per-user linked profile set. There is no trusted client
`user_id`: writes always use the session user id, and RLS remains authoritative.

### External dashboard configuration (to be done by ChatGPT/user)

1. Create a Supabase project and keep the URL and public publishable/anon key.
2. Run `supabase/schema.sql` for a new project. For an existing project from
   before this change, run `supabase/migrations/202612290001_cloud_records_account_isolation.sql`
   once; it preserves existing rows.
3. Authentication → Providers → Email: enable Email; enable Confirm email.
   Configure SMTP if production verification/reset mail is needed.
4. Authentication → URL Configuration: set Site URL and Redirect URLs for the
   app/development client. Native Android currently uses Supabase Site URL;
   custom deep-link redirect is a remaining device/integration task.
5. Never configure `service_role`, `supabase_admin`, `sb_secret_*`, or a
   database password in Android Gradle/CI secrets. Only the public URL and
   public anon/publishable key belong in the client.
6. Verify RLS with two temporary accounts: insert a row as A, confirm B's
   select returns no row and B's write/update/delete is rejected, and confirm
   unauthenticated anon select is rejected.
7. Configure repository/CI secrets only if cloud build should be enabled:
   `SUPABASE_URL`, `SUPABASE_ANON_KEY` (optional; blank keeps cloud disabled).
   TMDB secrets remain separate. The workflow validates that the key is not a
   privileged/secret key before building.

Useful SQL verification after migration:

```sql
select conname, pg_get_constraintdef(oid)
from pg_constraint
where conrelid = 'public.cloud_records'::regclass
order by conname;

select relrowsecurity, relforcerowsecurity
from pg_class
where oid = 'public.cloud_records'::regclass;

select policyname, cmd, roles, qual, with_check
from pg_policies
where schemaname = 'public' and tablename = 'cloud_records'
order by policyname;
```

## 6. Configuration and secret management

Gradle reads optional values from Gradle properties or environment:

- `SUPABASE_URL` — e.g. `https://<project>.supabase.co` (HTTPS required;
  localhost/127.0.0.1 allowed for development only)
- `SUPABASE_ANON_KEY` — public anon/publishable key only

Values become `BuildConfig` fields at build time and are not committed. The
gateway rejects non-HTTPS non-local URLs, URLs with user info/query/fragment/
non-root path, blank keys, `sb_secret_*`, and JWTs with `service_role` or
`supabase_admin` roles. Logs/errors do not include credentials.

## 7. Tests and verification commands

Web/TypeScript:

```bash
npm test
npm run lint
npm run build
```

Android (run with JDK 21 and Android SDK 35; the task VM used temporary
JDK/SDK installations outside the repository, and CI installs its own):

```bash
cd android
./gradlew :app:assembleDebug --no-daemon --console=plain
./gradlew :app:testDebugUnitTest --no-daemon --console=plain
./gradlew :app:lintDebug --no-daemon --console=plain
```

CI workflow `.github/workflows/android.yml` runs build, schema checks (1/2/3),
cloud security contract checks, Robolectric/unit tests, Android lint, live TMDB
test when a secret exists, and APK upload.

N-06 test coverage added in this increment:

- `CloudSyncPlannerTest` — pull/push/unchanged, tombstone races, conflicts,
  conflict resolution, stable JSON equality
- `CloudRecordMapperTest` — deterministic ids, revision bump/unchanged,
  tombstone precedence, profile/item mapping, invalid record rejection
- `CloudSyncCoordinatorTest` — auth mapping, first sync/idempotent second sync,
  atomic pull apply, push failure pending queue/retry, pull failure, remote
  tombstone no-resurrection, both conflict choices, remote-delete conflict,
  corrupt record fail-closed, rollback on missing profile, refresh, account
  isolation, unlink profile, sign-out offline
- `CloudSyncStateStoreTest` — per-account state, no tokens in state, corrupt
  state fallback
- `CloudSessionCodecTest` — session round-trip and malformed rejection
- `SupabaseCloudGatewayTest` — auth/refresh/logout/reset/resend/delete RPC,
  composite idempotent upsert, validation before network, privileged key/URL
  rejection, error redaction
- `CloudSyncWorkerTest` — worker no-config success, unique network-constrained
  periodic/immediate work and cancellation
- `CloudAccountUiTest` — not-configured state, sign-in validation/status,
  verification message, manual sync, profile link toggle, conflict resolution
- Existing Stage 3 tests remain untouched and continue to lock authoritative
  empty groups, missing-row recovery, backup overwrite protection and legacy
  read-only fail-closed behavior.

## 8. Known gaps and device-test debt

Not accepted as completed until separately verified:

1. Live Supabase project SQL apply, real email verification/password reset
   delivery, two-account RLS test, and two-device sync test were not run here
   (no project/keys).
2. Real Android device/emulator tests were not run (the VM has no device or
   `/dev/kvm`; local and CI checks are JVM/Robolectric only). Manual device
   checks remain for Keystore session persistence across process death,
   WorkManager background runs with Doze/offline transitions, Compose screen
   ergonomics/TalkBack, and app update from an installed previous Stage 3 build.
3. Native cloud UI is wired into the native Compose shell; the current
   `MainActivity` still hosts the Capacitor WebView hybrid UI. Moving all
   product screens to native Compose is part of the larger Android V2 roadmap
   and is not claimed complete here.
4. GitHub sync, auto-backup worker, CSV/XLSX export, and many non-cloud HTML
   parity modules remain open in the Android V2 roadmap.
5. `favoriteActors` and profile preferences sync through the profile record;
   other Stage 3 opaque groups (`tasteMap`, `discoveryHistory`, `skipLog`,
   `uiPreferences`, etc.) are not included in N-06 first-use cloud scope.
6. No production release claim; R8 minification remains disabled per existing
   roadmap/release decision.
