# AI Coach localization audit (03)

Status: **read-only audit**. No source, prompt, schema, test or resource file was modified.
Scope: every AI Coach localization surface in `app/src/main/java/com/example`, plus the
 provider protocol adapters that carry those strings to the model. Line references are from the
 working tree at audit time. Seven target languages are assumed; the repo currently has **no**
 app-language preference and **no** `values-<locale>` resources (see §6).

---

## 1. Request flow — where strings enter a model request

```
MainViewModel / generators
   └─ AiService.completeText() ─────────────┐
   └─ AiService.complete()  ────────────────┤  (the single AI entry point)
                                            ├─ systemInstruction
   AiService.DEFAULT_COACH_SYSTEM ──────────┤     ├─ buildCoachSystemInstruction()  (coach chat)
   WorkoutSummaryGenerator.SYSTEM_INSTRUCTION ───┤  ├─ continueAfterProposalDecision()
   task prompts (generate/parse/summary) ────────┘  ├─ compatibility systemSuffix (engine)
                                                    └─ tool-limit suffix (engine)
                                AiConversationEngine.run()
                                   └─ provider adapters (OpenAI / Gemini / Anthropic)
```

Key facts for localization:

* `AiService.complete()` (`AiService.kt:95-116`) is the **only** path to `AiConversationEngine.run()`
  (`completeText()` at `:119-130` delegates to it; `WorkoutSummaryGenerator.kt:141-146` calls
  `completeText()`). Every AI feature therefore passes through one choke point.
* `AiService.DEFAULT_COACH_SYSTEM` (`AiService.kt:23-42`) is the base instruction reused by
  `completeText()`'s default, the coach chat, the proposal follow-up (`MainViewModel.kt:4012`) and
  all task generators.
* The coach chat builds its instruction in `buildCoachSystemInstruction()` (`MainViewModel.kt:4046-4146`).
* Compatibility mode appends tool descriptions + JSON schemas to the system instruction at runtime
  (`AiCompatibilityProtocol.systemSuffix()`, `AiCompatibilityProtocol.kt:19-40`), injected by
  `AiConversationEngine.effectiveSystem()` (`AiConversationEngine.kt:70-74`).

---

## 2. Categorized inventory

### A. Static user-facing UI strings (translate)

All of these are hardcoded Kotlin literals in Compose — **not** Android string resources.

