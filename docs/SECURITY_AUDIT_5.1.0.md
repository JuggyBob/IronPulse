# IronPulse 5.1.0 security audit

Read-only audits were run against the 5.1.0 working tree before the release build. The scope was
split across seven independent workstreams:

1. Backup archive parsing, restore and export writers.
2. Dependencies, Gradle configuration, signing and build-time secrets.
3. Local data storage and credentials.
4. Network, AI providers and request construction.
5. Android manifest, components, intents and updater.
6. Cross-cutting data integrity, migrations and export lifecycle.
7. AI tool catalog, permissions, proposals and prompt trust boundaries.

No audit workstream modified source, ran a build or touched a device.

## Fixed in 5.1.0

| Finding | Severity | Fix |
|---|---|---|
| Gemini API key was placed in the request URL query string | Medium | Key now travels in the `x-goog-api-key` header; model ids are percent-encoded |
| A build-time Gemini key could be compiled into any APK and used automatically | High (conditional) | `GEMINI_API_KEY` is empty in release builds; the debug-only fallback is guarded by `BuildConfig.DEBUG` |
| Hosted AI providers followed redirects, which could forward `x-api-key`, `Authorization` and POST bodies cross-origin | Low–Medium | Every AI client now refuses redirects, not only custom endpoints |
| Android auto-backup and device-to-device transfer included the database and plaintext provider keys | High | `allowBackup="false"`; both backup rule files exclude root/file/database/sharedpref/external |
| The "share athlete data with AI" toggle was inert because its `StateFlow` was never collected | High | Flow is collected eagerly and seeded `false`, so consent fails closed |
| Revoking AI workout-data access still replayed old answers that contained workout numbers | Medium | With access off, only the new user turn is sent |
| A proposal card could be approved twice, creating duplicate routines | Medium | Cards are consumed with an atomic `PENDING -> EXPIRED` update; the approval state is written in the same Room transaction as the routine |
| Approval did not recheck the active Schedule | Medium | Approval verifies the proposal's routine is referenced by the active Schedule (or legacy active routine) |
| Proposal-derived names were interpolated into a follow-up system prompt | Medium (potential) | Values moved to a labelled untrusted user message, outside the system instruction |
| `MainActivity` was exported and accepted widget-navigation extras from any app | Low | `android:exported="false"` |
| Release asset names were used as file names; downloads had no byte cap | Low | Names are sanitised and canonical-path checked; downloads stop at 200 MB |
| XLSX writer emitted XML-illegal control characters | Low | XML-illegal C0 characters are replaced with U+FFFD |
| CSV formula guard missed markers hidden behind control characters | Low | Marker detection skips all C0/C1 controls before checking `= + - @` |
| PDF preview retained every page at 2× resolution | Medium (availability) | Preview renders at most eight pages at native resolution; the saved PDF is complete |
| `PdfDocument` could leak native resources on an exception | Low | Closed in a `finally` block |
| Export builds were untracked and could publish a stale preview or strand a temp PDF | Low | Previous build jobs are cancelled and the current temp file is tracked |
| Backup validation ignored the new effort/superset fields | Low | Import rejects out-of-range RPE, malformed group ids, non-two-member groups and unknown effort-display values |
| Duplicate JSON `put` calls in AI tool serialization | Informational | Removed |
| AI new-routine proposals could not carry effort or supersets | Functional gap | Schema and parser accept both; invalid groups are cleared before the approval card is shown |

## Accepted risks and follow-ups

These are known, documented limitations of 5.1.0. They are not silently presented as fixed.

- **Provider keys are still plaintext at rest.** DataStore and the Room profile hold user-entered
  keys without Android Keystore wrapping. Disabling OS backup closes the remote copy path, but a
  rooted or forensically imaged device can still read the key. A future release should move keys to
  Keystore-backed encrypted storage and remove the duplicated Room column.
- **A restore has no crash journal.** The import replaces Room, DataStore, widget photos and media
  in separate steps. Exceptions are rolled back, but a process kill in the middle can leave a mixed
  state. If a restore is interrupted, re-import the same archive. A durable phase marker is the
  recommended follow-up.
- **`.ironpulse` archives are not encrypted.** This is stated in the UI and docs. They contain
  workout history, chat transcripts and profile data; store them only in a location the athlete
  trusts.
- **Imported preferences can change the AI endpoint.** The import preview shows counts, not the
  endpoint. An athlete who imports an untrusted archive should review the AI provider settings
  before using the coach.
- **Prompt-injection boundaries are advisory.** Tool results can contain athlete-authored notes.
  Tools remain read-only, permission-gated, byte-capped, and all routine writes still require the
  approval card.
- **A cached tool result can be replayed within one agent run after a permission change.** The
  result was already disclosed to the model in that run; the next run re-checks permission.
- **Release minification is still off.** R8 remains a release-hardening task because it needs a
  full release smoke test and keep-rule validation; the 5.1.0 internal artifact is a debug build.
- **Pinned dependencies are older than current stable.** OkHttp is 4.10.0. A dependency refresh is
  recommended, but was not mixed into this feature release.
- **Destructive downgrade remains enabled.** Installing an older build over a newer Room schema
  wipes data. Athletes should back up before downgrading.
- **The updater uses an implicit `ACTION_VIEW` install intent.** Signature, digest and package
  checks are enforced, but a third-party APK viewer can still be chosen by the user. Switching to
  the `PackageInstaller` session API is the recommended follow-up.

## Emulator regression found during verification

- **Workout history ignored the RPE display preference.** `WorkoutDayDetailView` hardcoded
  `EffortDisplay.RIR`, so a set recorded at RPE 8 still read "RIR 2" after the athlete switched to
  RPE. The row now reads `appSettings.effortDisplay` and recomposes when the preference changes.
  This was found on-device, not by static review, and is covered by the re-run after the fix.

## Verification

- `testDebugUnitTest`: **933 tests, 0 failures, 0 errors, 1 intentionally skipped** across 126
  suites.
- `lintDebug`: **0 errors**, 112 warnings.
- `assembleDebug`: successful; debug APK `5.1.0 (15)`, SHA-256
  `603ED9206E94FD3E8C01E82CD3134A185378BE3CEDB965684D55FB1622E31DD1`.
- Emulator verification covers an in-place 5.0.1 (14) → 5.1.0 (15) upgrade, supersets, effort,
  history labels, restart persistence, export files, and a backup round trip.
- The security fixes above are covered by unit tests where the behavior is testable off-device
  (URL construction, CSV/XLSX edge cases, backup validation, AI proposal parsing), and by emulator
  checks for the manifest, backup and document-picker behavior.
