# Agent A — N-04 + N-05 implementation
Target branch: ANDROID_NATIVE. Baseline: 625e5905e8fa4678618d8bac6a9a4a8c8a3d88b5.

Read docs/ANDROID_NATIVE_MIGRATION_PLAN.md and inspect current Room, repository, JSON v1-v4 codec, Compose state and Gradle versions before coding. First publish an implementation map and agree a stable UI/data contract with the UX workstream.

N-04: implement Android Storage Access Framework JSON import/export; consistent Room snapshot; v4-compatible full backup; preview file validity/version/profile/item counts and MERGE vs REPLACE_ALL; explicit destructive confirmation; transactional rollback; malformed/unsupported/interrupted import safety; clear progress, success and error states. CSV/Excel only if existing contracts support a truthful complete scope.

N-05: implement TMDB remote data source, paging, search, movie/TV discovery and details; safe credential configuration (never commit secrets or embed private keys); explicit missing-configuration state; local persistence and offline fallback; poster cache/placeholders/cancellation; port recommendation rules only after inspecting canonical TypeScript; preserve profile isolation and hidden/disliked semantics; handle rate limits and network failures.

Architecture: UI must not access Room or HTTP directly. Expose stable repository/use-case state flows and events. Own backup/domain/data/network layers; coordinate with UX agent before touching shared Compose screens.

Tests: Robolectric/JVM round-trip, malformed import, rollback, profile isolation, paging mapping, network failure and offline fallback; deterministic HTTP mocks; no live TMDB in unit tests. Verify no destructive migration. AssembleDebug and testDebugUnitTest must pass. Update migration plan with evidence and exact TMDB configuration requirements.

Git: target ANDROID_NATIVE only; no master edits, force push, reset or history rewrite. Avoid concurrent direct commits to the same branch; isolated workspaces/branches may be used, then integrate sequentially into ANDROID_NATIVE. Do not merge PR #71 without user approval. Never use real user data or secrets in tests.