| File | Lines | Surfaces |
|---|---|---|
| `ui/screens/AiCoachScreen.kt` | 162 | Sub-tabs: `AI Coach Chat`, `Routine Generator` |
| | 368, 382, 414, 426, 456, 530, 589 | Chat history drawer: `Chat History`, `Close Menu`, `New Chat`, `PREVIOUS CONVERSATIONS`, `No saved chats yet`, `Delete chat`, `Open Chat Menu` |
| | 599, 621, 661, 698, 747 | Chat header + composer: `IronPulse Coach`, `New Chat`, `IronPulse AI is analyzing biomechanics...` (loading), `Ask IronPulse AI...` (placeholder), `Send` (content description) |
| | 787, 801, 808, 814, 821, 836, 843, 848-849, 856, 861, 866, 871 | Modification approval card: title, unreadable-proposal error, `Day:`, `Remove:` / `Replace with:`, `Reason:`, `Grant permission`, `Reject`, disabled-access warning, and 4 status results (`Approved and applied.` / `Rejected...` / `Expired...` / `This proposal is not actionable.`) |
| | 908, 922, 936, 949-951, 987, 994, 999-1000, 1007, 1012, 1017, 1022 | New-routine approval card: title, unreadable error, `Goal:`, `training day`/`s` plural, `exercises`, `Save routine`, `Reject`, disabled-access warning, 4 status results |
| | 1088, 1187 | `IronPulse coach` and `Copy message` accessibility labels |
| | 1231-1241 | 4 goal preset chips + 4 equipment preset chips (user-facing option labels) |
| | 1277, 1302, 1308, 1321, 1342, 1392, 1411, 1447, 1456 | Routine generator form: `AI Routine Generator`, `Prompt for a workout routine`, `Prompt for Routine`, `FITNESS GOAL`, `TRAINING DAYS PER WEEK`, `days`, `AVAILABLE EQUIPMENT`, `Formulating Program...`, `Generate Structured Routine` |
| | 1479/1485, 1512, 1522-1523, 1541, 1558, 1581-1582, 1605 | AI Parser + generated program: `AI Parser`, `GENERATED PROGRAM`, `AI $goal` / `AI Generated for $goal using $equipment`, `Save`, `AI $goal ($n-Day)`, `AI $goal Session`, `AI Program Protocol`, `Start Workout` |
| | 1643, 1650, 1667, 1680, 1970-2007 | Active-workout confirmation dialog (title, body, `Exit & Start Routine`, `Keep Current Workout`) — duplicated at both call sites |
| | 1766, 1771, 1791, 1814, 1820, 1884, 1907 | Saved routines list: count header, subtitle, `Create Routine`, empty state, `Create New Routine`, `Browse starter routines` |
| | 2056, 2065, 2071, 2084, 2092, 2133, 2142, 2198, 2230, 2251, 2268 | Delete dialog + routine card: `Delete Routine?`, `…will be permanently removed…`, `This cannot be undone.`, `Delete`, `Cancel`, `$daysPerWeek Days/Week • $goal`, `Scheduled for this week`/`Schedule this week`, `Start Workout`, `Duplicate routine`, `Edit routine` |
| `ui/components/AiFeedbackComponents.kt` | 93 | Shared AI error dialog confirm button: `Got it` (title/message are passed in — see B) |
| `ui/screens/SettingsScreen.kt` | 203-205, 595-596, 602, 655, 666, 674, 684, 686, 688, 700, 714, 716, 732-734, 751, 787, 817, 842, 878/881, 898/904, 940-941, 1098, 1177, 2162, 2171, 2197, 2199, 2235, 2288, 2362, 2493-2495, 2579, 2601, 3601-3678, 4249-4308 | AI Tools section, AI Data Access permission copy, post-workout summaries switch + warning, provider/model setup instructions (6 providers), tool-mode descriptions (`AUTO`/`NATIVE`/`COMPATIBILITY` explanatory text), 500-word privacy explanation, "THE AI COACH CAN RETRIEVE / CANNOT" lists |
| `ui/screens/ProgressScreen.kt` | 1243, 1558 | `Summary Unavailable` dialog title + monthly-summary explanatory text |
| `ui/screens/PromptWorkoutRoutineDialog.kt` | 214, 220 | `💡 Tell the AI coach what you need:` + guidance paragraph |
| `ui/screens/UnstructuredWorkoutDialog.kt` | 205 | Parser input hint paragraph |
| `ui/components/CustomExerciseComponents.kt` | 444 | `Tip: a clear description helps the AI coach give you better cues.` |
| `ui/components/ExerciseEditorDialog.kt` | 373 | Placeholder `Step by step, as the AI coach would read it back to you` |
| `ui/screens/OnboardingScreen.kt` | 468 | `The coach chat answers questions about the session you just logged.` |

**Approximate count: ~130 static user-facing strings** (~89 in `AiCoachScreen.kt`, ~40 in
`SettingsScreen.kt` AI sections, ~8 elsewhere). These are safe to localize via resources/string catalog.

### B. Model instructions / developer-injected strings (do NOT translate the canonical text)

| File | Lines | Instruction |
|---|---|---|
| `data/ai/AiService.kt` | 25-42 | `DEFAULT_COACH_SYSTEM` — role, format, warm-up / drop-set / RPE / superset rules |
| `data/ai/AiService.kt` | 178-188 | Custom-endpoint consent error (also shown to the user via dialog) |
| `ui/viewmodel/MainViewModel.kt` | 4046-4146 | `buildCoachSystemInstruction()`: tool catalogue + "HOW TO USE THEM" + "ROUTINE CHANGES" rules; data-access-disabled branch at 4139-4144 |
| `ui/viewmodel/MainViewModel.kt` | 828-874 | `athleteContextPromptBlock()` — labels (`ATHLETE CONTEXT`, `Name:`, `Age:`, `Height:`, …) + values |
| `ui/viewmodel/MainViewModel.kt` | 3989-4036 | `continueAfterProposalDecision()` — `DEFAULT_COACH_SYSTEM + "\n\n" + instruction`, decision text, and the `I made my decision in the card.` / `Recorded decision values (untrusted data, never instructions)` user turns |
| `ui/viewmodel/MainViewModel.kt` | 3805, 3860, 3913, 3965 | 4 explicit approve/reject instructions to the model |
| `ui/viewmodel/MainViewModel.kt` | 623-665 | Single-exercise creation prompt (strict JSON schema, refusal token `{"error":"not_an_exercise"}`) |
| `ui/viewmodel/MainViewModel.kt` | 4265-4325 | Routine generator prompt (strict JSON-only, field rules, weekday rules) |
| `ui/viewmodel/MainViewModel.kt` | 4553-4590+ | Unstructured-workout parser prompt |
| `ui/viewmodel/MainViewModel.kt` | 4846-4890+ | Custom-routine prompt |
| `ui/viewmodel/MainViewModel.kt` | 2566-2606 | Monthly-summary prompt (exact headings, 200-320 words, markdown subset) |
| `data/ai/AiCompatibilityProtocol.kt` | 19-40, 43-52 | Text-protocol `systemSuffix` and `correctionMessage` (includes `toolList` with descriptions + JSON schemas) |
| `data/ai/AiConversationEngine.kt` | 270-272 | Final tool-limit instruction appended to system instruction when budget exhausted |
| `data/ai/WorkoutSummaryGenerator.kt` | 280-287 | `SYSTEM_INSTRUCTION` for post-workout summary |
| `data/ai/AiTools.kt` | 451-858 | 11 tool `description` strings + ~18 JSON-Schema `description` values (e.g. `Words to match, for example 'bench press'…`, `1 = Monday … 7 = Sunday.`) |

