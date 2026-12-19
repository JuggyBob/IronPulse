> **Historical internal record.** This document describes the implementation at the time
> it was written and is preserved for project history. It is not current product
> documentation. See [README.md](README.md) and
> [CHANGELOG.md](CHANGELOG.md) for IronPulse 5.0.0.

# Implementation Checklist — Round 6

Source: user testing after the round-5 GitHub publication.

## A. Backup

- [x] A1 Backup to `A:\Projects\IronPulse\Backups\IronPulse-pre-round6-20261020-143830`
- [x] A2 Worked in the release working directory
  (`A:\AIHarnessProjects\OpenCode\IronPulse-Release-1.2.1`), not the GitHub copy.
- [x] A3 Emulator: the running instance on port 5554 belongs to another workload and was never
  touched. A separate AVD copy (`ipwork`) was created and launched on port 5556 for this round,
  and killed afterwards. 5554 was still running on the same PID afterwards.

## B. Closing the app mid-workout lost everything

Reported: closing the app from a running workout throws the whole session away.

- [x] B1 **Root cause:** a quick workout lived entirely in memory. The session, its exercises and
  its sets are three separate `StateFlow`s in the view model and nothing was ever written down.
- [x] B2 `WorkoutDraft` (new, `data/model/WorkoutDraft.kt`) holds the session title, the start
  time, the exercise ids, every set with every field, and the routine metadata.
- [x] B3 `WorkoutDraftCodec` encodes and decodes it. A draft that cannot be read is dropped, never
  a crash on startup.
- [x] B4 Stored as **one** DataStore key, overwritten on every save. A log of saves would grow
  without bound for a workout that can run for hours.
- [x] B5 The view model writes the draft every 10 s (`AUTO_SAVE_INTERVAL_MS`) and again on
  `ON_STOP`, so the copy on disk is at most ten seconds old.
- [x] B6 On launch, a saved draft raises the **"Unfinished workout"** dialog: Continue or Discard,
  with the number of sets and exercises in the message.
- [x] B7 Continuing restores everything: the exercise list in order, every set with the numbers
  typed into it, the exercise count, and the original start time, so the elapsed timer keeps
  counting rather than restarting.
- [x] B8 Tapping outside the dialog does **not** discard the workout. This was found on the
  emulator: the first version discarded on `onDismissRequest`, and an accidental tap outside threw
  the session away. It is now answered with Continue or Discard and nothing else.
- [x] B9 The draft is cleared when the workout is finished, saved, or explicitly exited.
- [x] B10 A visible **"Saved 5s ago"** indicator sits under the workout title, brightening on every
  save and settling back down.

## C. Quick workout name could not be changed

- [x] C1 Tapping the workout title opens a "Name this workout" dialog.
- [x] C2 The name is the session title, so it is what ends up in the history.
- [x] C3 The routine workout's name can be renamed the same way.

## D. Profile picture

- [x] D1 Tapping the avatar on the Profile tab opens the gallery.
- [x] D2 The picked bytes are copied into the app's own storage
  (`files/profile_media/avatar.png`) by `ProfileMediaStore`. The picker's `content://` grant is
  revoked the moment the picker closes, so a stored uri would be dead on arrival.
- [x] D3 The copy survives the athlete deleting the original from their gallery. **Verified on the
  emulator**: the picture was deleted from the gallery and the avatar still rendered after a
  restart.
- [x] D4 A small cross in the corner removes the picture, with a confirmation.
- [x] D5 "Delete all app data" also deletes the file, which the database wipe would not have done.
- [x] D6 The copying logic is shared with the exercise media through `MediaStore`, so there is one
  implementation rather than two.

## E. AI generated exercises were labelled "Created by you"

- [x] E1 **Root cause:** an AI registered exercise is `isCustom = true` **and**
  `isAiGenerated = true`, and both render sites tested `isCustom` first.
- [x] E2 `Exercise.isUserCreated` and `Exercise.isAiCreated` now express the rule in one place, and
  the AI flag wins.
- [x] E3 Both the exercise card and the details dialog fixed. **Verified on the emulator** with an
  AI flagged row: both show "AI generated".
- [x] E4 Covered by a regression test.

## F. Saving an exercise gave no confirmation

- [x] F1 The editor now stays open after the save and says so: a circle springs in and the check
  mark lands in it a moment later.
- [x] F2 "Cancel" becomes "Close" once saved, so the way out is obvious.
- [x] F3 The library warning dialog still comes first, and the confirmation follows it.

## G. Logging a new weight rewrote the isolated weight tag

Reported: the "isolated weight tag" number changes for an exercise that was logged before the
weight was logged.

- [x] G1 **Root cause:** a body weight set carried no weight of its own. The app read the athlete's
  *current* profile weight, so weighing in today rewrote what last month's pull-ups weighed. The
  chart maths, the workout history and the monthly summary all did the same.
- [x] G2 `logged_sets` now has a `bodyWeightKg` column, written when the set is created
  (`MIGRATION_8_9`, schema 9). Existing rows default to 0, which reads as "not recorded".
- [x] G3 `BodyWeightTimeline.bodyWeightForSet` is the single resolver: the snapshot wins, and a set
  without one falls back to the current profile weight, which is the best guess available.
- [x] G4 The isolated weight tag, the one rep max, the volume and the history now all read the
  weight the set was done at. Two sets done at different body weights are two different tags.
- [x] G5 The monthly summary resolves by timestamp, because the analyzer only has a timestamp.

## H. The green prescription tag was too long

- [x] H1 All three AI prompts now ask for exactly `<sets> sets x <reps> reps` and nothing else, and
  explicitly forbid a load, equipment, commentary, tempo and rest hints in the prescription.
- [x] H2 The prompts also forbid the athlete's body weight in the `weight` field, which is what put
  "48 kg" on a bodyweight movement.
- [x] H3 `RoutineParser.shortPrescription` reduces any prescription to that shape, so routines saved
  before the rule existed get short tags too, without rewriting the athlete's data. Rep ranges are
  kept as written ("2 sets x 12-15 reps").
- [x] H4 The load is still stored in the structured `targetWeight` field, so nothing is lost.

## I. Default added weights in a routine

Reported: the athlete cannot set a default added weight for an exercise in a split.

- [x] I1 `RoutineExerciseItem.targetAddedWeightKg` is a new field, written and read by the routine
  JSON round trip in **both** branches of the parser. The matched branch overwrites other fields
  from the catalog, so a field read only in the unmatched branch would have been lost for every
  exercise that exists in the library.
- [x] I2 Tapping the exercise name opens an animated panel with the added weight field. The panel
  is hidden until asked for, so a routine with twenty exercises does not carry twenty visible
  weight fields.
