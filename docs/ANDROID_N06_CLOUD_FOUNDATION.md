# Android N-06 — Native cloud foundation

## Scope of this increment

This increment adds a Kotlin-only Supabase transport and secure session storage.
It deliberately does not connect the existing React/Capacitor account panel or
perform automatic synchronization. The local Room database remains the source
of truth, and no cloud request is made unless the app is explicitly configured
and a future account/sync coordinator invokes the gateway.

## Added components

- `data/cloud/CloudModels.kt`: provider-neutral session, record, and error models.
- `data/cloud/SupabaseCloudGateway.kt`: GoTrue password signup/sign-in/refresh/
  sign-out and PostgREST pull/upsert operations over OkHttp.
- `data/cloud/SecureCloudSessionStore.kt`: Android Keystore-backed encrypted
  preferences for access/refresh tokens. Tokens are not stored in Room or user
  backup documents.
- `data/cloud/CloudGatewayFactory.kt`: returns no gateway when optional config
  is absent; no implicit network attempt.
- `SupabaseCloudGatewayTest.kt`: MockWebServer contract tests.

## Configuration

Set these only in local Gradle properties or the CI build environment:

- `SUPABASE_URL`
- `SUPABASE_ANON_KEY`

The anon key is a public client key and must be protected by Supabase RLS.
Never configure `service_role`, `supabase_admin`, a database password, or any
privileged server secret in the Android build. Empty configuration is supported
and `CloudGatewayFactory.createOrNull()` returns null.

## Safety properties

- HTTPS is required except localhost development.
- The service-role JWT claim is rejected.
- The authenticated session token is used for all user data requests.
- `user_id` is taken from the session for writes; RLS remains authoritative.
- PostgREST writes use `on_conflict=id` and merge-duplicates for idempotency.
- Network/HTTP failures are classified; sensitive token/email strings are
  redacted from exposed server error messages.
- Session token persistence uses encrypted preferences backed by Android Keystore.
- No Room schema, existing user data, IndexedDB stores, or backup format is changed.

## Not yet implemented / not accepted

1. A Room-backed record mapper and transactional apply/readback pipeline.
2. Persistent sync base, revision/tombstone merge and explicit conflict decisions.
3. WorkManager scheduling, network constraints, retry/backoff and cancellation.
4. Native account UI, email verification and password-reset UI.
5. Multi-profile isolation tests across two independent accounts.
6. Live Supabase RLS and two-device validation.

This increment must not be described as completed cloud synchronization. It is
only the native transport/session foundation. Do not run it against real user
data before the remaining items and CI checks are complete.