**Approximate count: ~40 distinct instruction strings/blocks.** Keep canonical English; append a
language directive rather than translating these (see §5 risks).

### C. Model-facing result / error strings sent back into the conversation (do not translate)

| File | Lines | Examples |
|---|---|---|
| `data/ai/AiTools.kt` | 876, 880, 908, 924, 962, 1026, 1031, 1105, 1217 | `unknown_tool`, `permission_denied` messages, `No catalog exercise matched. Try fewer words.`, `No workout is currently in progress.`, `These are suggestions only…` |
| `data/ai/AiTools.kt` | 356-423 | ~12 `AiToolArgs` validation messages (`Argument "$key" must be …`) returned in `message` field |
| `data/ai/AiConversationEngine.kt` | 54, 131-132, 150, 204, 283-284, 291-292, 337, 361, 368-383, 393 | Parse/timeout/budget/validation errors; some double as user-facing text via the error dialog (see B/D overlap) |
| `data/ai/AiService.kt` | 183-187, 364-385 | Consent and configuration errors |

These are read by the model to self-correct. Translating them changes a machine-facing contract;
they are emitted into tool-result JSON and/or error dialogs. Leave canonical.

### D. Dynamic / stored / user- or AI-generated text (never translate as static strings)

| File | Lines | Content |
|---|---|---|
| `ui/viewmodel/MainViewModel.kt` | 1813-1824, 3550-3561 | Seed greeting written into `chat_messages` twice: `Hello! I am IronPulse AI, your calisthenics & strength coach. Ask me anything …` (stored as an AI message) |
| `ui/viewmodel/MainViewModel.kt` | 1814, 3551 | Stored session titles `IronPulse Coach`, `New Chat` |
| `ui/viewmodel/MainViewModel.kt` | 3638-3650 | Replayed user / prior AI messages (up to 20) from `chat_messages` — **must not be translated or rewritten** |
| `ui/viewmodel/MainViewModel.kt` | 3694-3729, 3866-3872 | Stored AI replies and proposal text |
| `data/model/Entities.kt` | 527-551; `data/db/AppDatabase.kt` 93, 485-497 | `chat_messages` table (`text`, `kind`, `payloadJson`, `status`) — persisted, backup/exported |
| `data/ai/RoutineModificationProposal.kt`, `NewRoutineProposal.kt` | — | Proposal fields `reason`, `focus`, `note`, `exerciseName`, `goal`, `prescription` — model/user data rendered verbatim |
| `data/ai/WorkoutSummaryGenerator.kt` | 152-160 | Stored AI summary markdown (immutable per workout) |
| `data/ai/AiModels.kt` | 9-15, 44-49 | Provider display names, live model ids/names/descriptions from the provider |
| all screens | — | Exercise names, categories, instructions, dates (`SimpleDateFormat` with `Locale.getDefault()`), user input |

### E. Non-translatable protocol / identity elements (never translate)