- [x] I3 A small "+20 kg" badge beside the name shows the value without opening anything. The name
  takes the leftover width so the badge never wraps onto a second line.
- [x] I4 Starting the split turns the exercise into an added weight exercise and pre-fills the
  added weight, so the set is logged the way it was prescribed.
- [x] I5 One panel open at a time.

## J. Version and lint

- [x] J1 `versionCode = 3`, `versionName = "1.1.0-release"`. The version was bumped in the GitHub
  copy to build the signed release APK; the working directory was still on 1.0.1-release and has
  been brought back into step.
- [x] J2 The four lint errors (an API 28 Coil decoder, an API 26 Vibrator overload and two Media3
  `@UnstableApi` members) are fixed, so `abortOnError` is back on and lint is a real gate again.

## K. The keyboard came back on its own

Reported: a text field (reps during a workout, the search bar, the AI coach chat) stays selected
after the keyboard is dismissed, and the keyboard then reappears every time the app is opened from
the recents.

- [x] K1 **Root cause:** nothing in the app ever dropped the focus. A text field keeps its focus
  after the keyboard is dismissed, so the field stayed selected, the focus stayed with it, and the
  next launch found the field still waiting for a keyboard. There was nothing left to dismiss.
  Confirmed on the emulator: with the keyboard dismissed, the `EditText` node was still
  `focused="true"`, and reopening from the recents brought the keyboard up by itself.
- [x] K2 `KeepTheKeyboardFromComingBack()` in `MainActivity.kt` drops the focus in the two places
  it can go stale: when the keyboard is dismissed by any means, and on the first frame for a focus
  that came back with the saved state.
- [x] K3 The first frame matters, because the restored focus is applied during composition, before
  any effect runs. The cleanup runs after composition, so it wins.
- [x] K4 Only the focus is dropped. The text in the field is untouched.
- [x] K5 VERIFIED on the emulator, in all three places the athlete meets it: the search bar, the
  reps field of a workout, and the AI coach chat. After the keyboard is dismissed the `EditText` is
  `focused="false"`, and reopening from the recents leaves no keyboard up. Typing still works
  normally, and the typed value survives.
- [x] K6 Covered by a regression test.

## L. Final regression

- [x] L1 293 tests, 0 failures. 18 new tests covering the ownership rule, the short prescriptions,
  the routine added weight round trip, the draft codec, the body weight snapshot, the added weight
  panel and the focus fix.
- [x] L2 Lint: 0 errors.
- [x] L3 Debug APK builds.
- [x] L4 Verified on the emulator: the auto save indicator, the rename dialog, the "Unfinished
  workout" prompt and its restore, the save confirmation, the profile picture, the "AI generated"
  label on both the card and the details dialog, the added weight panel, and the keyboard no longer
  coming back on its own.
- [x] L5 Published as **IronPulse v1.1.0**, with the signed release APK attached to the GitHub
  Release.

---

# Implementation Checklist — Round 7 (IronPulse 2.1.0)

Source: user testing after the 2.0.1 release.

## A. Backup and workspace

- [x] A1 Backup to `A:\Projects\IronPulse\Backups\IronPulse-pre-2.1.0-20261024-191248` (234 files).
- [x] A2 Worked in `A:\AIHarnessProjects\OpenCode\IronPulse-Release-1.2.1`; the working tree was
  synchronised from `A:\Projects\IronPulse\GithubRelease` (v2.0.1, `abbc5b3`) before the first
  edit. All 2.1.0 changes are uncommitted in this directory.
- [x] A3 The emulator on port 5554 (and the physical device `DM9X8LFQYHSSQKIN`) was never targeted.
  A separate AVD `ipwork` was launched on 5556 for this round.
- [x] A4 Secret material stayed where it lives (`A:\Projects\IronPulse`); no key or password was
  read, printed or copied. The delivered file is a debug APK signed with the debug key, not a
  release build.

## B. The autosave indicator and the interval

Reported: the autosave indicator was a big cloud-plus-text block, and the save cadence could not be
chosen.

- [x] B1 `AutoSaveIndicator.kt` is now only a small cloud. It lives inside the workout-time box,
  immediately left of the timer (`Workout saved automatically` is its content description).
- [x] B2 On a successful save the cloud plays a short check-mark pop and settles into a lighter
  green. There is no separate "Saved" row.
- [x] B3 The indicator is used by both the quick workout tray and the routine workout header.
- [x] B4 **Settings → Autosave interval** offers 5, 10, 15, 30 and 60 seconds. The default is 10.
- [x] B5 The save loop reads the setting on every turn, so a change takes effect without restarting
  the app; `ON_STOP` still writes immediately.
- [x] B6 VERIFIED on 5556: the cloud/check appears in the timer box; Settings shows 10s selected and
  the five options.

## C. The startup update prompt

Reported: an update should be offered once when the app starts, with a short changelog and a way to
stop the reminder.

- [x] C1 **Settings → Check for updates on app start** (default on) sits under the manual Check for
  updates entry and explains itself.
- [x] C2 `StartupUpdateDialog.kt` shows the release version, the release notes through the shared
  Markdown renderer, and **Download** with progress, install and error states. It reuses the
  existing verified download and install-permission flow.
- [x] C3 **Close** dismisses the prompt for that launch only; it returns on the next start.
- [x] C4 **Close and do not show again** stores the dismissal against the installed `versionName`,
  so it lapses after the app is updated. The manual Check for updates and About entries still work.
- [x] C5 The prompt is hosted once in `MainActivity` and waits for onboarding, a pending workout
  draft, a routine workout and a quick session (`activeSession`) to be out of the way.
- [x] C6 A startup download retry targets the release the prompt is showing, even when the shared
  update state has moved on.
- [x] C7 A failed startup lookup is silent: a workout app must not open on a GitHub error.
- [x] C8 The latest published release was older than the installed 2.1.0, so the startup check
  correctly produced no prompt on the emulator; the prompt itself is covered by state tests.

## D. Exercise body part and target spelling

Reported: Targets showed its first muscle in lower case, while the dropdown used Title Case; Body
Part did the same.

- [x] D1 **Root cause:** the bundled dataset stores `target` values such as `pectorals` and
  `deltoids`, and lower-case body parts in some rows. Those strings were written straight to the
  database and shown as written, so they were outside the editor's vocabulary even when the meaning
  was the same.
- [x] D2 `ExerciseSchema` now owns the canonical Title Case body parts and target muscles, the
  alias table (`abs`, `delts`, `quads`, `traps`, `spine`, `Back`, `Chest`, `Legs`, `Core`,
  `Shoulders`) and `canonicalBodyPart()` / `canonicalTarget()`.
