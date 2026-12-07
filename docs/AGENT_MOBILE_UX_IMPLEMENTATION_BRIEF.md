# Agent B — Native Android mobile UX/UI
Target branch: ANDROID_NATIVE. Baseline: 625e5905e8fa4678618d8bac6a9a4a8c8a3d88b5.

Read docs/ANDROID_NATIVE_MIGRATION_PLAN.md and inspect existing Compose app, navigation, theme, repository state and product assets. Review existing product identity before proposing a visual direction. Define screen map, navigation, design tokens, reusable components and responsive behavior. Agree the screen-state contract with Agent A before integration.

Own Compose screens, navigation presentation, Material 3 design system/theme, reusable UI components and UI tests. Do not change Room schema, backup codec, TMDB HTTP implementation or recommendation scoring. Do not add fake catalog data to production.

Implement: app shell/edge-to-edge/system bars/bottom navigation/system Back; home dashboard; discover/catalog with movie/TV switch, chips and poster grids/rails; search distinguishing local and remote results; library states (watched, watchlist, watching, hidden/disliked); rich content detail; profile/settings; backup/restore UI using Agent A's contract; loading/empty/offline/error states; small/large screens; keyboard insets; accessibility; scrolling; touch targets; light/dark themes.

Visual direction: premium cinematic catalog, strong poster imagery, clear hierarchy, consistent spacing/type/color/shape/motion. Avoid generic admin dashboard, cramped controls, excessive nested scrolling. Empty catalog must be intentional and explain TMDB setup/population; never appear broken.

Tests/acceptance: Compose UI tests/previews for navigation, empty/loading/error/catalog/detail/library/profile/backup; verify Back, keyboard/insets, scrolling, touch targets and small screens. No fake production catalog. AssembleDebug and testDebugUnitTest pass after integration. Add visual QA checklist/screenshots where practical.

Git: target ANDROID_NATIVE only; no master edits, force push, reset or history rewrite. Avoid concurrent direct commits to same branch; use isolated workspaces if needed, integrate sequentially. Do not merge PR #71 without user approval.