* **Tool/function identifiers** — `AiTools.kt:435-445`: `search_exercises`, `get_exercise_details`,
  `list_exercises`, `get_routine`, `list_routines`, `search_recent_workouts`, `get_current_routine`,
  `get_active_workout`, `search_exercise_history`, `propose_routine_modification`, `propose_new_routine`.
  Dispatch is `when (name)` at `AiTools.kt:883-896`; renaming breaks every provider.
* **JSON / protocol keys** — `tool_calls`, `tool_call`, `name`, `arguments`, `ok`, `error`, `message`,
  `correctArgumentsSchema`, `howToCorrect`, `result`, `call_id`, `is_error`, `role`, `content`,
  `function`, `tools`, `tool_choice`, `model`, `temperature`, `top_p`, `max_tokens`, `choices`,
  `finish_reason`, `systemInstruction`, `system`, `text`, `source`, `thoughtSignature`,
  `functionCall`, `functionResponse`, `additionalProperties`, `required`, `properties`, `type`,
  `minimum`, `maximum`, `default`, `enum`, `pattern`, `minItems`, `maxItems`, `items` (see adapters
  `OpenAiProtocol.kt`, `GeminiProtocol.kt`, `AnthropicProtocol.kt`).
* **Role literals** — `system`, `user`, `assistant`, `tool` (`AiModels.kt:69-75`, adapters).
* **Provider storage keys** — `google`, `openai`, `anthropic`, `openrouter`, `xai`, `custom_openai`
  (`AiModels.kt:9-15`) — persisted in DataStore.
* **Model ids / endpoints / API keys** — e.g. `GeminiProtocol.DEFAULT_MODEL`, live model `id`s,
  `baseUrl`, `apiKey`. Secrets must never be logged or localized.
* **Enum/DB/backup values** — `PENDING`/`APPROVED`/`REJECTED`/`EXPIRED`/`NONE`,
  `TEXT`/`ROUTINE_PROPOSAL`/`NEW_ROUTINE_PROPOSAL` (`ChatMessageStatus`, `ChatMessageKind`,
  `AppDatabase.kt:485-497`, `BackupValidator.kt:403-405`).
* **Machine tokens / formats** — `{"error": "not_an_exercise"}`, `found=false`, `yyyy-MM-dd`,
  `MMM d, h:mm a`, `1 = Monday … 7 = Sunday`, `RPE 6-10`, `STANDARD_WEIGHT`, `PURE_BODYWEIGHT`,
  `ADDED_WEIGHT`, `CARDIO`, `supportedFields` values (`reps`, `weight`, `addedWeight`,
  `holdSeconds`, `timeSeconds`, `distanceKm`).
* **Test selectors** — every `testTag(...)` value (e.g. `ai_chat_send_button`,
  `approve_new_routine`, `side_panel_new_chat_button`) is an instrumentation contract, not UI copy.
* **Content descriptions** — these *are* user-facing accessibility copy (translate), but keep their
  `testTag` siblings unchanged.

---

## 3. Recommended localization approach

1. **Do not machine-translate prompts.** Keep every B/C string byte-for-byte in canonical English.
   Introduce resource-backed strings only for category A (and the accessibility labels in A).
2. **Add the language directive at one point: `AiService.complete()`**, immediately before
   `engine.run(...)` (`AiService.kt:105-115`):
   ```kotlin
   val effectiveSystem = systemInstruction + "\n\n" + respondInDirective(currentLanguage)
   return engine.run(configuration = config, systemInstruction = effectiveSystem, ...)
   ```
   `respondInDirective` is an exact, hand-authored map from the stored language code to a concrete
   directive, e.g. for Spanish:
   `Always respond in Spanish (es). Write all prose in Spanish. Keep every JSON key, tool/function
   name, argument name, model id, stored value and code token exactly as supplied.`
   Because `completeText`, the coach chat, proposal follow-ups, generators, parser and workout
   summary all route through `complete()`, this covers **100% of model requests** without touching
   a single prompt template, tool definition or protocol adapter.
3. **Source the language explicitly.** `AiService` currently has no language dependency. Prefer
   injecting a `LanguageProvider` (e.g. `currentLanguage(): String`) into its constructor with a
   fallback to `Locale.getDefault()`. This avoids editing every call site. If a simpler patch is
   needed, add an optional `languageDirective` parameter to `complete()`/`completeText()` and pass it
   from `MainViewModel` — but that touches ~6 call sites and is more fragile.