- [x] D3 `DatasetSeeder` canonicalises the body part, the primary target and every synergist as it
  seeds, and `DATASET_VERSION` is 4 so an existing install reseeds once and picks the fix up.
- [x] D4 `ExerciseEditorDialog` uses the shared `BODY_PART_OPTIONS` and `TARGET_MUSCLES`.
- [x] D5 AI-created exercises canonicalise their body part, target and secondary muscles; the
  fallback for a missing target is `Abdominals`, not `Abs`.
- [x] D6 VERIFIED on 5556: Barbell Bench Press details show `Chest` / `Barbell` and TARGETS
  `Pectorals`, `Triceps`, `Deltoids`; the stretch exercise shows `Legs`.

## E. Instructions as steps

Reported: the Instructions block is one wall of text.

- [x] E1 `ExerciseInstructions.kt` (new) splits on lines first, then sentence boundaries, keeps
  existing bullet/number markers, and does not split abbreviations or decimals.
- [x] E2 `ExerciseInfoDialogs` renders one bullet per step with the cyan bullet and the same text
  style as the rest of the dialog.
- [x] E3 The splitter is pure and shared, so the detail dialog is the only renderer and every
  exercise gets the same treatment.
- [x] E4 VERIFIED on 5556: the assisted adductor stretch and Barbell Bench Press both show one
  bullet per sentence, with no lost text.

## F. Sliding navigation indicators

Reported: the bottom-nav highlight disappeared and reappeared on every tab change; the AI Coach tabs
did the same.

- [x] F1 `MainActivity` draws one bottom-bar indicator and animates its position, width and colour;
  Home shrinks it to a circle, the other destinations show a pill that fits the label.
- [x] F2 `AiCoachScreen` uses one sliding underline for AI Coach Chat / Routine Generator / Saved
  Routines instead of a separate indicator per tab.
- [x] F3 The destination content uses `AnimatedContent`; the workout snapshot is retained so the
  session does not rebuild during the enter/exit transition.
- [x] F4 VERIFIED on 5556: the pill moves to Exercises/Home and the underline moves between AI Coach
  tabs; the end states are correct and no flicker is visible.

## G. Home reorder, Last workout and transition

Reported: Home widgets could not be reordered; Last workout should expand in place with details.

- [x] G1 `HomeWidget` (new) gives every card a stable id. The saved order is merged with the current
  widget list, so an update can add a widget without dropping or moving the others.
- [x] G2 Long-press **anywhere on a card** starts a drag; no extra handle row. The order commits
  once on release, with a single snap.
- [x] G3 The order is stored in DataStore (`HOME_WIDGET_ORDER`) and survives a restart.
- [x] G4 `RecentWorkoutCard` expands/collapses in place: bold exercise names, one bullet per logged
  set with its load and reps, **See full history**, and an arrow that rotates smoothly.
- [x] G5 Tapping a scheduled workout slides/fades into the session and leaving reverses it.
- [x] G6 VERIFIED on 5556: dragging the Today card below the shortcuts/stats persisted across a
  force-stop and relaunch; Last workout expanded to `3/4 Sit-Up` with `Set 1 — 80 kg BW × 10 reps`
  and `Set 2 — 80 kg BW × 10 reps`, and the arrow pointed up.

## H. Body weight must not be rewritten retroactively

Reported (major): changing the profile weight changed older workouts' bodyweight and their
"isolated weight" tags.

- [x] H1 **Root cause:** sets written before the snapshot column existed carried `bodyWeightKg = 0`
  and the readers resolved 0 through the **current** profile weight. Every earlier session therefore
  moved with the profile, while the newest one looked right.
- [x] H2 Finishing a quick workout or a routine workout now stamps the final profile weight on every
  saved set before the session is written.
- [x] H3 Room schema 10 → 11. `MIGRATION_10_11` backfills `logged_sets.bodyWeightKg` with the latest
  weigh-in at or before the workout's end; if there is none, the earliest weigh-in; then the profile
  weight; then 75.0 kg. It only touches rows where the value is still <= 0.
- [x] H4 Both the migration and the finish-stamping are registered and covered by tests:
  `DatabaseUpgradePathTest` opens a real v10 database and checks the 10 → 11 backfill picks the
  weigh-in at the workout's date rather than today's weight.
- [x] H5 Profile edits now affect new workouts only; the body-weight timeline, volume and the
  isolated weight tags read the stored set weight.
- [x] H6 VERIFIED on 5556: a quick workout saved at 80 kg still showed `80 kg BW` on both sets after
  the profile was changed to 85 kg.

## I. Version, tests, lint, build

- [x] I1 `versionCode = 7`, `versionName = "2.1.0"`.
- [x] I2 `:app:testDebugUnitTest` — 460 tests across 53 classes, 0 failures.
- [x] I3 `:app:lintDebug` — 0 errors.
- [x] I4 `:app:assembleDebug` — 28.1 MB, package `com.aistudio.fitness.ironpulse`, versionCode 7,
  versionName 2.1.0.
- [x] I5 New tests: canonical exercise schema and seeder spellings, instruction splitter, Home widget
  order merge, and the direct 10 → 11 bodyweight backfill. Migration expectations in the three
  upgrade tests were moved to schema 11.

## J. Delivery

- [x] J1 Debug APK copied to the desktop as `IronPulse-v2.1.0-debug.apk`
  (28.1 MB, SHA-256 `17494746B601359BA8364C1697A460D1BC3972F37449F3C84A4E270F1AA17366`).
- [x] J2 `CHANGELOG.md` has the 2.1.0 entry; `README.md` has the version badge, the new features,
  schema v11 and the 460/53 test counts.
- [x] J3 `RELEVANTFILES.md` refreshed to the 2.1.0 state with a file map for this round, and this
  checklist appends Round 7.
- [x] J4 No commit, tag, push or GitHub release was made this round; the published v2.0.0/v2.0.1
  release APKs were not touched.

## K. Not verified on hardware

- [ ] K1 The startup prompt with an actually newer release (the installed 2.1.0 was the newest
  available; only the no-update path could be exercised on the emulator).
- [ ] K2 The Home → scheduled-routine transition (no routine was scheduled during the device pass;
  the quick workout path was used).
- [ ] K3 A real 10 → 11 upgrade on a device (the emulator's 2.0.1 build could not be upgraded in
  place because the debug APK has a different signature; the migration is covered by a real v10
  database test).

# Implementation Checklist — Round 8 (IronPulse 2.1.0, tester follow-up)

