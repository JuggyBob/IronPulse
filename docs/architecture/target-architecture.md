> **Historical internal record.** This document describes the implementation at the time
> it was written and is preserved for project history. It is not current product
> documentation. See [../../README.md](../../README.md) and
> [../../CHANGELOG.md](../../CHANGELOG.md) for IronPulse 5.0.0.

# Target Architecture and Next Refactoring Steps

Date: 8 November 2026

This file describes the direction for the next architectural pass, not functionality that was
implemented in the 4.3.0 decoupling round.

## Principles

- Keep `MainViewModel` as the Android app-level facade; do not create another central manager.
- Extract one cohesive feature owner at a time, with an explicit dependency and a compatibility
  facade in `MainViewModel`.
- Preserve `StateFlow` types, sharing modes, initial values, coroutine scopes and observable
  ordering.
- Protect the screen files until the UI overhaul replaces or reorganizes them.
- Keep the database, DataStore keys, backup format and AI provider behavior unchanged.

## Recommended next extractions

1. **AI chat and routine generation**
   - `AiChatController`: chat sessions, messages, send/approval flow and pending tool decisions.
   - `AiRoutineGenerationController`: prompt-bound routine generation, missing exercise creation and
     unstructured/routine parsing.
   - This is the highest-risk remaining area; it needs characterization tests around tool decisions
     and proposal persistence before moving.

2. **Settings and Home widgets**
   - `AppSettingsController`: theme, accent, Liquid Glass/fullscreen, units, week start, rest-alert
     preferences, autosave and update-check preferences.
   - `HomeWidgetSettingsController`: widget order/visibility, goal, photo import and reset.
   - Do this alongside the upcoming Settings subscreen split so the new screens receive one
     settings state holder instead of touching `MainViewModel` directly.

3. **Exercise library and media**
   - Separate search/filter state, custom-exercise editing, media attachment and catalog revert.
   - This is large but has clear UI-facing boundaries and can be covered by existing tests.

4. **Routine CRUD and onboarding**
   - Routine CRUD is thin repository/preference orchestration today.
   - Onboarding should become a dedicated transaction component when the UI overhaul gives it a new
     entry flow.

## Future self-hosted accounts

The current extraction helps because workout sessions, dashboard/streak derivation, AI provider
configuration, backup and updates now have explicit owners. It does **not** implement accounts,
authentication, synchronization, user isolation or a backend.

Remaining prerequisites before accounts:

- Replace the single app-wide `UserPreferencesRepository`/`Room` singleton access with a scoped
  repository/session boundary.
- Introduce a stable local user/profile identity without changing existing rows or the backup format.
- Define ownership for the active routine, active workout draft and widget data per account.
- Add synchronization conflict and deletion semantics at the repository/domain boundary, not in
  screens.
- Decide how account-specific AI provider credentials are stored and isolated.
- Extend backup/import with explicit account identity or migration rules.

None of those account features are authorized or implemented in this round.