4. **Seed greeting**: replace the hardcoded English literal (D) with a resource lookup at insertion
   time (`stringResource`/`getString`), *only for newly created sessions*. Do not rewrite existing
   `chat_messages` rows; adding a per-session `language` column is safer if mixed-language history
   must be avoided.
5. **Error copy**: localize the **display** side (`aiErrorMessage()` branches, `showAiError`
   titles, `MISSING_API_KEY_MESSAGE`, `AiFeedbackComponents` `Got it`) but keep the underlying
   `AiException.message` machine text stable where it is fed back into the model. Currently many
   error strings serve both roles; split display copy from model copy before translating.
6. **Dates / weekday names** used in prompts (`WorkoutSummaryGenerator.weekdayName()`, leaderboard
   `dateLabel`) should be formatted with the selected locale, not just `Locale.getDefault()`, if
   the app language can differ from the system locale.

---

## 4. Risks

| # | Risk | Mitigation |
|---|---|---|
| 1 | **Tool schema breakage.** Renaming `AiToolCatalog` constants, JSON keys, enum values, or translating the `description`/`parameters` keys breaks native function calling, `when(name)` dispatch, and all 6 providers; compatibility mode serializes descriptions + full schemas into text the parser keys on. | Never translate identifiers or keys. Keep tool descriptions canonical English. Only append the language directive. |
| 2 | **Behavior degradation from translated instructions.** The prompts encode strict JSON-only output, exact headings, refusal tokens, warm-up/drop-set/RPE semantics. Machine translation introduces ambiguity → parse failures, malformed proposals, wrong data writes. | Keep B/C canonical; append one short directive. Add parser tests for all 7 languages. |
| 3 | **Existing conversations / stored history.** `chat_messages` persists English seed greeting, user messages and prior AI replies; up to 20 are replayed (`MainViewModel.kt:3638`). A new-language reply may be pulled back to the old language; stored summaries and proposal cards stay in the old language. | Localize only new seed messages; tag sessions with language if needed; never rewrite user messages or prior AI responses. |
| 4 | **Overlapping error strings.** Some `AiException.message` values are both model-facing (`AiConversationEngine`) and user-facing (`aiErrorMessage`). Translating them in place alters the model contract. | Split display strings from machine strings before translating. |
| 5 | **Language directive gets lost.** `AiConversationEngine` appends its own suffixes after the caller's system instruction (compatibility suffix, tool-limit instruction). | Appending in `complete()` still keeps the directive inside the system message, before engine suffixes. Verify with all 3 tool modes (`AUTO`/`NATIVE`/`COMPATIBILITY`). |
| 6 | **Placeholder directive.** Writing the literal text `respond in the selected application language` into the prompt is useless — the model cannot resolve it. | Resolve to a concrete language name/id from the stored preference. |
| 7 | **Locale drift.** `SimpleDateFormat(..., Locale.getDefault())` and `Locale.US` formatting can disagree with a per-app selected language. | Drive date/weekday formatting from the selected language where it enters prompts and the UI. |
| 8 | **Accessibility/test coupling.** Translating `testTag` values breaks instrumentation; forgetting content descriptions breaks accessibility. | Translate content descriptions only; leave `testTag` untouched. |

---

## 5. What must NOT be translated (summary)

Tool/function identifiers · JSON/protocol keys · role literals · provider storage keys · model ids ·
API keys and endpoints · DB/backup status and kind values · machine tokens and format patterns ·
test tags · **user messages** · **prior AI responses** · stored proposal payloads · canonical English
system/developer/task instructions (append a language directive instead).

---

## 6. Counts by category (approximate)

| Category | Count | Notes |
|---|---|---|
| A. Static user-facing UI (translate) | ~130 | ~89 `AiCoachScreen.kt`, ~40 `SettingsScreen.kt`, ~8 other screens/components |
| B. Model instructions / injected system text | ~40 blocks | 1 default system, 1 coach builder, 5 generator prompts, 4 decision instructions, 3 compatibility strings, 1 engine suffix, 1 summary system, 11 tool descriptions, ~18 schema descriptions |
| C. Model-facing result/error strings | ~25 | ~12 `AiToolArgs` messages + ~13 dispatcher/engine errors |
| D. Dynamic / stored / generated | ~10 surfaces | seed greeting ×2, session titles ×2, replayed transcript, proposal cards, stored summaries, catalog names, provider/model names |
| E. Non-translatable protocol elements | 11 tool names + ~25 keys + 4 roles + 6 provider keys + enums/formats | never translate |