Source: tester feedback after installing the 2.1.0 build over 2.0.1 on their phone.

## A. Backup and workspace

- [x] A1 Backup to `A:\Projects\Archive\Backups\IronPulse\IronPulse 2.1.0 first round backup`
  (234 files, 6.5 MB).
- [x] A2 Reproduced on `ipwork` (port 5556): a real 2.0.1 debug build (HEAD `abbc5b3`) was installed
  first, then the delivered 2.1.0 debug APK over it in place, keeping its data. Both used the debug
  certificate, SHA-256 `c1fd411dc1da096fd12001ec5b71da212c91e13442ba289d2c8f36a72f0ed691`.
- [x] A3 Emulator 5554 and the physical device `DM9X8LFQYHSSQKIN` were never targeted. No keystore,
  password or signing material was read, printed or copied.
- [x] A4 The deliverable remains a debug APK. Published v2.0.0/v2.0.1 APKs were not modified; no
  commit, tag, push or GitHub release was made.

## B. `0KG` bodyweight after the update

Reported: after updating, all logged reps show `0KG`, including newer workouts; Progress shows a
bodyweight tag but tapping it shows only `0kg`.

- [x] B1 Reproduced the upgrade against a real v2.0.1 database. The 10 → 11 migration did backfill
  genuine zero `bodyWeightKg` rows; the remaining `0 kg` rows were `STANDARD_WEIGHT` sets whose
  `weight` is 0, which the UI rendered as external load.
- [x] B2 **First fault:** a custom exercise saved as a standard exercise at 0 kg was treated as an
  external weight, so bodyweight work read `0 kg`. Custom rows with `Bodyweight` equipment and only
  zero-load history are now retagged `ADDED_WEIGHT` when the database opens, so 0 means
  "bodyweight", not "0 kg".
- [x] B3 `ExerciseType.BODYWEIGHT` and `isBodyweight()` were added. `WorkoutMetrics.loadLabel()` and
  `effectiveWeightKg()` treat only known bodyweight types as bodyweight; an unknown type uses its
  own weight (default 0).
- [x] B4 **Second fault:** `availableAddedWeights` offered a `BW: 80 kg` tag for a zero-load standard
  set, `progressChartPoints` drew it, and the Progress filter then rendered that row as `0 kg`.
  `BodyWeightTimeline.isBodyweightTagCandidate()` / `matchesIsolatedWeight()` now restrict the tag
  to actual bodyweight sets, and the chart and filter use the same rule.
- [x] B5 **Third fault:** the DataStore profile weight defaulted to 75.0 and could shadow a positive
  Room weight. The default is now 0.0, `storedProfileWeightKg()` exposes the stored value, and
  `MainViewModel` merges both sources. `resolveBodyWeightKg()` prefers the stored value over the
  in-memory initial default in both finish paths.
- [x] B6 The repair is idempotent and runs on **every** open whatever the schema version:
  `WorkoutDao.repairMissingBodyWeights(profileWeightKg)` fills rows still <= 0 from the weigh-in at
  or before the workout end, then the earliest weigh-in, then the profile weight, ignoring a zero
  profile (`NULLIF(:profileWeightKg, 0)`).
- [x] B7 `ExerciseDao.retagCustomBodyweightExercises()` runs before `syncLoggedSetExerciseTypes()` in
  `DatabasePrepopulationCallback.onOpen`, so retagged rows get the right set type in the same open.
- [x] B8 VERIFIED on 5556: the on-open repair filled every zero snapshot to 80.0 and retagged
  `Tester Push-Up` to `ADDED_WEIGHT`. Home shows `80 kg BW` for both `Push-Up` and `Tester Push-Up`;
  Progress for `Tester Push-Up` shows `BW: 80 kg` and a `106.7 kg` 1RM; `Barbell Bench Press` shows
  only the `60 kg` tag, with no ghost `BW: 80 kg`.
- [x] B9 Regression tests: `BodyWeightRepairTest` (new), plus extensions to `WorkoutLoadTest` and
  `MonthlyExerciseAnalyzerTest`.

## C. Home's selected highlight

Reported: Home's selected highlight is much more transparent than the other bottom-nav buttons.

- [x] C1 **Root cause:** Home used an 18% cyan wash so its icon could stay cyan, while the other
  destinations used the full pill; against them it read as barely selected.
- [x] C2 Home now uses the same full `ElectricCyan` fill with a dark selected icon, keeping its
  circle identity while matching the strength of the other destinations.
- [x] C3 VERIFIED on 5556: Home's circle is the same cyan as the other destinations and remains
  visibly selected.

## D. Home widget drag: live reorder preview and edge auto-scroll

Reported: the drag looked rough and gave no clear preview of the new order.

- [x] D1 While a card is held, the list is laid out in `HomeWidget.previewOrder()`: the dragged
  card's own slot sits at the insertion index but is transparent, so the other cards animate aside
  with `animateItem()` and the gap under the finger is the order the athlete will get.
- [x] D2 The lifted card is a 2 dp `ElectricCyan` outline on a 1.02-scaled, 20 dp-elevated copy with
  an opaque `DarkBg` backdrop, so the gaps between its tiles no longer show the page and the
  selected widget is unmistakable.
- [x] D3 Holding within 88 dp of the top or bottom edge auto-scrolls at 280–1380 px/s by depth, via
  `listState.dispatchRawDelta` because the drag gesture holds the scroll mutex. Logged on device:
  61 frames × ~11 px consumed before reaching the end.
- [x] D4 The dragged card is an overlay above the `LazyColumn`, composed from the same
  `widgetContent` lambda as the slot; the slot keeps its height and is transparent. The overlay
  survives the source slot being scrolled out of composition (the earlier translated-item version
  disappeared on a long upward drag), and is clamped inside the viewport at both edge zones.
- [x] D5 The insertion index uses the finger plus the card geometry captured at drag start, so it
  keeps tracking after the source slot scrolls away; a `TextHandleMove` haptic fires whenever the
  slot changes; the Recent-workout expansion is hoisted so the floating copy reads the same state.
- [x] D6 On release, a 170 ms `FastOutSlowInEasing` tween glides the floating card into its slot
  before `moveToInsertion()` commits the order once; the slot stays invisible until it lands, so
  the card cannot flash at the old position.
- [x] D7 `HomeWidget.previewOrder()` and `HomeWidget.moveToInsertion()` are pure helpers; the tests
  cover re-inserting without loss or duplication, an out-of-range index, the card's own slot, and
  moving up and down with a hidden widget.
- [x] D8 VERIFIED on 5556: the gap moves live for upward and downward drags, the outline is visible
  all round, the backdrop hides the page, the card stays fully visible at the top and bottom edges,
  both edge auto-scrolls cross the list, drops settle, and the new order persisted through a cold
  restart.
- [x] D9 The old insertion-line drawing code and the unused imports were removed before the final
  build.

## E. Version, tests, lint, build

- [x] E1 `versionCode = 7`, `versionName = "2.1.0"` (unchanged: this is a fix to the same release).
- [x] E2 `:app:testDebugUnitTest` — 494 tests across 54 classes, 0 failures, 0 skipped.
- [x] E3 `:app:lintDebug` — 0 errors (68 warnings).
- [x] E4 `:app:assembleDebug` — 28.1 MB, package `com.aistudio.fitness.ironpulse`.
- [x] E5 No Room schema change this round; the on-open repair works on schema 11 installs and is
  covered by `BodyWeightRepairTest`.

## F. Delivery

- [x] F1 Debug APK copied to the desktop as `IronPulse-v2.1.0-debug.apk`
  (28.1 MB, SHA-256 `09644D6D56305414691283F05F1882E1B12CA45C200B9493EA5C2BA99D942079`).
  Superseded by the round-9 build below.
- [x] F2 `CHANGELOG.md` records the bodyweight fixes and on-open repair, the Home highlight and the
  live reorder preview/edge scroll inside the 2.1.0 entry.
- [x] F3 `RELEVANTFILES.md` refreshed to 494/54 with a round-8 file map.
- [x] F4 No commit, tag, push or release; the published v2.0.0/v2.0.1 APKs were not touched.

## G. Not verified on hardware

- [ ] G1 The reporter's own phone. Verification used `ipwork` with the same debug APK and the real
  2.0.1 → 2.1.0 upgrade path, not the physical tester device.
- [ ] G2 The 10 → 11 migration on a release-signed install (the published 2.0.1 is release-signed;
  the emulator upgrade used debug builds with the same certificate).

# Implementation Checklist — Round 9 (Profile weigh-in panel and Home footer)

Source: follow-up on the round-8 build.

## A. Profile weigh-in panel

Reported: the gap between the cards changed when **View all** was opened; the entries were separate
cards; opening should slide.

- [x] A1 **Root cause:** the collapsed summary and the expanded list were different `LazyColumn`
  branches. Every expanded entry was its own card with its own 16 dp gap, and the **Hide all** button
  made the heading row taller, centring the heading lower than in the collapsed state.
- [x] A2 The summary and the full log now share one list item (`weigh_in_logs_panel`). The panel keeps
  one slot, so the gap above and below it is the same in both states; `WeighInLogsPanel` animates
  between them with matching 280 ms `expandVertically`/`shrinkVertically` plus a fade, and the page
  below slides instead of jumping.
- [x] A3 The expanded state is one `Card` (`weigh_in_logs_card`) for every weigh-in, separated by a
  1 dp `DarkBorder` `HorizontalDivider` inset 12 dp. The rows keep their weight, type label, date and
  `delete_weigh_in_<id>` button; the card grows and shrinks with the number of entries.
- [x] A4 The heading row is `heightIn(min = 48.dp)` in both states, so **Hide all** no longer moves
  the heading or changes the heading-to-panel gap.
- [x] A5 `WeighInLogsPanelTest` (new, 2 tests): the summary opens into exactly one log card with a row
  for every entry, and the collapsed summary counts them all.
- [x] A6 VERIFIED on 5556: the heading and the 16 dp gaps sit in the same place collapsed and
  expanded; two weigh-ins render in one card with a divider; opening and closing animate; the page
  below slides smoothly.

## B. Home version footer

Reported: Home was the only tab without the build stamp; it should stay at the bottom and move with
the widgets.

- [x] B1 `AppVersionFooter()` is now the last `LazyColumn` item on Home (`app_version_footer`),
  after the reorderable widgets, so it is always below the last card and follows reorders.
- [x] B2 VERIFIED on 5556: scrolling Home to the end shows `IronPulse 2.1.0` under **Today's line**,
  above the bottom navigation.

## C. Version, tests, lint, build

- [x] C1 `versionCode = 7`, `versionName = "2.1.0"` (unchanged: still the same release).
- [x] C2 `:app:testDebugUnitTest` — 496 tests across 55 classes, 0 failures, 0 skipped.
- [x] C3 `:app:lintDebug` — 0 errors (68 warnings).
- [x] C4 `:app:assembleDebug` — 28.1 MB, package `com.aistudio.fitness.ironpulse`.
- [x] C5 No Room schema change this round.

## D. Delivery

- [x] D1 Debug APK copied to the desktop as `IronPulse-v2.1.0-debug.apk`
  (28.1 MB, SHA-256 `F77905ED08A72C488FC12BB928E6BF5467718F59649F758A3EC92D2FE5E10E34`).
- [x] D2 `CHANGELOG.md`, `README.md` and `RELEVANTFILES.md` record the weigh-in panel and the Home
  footer, with the counts refreshed to 496/55.
- [x] D3 No commit, tag, push or release; the published v2.0.0/v2.0.1 APKs were not touched.

# Implementation Checklist — Round 10 (Customize Home and portrait-only)

Source: follow-up request to make Home configurable, add a photo widget, and lock the app to
portrait.

## A. Widget manager and the widget model

- [x] A1 The existing `HomeWidget` enum is extended, not replaced. Each entry now carries a title, a
  one-line description, `defaultEnabled` and `customizable`; the original eight widgets stay
  default-enabled and the two new ones (`photo`, `goal`) are optional.
- [x] A2 `HomeWidget.defaultVisible()`, `defaultHiddenIds`, `resolve(order, hiddenIds)`,
  `available(visible)`, `add`, `remove` and `move` keep the page complete when a saved order is
  empty, contains an id this build no longer knows, misses a new widget, or names a removed one.
  `merge` still inserts every known widget; `resolve` filters the hidden set afterwards.
- [x] A3 The tune button in Home's top-right corner (`home_widget_manage_button`) opens a
  `ModalBottomSheet`. `HomeWidgetManagerContent` lists the cards on Home with **Up**, **Down** and
  **Remove**, then the available cards with their description and **Add**. Photo and goal controls
  appear inline only for those two widgets.
- [x] A4 Removing a card only adds its id to the hidden set; it never deletes workouts, weigh-ins,
  routines or any other underlying data. Adding a card back puts it before its default successor.
- [x] A5 A Home with every card removed is a valid empty state (`home_widgets_empty_state`) with an
  **Add widgets** button that reopens the manager.
- [x] A6 The existing long-press drag remains untouched; the manager's **Up**/**Down** buttons are the
  accessible alternative and both write the same order.

## B. Motivation Photo widget

- [x] B1 The card uses Android's photo picker (`PickVisualMedia`); no storage permission is added.
- [x] B2 `WidgetPhotoStore` copies the picked image into app-private `files/home_widget_media`, centre
  crops it to 16:9, downscales the long edge to a card-sized maximum, and writes JPEG through a
  staging file before renaming it into place.
- [x] B3 Import, replace and remove run under one `Mutex`, so two picks cannot race. A replacement
  writes the new file first and deletes the old one only after the new path is saved; removal clears
  the path and then prunes every unreferenced file in the widget directory.
- [x] B4 The store refuses to delete a path outside its own directory. `deleteAll` and
  `deleteUnreferenced` never follow a path outside it.
- [x] B5 A blank path, a file deleted from disk and an unreadable image all show the same recoverable
  placeholder with **Choose another**. A failed import shows a dedicated **Photo not saved** dialog
  instead of a crash.
- [x] B6 The photo can be replaced or removed from the Home card and from the manager. Removing the
  photo widget deletes its app-private copy.

## C. Weekly Goal widget

- [x] C1 The card counts this week's completed workouts against a target stored in DataStore,
  default 3, clamped to 1..7.
- [x] C2 The target is editable from the card's tune button (`WeeklyGoalDialog`) and from the
  manager's inline stepper (`WeeklyGoalStepper`), with the ends disabled.
- [x] C3 A reached goal says so instead of showing a negative count; the singular/plural copy is
  correct for one workout remaining.

## D. Persistence, reset and app-data clearing

- [x] D1 Order, the nullable hidden-id set, the photo path and the weekly target are stored in one
  DataStore file. `setHomeWidgetConfig` writes order and hidden ids in one atomic edit, so they
  cannot disagree after a crash.
- [x] D2 A `null` hidden set means "never customized" and keeps the optional widgets off; an empty set
  means the athlete enabled everything; explicit ids mean removed.
- [x] D3 **Settings → Home Widgets → Restore Default Home Widgets** opens a confirmation that names
  exactly what will be discarded (selection, order, weekly target, photo and its app-private copy)
  and says it cannot be undone. **Cancel** and **Restore Defaults** are separate buttons.
- [x] D4 Confirming removes only the four widget preference keys and unreferenced widget images.
  Workouts, weigh-ins, routines, profile, exercise library and unrelated settings survive.
  The result is reported back to Settings: success shows "Default Home widgets restored.", failure
  shows that the current setup was kept and the athlete can retry.
- [x] D5 **Delete App Data** clears the widget preferences and, under the photo mutex, deletes every
  app-private widget photo. The dialog copy now names the widget layout, customizations and saved
  widget photos.
- [x] D6 Preference write failures are caught and logged; the in-memory page stays usable and the
  next successful write or launch reads the last durable state.

## E. Portrait-only

- [x] E1 `MainActivity` declares `android:screenOrientation="portrait"` in the manifest. No layout or
  navigation branch was removed; the app simply stays in the orientation it was designed for.
- [x] E2 VERIFIED on 5556 with `accelerometer_rotation=0` and `user_rotation=1`: the display stayed
  `ROTATION_0` and the screenshot remained 1080x2400.

## F. Tests, lint and build

- [x] F1 `HomeWidgetTest` covers the optional widgets, default hidden set, resolve/add/remove/move,
  clamping at the ends and no-ops for absent or already-visible widgets.
- [x] F2 `WidgetPhotoStoreTest` covers 16:9 crop in both directions, unchanged already-correct
  images, staged writes, usable paths, cleanup with and without references, refusal to delete
  outside the directory, and no leftover `.tmp` file.
- [x] F3 `HomeWidgetPreferencesTest` covers the full reset round trip and proves an unrelated setting
  survives.
- [x] F4 `HomeWidgetManagerTest` and `HomeWidgetCardsTest` cover the manager's add/remove/reorder
  contract, inline photo and goal controls, the empty state, the goal dialog and the missing-photo
  fallback.
- [x] F5 `:app:testDebugUnitTest` — **536 tests across 59 classes, 0 failures, 0 errors, 0 skipped**.
- [x] F6 `:app:lintDebug` — **0 errors, 70 warnings**; the new files add no new warning category.
- [x] F7 `:app:assembleDebug` — 28.3 MB, package `com.aistudio.fitness.ironpulse`.

## G. Manual verification on `ipwork` (port 5556)

- [x] G1 The manager opened from Home's tune button and showed 8 cards on Home plus 2 available
  (Motivation Photo, Weekly Goal), each with its description.
- [x] G2 Adding and removing cards worked; removing all of them showed both the manager's empty
  state and Home's "Your Home is empty" state, and **Add widgets** reopened the manager.
- [x] G3 A gallery import produced a 16:9 JPEG in `files/home_widget_media`; replacing it deleted the
  old file and left exactly one; removing the photo widget emptied the directory.
- [x] G4 A deliberately corrupt PNG produced the **Photo not saved** dialog; choosing a valid photo
  afterwards succeeded. This exercised the unreadable-image path without a crash.
- [x] G5 Setting the weekly goal to 5 showed `1 / 5` and "4 workouts to go this week." on Home.
- [x] G6 Order, photo, goal and hidden set survived force-stop and relaunch. A manager **Down** move
  also survived a restart.
- [x] G7 Removing the week and today cards did not delete routines; adding today's card back showed
  the scheduled routine again.
- [x] G8 Settings reset: **Cancel** kept the photo and configuration; **Restore Defaults** brought
  back the eight default cards, deleted the widget photo, showed the success message, and left
  profile and workout data intact.
- [x] G9 Delete App Data returned to onboarding and left `files/home_widget_media` and
  `files/profile_media` empty. The pre-wipe app data was then restored from the root tar backup.
- [x] G10 No IronPulse crashes or ANRs appeared in logcat during the checks.

## H. Delivery

- [x] H1 Debug APK copied to the desktop as `IronPulse-v2.1.0-debug.apk`
  (28.3 MB, SHA-256 `78281C4B46890D1B75451C52685EFF079F5F85FA1E5E29C51F3403AC59DE1A00`).
- [x] H2 `CHANGELOG.md` records **Customize Home** and the portrait-only change inside 2.1.0.
- [x] H3 `README.md` documents the manager, both new widgets, the reset, the app-private photo copy
  and the portrait lock.
- [x] H4 `RELEVANTFILES.md` refreshed to 536/59 with a round-10 file map.
- [x] H5 No commit, tag, push or release; the published v2.0.0/v2.0.1 APKs were not touched.

## I. Not verified

- [ ] I1 Long-press drag was not successfully re-triggered through `adb input motionevent` /
  `draganddrop`; the manager reorder and the existing drag helpers' unit tests passed, but the
  gesture itself was not re-exercised on the emulator this round.
- [ ] I2 No physical device was used; all manual checks ran on the `ipwork` emulator on port 5556.

# Implementation Checklist - Round 11 (AI providers, heatmap date math and routine rest)

Source: the four-part request to fix the Progress heatmap, add six AI providers with model
selection, add per-routine-entry rest defaults, and audit Room while adding a provider-independent
AI tool-execution system.

## A. Workspace and device safety

- [x] A1 Worked in `A:\AIHarnessProjects\OpenCode\IronPulse-Release-1.2.1`; no commit, tag, push or
  release was made.
- [x] A2 Manual checks ran only on the `ipwork` emulator on port 5556. The physical device
  `DM9X8LFQYHSSQKIN` and `emulator-5554` were never targeted.
- [x] A3 The existing install and its data were upgraded in place; the app opened at Room
  `user_version = 12` with no migration crash and no crash or ANR in logcat.
- [x] A4 No keystore, signing material or password was read, printed or changed. The published
  v2.0.0/v2.0.1 APKs were not touched.

## B. Progress heatmap date math

- [x] B1 **Root cause:** the 12-month grid moved between dates with fixed 24-hour millisecond
  arithmetic. A local day is 23 or 25 hours long at a daylight-saving transition, so the result
  could land at 23:00 of the previous date or 01:00 of the next one. A Monday evening workout could
  paint Sunday's square, and a week could appear to have eight days or lose its month label.
- [x] B2 `ActivityHeatmap.startOfDay()` now builds local midnight with `Calendar`; `addDays()` uses
  `Calendar.DAY_OF_MONTH`; `mondayOf()` and `weeksEndingAt()` build the 53 week columns from those
  local midnights. `DAY_MS` remains only for durations, never for moving between calendar dates.
- [x] B3 The day key used by the grid, the 7-day Home heatmap, the week totals and the lifetime
  counter is the same `startOfDay()` value, so storage, aggregation and rendering agree.
- [x] B4 The Time/Volume meaning is unchanged: Time still saturates at 90 minutes, Volume at
  20,000 kg, and any day with logged sets keeps a visible floor even when duration or volume is 0.
- [x] B5 Tests cover same-day sessions, empty days, the window boundary, week totals, deleted and
  edited workouts, and both DST transitions in `America/New_York`. The transition week is checked
  for seven distinct local midnights, no duplicate, and a Monday start.
- [x] B6 VERIFIED on 5556 with the existing data: Progress rendered the 12-month heatmap, the
  Time/Volume switch and the Jul-Nov month labels without a crash.

## C. Six AI providers and model selection

- [x] C1 One shared AI layer: `AiService` is the only entry point, and `AiProvider` adapters exist
  for Google, OpenAI, Anthropic, OpenRouter, xAI and a custom OpenAI-compatible endpoint. The coach,
  routine generator, parser and monthly summary all call the same service.
- [x] C2 Each provider has its own persisted configuration: API key, model, base URL for the custom
  endpoint, tool mode and endpoint acknowledgement. A key is associated with its provider and is
  never reused for another one.
- [x] C3 Every provider has a model selector: live catalog discovery, a known/curated fallback where
  one exists, manual model ids, loading, empty and error states, refresh, and persistence. Google's
  default remains `gemini-3.5-flash-lite`; other providers require an explicit model.
- [x] C4 The selector reports model capabilities. Native tool calling is shown as supported,
  unsupported or unknown; the tool mode is selectable as **Auto**, **Native only** or **Text
  fallback**.
- [x] C5 "Save & test" performs a real generation request, not merely a catalog probe. Errors are
  normalized into configuration, authentication, permission, rate-limit, model-not-found, network,
  timeout, parse and provider categories, and raw response bodies are not shown.
- [x] C6 The API-key help dialog is provider-aware. Google keeps the AI Studio link, the five steps
  and the verified-phone-number warning; OpenAI, Anthropic, OpenRouter and xAI link to their own
  consoles; the custom endpoint explains that a local server may need no key.
- [x] C7 The key placeholder is provider-correct: `AIzaSy...` for Google, `API key` for the hosted
  services, and "optional for a local endpoint" only for the custom endpoint.
- [x] C8 VERIFIED on 5556: Google and OpenAI help dialogs showed their own instructions; the model
  dialog showed the live-catalog empty state for the custom endpoint and the missing-key error for
  OpenAI; provider selection and model state persisted across navigation.
- [ ] C9 No live provider generation or tool call was made: no provider credentials are configured
  in this environment. Protocol conversion and tool execution are covered by mocked fixtures only.

## D. Custom endpoint safety

- [x] D1 The custom URL is parsed and normalized once: only `http` and `https` are accepted,
  credentials in the URL and fragments are rejected, and `/v1` is added when missing. Chat and model
  URLs are derived from the same origin.
- [x] D2 Plain HTTP is accepted only for loopback and private-network hosts, with an explicit warning
  that prompts and the key are unencrypted in transit. Public HTTP is rejected.
- [x] D3 The first use of an endpoint shows a privacy/security confirmation naming the exact
  normalized URL, what is sent, and that the key goes only to that endpoint. Consent is stored
  against the normalized URL; changing the URL requires consent again.
- [x] D4 The custom endpoint may have no key. When one is set, it is sent only to that endpoint.
  Redirects are not followed and TLS certificate checks are never disabled.
- [x] D5 VERIFIED on 5556: typing `http://192.168.1.10:8080/v1` produced the HTTP warning and the
  first-use consent dialog. **Cancel** left the endpoint unsaved and no request was sent.

## E. Provider-independent tool execution

- [x] E1 `AiToolRegistry`/`AiToolDispatcher` expose five read-only tools:
  `search_exercises`, `get_exercise_details`, `list_exercises`, `get_routine` and `list_routines`.
  They read through the repository; there is no SQL, filesystem, network or code-execution tool.
- [x] E2 Arguments are validated before a handler runs: malformed JSON, missing required fields,
  wrong types, unknown tool names and fractional ids become structured tool errors the model can
  recover from, not crashes or visible exceptions.
- [x] E3 Results are JSON objects with a byte cap. A result over the cap is refused rather than
  flooding the context, and routine output includes each entry's `restSeconds`.
- [x] E4 `AiConversationEngine` runs at most 4 rounds and 12 executed calls, with a 90-second
  per-request timeout and one retry for retryable errors. Identical calls in one conversation are
  answered once from a cache. When the budget is exhausted it asks once more without tools so the
  athlete gets an answer built from what was already gathered.
- [x] E5 Native tool calling is used where the provider supports it. In **Auto**, a provider that
  rejects the tools field falls back to the constrained text protocol; **Native only** reports the
  error instead. A compatibility envelope is never shown to the athlete as prose.
- [x] E6 Cancellation is rethrown through `providerCall` and the engine; it is never converted into
  a retry or a visible provider error. Provider errors are sanitized.
- [x] E7 `AiToolExecutionTest` covers unknown tools, malformed and missing arguments, multiple calls,
  deduplication, byte caps, handler cancellation, native execution, text fallback, the call budget,
  the round limit, retry, timeout, outer cancellation and empty answers. `AiProtocolConversionTest`
  covers OpenAI, Anthropic, Gemini and compatibility conversion.

## F. Per-routine-entry rest defaults

- [x] F1 `RoutineExerciseItem.restSeconds` is stored in `saved_routines.exercisesJson`; the shared
  `Exercise` definition is unchanged, so the same movement can have a different rest in each
  routine entry.
- [x] F2 `0` means no routine default and keeps the timer manual. Values are clamped to `0..600`.
  `restSeconds` is omitted from JSON when 0, and routines saved before the field existed parse as 0.
- [x] F3 The routine editor shows a **Default rest after each set** control with -15/+15 and an
  **Off** action. The routine workout starts the rest timer automatically when a set is ticked and
  the entry has a non-zero default. Changing the timer by hand never rewrites the routine.
- [x] F4 `RoutineRestDefaultsTest` covers the JSON round trip, omission of zero, legacy JSON,
  clamping, two entries for the same exercise with different rests, a missing catalog exercise, and
  the rest value in the AI routine tool output.
- [x] F5 VERIFIED on 5556: setting a routine entry to `45s` persisted
  `"restSeconds":45` in `saved_routines.exercisesJson`; ticking its first set started the timer at
  `00:41` while the workout clock read `00:12`.

## G. Room audit and targeted fixes

- [x] G1 Room schema moved from 11 to 12. `MIGRATION_11_12` adds the hot-query indexes:
  `workout_sessions(startTime)`, `logged_sets(sessionId)`, `logged_sets(exerciseName)`,
  `logged_sets(timestamp)`, `saved_routines(createdAt)`, `body_weight_logs(timestamp)`,
  `chat_sessions(lastUpdatedAt)`, `chat_messages(sessionId)` and `chat_messages(timestamp)`.
- [x] G2 The same indexes are declared on the entities, so a fresh install and an upgrade have the
  same schema. No table or column was added or removed by 11 -> 12.
- [x] G3 Chat deletion is now one `@Transaction` that removes the messages and the session, so a
  process death cannot leave orphaned messages.
- [x] G4 The audit confirmed the repository remains the only DAO caller for app features; the AI
  tools read through it. Destructive migration is still limited to a downgrade. No nullability,
  foreign-key or concurrency change was needed beyond the chat transaction.
- [x] G5 `DatabaseUpgradePathTest` opens a real v11 database, runs 11 -> 12, checks every index and
  its column, and verifies existing data survives. The older v3/v6/v10 upgrade paths still pass.
- [x] G6 `BodyWeightRepairTest` now asserts `schemaVersion() >= 11` rather than a hardcoded 11, so
  it remains valid on schema 12.

## H. Copy and dead code

- [x] H1 User-facing AI copy no longer names Gemini for features that work with any provider:
  Settings, Progress, Profile, Log Workout, Create Routine and the coach dialogs were updated.
- [x] H2 The legacy `data/api/GeminiClient.kt` was removed. Production code had already stopped
  referencing it; its three obsolete tests were removed with it. The `GeminiSummary` entity,
  `gemini_summaries` table and legacy DataStore keys are retained deliberately so existing data
  keeps opening.
- [x] H3 Internal legacy names that are storage contracts were not renamed; only display copy and
  the unused client were changed.

## I. Tests, lint and build

- [x] I1 `:app:testDebugUnitTest` - **608 tests across 64 classes, 0 failures, 0 errors, 0 skipped**.
- [x] I2 `:app:lintDebug` - **0 errors, 70 warnings**; no new warning category.
- [x] I3 `:app:assembleDebug` - **29.23 MB**, package `com.aistudio.fitness.ironpulse`.
- [x] I4 The tests are JVM/Robolectric and mocked HTTP fixtures. They do not prove that a real
  provider accepts the requests; that is called out in section K.

## J. Manual verification on `ipwork` (port 5556)

- [x] J1 The final APK installed over the existing data and launched with no crash; Room opened at
  `user_version = 12`.
- [x] J2 Progress rendered the 12-month heatmap with the Time/Volume switch and the existing data.
- [x] J3 The Google and OpenAI API-key help dialogs showed provider-specific links, steps and
  warnings.
- [x] J4 The custom endpoint showed the HTTP warning and the first-use consent dialog; cancelling
  left it unsaved.
- [x] J5 The model selector showed a live-catalog empty state for the custom endpoint and a
  missing-key error state for OpenAI; manual ids remain available in both.
- [x] J6 A routine entry set to `45s` persisted in `exercisesJson`, and ticking a set auto-started
  the timer at `00:41`.
- [x] J7 No IronPulse crash or ANR appeared in logcat during the checks.

## K. Not verified

- [ ] K1 **No live provider request was made.** No Google, OpenAI, Anthropic, OpenRouter or xAI
  credentials were available, and the custom endpoint was not actually contacted. Native tool
  calling, model discovery, streaming-free generation and provider-specific errors are verified by
  mocked protocol fixtures only.
- [ ] K2 No physical device was used; all manual checks ran on the `ipwork` emulator on port 5556.
- [ ] K3 No release build or signing was performed, and no release APK was produced. The delivered
  file is a debug APK.

## L. Delivery

- [x] L1 Debug APK copied to the desktop as `IronPulse-v2.1.0-debug.apk`
  (29.23 MB, SHA-256 `C7F3A8A6A2406433768B56E6D04FD8AD24E30735E80C6DC14ABADCEDF15A719C`).
- [x] L2 `CHANGELOG.md`, `README.md`, `RELEVANTFILES.md` and `SECURITY.md` record the provider
  layer, model selector, custom endpoint rules, tool execution, heatmap fix, routine rest defaults
  and schema 12.
- [x] L3 `versionCode = 7`, `versionName = "2.1.0"`, Room schema 12, dataset version 4. No commit,
  tag, push or release; the published v2.0.0/v2.0.1 APKs were not touched.


