# ArarAI physical-device validation

## 2026-11-20 — context-scaled Chat web-search evidence on SM-S901E

With the retained debug APK (`versionCode=29913385`) and Gemma 4 E4B set to
4,096 context tokens, a synthetic Chat web search returned a complete serialized
model-facing result of 3,491 characters against the 4,096-character per-call
budget, with three sources. LiteRT-LM completed at 2,758/4,096 context tokens;
the answer and source links were visible without a possible-incomplete-response
notice. The earlier 2,048-token run reached its 2,048-character evidence budget
and showed the possible-incomplete notice after native context usage exceeded
capacity. The 2,048-token original setting was restored and all three synthetic
web-search sessions were removed individually. The app was returned to the
launcher; its original first-install timestamp was preserved. The model's final
answer contained an unrelated factual inconsistency ("Android 7" versus its
sources' Android 17), so this validates evidence sizing and diagnostics, not
answer accuracy. See
`openspec/changes/archive/2026-11-20-scale-chat-web-search-evidence-budget/evidence/2026-11-16-sm-s901e-check.md`
for details.

## 2026-11-16 — possible context-capacity warning on SM-S901E

Debug APK SHA-256 `843599db0958c6ebfa9ad19950fdfff2e015f605ed6a5a89c90624782721e1a1`
was installed using `adb install -r` while ArarAI was not foreground. The
original first-install timestamp (`2026-10-04 22:04:26`, device local time) was
preserved. The app launched successfully, then the device was returned to its
launcher. No conversation or model setting was changed. The yellow notice's
native-generation path was not exercised on-device: it requires a new turn
reaching the model's context capacity. The synthetic Compose test was compiled
but not run on this data-bearing device because connected instrumentation tests
may erase app data.

## 2026-11-15 — Chat context boundary on SM-S901E

The later 10% headroom build (`29913066`, SHA-256
`7dd1f4c945b748e2d634f2eb3104c54e728beb642442abb160a30107b2790754`)
passed the quality gate and was installed without clearing app data. On the
unlocked device, temporarily changing the model context from 2048 to 1024
showed the “All previous messages are outside the context” indicator in an
existing Chat session after scrolling to the end. Restoring 2048 removed the
indicator. The 2048 setting was restored and no conversation messages were
changed. Native inference was not rerun, so the earlier input-overflow case is
not claimed fixed. See the change's device evidence for details.

The debug APK for `show-chat-context-history-boundary` was installed with
`adb install -r`, preserving the original first-install timestamp. A focused
synthetic Compose test and a pre-existing Compose control test both stopped
before assertions with `No compose hierarchies found in the app` while the
device was at its secure lock screen. JJ subsequently confirmed a manual
in-history divider check on 2026-11-16; the original instrumentation attempt
remains unverified. See the archived change's
`evidence/2026-11-15-sm-s901e-check.md` for the APK identity and observations.

## 2026-11-15 — web-search context-limit experiment on SM-S901E

Gemma 4 E4B with reasoning and web search reproduced the missing final answer
at exactly 2048/2048 cumulative native conversation tokens. An A/B build with
a 600-character model-visible web-search reference returned an answer at
1936/2048, but the fixed reduction removed potentially useful evidence and
was rejected as the product behavior. The normal 1800-character normalized
reference was restored. The app instead reports likely context exhaustion when
the cumulative native count is near the configured capacity. See the
`clarify-incomplete-chat-response` change evidence for the observations and
build identities. On the first restored build, the same synthetic question
again ended at 2048/2048 with no final answer; the actionable message was
visible when reasoning display was off. Its placement before long visible
reasoning was verified in the final debug APK `202611151133` on SM-S901E:
the same question reached 2048/2048, and the context message appeared above
the reasoning without changing the user's display preference. The synthetic
session was deleted afterward.

## 2026-11-15 — incomplete-response message on SM-S901E

The user-reported E4B Chat turn reached the runtime completion callback but
had no final answer after a tool call. The device showed a 2048-token context
setting and last-turn metrics of 535 prefill and 78 decode tokens; those
last-phase counters could not measure cumulative context usage. A later native
measurement on the same reproducible scenario reached exactly 2048/2048 tokens,
confirming context exhaustion; the earlier conclusion was wrong. After the full gate passed
(924 unit tests, lint, builds, 11 OpenSpec items), debug APK `202611142356`
(SHA-256 `23d0ae58ba235efc51082935678f592fb952561a9624cbc409f9f17db1aadaae`)
was installed with `adb install -r`. The first-install timestamp was preserved.
Reopening the existing conversation displayed the specific tool-without-final
message instead of claiming a context-limit cause. A new model turn and the
near-capacity branch were not exercised on-device. See
`openspec/changes/archive/2026-11-16-clarify-incomplete-chat-response/evidence/2026-11-15-sm-s901e-incomplete-response.md`
(evidence SHA-256
`2e14190599a05c57ea36e704f2d7c89bb1ea534a185c3aa07be581b092c8b41c`).

## 2026-11-14 — default-on tool switches on SM-S901E

Debug APK `202611142116` (SHA-256
`474125c60bcced32054a0872f79f627b2f3beb542a7f8986d1cd096e422ae3b4`)
was installed with `adb install -r` on the retained SM-S901E, preserving the
original first-install timestamp. The full quality gate passed with 921 debug
unit tests. Assistant configuration → Tools showed Shared memory and Local
calculator available and enabled. The memory card directed users to Context
for viewing and editing saved memories. Both switches responded to explicit
opt-outs and were restored to on after testing. This was a UI check; model
inference was not repeated. See
`openspec/changes/archive/2026-11-16-add-shared-conversation-memory/evidence/2026-11-14-sm-s901e-tool-switches.md`
(evidence SHA-256
`448af4055b6915507945dff6c300678556328183541e712cfba1c63d2eb9d86d`).

## 2026-11-14 — shared memory on SM-S901E

On the retained SM-S901E (Android 16), Gemma 4 E4B IT LiteRT-LM with debug APK
`202611141638` (SHA-256
`6ebb5f176faee7d2cd1b24c5f193217e37d195aa81352c7f3cbe3eb34deb0439`)
passed manual UI add/edit/delete, an explicit model-driven memory write, and
recall in a new Chat session after a process restart. The APK was installed
with `adb install -r`; the first-install timestamp was unchanged. The synthetic
memories and Chat sessions were removed afterward. Voice Chat and physical
capacity rotation were not tested. Detailed sanitized observations are in
`openspec/changes/archive/2026-11-16-add-shared-conversation-memory/evidence/2026-11-14-sm-s901e-memory.md`.
That evidence file's SHA-256 is
`73bf3240a88549b544cbad6569d141ad502ee0fe6c0b1a5bcc0ae25f011843a7`.

## 2026-10-18 — E2B native stream cancellation and reload

On the connected SM-S901E (Android 16), debug APK `202610181748` (SHA-256
`76bdc64c79bf946b33ce1ff42ae6aedfd51a6107994a939ad74defb5f92d3242`)
passed a focused physical instrumentation test with the installed Gemma 4 E2B
artifact and synthetic text: complete generation, cancellation after the first
token, native reload, and another complete generation. AndroidJUnitRunner
reported `OK (1 test)` in 52.578 s. The app and instrumentation APKs were
updated with `adb install -r` and `adb install -r -t` and run through
`am instrument`, avoiding a package uninstall; the 6.0 GiB model directory
remained present. See the archived change's dated `evidence/2026-10-18-closure.md`
for build identity and outstanding Voice/widget/service-lifecycle coverage.

JJ also reported two successful audio-via-Chat turns, one without transcription
and one with. These are not a dedicated Voice Chat cancellation/reload matrix.

## 2026-10-18 — E4B image low-memory result on SM-S901E

JJ tested Gemma 4 E4B image turns on the retained SM-S901E (Android 16) with
the current debug app, a temporary 512 px image variant, and an isolated
pre-widget `main` build (`c9de4eb`, `com.jesjobom.ararai.abmain`, APK
`202610181532`, SHA-256
`75e1cc9c1b10e34732b7d3678b3a1ed0e0d47e87647ae2ac241f5d3993f47ad1`).
The isolated app used the same verified E4B artifact and did not replace the
retained app. On pre-widget `main`, one image yielded a description before the
app closed and another yielded no description; Android recorded two
`LOW_MEMORY` exits. Both imported images were normalized to a 1024 px longest
side. The 512 px variant also remained unreliable: a context-2048 turn yielded
a response but the app then closed. E2B image inference was reported working
on the retained app.

Conclusion: E4B image inference with the present LiteRT-LM configuration is
not reliable on this SM-S901E. The pre-widget reproduction makes widget code
an unlikely primary cause; it is not evidence of a universal E4B limitation.
Full sanitized observations and build identities are in
`openspec/changes/archive/2026-10-18-harden-model-runtime-and-authoring-reliability/evidence/2026-10-18-chat-image-lmk.md`.
After the A/B test, the isolated app was uninstalled and the widget-enabled
debug APK `202610181550` (SHA-256
`9ef72c02bc18551c2d33c7510fd92e1e5dd97a4b1dcafade45c2ff3a77cded3d`)
was installed over the retained app with the original 1024 px image limit.
The E2B/E4B artifacts and widget database remained present.

## 2026-10-11 — staged-authoring foreground-service race

On SM-S901E (America/Toronto), repeated widget-authoring closes were traced
to `ForegroundServiceDidNotStartInTimeException`: a terminal state stopped
`WidgetAuthoringService` before a queued foreground start was acknowledged.
Both notification presenters now send a final refresh, and the service
promotes before consulting the latest session state. Targeted transition
regressions and the broad JVM/detekt/lint/debug-build gate passed. APK
`202610112137` (SHA-256
`9e33b72e7fd25005bf2310194bf271c370937a9eb779d0a668f31b7971b2c7bc`)
was installed with `adb install -r`; the device reported
`lastUpdateTime=2026-10-11 21:40:39` local time. This verifies installation,
not a completed model-driven authoring run after the fix. Sanitized crash
evidence is filed under the resumable-authoring OpenSpec change.

Use this matrix for release candidates and changes that touch inference, native
libraries, media, lifecycle, permissions, or performance. Use only synthetic
prompts and media; never attach private conversations, logs, or user files.

## Record before testing

- Date and tester:
- Git commit and app version:
- APK source (local build or CI run):
- Device model, Android version, build number, RAM, and free storage:
- Battery level and charging state:
- Ambient/start device temperature when available:
- Model name, artifact hash/version, runtime, and acceleration policy:
- Skipped checks and reason:

## Automated device gate

Connected Android instrumentation may uninstall the target package during
cleanup and permanently erase app-private models, preferences, conversations,
and widget state. Never run this gate on a retained or personal installation.

1. Connect a disposable arm64 emulator/device with USB debugging enabled and no
   application data to retain.
2. Run `adb devices` and confirm exactly the intended device is authorized.
3. Run
   `./gradlew -Pararai.allowDestructiveConnectedTests=true connectedDebugAndroidTest`.
4. Retain the generated test report, but inspect it before sharing to ensure it
   contains no private device data.

The instrumentation suite checks manifest permission/backup configuration, a
real `ContentResolver` provider import, Activity stop/resume without downloading
a production model, and the isolated QuickJS runtime boundary.

## QuickJS widget runtime foundation

### Self-service release-candidate validator

When the development environment cannot retain an ADB connection to the
physical device, build and transfer this APK:

```sh
./gradlew assembleReleaseCandidate
scripts/verify-runtime-validation-apk.sh
```

Install `app/build/outputs/apk/releaseCandidate/app-releaseCandidate.apk` on a
supported arm64 device. Because the release candidate uses development signing
and the normal application ID, Android may require uninstalling an installed
copy signed by a different key; back up no private data for this validation and
do not remove an installation whose local data must be retained.

The release-candidate APK exposes a second launcher named **ArarAI Runtime
Validation** / **Validação do Runtime ArarAI**. Open it, tap **Run validation
matrix**, keep the activity in the foreground, and then copy or share the JSON
report. Review the report before sending it because it contains device and build
identifiers. It contains no prompts, credentials, JavaScript source, arbitrary
exception text, or stack traces.

Accept the self-service run only when `overallPassed` and `environment.accepted`
are both `true`, all 12 cases pass, `buildType` is `releaseCandidate`,
`supportedAbis` contains `arm64-v8a`, and both artifact hashes are nonzero. The
report records per-case duration and process PSS before/peak/after. Retain the
complete JSON as the evidence for OpenSpec tasks 1.2, 1.3, and 6.3.

This launcher executes the equivalent physical runtime/adversarial matrix from
inside the optimized application. Android does not permit an ordinary app to
start its own `androidTest` instrumentation package, so the ADB-driven suite
below remains available as an additional path rather than a prerequisite for
self-service validation. Host-native ASan/UBSan remains the evidence for raw
malformed UTF-8 at the private byte boundary; the public Android API accepts
Kotlin strings and the physical matrix validates malformed JSON and bounded
UTF-8 data.

APK assembly and a successful artifact check complete only preparation task
6.5. They do not complete physical tasks 1.2, 1.3, or 6.3 without a passing
exported report from an arm64 device.

### Accepted QuickJS foundation result — 2026-09-05

JJ ran the self-service validator on a Samsung SM-S942W with Android 16/API 36
and `arm64-v8a`. The report matched the distributed release-candidate APK SHA-256
`dbd660ec667760be23f3fb156b4089141a09d81c493678d8633adf6ce3d593e4`
and recorded the 1,071,696-byte QuickJS library SHA-256
`93a1c0716fe5a4596f3a29e2ca37e6a4b59134d1e713215212d7ff2fb5810e31`.

All 12 cases passed. The first data-only call completed in 15 ms, infinite-loop
termination and recovery completed in 55 ms, caller cancellation and recovery
completed in 26 ms, and the 50-isolate recovery case completed in 27 ms. Process
PSS was 65,524 KiB before the cold call and the highest sampled value was
100,864 KiB after the final two-phase case. Forbidden globals, prototype/host
access, imports, mutation, nondeterminism, malformed requests, output growth,
recursion, allocation pressure, cancellation, retained globals, sanitized
errors, and two-phase isolation all returned their expected bounded outcomes.

The canonical evidence is checked in at
`openspec/changes/archive/2026-09-05-add-sandboxed-javascript-widget-runtime/evidence/2026-09-05-samsung-sm-s942w.json`.
The received report file SHA-256 was
`5f5f160235d943713ba7c3e4c520fc9e77f0f151af294b98559620989da7e7c7`.
This result satisfies physical tasks 1.2, 1.3, and 6.3 for the foundation.

### ADB-driven instrumentation

Run the complete debug device suite first:

```sh
./gradlew -Pararai.allowDestructiveConnectedTests=true connectedDebugAndroidTest
```

Then run the focused runtime suites against optimized targets:

```sh
./gradlew \
  -Pararai.allowDestructiveConnectedTests=true \
  -Pararai.appInstrumentationBuildType=releaseCandidate \
  :app:connectedReleaseCandidateAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=com.jesjobom.ararai.widget.runtime.WidgetRuntimeCoordinatorInstrumentedTest

./gradlew \
  -Pararai.allowDestructiveConnectedTests=true \
  -Pararai.quickJsInstrumentationBuildType=release \
  :quickjs-runtime:connectedReleaseAndroidTest \
  -Pandroid.testInstrumentationRunnerArguments.class=com.jesjobom.ararai.quickjs.QuickJsSandboxInstrumentedTest
```

Record the device model, Android/API version, ABI, build SHA and app version,
cold execution time, peak process memory, timeout and cancellation latency,
repeated-isolate result, APK delta, and packaged native ABI. Confirm ordinary
control flow and Unicode data-only arguments; immutable inputs and fresh
planning/render isolates; blocked constructor/prototype traversal, dynamic
evaluation, imports, host reflection, network, storage, process, clock, and
random access; bounded output, recursion, allocation, and infinite loops;
caller cancellation; sanitized errors; and successful recovery after every
failure class.

Do not mark OpenSpec tasks 1.2, 1.3, or 6.3 complete from APK assembly alone.
They require the recorded physical arm64 execution above.

## Managed widget vertical slice

The automated gate validates repository transactions, unique-work policy,
execution leases, provider fakes, proposal capture/validation, consent, cached
presentation decoding, URI policy, and a complete local-fake lifecycle. It does
not validate real local-model proposal quality or Android background behavior.

For OpenSpec tasks 9.3 and 12.4, first run the local **Tool-calling diagnostic**
for every candidate model. Suite v13 keeps five isolated schema cases
(`stage_feasibility_schema`, `stage_algorithm_schema`,
`stage_call_function_schema`, `stage_plan_function_schema`, and
`stage_render_function_schema`) followed by `complete_synthetic_pipeline`.
Every case must pass on the exact model/APK pair before adding
`widget_authoring_pipeline_v1` to that model's checked-in catalog entry. The
report remains local until explicit copy/share and contains no prompt, algorithm,
fragment, assembled source, tool arguments, provider content, exception, stack
trace, or credential. A complete-pipeline failure reports only its controlled
stage/code plus aggregate callback count and argument bytes per capture tool.
Its `attemptFailures` sequence records only stage, stage-local attempt number,
controlled code, and argument byte count. Feasibility failures distinguish
JSON/root, exact four-field set, display message, schedule, tool selection,
outcome contract, and resource limit without including the rejected value.
Successful and non-stage terminal cases use null stage/code values.

Suite v13 also exposes three one-generation feasibility probes separately from
that gate: `feasibility_full_natural`, `feasibility_compact_natural`, and
`feasibility_compact_explicit`. Their reports add sanitized UTF-8 input sizes,
estimated input characters, a context SHA-256, and monotonic lifecycle timings
for first generation event, tool capture, terminal event, watchdog, method
return, and cleanup overrun. They never include the prompt or context text.
These probes diagnose context/prompt/cleanup effects; passing one probe is not
model eligibility evidence. It additionally exposes `algorithm_natural`, an
isolated production-like algorithm probe that starts from an application-owned,
normalized achievable feasibility artifact. It uses the natural request and
production algorithm context, validates the callback with the production
parser, and reports the same sanitized input/lifecycle signals. This separates
an algorithm-stage native stall from a missing callback, a transport/parser
failure, or a structurally invalid algorithm without invoking a provider.

Debug builds also expose **Export raw diagnostic** after completion. This is a
separate, explicitly confirmed sidecar containing exact stage instructions,
effective context, schemas, and captured tool argument strings. It may contain
the user prompt and generated source. Use it only for local model/schema
diagnosis, review before sharing, and never substitute it for the sanitized
eligibility report. The file is replaced under app cache on each export, is
excluded from backup, and the control is absent from release builds. A round
with no callback has no model argument string to export.

Suite v13 additionally exposes `complete_pipeline_compact_natural`. It runs the
production-like pipeline alone, with the natural request and production compact
feasibility context, without first running the schema matrix or a standalone
probe. Force-stop and thermally normalize the device before selecting it. A
pass characterizes the cold end-to-end path but does not replace the complete
matrix required for model eligibility.

Suite v14 adds `algorithm_reload_natural`, a debug-only isolated probe that
loads the selected model, performs the same atomic unload/reload used at the
production feasibility-to-algorithm boundary, and then runs exactly one natural
production-like algorithm generation from the normalized feasibility fixture.
It distinguishes reload lifecycle correctness from feasibility variability and
from the algorithm callback itself without granting model eligibility.

Suite v15 changes that probe and the complete pipeline to use the bounded
generation-recovery policy. After the first generation, the app unloads the
model and leaves it unloaded until three consecutive five-second samples show
thermal status `NONE`, battery temperature no higher than 32 degrees C, process
PSS no higher than 1 GiB, at least 20 percent system memory available, and no
Android low-memory signal. The wait is cancelable and times out after three
minutes; timeout leaves the engine unloaded and ends the attempt. A successful
gate reloads the fixed authoring profile before the next stage or repair. The
`algorithm_reload_natural` wire name remains stable, but in suite v15 it means
`unload + recovery gate + reload + algorithm` rather than immediate reload.

### 2026-09-25 suite-v15 recovery-barrier validation

- Tester: JIA DEV, automated over ADB.
- Device: Samsung Galaxy S22 (`SM-S901E`), Android 16 / API 36, arm64-v8a.
- Artifact: debug app version `v202609250850`, SHA-256
  `9b0887a6f57b6dcaac6573aa52ce01bc09ccbf5452d53c738ef83fdcb6a9dc82`.
- Cold isolated `algorithm_reload_natural`: **pass** in 93,378 ms. Initial
  model load took 18,619 ms. The engine closed in 1,557 ms, PSS fell from
  about 4.11 GiB to 252 MiB, and three ready samples completed the recovery
  gate in 10.1 seconds at 24.8 degrees C with PSS between 203 and 254 MiB.
  Reload took 19,012 ms, the algorithm conversation was created in 3,191 ms,
  and the model produced a valid terminal callback after 54,328 ms.
- Cold `complete_pipeline_compact_natural`: **controlled failure** in 253,128
  ms. The first feasibility callback was rejected only for
  `invalid_feasibility_display_name`; its repair produced a captured callback.
  Before the next generation, the engine closed and PSS fell from about 4.26
  GiB to about 200 MiB. Battery temperature initially rose to 34.9 degrees C
  after unload and reached only 32.8 degrees C before the three-minute gate
  timeout. The gate emitted `engine_recovery_finished outcome=timed_out`, did
  not reload the model, and left the engine unloaded.
- Interpretation: unload/recovery/reload sequencing and memory release are
  physically validated. The barrier prevents a new generation while its
  thermal policy is unsatisfied. The current 32-degree/three-minute policy can
  terminate a screen-on multi-stage authoring run even after memory has
  recovered, so this is negative end-to-end eligibility evidence rather than a
  successful complete-pipeline qualification.

Every complete-pipeline report also includes one sanitized lifecycle record per
stage attempt: stage, stage-local attempt, repair flag, controlled outcome,
first generation event, tool capture, terminal event, watchdog, method return,
and post-watchdog cleanup overrun. A timeout with no callback is therefore
distinguishable from invalid captured output. These records contain no prompt,
context, generated argument, exception text, provider result, or source.

Debug builds now add sanitized native runtime events under the
`ArarAI.LiteRtLm` Logcat tag. Lines beginning with `runtime event=` include a
process-local request/resource ID, active-generation count, event duration or
outcome, thread count, RSS KiB, swap KiB, and Android thermal status when
available. The event sequence covers engine initialization/reuse, conversation
creation/reuse, request submission, first/terminal model callback, cancellation,
close, and final cleanup. `concurrent_generation_detected` means more than one
native generation was active at once. These lines exclude model identifiers and
paths, prompts, generated content, tool arguments, exception messages, provider
data, and stack traces. Correlate them by monotonic order with the sanitized
per-stage `ArarAI.WidgetDiagnostic` lifecycle lines; do not infer stage identity
from a runtime request ID alone.

For a physical A/B comparison, force-stop ArarAI and let the device return to a
recorded thermal baseline before each probe. Launch the app, select exactly one
probe, copy/share its report after completion, then force-stop again. Do not run
the complete matrix immediately before a probe. The UI isolates the requests,
but only the external force-stop and thermal check establish a cold process.

On a debug APK, the same sanitized case and attempt metadata is available under
the `ArarAI.WidgetDiagnostic` Logcat tag. With the app process running, capture
one diagnostic repetition from a terminal with:

```bash
adb logcat -c
adb logcat -v threadtime ArarAI.WidgetDiagnostic:I ArarAI.LiteRtLm:D '*:S' > ararai-widget-diagnostic.log
```

Stop with Ctrl+C after the report appears. This filtered log is supplementary;
the copied/shared JSON remains the canonical evidence. Neither path includes
generated arguments or raw validator/native exception text.

After that gate, test the eligible artifact independently in English and
Portuguese. Record the exact prompt separately from the sanitized diagnostic,
model ID and artifact hash, app/build hash, stage timings, total generation
time, generation outcome, validation outcome, and time. Cover valid
creation, a complete edit, malformed/impossible behavior, disabled Wikipedia,
cancellation/navigation away, and a request for an arbitrary HTTPS endpoint.
Confirm every stage uses a fresh capture-only conversation, no normal Chat
session appears, no intermediate artifact is saved, and an unverified model
leaves authoring unavailable while its other declared workloads remain intact.

For task 9.4, confirm one Wikipedia widget and exercise:

- manual refresh and its canonical article link after an explicit tap;
- one periodic WorkManager execution, recording the actual inexact delay rather
  than treating the selected interval as an exact wall-clock promise;
- force-stop/process recreation followed by list/detail restore;
- network loss, controlled failure with retained stale content, then recovery;
- schedule replacement with exactly one remaining unique work definition;
- disable, verifying both manual and background execution stay blocked;
- confirmed deletion, verifying source/revisions/cache/observations/runs are
  gone and late work cannot recreate the widget; and
- process/runtime evidence that the background worker did not construct or load
  LiteRT-LM.

For the events-by-date correction, create a fresh widget from “show one random
Wikipedia event for today” in Portuguese and English. Confirm the proposal uses
`wikipedia_on_this_day@1` with numeric local month/day, the rendered card shows
one event year and event text rather than a date-index page, repeated manual
refreshes select only returned event items, and the link opens a canonical
related Wikipedia article only after a tap. Also verify normal Chat/Voice use
`wikipedia_on_this_day` for dated historical events and `wikipedia_pages` for a
direct biography or concept lookup; combined Wikipedia calls must stop at three
within one turn.

Record timestamps, final status, selected revision, sanitized run outcome,
Wikipedia host, and WorkManager state. Do not capture authoring prompts, complete
JavaScript source, provider response text, credentials, headers, or unrelated
local data in shared evidence.

Current status (2026-09-13): suite-v2 evidence below is retained as historical
transport characterization. The first physical suite-v3 run used debug APK
SHA-256 `4c0667b9f2c4e9f2bf9d56a5b1854c93158326ce48223ddd53121aa7b07984b8`
and E4B artifact SHA-256
`0b2a8980ce155fd97673d8e820b4d29d9c7d99b8fa6806f425d969b145bd52e0`
on the Samsung SM-S942W. Model loading and the feasibility/call/plan/render
isolated cases passed; the isolated algorithm case failed with
`tool_call_parsing`, and the complete case captured 4,428 aggregate argument
bytes before returning the then-opaque `pipeline_invalid`. No timeout or raw
model content was reported. Suite v4 then ran on the same device and E4B
artifact with debug APK SHA-256
`c9d111a1507fa8e3af891fe8692ea559c8a3b3814926c5ed3d1a264ed62deaea`.
It reproduced the four isolated passes and the isolated algorithm
`tool_call_parsing` failure. The complete case localized all three captured
callbacks and all 4,428 argument bytes to `submit_widget_feasibility`, ending
after the initial attempt and two repairs with controlled stage/code
`feasibility`/`invalid_schema`. The report file SHA-256 was
`2b2e1b4b5d8c2f2ad5868b6d7c02366d1b9d03f890a664ffac707d9a71cb02ca`.
Suite v5 then ran on the same device and E4B artifact with debug APK SHA-256
`8a5c1cdc31e8ba08d936905d4bbda64569a0c25e791bf08b530ec7b5e41e842e`.
It reproduced the four isolated passes and isolated algorithm
`tool_call_parsing` failure. The complete pipeline made three feasibility
callbacks totaling 3,564 argument bytes, ended
`feasibility`/`invalid_feasibility_shape`, and never reached algorithm. The
report file SHA-256 was
`00de6eee43d9f5e77e98e2ad3e0682f31f78f78be343359a35a656413bf867f3`.
Suite v6 then ran on a Samsung SM-S901E (Android 16/API 36) with E2B artifact
SHA-256 `181938105e0eefd105961417e8da75903eacda102c4fce9ce90f50b97139a63c`
and debug APK SHA-256
`2b54d64bd76e7c57bf9fdb47dafb59fcd94058c713f89a1dfde483b67fc60b8e`.
All five isolated cases passed. The complete pipeline made two feasibility
callbacks totaling 2,655 argument bytes: attempts one and two failed the
explicit outcome contract, then attempt three returned no artifact. The final
controlled stage/code was `feasibility`/`missing_artifact`; the JSON evidence
SHA-256 was
`c7f335a66555157e5ad23b7a11e768c6cc6d1dae5e1602d2b048d0245982707a`.

Suite v7 makes the feasibility outcome invariants explicit in the stage prompt,
allows feasibility to select the minimum capabilities before freezing them for
later stages, and gives every controlled repair code a specific correction.
Its first physical run on the same SM-S901E used E4B artifact SHA-256
`0b2a8980ce155fd97673d8e820b4d29d9c7d99b8fa6806f425d969b145bd52e0`
and debug APK SHA-256
`493abb50a14d9af7697cb3045871f1313dd8cfdf9524a04f3a4dbde5e8b441dd`.
Feasibility, algorithm, call, and plan isolated cases passed, but progressive
thermal throttling while the device was on wireless power caused the render
case to reach its 90-second watchdog with no callback. The suite intentionally
aborted before the complete pipeline. At collection time the app used about
4.3 GiB PSS, battery was 46.3 degrees C, skin was 48.2 degrees C with thermal
status 4, and AP temperature was 62.2 degrees C. The JSON evidence SHA-256 was
`0cb5b3bf05c7ccd4fc167b457c7b338c9bc2e67d9079d0b92fb0d84dd3eca98d`.
This run characterizes the thermal failure and is not model eligibility
evidence. A second suite-v7 run therefore started with the device cool and off
external power, using the same APK and E4B artifact. Model loading completed in
16,814 ms and all five isolated cases passed, including render. The complete
pipeline reached feasibility: attempt one made one callback with 738 argument
bytes but failed `invalid_feasibility_outcome`; repair attempts two and three
both reached their watchdog without a callback. The final controlled
stage/code was `feasibility`/`timed_out`, with total complete-pipeline duration
223,306 ms. At collection time the app used about 4.27 GiB PSS, battery was
41.9 degrees C, skin was 44.4 degrees C with thermal status 3, and the device
remained off external power. The sanitized JSON and filtered Logcat SHA-256
values were respectively
`86f61c56da379e707e24c6a8d52670e771c3f0041eed2fcb195fb85b77b13489`
and
`326926b6b0520477e24c8d6bb4704a4e4514e5fe42f880407ede4371747432ed`.
This completed run is valid negative eligibility evidence for the E4B artifact
and suite-v7 APK pair.

Suite v8 replaced the ambiguous random-event request with a deterministic,
explicitly feasible request and changed feasibility guidance to choose an
outcome before filling outcome-dependent fields. It used the same SM-S901E and
E4B artifact with debug app version `202609130218` (version code `29821338`)
and APK SHA-256
`fe681e228778b1ea709cad9e74c4988b575ac749cb61d10b9763cc970d085d83`.
The first run loaded the model in 16,318 ms and began the third isolated case,
but Android terminated the process under system memory pressure before the
pipeline ran. `ApplicationExitInfo` classified PID 4098 as
`reason=LOW_MEMORY`; this interrupted run is stability evidence only. The
filtered Logcat, exit-info, and event-log SHA-256 values were respectively
`4cc8028bed74c8df4bcf718aec6e2e552cb4f027913aac0a686777468f6ea662`,
`7edeffafad672bbfc685054eb84dce3bdcbc893693914f87c0cb5a026a54d2f2`,
and
`2428e155a18e6c871557e0042fbb75f344857a09bc858ac529c13c364b85c6f2`.

A clean suite-v8 retry followed after Android killed cached background
processes. Model loading completed in 15,471 ms and all five isolated schemas
passed in 10,071, 10,226, 8,322, 8,290, and 8,379 ms. The complete-pipeline
telemetry recorded one 361-byte feasibility callback, while all three attempt
outcomes reached the watchdog before producing an acceptable artifact. It
ended with controlled stage/code `feasibility`/`timed_out` after 334,955 ms and
never reached algorithm. This is an improvement over suite v7 because the prior
`invalid_feasibility_outcome` did not recur, but it is still a pipeline failure,
not eligibility evidence. At collection time the app used about 4.22 GiB PSS,
including about 3.51 GiB attributed to graphics, with about 0.91 GiB system
memory available. The device was off external power; battery was 44.2 degrees
C, skin was 45.7 degrees C at thermal status 4, and AP temperature was 57.2
degrees C. The sanitized JSON and filtered Logcat SHA-256 values were
respectively
`b27441a786ddefaed705b62296b17d920903a514147453abc8e3e294ac2131f7`
and
`8a7f9eaf8093ab99c6dbbb2b745b3ab8021f216954531454d467223ed3c06585`.
The E4B artifact therefore remains ineligible for staged widget authorship.
Suite v9 is the current operational matrix. It preserves the isolated and
complete cases but makes application context declare create/edit mode and map
natural random/varied selection to the deterministic runtime seed API. Its
complete case uses the behavior-only Portuguese request "Mostre um evento
aleatório da Wikipédia para o dia e o mês de hoje. Atualize o evento a cada
hora." A physical run on the same SM-S901E and E4B artifact used debug app
version `202609131106` (version code `29821866`) and APK SHA-256
`64777ecc49b463ec0f3fbbbbcbe0d61d65a26279688b0ba3191383c4c7c1501b`.
The device started off external power at thermal status 0 with battery at 26.1
degrees C. Model loading completed in 16,206 ms and all five isolated schemas
passed in 9,887, 14,497, 10,371, 10,415, and 42,643 ms. The natural complete
pipeline produced no feasibility callback in any of its three attempts and
ended with controlled stage/code `feasibility`/`timed_out` after 417,944 ms.
At collection time the app used about 4.09 GiB PSS, including about 3.35 GiB
attributed to graphics, with about 0.87 GiB system memory available. Battery
was 43.1 degrees C, skin was 45.4 degrees C at thermal status 3, and AP
temperature was 58.9 degrees C. The sanitized JSON and filtered Logcat SHA-256
values were respectively
`6685912aff878d1cff22f2150c3bad59cbbfe8c3628d82f4ea2ba727415494ac`
and
`152afddc324d956346ac0345415dbdb55adf78a2b0dc2aabdd6e318f35fdc8cd`.
This is valid negative eligibility evidence for the natural instruction and
suite-v9 APK/context pair. The suite-v8 evidence and hashes above remain
immutable historical results for their exact APK/context pair.

Suite v13 is the current diagnostic implementation. It retains the suite-v12
four-field feasibility decision and adds the isolated production-like algorithm
probe plus sanitized per-attempt lifecycle telemetry to complete-pipeline runs.
The application still derives protocol metadata, enablement, eligible tool
versions, deterministic runtime grants, allowlisted presentation grants, and
terminal normalization. The suite-v10 through suite-v12 physical evidence below
remains immutable for each exact APK and context pair.

The first physical suite-v13 `algorithm_natural` probe used the SM-S901E,
debug app version `202609200141`, APK SHA-256
`c550a70afb22a99e9bfa816b428ab2922af94e961a2e3ff86fd084a91f9cf966`,
and E4B artifact SHA-256
`0b2a8980ce155fd97673d8e820b4d29d9c7d99b8fa6806f425d969b145bd52e0`.
Model load passed in 17,665 ms. The isolated generation produced one 540-byte
callback at 15,450 ms, reached its terminal event at 16,397 ms, and returned at
16,398 ms without watchdog or cleanup overrun. The production parser rejected
the captured artifact as `algorithm`/`invalid_algorithm`. Sanitized evidence is
`artifacts/ararai/ararai-widget-diagnostic-v13-e4b-algorithm-natural-cold-1.json`
with SHA-256
`587c8e1c6179ba113e66fa75d337e963ea9a9764f364a881e03fe4754cd3d65b`.

Two later debug-only raw exports on the same APK/model pair further
characterized the instability. One round captured no callback; its local raw
artifact is
`artifacts/ararai/ararai-widget-diagnostic-v13-e4b-algorithm-natural-raw-no-callback.json`
with SHA-256
`43bcc0f2f7527508017e6cb128fbf6c1c2cb9c2e6eb38e639c1fc5ddf239d2f6`.
The next round captured an otherwise coherent two-step algorithm. Its
`tool_call` selected the frozen `wikipedia_on_this_day@1` capability correctly,
but the following `transform` repeated `contractVersion: 1` despite having a
null tool ID. Because a transform cannot invoke a tool, that value conveys no
authority and should be normalized away rather than invalidating the artifact.
The local raw artifact is
`artifacts/ararai/ararai-widget-diagnostic-v13-e4b-algorithm-natural-raw-transform-contract-version.json`
with SHA-256
`a4e4f9c956092bc515ef8bf5524f73a55b5729b6fe41e6a1f80a962282f476e2`.
These runs remain negative model-eligibility evidence until the revised parser
and full physical gate pass.

The revised parser was then installed incrementally on the same SM-S901E with
debug app version `202609212333` (version code `29834133`) and APK SHA-256
`d16115322b10445715c1527b5746b2a8ff902298abc458594eba25fc164653ac`;
the existing approximately 6.0 GiB app data directory and E4B artifact were
preserved. The device began the cold `algorithm_natural` probe at 57% battery
and 27.3 degrees C. Model loading passed in 16,866 ms and the isolated algorithm
stage passed in 16,558 ms. This closes the parser regression demonstrated by
the raw transform metadata above. It is positive evidence for the isolated
algorithm stage only; the complete physical pipeline remains the model
eligibility gate before enabling the catalog capability.

The subsequent cold `complete_pipeline_compact_natural` gate on the same
app/model pair did not pass. It started at 38% battery and 26.6 degrees C;
model loading passed in 16,946 ms, then the pipeline ended after 238,582 ms as
`pipeline_invalid` at `algorithm`/`timed_out`. Feasibility first returned the
full user instruction as its 202-byte display name, was rejected as
`invalid_feasibility_display_name`, and repaired successfully. The first
algorithm callback was 734 bytes and used derived labels `month` and `day` as
runtime inputs on the Wikipedia tool step instead of the granted `local_time`
runtime capability, so it remained `invalid_algorithm`; its repair emitted no
callback. The 90,000 ms watchdog returned only after 177,407 ms, recording an
87,407 ms cleanup overrun. At collection the device was at 29% battery, 39.4
degrees C, thermal status 3, and approximately 4.24 GiB PSS. The debug-only raw
export SHA-256 was
`0c382fa2b9e8dda157c123408a01b60a490f8997952200ba2e45fd2dd6ca1c44`.
This confirms that non-tool metadata normalization fixed the isolated artifact
but does not address derived runtime aliases or the native cancellation delay.
The follow-up implementation removes `runtimeInputs` from the model-facing
algorithm schema and normalized artifact, accepts and discards the field only
for legacy wire compatibility, and derives runtime authority exclusively from
the frozen feasibility envelope. Physical revalidation is intentionally
pending; this change has not yet been installed or rerun on the device.

The first physical complete-pipeline rerun after that simplification used debug
app version `202609220849` (version code `29834689`) and APK SHA-256
`5092f4bc034c1b3bcbef401bde8c5f26dcdb3ec6bbc1d50e672a28fa401da262`.
The model correctly stopped emitting `runtimeInputs`, but both the initial and
repair algorithm callbacks omitted `contractVersion` from the otherwise
registered `wikipedia_on_this_day` tool call and were rejected as
`invalid_algorithm`. The debug-only raw export SHA-256 was
`70f0be289ae47de69a724fe89d31b6e1e952101c02837c6c6611f5b2ab9d496e`.
The follow-up implementation therefore removes tool version from the model
contract and resolves it by tool ID from the frozen feasibility envelope.
Physical revalidation used debug app version `202609220912` (version code
`29834712`) and APK SHA-256
`96a85115f0f146097f5b87752c72ca8223fd5c877c8839a8e98654eb881ebfe1` on
the same SM-S901E with its approximately 6.0 GiB app data directory and E4B
artifact preserved. The isolated `algorithm_natural` probe passed: model load
completed in 18,669 ms, the callback was captured at 25,616 ms, the first
generation event arrived at 28,896 ms, and the stage returned normally after
31,056 ms without watchdog or cleanup overrun. This is positive physical
evidence that omitting model-authored `contractVersion` and resolving the exact
registered version from the frozen envelope works in the production parser.

The following cold `complete_pipeline_compact_natural` gate still failed after
347,035 ms as `pipeline_invalid` at `algorithm`/`timed_out`. Feasibility first
returned the full 202-byte instruction as its display name, was rejected as
`invalid_feasibility_display_name`, and repaired successfully. Both algorithm
attempts then produced no callback and no first generation event. Their 90,000
ms watchdogs returned after 129,650 ms and 138,682 ms, with cleanup overruns of
39,650 ms and 48,682 ms respectively. Unlike the prior failure, no algorithm
artifact reached the parser, so this run neither identifies another schema
incompatibility nor contradicts the successful isolated version-derivation
probe. It confirms that complete-pipeline E4B eligibility remains blocked by
native generation/cancellation reliability; production widget activation must
remain disabled.

The debug-only runtime-observability follow-up used app version
`202609222208` (version code `29835488`) and APK SHA-256
`80a4acaae2ae337df1cd0f528de78dc068fdb91febe6181e19b112afe2508e8e`.
Before installation, the focused engine/authoring tests, the complete debug
unit-test suite, Spotless, Detekt, Android lint, and debug assembly all passed.
The APK was installed over the existing app so its model data remained intact.
The isolated `algorithm_natural` probe passed again: model load took 17,718 ms
and the case completed in 21,609 ms.

The subsequent process-cold `complete_pipeline_compact_natural` run failed
after 318,546 ms as `pipeline_invalid`. Feasibility first repeated the full
instruction as the display name, then repaired successfully. Both algorithm
attempts produced no captured arguments and timed out. Runtime telemetry showed
one engine initialization (19,315 ms) followed by reuse, a maximum of one
active generation, and no `concurrent_generation_detected` event. This rules
out an engine reload and overlapping authoring generations in this run.

The telemetry instead showed progressive native slowdown and memory/thermal
pressure. Conversation creation increased from 2,619 ms for initial
feasibility to 8,628 ms for its repair, then 24,779 ms and 26,862 ms for the
algorithm attempts. The first algorithm attempt was submitted after 25,651 ms,
then reached the 90-second watchdog with no model callback. Native cancellation
returned in 77 ms, but the eventual model error arrived at 119,019 ms and
conversation close required 31,201 ms. The repair behaved similarly:
submission at 27,992 ms, no callback, 79 ms cancellation, model error at
123,830 ms, and 35,375 ms close. During the run the process-reported swap grew
to approximately 554 MiB, thermal status rose from 0 to 4, and battery
temperature reached 43.5 degrees C. The evidence does not prove whether thermal
throttling, memory pressure, or a native LiteRT-LM lifecycle defect is the
primary cause, but it narrows the failure to cumulative sequential native
generation/resource behavior rather than application-level engine reload or
parallel requests. The 40,999-byte debug-only raw report SHA-256 was
`7d952198034575187ebb4964f3e2a915b7e763e2daca0f6ae06265f55d47b80e`.
Production widget activation remains disabled.

The lifecycle-retention follow-up used debug app version `202609232357`
(version code `29837037`) and APK SHA-256
`a27e05fd42a194e3b89c79572e482bf0563c237cf22a2b0c46ac5bbae1192cdf`.
The discarded-resource registry now uses weak identity references rather than
retaining every closed native conversation wrapper for the process lifetime.
Runtime checkpoints were expanded with total/native PSS, native/Java heap,
available system memory, and Android's low-memory indication. Before device
installation, the focused engine tests, full debug unit suite, Spotless,
Detekt, Android lint, debug assembly, and `git diff --check` passed.

The process-cold isolated `algorithm_natural` probe passed in 19,489 ms after a
14,793 ms model load. Its conversation close completed in 374 ms rather than
the previous 31--35 seconds. Native heap fell immediately from 973,404 KiB to
852,019 KiB (121,385 KiB), while total PSS fell by 6,021 KiB. This confirms
that `Conversation.close()` releases a repeatable native allocation and that
the application no longer keeps the discarded wrapper strongly reachable.

The cold complete pipeline still failed in the algorithm stage. Initial
feasibility completed and closed in 2,723 ms, reducing native heap from
974,058 KiB to 852,721 KiB and total PSS by 69,992 KiB. The next conversation
still required 26,569 ms to create, produced no callback, and timed out; close
took 10,833 ms and reduced native heap by 121,283 KiB. Its repair likewise
required 25,783 ms to create, produced no callback, timed out, and closed in
2,384 ms with a 121,392 KiB native-heap reduction. Thermal status rose from 1
to 3 and swap reached approximately 523 MiB. Roughly 83 seconds after the
failed pipeline had completed, Android killed the foreground process with
`ApplicationExitInfo` reason `LOW_MEMORY`; this was a system SIGKILL, not an
application exception. The change therefore removes one real leak and greatly
improves close latency, but does not eliminate LiteRT-LM's cumulative memory,
swap, conversation-creation, and no-callback degradation. Production widget
activation remains disabled.

The next implementation adds an explicit model-lifecycle boundary between an
accepted `achievable` feasibility result and algorithm generation. The runtime
atomically unloads and reloads LiteRT-LM with the unchanged 4,096-token,
temperature-0.2 text-only authoring policy, then publishes the replacement
session before the algorithm request can start. The pipeline exposes a distinct
reload progress state, records sanitized `engine_reload_started` and
`engine_reload_finished` lifecycle events, and returns a controlled model-load
failure if the replacement cannot be published. Terminal `unachievable` and
`needs_clarification` outcomes do not reload the model.

Local validation passed the focused reload/pipeline regressions, the complete
debug unit suite, Spotless, Detekt, Android lint, debug assembly, strict
OpenSpec validation, and `git diff --check`. The resulting debug APK is version
`202609242133` (version code `29838333`) with SHA-256
`87570dc9b5fa257d078d623c4281e332171fb49d1c01d33b5a51c5f775367a09`.
Per the requested validation boundary, this build was not installed or run on
the physical device. Task 11.26 retains that physical comparison, and no model
catalog capability or production widget activation is enabled.

Physical validation first installed that build over the previous debug app on
the SM-S901E while preserving model data. The cold complete pipeline began at
thermal status 0 with AP/battery/skin at 28.3/27.7/28.6 degrees C, app PSS
232,666 KiB, and swap PSS 169 KiB. Model loading completed in 17,423 ms. The
initial feasibility callback was rejected as
`invalid_feasibility_display_name`; both repairs then timed out without a
callback. The controlled result was `pipeline_invalid` at
`feasibility`/`timed_out` after 240,020 ms with one captured callback. Because
feasibility never became achievable, this run correctly emitted no
`engine_reload_started` event and did not exercise the new boundary. At result
collection thermal status was 3, AP/battery/skin had reached approximately
62.1/40.7/44.1 degrees C, app PSS was 4,256,369 KiB, and swap PSS was
436,871 KiB.

To isolate the boundary without repeating feasibility repairs, suite v14 added
`algorithm_reload_natural`. The focused test, Spotless, Detekt, Android lint,
and debug assembly passed before installation. The resulting debug app version
was `202609242150` (version code `29838350`) with APK SHA-256
`72770c346437fa3a9b8ae4f808a99d6920e2b2cd50a1ab1342747f09c346db5e`.
The force-stopped probe began at thermal status 0 with AP/battery/skin at
38.0/34.3/34.4 degrees C, app PSS 238,472 KiB, and swap PSS 265 KiB.

The initial engine load completed in 18,173 ms. The atomic reload then closed
that engine in 1,276 ms, reducing PSS from 4,119,813 KiB to 277,793 KiB and
native heap from 391,116 KiB to 14,901 KiB. The replacement engine initialized
in 16,107 ms and `engine_reload_finished` reported success about 18,241 ms after
reload start. The algorithm conversation was created in 5,762 ms with exactly
one active generation, materially faster than the 18--29 second accumulated
conversation creation observed in the failed complete pipeline.

The fresh-engine algorithm still produced no model callback before its
90-second watchdog. The case ended after 112,459 ms as
`algorithm_reload_natural`/`case_timeout`, with no tool capture and a 3,971 ms
cleanup overrun. Cancellation completed in 249 ms; conversation close completed
in 2,310 ms and reduced native heap by 121,486 KiB. Thermal status rose to 3;
final AP/battery/skin were 58.2/41.0/43.6 degrees C, app PSS was 4,212,260 KiB,
and swap PSS was 385,622 KiB. This proves that the new unload/reload boundary
works, serializes ownership, and releases the previous native model allocation,
but it does not resolve the E4B algorithm no-callback failure. The blocker is
therefore not explained solely by retained conversations or a stale engine;
the single fresh algorithm workload still reaches severe memory/swap/thermal
pressure. This remains negative eligibility evidence, and production widget
activation stays disabled.

The first suite-v12 cold complete-pipeline run used the SM-S901E and the E4B
artifact SHA-256
`0b2a8980ce155fd97673d8e820b4d29d9c7d99b8fa6806f425d969b145bd52e0`.
The debug app version was `202609132302`, version code `29822582`, and APK
SHA-256
`6ea38c49028d386ef99a3c4d28f82627647d120002e66beaee88f3c1c1b55bd5`.
No schema case or standalone probe ran first. The nearest pre-run baseline was
thermal status 0 with AP/battery/skin at 28.5/29.1/29.5 degrees C; after install
and before launch the app had no process, battery was 43%, and the device was
off external power. Model loading passed in 18,046 ms.

The simplified feasibility contract advanced the pipeline beyond the phase
that blocked suite v11. The first 202-byte callback copied the natural request
into `message`, exceeding the application-owned 80-character display-name
limit, and was rejected as `invalid_feasibility_display_name`. The scoped
repair returned a valid 140-byte achievable decision with a shorter display
name, one-hour interval, and `wikipedia_on_this_day`; the application then
derived the remaining envelope and advanced to algorithm generation.

The initial algorithm callback was 734 bytes and failed `invalid_algorithm`.
The raw evidence shows two concrete structural causes: non-tool steps omitted
the required nullable `toolId` and `contractVersion` fields, while the tool step
invented `month` and `day` as runtime-input identifiers instead of using the
registered `local_time` input. Its one scoped repair produced no callback and
timed out. The case ended after 243,874 ms as `pipeline_invalid`, with controlled
final stage/code `algorithm`/`timed_out`, three total callbacks, and an observed
load-plus-case duration of about 261,920 ms. This is material progress in model
compatibility, but remains negative eligibility evidence; no catalog capability
is enabled.

At result collection the device was thermal status 3 with AP/battery/skin at
59.4/41.4/44.3 degrees C, battery 37%, and app PSS/RSS/swap PSS at about
4.24/3.84/0.41 GiB. The explicitly exported on-device raw sidecar was 42,918
bytes with SHA-256
`fb8eaa840eb3dd1038889e3ba4ae1bff267c7f2041bcc3efedeaea0cf0c00ff0`.
The archived copy adds one terminal newline and is
`artifacts/ararai/ararai-widget-diagnostic-v12-e4b-complete-pipeline-cold-raw.json`
with SHA-256
`94807fb7c6352fa9130444768869aaa132aaf6e46d9309bcccadfe878073897c`.
The five-line sanitized report artifact is
`artifacts/ararai/ararai-widget-diagnostic-v12-e4b-complete-pipeline-cold.log`
with SHA-256
`629143d16ea089f0fdd9580d08481881c5bdeee0455c8935737815856e3785f8`.
After export opened the chooser and backgrounded the completed app, Android
again recorded a low-memory exit, this time at 23:13:01 with 319 MiB RSS in the
exit record. As in the suite-v11 raw run, that post-result lifecycle issue is
separate from the already captured controlled pipeline outcome.

A second suite-v12 cold complete-pipeline run used the current source build on
the same unplugged SM-S901E and retained E4B artifact. The debug app version was
`202609141845`, version code `29823765`, and APK SHA-256
`f702d2bd927c82c46757ace8fed1d12de9615b01ce4fadf5faba11eee21a09d2`.
The app was force-stopped and Logcat cleared before a cold activity launch; no
schema case or standalone probe ran first. The nearest pre-run baseline was
thermal status 0 with AP/battery/skin at 26.1/25.2/26.5 degrees C and battery at
75%. Model loading passed in 19,640 ms.

All three feasibility generations reached their 90-second watchdogs without a
capture callback. The case ended after 287,312 ms as `pipeline_invalid`, with
controlled final stage/code `feasibility`/`timed_out`, `captureCount=0`, and no
later stage. Consequently, this run did not exercise semantic validation of the
four-field artifact and neither confirms nor rejects the revised field contract.
At collection time the process remained alive with about 4.23 GiB PSS, 3.83 GiB
RSS, and 410 MiB swap PSS. AP/battery/skin were 58.1/41.2/44.7 degrees C, skin
thermal status was 3, and battery was 66%. The six-line sanitized filtered
Logcat artifact is
`artifacts/ararai/ararai-widget-diagnostic-v12-e4b-complete-pipeline-cold-2.log`
with SHA-256
`4bf85d565312b7e0b51d6e9d3eb4fc3d1e3c719d594961dfd455147d2c9d46aa`.
This is additional negative eligibility evidence for the exact model/APK/run;
tasks 9.3, 9.4, and 12.4 remain open and no model catalog capability is enabled.

A controlled same-build follow-up then separated feasibility transport from the
complete pipeline. After the device returned to thermal status 0 and the app
process was absent, one cold `feasibility_compact_natural` probe used 739 system
bytes, 1,870 user bytes, 1,749 context bytes, the same 674-byte feasibility
schema, and context SHA-256
`229ee420f2c6796d3b924912ffac744937daaa019d5e242ad90c639487ac969e`.
It passed: the capture callback arrived after 9,210 ms and the generation
terminated after 10,177 ms, with no watchdog or cleanup overrun. The sanitized
Logcat artifact is
`artifacts/ararai/ararai-widget-diagnostic-v12-e4b-feasibility-compact-natural-cold-2.log`
with SHA-256
`16b9bb846e60370bfabdad27370e735902258f32b69d2f4cc1854af63056074d`.

The process was force-stopped again and the device cooled to thermal status 0
with AP/battery/skin at 30.4/29.7/30.8 degrees C before another cold
`complete_pipeline_compact_natural` run. Model loading passed in 16,229 ms. The
first feasibility callback contained 202 bytes and failed
`invalid_feasibility_display_name`; its bounded repair produced the second
callback, was accepted, and advanced to algorithm. Both the initial algorithm
generation and its remaining bounded repair then timed out without a callback.
The case ended after 463,277 ms with `captureCount=2` and controlled final
stage/code `algorithm`/`timed_out`. At collection time the process was alive at
about 4.24 GiB PSS, 3.84 GiB RSS, and 415 MiB swap PSS; AP/battery/skin were
60.5/43.2/45.9 degrees C and skin thermal status was 3. The sanitized Logcat is
`artifacts/ararai/ararai-widget-diagnostic-v12-e4b-complete-pipeline-cold-3.log`
with SHA-256
`2a54015ff0a23d835634ff38b80939dbcb28e14bb2c5eb3b1ff806855ef67b3a`.

Together, these two fresh-process runs prove that the current feasibility schema
and basic capture transport can respond promptly. They also reproduce
run-to-run variability in the complete pipeline and leave algorithm generation
as the current downstream blocker. This remains negative eligibility evidence;
it does not justify enabling E4B authoring.

The first suite-v11 cold complete-pipeline run used the same SM-S901E and E4B
artifact SHA-256
`0b2a8980ce155fd97673d8e820b4d29d9c7d99b8fa6806f425d969b145bd52e0`.
The debug app version was `202609131919` and the APK SHA-256 was
`4d331b830d25ed88c819dc29c2e40e90376f4e28a246873291691cdae772b51d`.
The app was force-stopped before launch, and no schema case or standalone probe
ran before `complete_pipeline_compact_natural`. The unplugged device started at
thermal status 0 with AP/battery/skin at 28.2/27.9/28.6 degrees C, battery 64%,
and app PSS/RSS/swap PSS at about 210/304/0.2 MiB. Model loading passed in
17,573 ms. The initial compact feasibility generation produced one 593-byte
callback, which deterministic validation rejected as
`invalid_feasibility_fields`. Both bounded feasibility repairs produced no
callback and timed out. The case therefore ended after 252,193 ms as
`pipeline_invalid`, with controlled final stage/code
`feasibility`/`timed_out` and exactly one captured callback across three
attempts. No later pipeline stage ran.

At collection time the process was still alive but had reached thermal status
3 with AP/battery/skin at 62.4/41.5/45.0 degrees C, battery 57%, and about
4.06 GiB PSS, 3.67 GiB RSS, and 419 MiB swap PSS. The filtered sanitized Logcat
artifact is
`artifacts/ararai/ararai-widget-diagnostic-v11-e4b-complete-pipeline-cold.log`
with SHA-256
`8e0855abe6cc2ba400d5b88b04c6f8c6cc31b5c39d1ec3ee22f3fc8e9e0f2dd6`.
This establishes that compact feasibility can reach the capture callback in a
cold complete pipeline, but the returned artifact contract and timeout-prone
repair path still prevent acceptance. It is negative eligibility evidence; no
model catalog capability is enabled.

A second suite-v11 cold run captured the exact feasibility exchange before
changing that contract. It used debug app version `202609132235`, APK SHA-256
`c135a489119d3d16d892f7bda4bd7657da4152e9d1daedfc965d0835bb6d578b`,
and the same E4B artifact. The unplugged SM-S901E began at thermal status 0 with
AP/battery/skin at 27.3/26.3/27.4 degrees C and battery 50%. Model loading took
17,611 ms. The pipeline then made three byte-identical 593-byte feasibility
callbacks in 46,143 ms; each had SHA-256
`33072017c5e059f46c2cc302b9986e1e05746e1709628ffc230319fbef5d90df`
and was rejected as `invalid_feasibility_fields`.

The raw artifact established the exact mismatch: the model omitted the required
`clarificationQuestion` field. Its otherwise achievable artifact also supplied
a non-null `reason`, which would have violated the old conditional outcome
invariant after fixing the field set. Both repairs repeated the exact same bytes
instead of applying the correction. This is the baseline for the suite-v12
four-field contract; the raw local evidence is
`artifacts/ararai/ararai-widget-diagnostic-v11-e4b-complete-pipeline-cold-raw.json`
with SHA-256
`9ee9373683df46f7b54ac1f76cba0dee68c51b4c9060ab4ef0211f28597a3126`.
The supplementary sanitized filtered Logcat SHA-256 is
`d18a5114290e96b7d5e92cea8663aaab6391e0e21ee0bd1e048d59fa5459b92f`.
After the completed result was exported and the chooser backgrounded the app,
Android later recorded a low-memory process exit at about 316 MiB RSS. This
post-result exit does not change the captured pipeline result, but remains a
separate lifecycle/memory follow-up rather than being hidden.

The first suite-v10 physical comparison ran on the same SM-S901E and E4B
artifact SHA-256
`0b2a8980ce155fd97673d8e820b4d29d9c7d99b8fa6806f425d969b145bd52e0`.
The debug app version was `202609131246` and the APK SHA-256 was
`dc049ed32a56b801e69a1bf3d9b3c54f9a4f8a0e9c3280a19f7bb31fc3d259d5`.
Every probe started in a new application process, off external power, with
Android thermal status 0. The exact starting temperatures differed because of
residual heat: AP/battery/skin were respectively 25.6/25.9/26.8 degrees C for
full-natural, 33.9/33.3/33.7 for compact-natural, and 35.3/35.2/35.3 for
compact-explicit.

- `feasibility_full_natural` reduced to one isolated feasibility attempt and
  passed its capture transport: model load took 16,763 ms, context was 5,104
  UTF-8 bytes, estimated total input was 7,487 characters, the tool callback
  arrived at 20,312 ms, and the probe returned at 22,582 ms.
- `feasibility_compact_natural` also passed: model load took 16,261 ms, context
  fell to 1,749 bytes and estimated input to 4,132 characters, the callback
  arrived at 18,637 ms, and the probe returned at 21,623 ms.
- `feasibility_compact_explicit` passed: model load took 16,706 ms, context was
  1,862 bytes and estimated input 4,246 characters, the callback arrived at
  11,985 ms, and the probe returned at 12,948 ms.

All three captured exactly one feasibility tool call and reported no watchdog,
cleanup overrun, or raw model data. Compacting the natural context removed
65.7% of context bytes and 44.8% of estimated input characters but improved
probe return latency by only 4.2%. The explicit control improved return latency
by 40.1% relative to compact-natural despite a slightly larger input. The
single cross-mode sample cannot establish prompt causality, and the unequal
residual temperatures are recorded rather than hidden. Still, full-natural succeeding
alone proves that the suite-v9 no-callback result is not a deterministic input-
size failure: running five schema generations first, repeated attempts, thermal
state, and generation variability remain confounders. These capture-only probes
do not validate the semantic feasibility artifact and are not eligibility
evidence; the suite-v9 complete-pipeline failure remains the current E4B gate.

The sanitized filtered-Logcat SHA-256 values were
`bd34615b0b5fdaf9032f9b74a103affef5ce75c754eb45a72754cfef8bada09e`
for full-natural,
`83942192df054baec62b7bfbf5c010d3d51cd6d551609e9df7ec2796cae27a76`
for compact-natural, and
`933eccf752c8baa20dade6664b19831f40c0eb9ec33436ac0ecc1405b4349ffb`
for compact-explicit. The app was force-stopped after collection.

Two follow-up `feasibility_full_natural` runs used the same APK, E4B artifact,
5,104-byte context, 7,487-character estimated input, and context SHA-256. Both
started in new processes, off external power, at thermal status 0:

- Repetition 2 started at AP/battery/skin 35.8/35.8/35.7 degrees C. Model load
  took 19,301 ms; one callback arrived at 36,330 ms and the probe passed at
  44,473 ms. It ended at thermal status 2 and skin 41.9 degrees C.
- Repetition 3 started after screen-off cooling at 31.6/31.9/32.0 degrees C.
  Model load took 17,534 ms, but no generation event or callback arrived. The
  90,000 ms watchdog fired and the method returned only at 119,186 ms, exposing
  a 29,186 ms native cleanup overrun. It ended at thermal status 3 and skin
  43.0 degrees C.

The identical full-natural probe therefore passed two of three cold-process
runs and timed out once. The failed run began cooler than the slower successful
run, so starting thermal status/temperature does not uniquely predict the
outcome; heat accumulated during the longer failure remains a cause/effect
confounder. The evidence establishes two separate facts: full context is not a
deterministic rejection, but E4B feasibility transport is not reliable for this
workload; and a watchdog can incur substantial synchronous native cleanup after
its logical deadline. The repetition-2 and repetition-3 filtered-Logcat
SHA-256 values were respectively
`375bccdf0e77af9c1af9cb976e69d921ac2947f5c2b6310a262040ad175260e4`
and
`9f76b4a09c4d79c3c00ac313da7daf62b50fc3f4e7f61747ef67123a11ca3af4`.
The app was force-stopped after collection.

The compact-natural probe was then repeated twice with the same controls to
compare reliability rather than a single latency sample. Repetition 2 started
at AP/battery/skin 34.7/31.6/32.2 degrees C, loaded the model in 17,057 ms,
captured one callback at 14,141 ms, and passed at 15,194 ms. Repetition 3
started at 30.6/31.4/31.7 degrees C, loaded in 18,674 ms, captured at 14,935
ms, and passed at 17,507 ms. Including the initial 21,623 ms run,
`feasibility_compact_natural` passed all three cold-process samples with a
17,507 ms median and no watchdog or cleanup overrun. The compact repetition-2
and repetition-3 filtered-Logcat SHA-256 values were respectively
`21e38d0b8f8670197eb7acd86964b90d614629ccae53c85c9f99168d2b87ee3a`
and
`b230abb078973e056787d3e09a9251a00383b4b036ad6c8318160f29da636daf`.

Across the matched three-sample sets, compact-natural was 3/3 while
full-natural was 2/3. The compact median return was 60.6% below the
full-natural median when the timed-out return is included, and 47.8% below the
median of the two successful full-natural returns. This small sample is not a
model-wide reliability claim, but it is sufficient engineering evidence to
prefer the bounded compact feasibility context before attempting a cold
complete pipeline. The app was force-stopped after the final sample.

Consequently no checked-in model currently advertises the new authoring
protocol. The prior Portuguese E4B creation/manual run does not satisfy the new
gate, and the remaining PT/EN/edit/negative/background lifecycle matrix has not
been physically executed. OpenSpec tasks 9.3, 9.4, and 12.4 therefore remain
open.

### Historical suite-v2 evidence — 2026-09-07–10

The records below describe the retired one-shot `propose_widget` protocol. They
must not be interpreted as eligibility evidence for the staged protocol.

- Device testing with E2B and an effective Chat context of 6144 tokens reached
  the widget-authoring progress screen and then Android closed the application
  before a draft was shown. No terminal/ADB evidence was available, so this is
  recorded as an observed process-termination failure rather than an asserted
  LMK, OOM, or native crash classification.
- Code review found that the foreground authoring flow inherited the user's
  complete Chat context setting and had no generation watchdog. A large native
  KV-cache allocation was unnecessary for this bounded structured task, and a
  model that never submitted `propose_widget` could keep generating without an
  application-owned deadline.
- The follow-up limits widget authorship to at most 2048 context tokens without
  changing the saved Chat preference and cancels generation after 90 seconds
  with a controlled, localized failure. Automated regressions verify both the
  6144-to-2048 reduction and release of a timed-out ephemeral generation.
- This mitigation is not physical acceptance. Repeat the E2B case with the
  replacement APK; if Android still closes the process, retain `exit-info` and
  Logcat when terminal access becomes available. Task 9.3 remains open.
- The same prompt on the first replacement APK still closed the application,
  disproving the large context as the sole cause. A second review found that
  `propose_widget` resumed the authoring coroutine from LiteRT-LM's synchronous
  `OpenApiTool.execute()` callback and immediately cancelled the native
  generation. This could re-enter conversation cancellation before the callback
  returned, matching a previously observed LiteRT-LM lifecycle failure class.
- The next follow-up no longer accepts and cancels on the tool callback. It
  records at most the first proposal, lets the callback return, waits for the
  native terminal callback, and only then validates the proposal. A captured
  proposal whose generation never terminates is discarded by the 90-second
  watchdog. This lifecycle change also requires a new physical E2B retest.
- On the second replacement APK, the same E2B/6144/Portuguese prompt no longer
  closed the process. It reached a controlled proposal-rejection card and kept
  the authoring screen usable. The old generic card did not expose which local
  validation stage rejected the proposal, so this is evidence for lifecycle
  containment but not yet a valid-authoring pass.
- The next follow-up gives the dedicated structured task up to 4096 context
  tokens, caps its temperature at 0.2, and supplies a complete validated
  Wikipedia proposal example. It also maps sanitized draft failure categories
  (proposal format, JavaScript program, plan, tool arguments, or unavailable
  runtime) to distinct localized messages without retaining or displaying the
  rejected source. Repeat the same prompt and record either the draft or the
  specific controlled category. Tasks 9.3 and 9.4 remain open.
- On the 4096-token replacement APK, the same E2B/Portuguese prompt kept the
  application open but ended with the generic generation-failed card. That
  result proves the failure occurred before `propose_widget` delivered any
  arguments; the proposal parser, JavaScript validator, planner, and tool
  argument validator did not run.
- The next diagnostic APK classified the failure as LiteRT-LM structured
  tool-call parsing. Its attempt to reuse the production Firestore diagnostic
  reporter failed, and that integration was removed: a point-in-time physical
  validation should not introduce remote report persistence. The sanitized
  on-screen category is sufficient evidence for this failure class; ordinary
  Chat/Voice diagnostics keep their existing consent-gated reporting behavior.
  Tasks 9.3 and 9.4 remain open.
- The diagnostic build added an explicit **Tool-calling diagnostic** card to the
  widget authoring screen. Select an installed E2B or E4B model, open **Widgets →
  Create widget**, run the local diagnostic, keep the app foregrounded, then use
  **Share report** (preferred) or **Copy report**. Run each model independently.
  The five cases are `minimal_string_schema`, `flat_proposal_schema`,
  `full_schema_short_payload`, `production_context_flat_schema`, and
  `production_widget_schema`. Interpret the first failing stage as follows:
  minimal failure points to the model bundle/template/LiteRT-LM tool protocol;
  flat-only failure points to structured payload generation; a short-payload
  full-schema failure points to unsupported schema complexity; a flat-schema
  production-context failure points to context/source size or escaping; and a
  final-only failure points to their interaction. The matrix aborts after the
  first callback timeout instead of reusing that native runtime. The JSON includes
  APK, configured model artifact, and schema SHA-256 values plus bounded timing
  and outcome codes. It stays local until the user invokes Android sharing and
  excludes prompts, arguments, JavaScript, raw model output, exceptions, and
  stack traces.
- On the same Samsung SM-S942W, Android 16/API 36, and debug APK
  `a7d4425dfa32d532bc76d092a5636c736170ab00a43bfeebe9ed767bd0cf148b`,
  suite v2 completed without timeouts. E2B artifact
  `181938105e0eefd105961417e8da75903eacda102c4fce9ce90f50b97139a63c`
  passed the first four cases, including the full schema with a 153-byte short
  payload and production context with a 1,071-byte flat call, but failed the
  complete production case in `tool_call_parsing` before a callback. E4B
  artifact `0b2a8980ce155fd97673d8e820b4d29d9c7d99b8fa6806f425d969b145bd52e0`
  passed all five cases, including a 1,205-byte complete production callback.
- This evidence verifies the current production transport for E4B and identifies
  a practical E2B limitation rather than a general application or LiteRT-LM
  integration failure. The checked-in catalog therefore advertises
  `propose_widget` only for E4B in this version. It does not remove or change
  E2B's normal Chat, image/audio, reasoning, or application-tool capabilities.
  Real E4B proposal quality and the negative/lifecycle cases remain pending.
- A later APK with the structured `wikipedia_on_this_day@1` example exposed a
  second constraint. On the same device and E4B artifact, four consecutive
  suite-v2 runs at 2,048 context tokens passed the first four stages but ended
  the complete production stage with `no_tool_call`; there was no timeout or
  process termination. The full-schema/short-payload and
  production-context/flat-schema passes isolate the failure to the combined
  production workload. Authoring and its diagnostic now use a fixed isolated
  4,096-token budget instead of inheriting a smaller Chat preference. This
  correction has automated coverage.
- The replacement debug APK
  `a6fd7acd19b54215d0d8c0deeb42044a6d08275e7e64b9299be6af50e2aac570`
  restored the E4B gate on the same device: suite v2 reported the intended
  4,096-token context and passed all five cases. The complete production call
  delivered 1,311 argument bytes in 17,092 ms, with no timeout or process
  termination. This validates the context-budget correction; real PT/EN
  creation, edit, negative cases, and the background lifecycle still remain in
  tasks 9.3 and 9.4.
- The first real Portuguese request on that replacement APK reached draft
  planning but was rejected as `InvalidToolArguments`; nothing was saved or
  executed. This proves transport and program parsing succeeded but the model's
  plan did not preserve the Wikipedia input contract. The runtime context now
  provides `context.language`, `context.localMonth`, and `context.localDay`
  under the existing locale/local-time grants, and the reference source passes
  those values directly. The authoring instruction also forbids reparsing the
  raw locale/timestamp for tool arguments. Automated tests cover the bounded
  projection and Wikipedia fixture; replacement-APK physical validation is
  still required.

### 2026-09-07 managed-widget automated acceptance review

- The canonical quality gate passed with JDK alignment, 15 Firestore emulator
  tests, QuickJS ASan/UBSan and release host tests, formatting, Detekt, all JVM
  tests, Android lint, debug and instrumented-test APK assembly, optimized R8
  release-candidate assembly, R8 diagnostics, arm64 runtime-library inspection,
  and strict validation of all eight OpenSpec items.
- The generated release-candidate AboutLibraries inventory contains 186
  libraries and no library without a declared license identifier. Gradle used
  the checked-in dependency locks and strict verification metadata.
- Focused repository, scheduling/worker, runtime, tool, authoring, renderer,
  Compose, Chat, Voice Chat, and complete local-fake lifecycle coverage passed
  without live network access. The verified runtime-validation APK is
  `app-releaseCandidate.apk`, 54,795,039 bytes, SHA-256
  `5c0fa74f3b604c236d2586dd17a3f26aff1a7a78cc67b527455d9805c3e534fb`.
- Review against the sandbox-runtime contract and all four change delta specs
  found no Android launcher widget, currency/weather provider implementation,
  widget-controlled endpoint, remote synchronization, sharing/import,
  widget notification, or background model construction. Weather-like names
  that remain under widget test sources are synthetic protocol fixtures, not a
  registered provider.
- No physical-device evidence is claimed for this build. Real E2B/E4B proposal
  quality, Android background timing/process recreation, network recovery, and
  safe external article opening remain the explicit unexecuted checks in tasks
  9.3 and 9.4; final production acceptance and change archival stay blocked on
  those checks.

## LiteRT-LM

- Download and integrity-check each candidate LiteRT-LM model used by the release.
- Validate model-driven tool selection through normal Chat and Voice Chat.
  Confirm English-first search, fallback to the question language, controlled
  failure, the three-call ceiling, and absence of visible protocol content.
- Test E2B and E4B independently and record each bundle hash plus device/build
  details. Do not add tool capability metadata to a catalog entry solely
  because another bundle in the same family passed.
- Run text, image, audio, and reasoning cases only where the model declares support.
- Confirm the reported acceleration/backend and capture TTFT/decode metrics.
- Cancel during active generation, run again, switch Gemma variants, and unload.
  Confirm the prior conversation is not reused incompatibly and memory recovers.
- Repeat ten short generations, then one context-heavy generation.
- Background/foreground, lock/unlock, and return through recents during load and
  generation. Confirm no duplicate generation and recoverable UI state.

## Voice Chat v0

- Use an audio-capable LiteRT-LM model; confirm unsupported models disable Start
  and link to model management.
- Deny microphone permission, grant it on retry, start/stop while listening, and
  leave the screen in every phase. Confirm no recording or TTS continues.
- Compare WebRTC and Silero with the same ten synthetic turns in quiet, fan/TV,
  street, near/far, and multilingual conditions. Record false starts, false
  endings, missed endings, pause latency, CPU, memory, battery, and temperature.
- Start with the experimental baseline of Silero/Aggressive, 300 ms speech
  confirmation, 300 ms pre-roll, and 500 ms minimum speech. Vary one setting at
  a time and record the effective values with each result.
- Compare MIC, VOICE_RECOGNITION, and VOICE_COMMUNICATION with native noise
  suppression requested and disabled. Record the effective source/effect shown
  by diagnostics rather than assuming vendor support.
- Confirm the microphone is inactive during model processing/TTS, response
  segments remain ordered, Stop flushes speech, and no callback restarts work.
- After completion, failure, Stop, activity destruction, and forced process death,
  verify Voice Chat WAVs are absent after the next launch and Chat media remains.
- Confirm Voice Chat uses the selected persisted session shared with normal
  Chat, carries bounded reconstructible history across modes, and clears only
  transient diagnostics when its owner is destroyed.
- With an image-capable model, open the in-app camera while speaking. Confirm the
  microphone and VAD continue, prior audio is retained, and opening or closing
  the camera restarts only the trailing-silence window.
- Let a valid pause capture a frame automatically, then repeat with a manual
  photo captured before speech finishes. Confirm the manual photo takes
  precedence, each camera closes after the current turn, and the next turn does
  not reopen it.
- Complete both a direct-audio turn and a Whisper-routed turn. Confirm the model
  and persisted message receive the photo with the matching audio/transcript and
  no abandoned draft file remains. Force camera capture failure and confirm the
  completed audio continues without being lost or repeated.

## Wikipedia skill

- Test both validated Gemma 4 E2B and E4B bundles with Wikipedia disabled.
  Open Chat, Voice Chat, settings, and existing history; confirm there is no
  research indicator or Wikipedia request.
- Enable Wikipedia and submit a direct non-research prompt. Confirm the model
  answers without a request or source links.
- Ask explicitly for Wikipedia information in English and Portuguese. Confirm
  the transient research indicator, one request, a final answer, and at most
  three official clickable source links.
- While research is active, confirm Voice Chat microphone capture remains
  inactive and no JSON, extract, function name, or tool protocol is spoken.
- Open the Voice-created answer in normal Chat, restart the process, and verify
  that source links remain attached to the answer.
- Disable networking and repeat an eligible request. Then test cancellation
  during research. Confirm controlled recovery, no retry, no partial source
  metadata, and a usable next turn.
- Switch Wikipedia off, change between E2B/E4B and an unsupported model, edit
  the Chat and Voice instructions, and switch modes. Confirm the retained
  native conversation is recreated only when compatibility changes.

## Local calculator tool

Automated implementation evidence for `add-local-math-tool` was completed on
2026-08-08. The resulting debug APK is 116,238,682 bytes, 182,369 bytes larger
than the immediately preceding license-disclosure build.

JJ completed physical-device acceptance on 2026-08-08 with both validated Gemma
E2B and E4B bundles. Multiple calculation prompts were compared with the local
calculator disabled and enabled, and the enabled results were accepted. During
the disabled-tool pass, one model initially emitted a learned `call:math`
protocol-shaped string without executing the app's `calculator` tool. The app
was hardened to explicitly forbid calculator/math tool markup whenever the tool
is not advertised; the replacement APK was then retested with both models and
accepted.

No separate quantitative cold/warm latency, process-memory, thermal, or Android
installed-size measurements were retained from this acceptance pass. The APK
size delta above is the available binary-size evidence. Those quantitative
measurements remain release-validation checks rather than claims of this change.

- Test E2B and E4B independently with calculator disabled, then enabled. Record
  bundle hash and verify that only the validated model advertises `calculator`.
- Ask direct arithmetic, precedence, square-root, logarithm, and trigonometry
  questions in Chat and Voice Chat. Confirm tool selection, final synthesis, and
  no visible or spoken JSON/protocol/intermediate value.
- Confirm normal non-math prompts do not invoke calculation. Exercise invalid
  expressions, division by zero, excessive exponents, the three-call ceiling,
  cancellation, background/foreground, and model switching.
- Record cold/warm latency, responsiveness, memory, and installed APK size.
  Confirm expressions/results remain local and canonical history contains only
  the user message and final assistant response.

## Conversational generation configuration

- For E2B and E4B, open **Assistant configuration → Generation** and verify the
  selected model, catalog defaults, reasoning capability, and unavailable
  last-turn metrics before the first run.
- Set distinct context windows and temperatures for E2B and E4B. Switch models
  in both directions and restart the app; confirm each model restores its own
  values.
- Exercise Precise, Balanced, Creative, and a valid manual temperature. Confirm
  the next Chat and Voice Chat turns use the saved value and that benchmark
  parameters remain unchanged.
- Try progressively larger context windows. Record model, device, app build,
  load latency, memory pressure, ANR/process termination, and whether returning
  to the catalog default recovers normally.
- Confirm changing context closes incompatible runtime state and preserves
  canonical conversation history.
- Run a reasoning-heavy turn that finishes without final answer text. Confirm
  normal Chat shows Incomplete response, preserves partial reasoning under Show
  reasoning, and never rewrites truncated years automatically.
- Repeat in Voice Chat. Confirm no empty text, reasoning, ellipsis, or protocol
  content enters TTS; the incomplete message is visible in shared normal Chat
  history and the voice loop returns to a valid state.

## Experimental focused web search

- For the context-scaled Chat evidence policy, compare a 2,048-token and a
  larger configured context on the same synthetic question. Record the complete
  serialized `web_search` success-result character count for each call; it must
  fit `floor(contextTokens × 0.25) × 4`, including JSON escaping and framing.
  Confirm that two calls in one turn each receive their own allowance, while
  widget `web_search_content` retains its fixed limits. Restore the original
  context setting and remove any synthetic conversation afterward.
- If a larger evidence result exhausts native context, confirm the existing
  incomplete-response guidance remains visible. Do not run connected Android
  tests on the retained SM-S901E.

- Use a debug build. Confirm Tavily and Exa begin unconfigured and disabled,
  the token field is obscured, and a failed verification does not select the
  provider.
- Supply a user-owned Tavily token, run verification, restart the process, and
  confirm the UI reports configured without displaying the token. Repeat with
  Exa.
- Select Tavily, then Exa. Confirm only one provider is selected, the next
  native conversation is recreated, and no request reaches the previous
  provider.
- Ask current, comparative, and technical questions. Confirm `web_search`
  returns at most three sources and the final answer appears without tool JSON
  or raw evidence. Repeat in Voice Chat and confirm only the final answer is
  spoken.
- Trigger invalid credentials, exhausted quota, rate limiting, offline mode,
  timeout, and cancellation. Confirm controlled recovery and no automatic call
  to the competing provider.
- Remove each credential and verify the provider is disabled immediately.
  Inspect sanitized logs and application data; no plaintext token,
  authorization header, query result body, or tool protocol may be retained.
- Release-build check: confirm unapproved `web_search` is not advertised even
  when a credential and selection remain stored.

## Media, permissions, storage, and privacy

- Deny microphone permission, retry, grant it, record, cancel, record again, and send.
- Deny camera permission, retry, grant it, cancel capture, and take a photo from
  normal Chat and Voice Chat. Confirm gallery selection remains available and no
  camera source or normalized draft is orphaned.
- Import a valid image, malformed image, image over 20 MB, and image over 8192 px
  on one axis. Confirm controlled errors and no orphan temporary files.
- Delete a media session and clear all sessions; verify storage decreases and media
  shared by another message remains until its final reference is removed.
- Confirm Android backup reports the app as ineligible and a device-transfer test
  does not restore conversations, media, models, or preferences.

## Memory and thermal observation

- Start from a cool device and record initial temperature/memory when available.
- Run continuous representative prompts for at least 15 minutes per runtime.
- Record temperature, throttling symptoms, decode-rate trend, crashes, ANRs, and
  whether Android kills background processes. Never claim a thermal pass from CI.

## Result

- Overall: pass / fail / pass with exclusions
- Failed checks and issue links:
- Environment-only exclusions:
- Sanitized artifact locations:
- Reviewer and date:

### 2026-08-19 release-candidate partial pass

- Tester: JIA DEV, automated over ADB.
- Device: Samsung Galaxy S22 (`SM-S901E`), Android 16 / API 36, arm64-v8a.
- Artifact: locally signed, R8-minified `releaseCandidate`, app version
  `v202608191647`, SHA-256
  `78895cc955161f13c884003b61bfafbfce49a1213b820aa599514dcd0daf48ff`.
- Model: installed Gemma 4 E2B IT LiteRT-LM artifact.
- Passed: cold startup, Home-to-Chat navigation, existing SQLite conversation
  restore, model initialization, completed local text generation (`R8_PASS`),
  benchmark retrieval, and process survival after generation.
- Automated device suite: all 30 debug instrumentation tests passed, covering
  lifecycle recreation, real `ContentResolver` image import, UI journeys,
  reporting UI states, credential encryption/failure handling, and Chat/Voice
  fake-provider parity without real service tokens. The current rerun used the
  app-scoped `en-US` locale on the `pt-BR` device because the Compose tests use
  literal English semantics. Twenty-nine tests passed together; the lifecycle
  test then passed separately after the fresh-install notification, microphone,
  and camera permission prompts were resolved.
- Current shrunk-runtime follow-up: the E2B model initialized through LiteRT-LM,
  selected the GPU/OpenCL delegate, completed a persisted Chat generation, and
  survived force-stop/restart. Home, Chat, Voice Chat, Models, Assistant
  configuration, and Settings all opened successfully. The on-demand diagnostic
  completed with 389 ms first-token latency, 11,069 ms generation time, 28
  prefill tokens at 82.37 tokens/s, and 92 decode tokens. Voice Chat reached
  Ready, entered Listening, and returned to Ready after Stop; Android
  AudioService recorded a matching `VOICE_RECOGNITION` start/stop pair.
- Follow-up live-provider validation used user-entered credentials without
  reading or exporting either token. Exa completed a focused web-search turn
  with three persisted Exa sources. After disabling Exa through the UI, Tavily
  remained enabled across a process restart and completed a turn with two
  persisted Tavily sources. The original Exa-preferred/Tavily-fallback
  configuration was restored afterward.
- A reported Voice Chat profile race was reproduced from the retained logs and
  corrected. Physical follow-up proved that entry from a text-only runtime now
  keeps Start disabled while showing model loading, then enables it only after
  the audio profile is initialized.
- A reported completed generation with no text or reasoning was confirmed in
  SQLite history. Empty completed output is now persisted and presented as an
  incomplete response instead of the ambiguous `...` placeholder.
- The first live-token follow-up exposed that the credential instrumentation
  tests reused production preference filenames and could clear credentials on
  an already configured debug installation. The tests now use isolated
  preference files; a focused rerun passed all three credential scenarios and
  byte-for-byte hashes proved the production preference files were unchanged.
- R8 defects found and corrected during this run: Room WorkManager database
  construction, EvalEx annotation discovery, and LiteRT-LM JNI access to
  `SamplerConfig` and `BenchmarkInfo`.
- Exclusions: Whisper model load/transcription, a repeated physical
  microphone/camera turn on the corrected build, new persisted media round trip
  in the release candidate, full Voice Chat, provider quota/rate-limit failures,
  and Firebase reporting through an official App Check distribution path. These
  exclusions keep OpenSpec task 3.2 open.

### 2026-08-22 release-shrinking acceptance follow-up

- The remaining local physical-device flows from the 2026-08-19 partial pass
  were confirmed as tested: Whisper model load/transcription, repeated
  microphone/camera use, persisted media round trip, and full Voice Chat.
- Provider quota/rate-limit failure handling and Firebase reporting through an
  official App Check distribution path were explicitly accepted as exclusions
  and were not executed.
- With those exclusions recorded, OpenSpec change
  `enable-safe-release-shrinking` task 3.2 is complete.

### 2026-08-22 Voice Chat navigation stress failure

- User validation repeatedly entered Voice Chat and immediately returned with
  the Android system Back action while model loading was still in progress.
- Result: the device became progressively slower and Android eventually closed
  the application. The earlier load-serialization fix was therefore
  insufficient and is not accepted as physical evidence.
- Follow-up implementation now requests the audio workload during the initial
  native engine load instead of creating and replacing an intermediate
  text-only engine. The same stress sequence still failed on the first
  follow-up build.
- Captured Logcat proves Android's low-memory killer terminated
  `com.jesjobom.ararai`: the process had 342,448 kB RSS and 854,212 kB swap,
  with 317% thrashing. Two audio-profile engine initializations ran in the same
  process. The first completed after its requesting screen had left, but its
  native session was not published before coroutine cancellation was
  re-observed; the next entry consequently started a second engine.
- The ownership transfer is now part of the same non-cancellable serialized
  transition as native initialization. A regression test cancels the original
  requester while bridge loading is suspended, completes loading, and proves
  that the next request reuses the published session with exactly one bridge
  load. Engine identity is logged on initialization and close for the next
  physical verification.
- Physical follow-up with the corrected ownership-transfer build repeated the
  original rapid Voice Chat entry/system-Back stress sequence. Voice Chat
  remained functional afterward and the application was not terminated.
- The follow-up exposed a presentation-only Chat issue after the audio profile
  was loaded: the persisted empty assistant placeholder was normalized as an
  incomplete response while the shared runtime was still switching back to the
  text profile. The final response replaced it correctly. Active generation
  now suppresses that terminal incomplete-response card; a genuinely empty
  completed generation still displays it after generation ends.
- Physical follow-up also confirmed that application startup and splash duration
  are materially improved on the test device. Together with the successful
  repeated Voice Chat navigation stress test, this completes OpenSpec change
  `harden-navigation-load-and-startup` physical validation task 2.4.

### 2026-09-26 background widget-authoring recovery-window validation

- Tester: JIA DEV, automated over ADB on the Samsung Galaxy S22 (`SM-S901E`).
- Model: Gemma 4 E4B IT LiteRT-LM. Debug APK SHA-256:
  `c7fc1265de5cd6777c1612c0be8b9eb5e1dd5ac3b34ca771d1e6ff95df8dc9da`.
- The inter-generation recovery gate remained active more than 3 minutes after
  the battery-temperature criterion initially failed, then accepted three
  consecutive samples at 30.9 C and resumed model reload after about 4 minutes
  11 seconds. This physically validates the extended 10-minute recovery bound.
- The app was on the launcher while the foreground-service job continued,
  confirming that the recovery wait itself remained active in background.
- The full probe did not complete: Android LMK killed the foreground-service
  process during the following E4B initialization because the low watermark was
  breached and swap was low. Treat the timeout change as passed but the complete
  background authoring flow as failed pending separate memory-pressure work.
- Sanitized evidence:
  `openspec/changes/add-background-widget-authoring/evidence/2026-09-26-sms901e-background-probe-5-ten-minute-recovery.{log,md}`.

### 2026-10-09 widget initial-request retention install

- Tester: JIA DEV, non-destructive ADB install on Samsung `SM-S901E`.
- Debug APK `202610090046`, SHA-256
  `ee5750d7afd087e0c824b61dab85d5fc89f9e6daa7a8a234538ed17256604e28`.
- `adb install -r` succeeded; Android reports `lastUpdateTime=2026-10-09 00:53:04`
  device local time. The app launched and the private widget database migrated
  from schema 2 to 3. All three existing widget definitions remained readable.
- The new `initial_prompt` revision column is present. Existing confirmed
  revisions have no recoverable request because their transient sessions were
  already deleted. New authoring and revision confirmation have not yet been
  exercised physically with this build.

### 2026-10-09 Wikipedia collection-card link install

- Tester: JIA DEV, non-destructive ADB install on Samsung `SM-S901E`.
- Debug APK `202610091619`, SHA-256
  `e13f1e6beeb42645cf1f1f9dff81105ba3a42060e876ca23081d27d372f9fc0a`.
- `adb install -r` succeeded; Android reports `lastUpdateTime=2026-10-09 16:26:10`
  device local time. The existing widget revision was not edited.
- The device was locked, so a fresh widget execution and visual confirmation
  of the link remain pending. Automated runtime-helper tests and the full
  quality gate passed; see the active change evidence for the diagnosis.

### 2026-10-12 hourly managed-widget background check

- Tester: JIA DEV, Samsung `SM-S901E`, read-only ADB inspection followed by a
  non-destructive debug APK update. The private database and WorkManager state
  still held five enabled one-hour widgets and one daily widget.
- The latest hourly widget last succeeded at `2026-10-12 02:22:49 UTC`. Its next
  recorded run was at `18:06:58 UTC` (about 15 hours 44 minutes later); all five
  hourly widgets then recorded `ControlledFailure` / `ToolUnavailable` within
  one second. This does not validate an hourly delivery guarantee.
- The Wikipedia preference was enabled and Wi-Fi was later validated. At the
  failed run, Android logged a DNS request blocked for the app UID as Samsung's
  background freeze released it. WorkManager nevertheless marked the workers
  `SUCCESS` because the app had persisted a controlled failure without
  returning `Result.retry()`.
- Transient tool `Unavailable`, `TimedOut`, and `RateLimited` outcomes now return
  a WorkManager retry with exponential backoff; disabled/misconfigured tools
  do not retry. The last good card remains cached. `spotlessCheck`, `detekt`,
  `testDebugUnitTest`, `lintDebug`, and `assembleDebug` passed.
- APK SHA-256 `ce6c9afb001cf86245e6bd836bf1a227930d832cefbac6c935ca680fc18a31e8`
  installed with `adb install -r`; Android reported a local update time of
  `2026-10-12 14:21:29`. App data remained present. Three of six periodic jobs
  were initially registered with JobScheduler after the update; launching the
  app triggered reconciliation and restored all six. The device then reported
  `NET WAIT:DEV_NOT_DOZING` for the jobs while in idle state, despite validated
  Wi-Fi. A future unattended background/recovery observation is still required
  to close OpenSpec task 9.4. WorkManager timing remains inexact.
- Follow-up at device-local `15:13`: opening the app coincided with five
  `ManagedWidgetWorker` starts through `WM-SystemJobService` at `15:13:09`;
  all five completed successfully by `15:13:11`. Before that, all five had
  failed at `14:06:58`; only one had an additional success at `14:25:40`
  (after an app launch during this investigation). The other four had no
  successful run since about `22:28` the prior evening. This is evidence of
  deferred work catching up on foreground activity, not of independent hourly
  delivery or unattended retry after the fix.

### 2026-10-12 render-route contract install

- Tester: JIA DEV, non-destructive ADB install on Samsung `SM-S901E`.
- Debug APK SHA-256
  `3eb60067dd0dbe7dfae2865555077dc1d21026465144030d8d07a61c0c3bd36b`
  installed with `adb install -r`; Android reported local update time
  `2026-10-12 14:42:27`, and the existing widget database remained present.
- The build passed `spotlessCheck`, `detekt`, `testDebugUnitTest`, `lintDebug`,
  and `assembleDebug`; the active OpenSpec change passed strict validation.
- This verifies installation and structural regression coverage, not that the
  on-device model will preserve every semantic condition. Physical authoring
  with the original Brazil and America/Europe prompts remains pending.

### 2026-10-13 date-event authoring regression

- The physical test's first feasibility attempt was interrupted by Android
  `LOW_MEMORY` at 01:22:25 UTC; the second passed. The algorithm then failed
  three times before generation with `InvalidSchema`. Its objective had grown
  to 613 characters, exceeding the stage request limit of 512.
- A redundant page-selection sentence was removed from the algorithm objective;
  this date-event request selects `wikipedia_on_this_day@1`, not the page tool.
  A stage-runner regression test now proves that an accepted date-event
  feasibility result reaches model generation. The memory kill remains a
  separate device-pressure issue, not evidence of an algorithm-model failure.
- Sanitized evidence: `openspec/changes/add-resumable-widget-authoring-workflow/evidence/2026-10-13-sms901e-algorithm-preflight.log`,
  SHA-256 `d0fc8163e21787e83fb40ffb06a3eef5ed63c54a4e26473be75b8bb7cbeec1b8`.
- Directed stage-runner and pipeline tests, `spotlessCheck`, `detekt`,
  `lintDebug`, and `assembleDebug` passed. Debug APK SHA-256
  `3aea2bc1581d8bf9c1c06b27bbe63520d75c73d9dddc98c0a7871482dcd6faa3`
  was installed with `adb install -r`; Android reported local update time
  `2026-10-12 21:37:46`. The authoring session and its accepted feasibility
  checkpoint remained persisted. The algorithm repair budget is exhausted;
  the user must reprocess the accepted feasibility stage to start a new
  algorithm revision. End-to-end model success after this fix is not yet
  verified on device.

### 2026-10-13 custom-render repair after physical test

- The resumed date-event workflow passed feasibility, algorithm, call-function
  (on the third attempt), and deterministic plan. Its render stage then timed
  out once and returned two `InvalidSource` artifacts. Both captured sources
  used arrow callbacks, forbidden by the fragment parser. Both also computed
  an oldest event but used `collectionCard` for the final card, losing that
  computed selection.
- The custom-source objective, API context, and repair text no longer suggest
  `collectionCard`; they explain indexed iteration, `runtime.card`, and an
  exact `runtime.linkFor` result path. Regression tests cover accepted indexed
  source, rejected arrow syntax, and selecting and linking the oldest event.
- Directed tests and `spotlessCheck`, `detekt`, `testDebugUnitTest`, `lintDebug`,
  `assembleDebug` passed. The APK SHA-256 is
  `027fedba582a950ef95ab0f543c8f95a3872f60b30a0de6740b96959831917bd`;
  `adb install -r` succeeded, and Android reported local update time
  `2026-10-12 22:14:07`. The authoring session remained persisted.
- Sanitized evidence:
  `openspec/changes/add-resumable-widget-authoring-workflow/evidence/2026-10-13-sms901e-custom-render-repair.log`,
  SHA-256 `19b80b560fb40f597a2e3c141941594fcb065dc62926248ba4ef000220e66214`.
  Render success from the on-device model still requires a retest; reprocessing
  the accepted Plan stage starts a new render revision without discarding the
  upstream stages.

### 2026-10-13 custom-render provenance retest

- Reprocessing the accepted Plan preserved the upstream stages and started
  render revision 2. Its first attempt timed out; the second produced source
  that selected the minimum-year event but built a raw link with an incomplete
  provenance path, yielding `InvalidPresentationProvenance`. The source also
  read the array before checking tool success, so its failure branch would not
  work.
- The custom-source context no longer exposes raw presentation-node shapes.
  Objective, API, and repair text now direct the model to check success first
  and return a `runtime.card` containing display text and the exact
  `runtime.linkFor` node. The separate typed collection-card route is unchanged.
- Directed tests and `spotlessCheck`, `detekt`, `testDebugUnitTest`, `lintDebug`,
  `assembleDebug` passed. APK SHA-256
  `2db6f22586ad5942fe7860f9aa97ee85feaa80c2ae045f918a3270d78b0721cc`
  installed successfully. Android reported local update time
  `2026-10-12 22:31:56`; the authoring session and its retry state persisted.
- Sanitized evidence:
  `openspec/changes/add-resumable-widget-authoring-workflow/evidence/2026-10-13-sms901e-render-provenance.log`,
  SHA-256 `b0a06e4b9e2254912d3c8b5df61ecdbac4f8d30df4dba927a82b2b13b6e626b7`.
  An on-device retry with this APK is still needed; one repair attempt remains
  on the current render revision.

### 2026-10-13 completed date-event widget verification

- The physical authoring session completed and was removed from the active
  authoring tables. A new enabled daily widget was persisted with the
  `wikipedia_on_this_day@1` tool; its plan derives month and day from local
  device time. Five initial executions recorded `Success` without a diagnostic.
- The cached card contains a Portuguese event description and a result-proven
  link to `events.62.canonicalUrl`. The device date was October 12 in
  `America/Toronto`. The Portuguese On This Day feed contained 63 events;
  item 62 has year -539, the minimum of those returned. This verifies the
  requested selection and matching link for the observed execution.
- The initial prompt also asked to display the year. The generated card only
  displays the description and link, so semantic compliance is incomplete
  despite successful execution. Failure and empty-result branches were not
  exercised on the physical device. No source or widget state was modified
  during this read-only verification.

### 2026-10-14 random-event algorithm failure

- A new authoring session requested a random On This Day event with its year
  in the title. Six algorithm artifacts in two revisions were captured and
  rejected as `InvalidAlgorithm`. All omitted `dependsOn` on the first
  independent step; four also set `selectionMode=seeded_random` on the
  `wikipedia_on_this_day` call, where tool-level selection is unsupported.
- The model-facing schema now exposes `selectionMode` only when
  `wikipedia_pages@2` is selected. The first step may omit its empty dependency
  list, while dependent steps remain strict; the context and repair text
  distinguish selection of a page by the tool from selection of an event
  after a tool result. No user-word matching gate was introduced.
- Directed tests and `spotlessCheck`, `detekt`, `testDebugUnitTest`, `lintDebug`,
  `assembleDebug` passed. Debug APK SHA-256
  `872290c478558bbb0e40da2d76aa784563799b9fe3500b23c320aa2ac9fd1f20`
  installed with `adb install -r`; Android reported local update time
  `2026-10-13 23:28:22`. The session remained persisted, awaiting a new
  algorithm revision. Model success on this APK is not yet claimed.
- Sanitized evidence:
  `openspec/changes/simplify-widget-result-access/evidence/2026-10-14-sms901e-algorithm-selection-scope.log`,
  SHA-256 `42b6b301b8cb872ce858205c0fe1f4b425938e4e03a647359c044e3856c2e865`.

### 2026-10-14 call-function argument-shape failure

- The physical retest accepted feasibility and algorithm revision 3, then
  exhausted three call-function attempts with `InvalidToolArguments`. The
  functions returned tool-call wrappers rather than the date tool's bare
  input arguments. The repair prompt had contradicted the stage contract by
  instructing the model to keep call metadata.
- The initial objective, selected-tool context and call-specific repair now
  agree on the bare `inputSchema` arguments shape. See
  `openspec/changes/simplify-widget-result-access/evidence/2026-10-14-sms901e-call-argument-shape.md`.
- Directed tests, Spotless, Detekt, the full debug unit suite, lint, debug
  build, and strict OpenSpec validation passed. APK SHA-256
  `56c83e71ca81cb0641cf586c19089091914d02811e600ce92c68c90c3f7c4da0`
  was installed; Android reports version `202610140020` and local update time
  `2026-10-14 00:23:26`. The saved session remains at
  `call:get_today_events` and no end-to-end success is claimed.

### 2026-10-15 random-event render failure

- The saved session advanced through algorithm, call and plan after the
  prior APK installation. Three render artifacts were rejected as
  `InvalidSource`: they used forbidden `Math.random()` and incorrectly
  treated `outcomes` as an object with a `getArray` method.
- Render objective, API context and repair now direct first/random selection
  through `runtime.pickArrayItem`, with exact helper signatures and a
  provenance-preserving `runtime.linkFor` path. See
  `openspec/changes/simplify-widget-result-access/evidence/2026-10-15-sms901e-render-selection.md`.
- Directed tests and the complete Spotless, Detekt, debug unit test, lint and
  APK build gate passed. Strict OpenSpec validation passed. APK SHA-256
  `d221d24050f8c249e4b37bd39a58b92119be077647db05be25bb8b9882a96136`
  was installed; Android reports version `202610142309` and local update time
  `2026-10-14 23:13:13`. The saved session remains at `render`, awaiting retry;
  end-to-end success with the corrected instructions is not yet observed.

### 2026-10-15 title and description preservation

- A subsequent physical generation completed and three widget runs recorded
  `Success`, but its cached card showed article title plus event year and link
  without the event description. The preceding saved widget showed event
  description and link without the year. Both are valid presentations yet
  incomplete relative to the intended card content.
- The render prompt's single `displayText` example and field names without
  meanings contributed to this ambiguity. The render contract now allows
  separate title and body strings; the selected date tool's `year`, `text`,
  and `title` meanings are included in the render context through generic
  schema-description projection. See
  `openspec/changes/simplify-widget-result-access/evidence/2026-10-15-sms901e-title-displaces-description.md`.
- Existing saved widgets remain unchanged. A new physical generation is
  needed to verify the corrected model-facing contract.
- Directed tests, Spotless, Detekt, the full debug unit suite, lint, debug
  build, and strict OpenSpec validation passed. APK SHA-256
  `4164ef9a9fcf18bc194b3ca153d5970d4bab139ac84a1a130e5aab9fa0dd150e`
  was installed on the SM-S901E; Android reports version `202610142346` and
  local update time `2026-10-14 23:48:42`. A new end-to-end authoring test has
  not yet been observed.

### 2026-10-15 periodic cold-start reconciliation and non-destructive lifecycle

- Tester: JIA DEV, Samsung SM-S901E, device-local EDT. The device stayed online
  throughout; no model generation or user-owned widget deletion was performed.
- A forced JobScheduler start with a cold app process exposed an unchanged
  startup reconciliation advancing the periodic work generation and stopping
  the pending dispatch before the worker executed. A failing scheduler test
  reproduced generation `0 → 1` on an identical reconcile.
- The scheduler now tags the revision/interval/network identity and skips an
  identical update. Tests prove an unchanged generation is retained while real
  configuration changes still update it. The full repository quality gate,
  including JVM tests, Android lint, R8, and strict OpenSpec validation, passed.
- Debug APK `202610150911`, SHA-256
  `34d911f9b55d96e1ad7b1d425113ccee2e739931eeed3be8a45a5c3655bb7d36`,
  installed with `adb install -r`; Android reported local `lastUpdateTime`
  `2026-10-15 09:18:21`. On the next process recreation, a selected work
  retained generation 32 and its enqueue timestamp; all eight existing
  periodic definitions remained scheduled.
- An existing Wikipedia widget completed a manual refresh; its canonical
  `pt.wikipedia.org` article opened only after a tap. Its cached card and
  detail survived process recreation. A temporary disabled duplicate was
  enabled, executed once by WorkManager and once manually, disabled, then
  deleted. Disabled refresh added no run; deletion removed its owned rows and
  left the original eleven widgets and eight periodic jobs intact.
- A forced dispatch before the hour was due was deferred by WorkManager's own
  timing guard, so it does not prove unattended delivery. The device-wide
  network-loss scenario was not attempted because it would sever remote ADB.
  At this point, task 9.4 still lacked unattended success, network
  loss/recovery, and schedule replacement. Sanitized evidence is in the active
  managed-widget change's
  `evidence/2026-10-15-sms901e-periodic-reconciliation.md`.

- A later check on the installed `202610151514` build found eight successful
  runs between 15:47 and 17:09 local with matching updated cached
  presentations. ArarAI had left the foreground at 15:25, and the display
  locked at 15:35. Eight periodic definitions retained matching SystemJobs.
  This confirms autonomous refresh, but not exact hourly timing or the
  remaining network-loss/recovery and schedule-replacement cases in 9.4.

- On 2026-10-16 local, JJ refreshed a cached widget with Wi-Fi disabled: the
  prior card remained visible while the app reported an error. After Wi-Fi
  returned, refresh succeeded and cleared the error. The reconnected device's
  run database recorded the same widget succeeding at 22:00:24, failing with
  `ToolUnavailable` at 22:00:47 and 22:00:59, then succeeding at 22:01:02 with
  an updated presentation. A focused, opt-in physical probe then replaced a
  temporary copy's interval from one to six hours: it kept one active unique
  work ID, advanced its generation, and removed the copy afterward. All eleven
  original widgets and eight periodic jobs remained. The worker's source path
  reaches the coordinator and QuickJS runtime without requesting a model load;
  no LiteRT-LM event appeared during the probe. Together with the earlier
  link, process-recreation, disable/delete, and unattended-run evidence, this
  completes OpenSpec 9.4. WorkManager still provides inexact timing, not an
  exact hourly delivery guarantee.

### 2026-10-15 unattended background-network limit

- Five hourly jobs dispatched naturally at 09:45 while ArarAI was out of the
  foreground, but all failed with `ToolUnavailable`; five retries at 09:50
  failed likewise. Android marked the app UID `APP_BACKGROUND` and blocked its
  DNS requests even though the phone's Wi-Fi/remote ADB connection remained up.
  Four jobs then stayed pending with `CONNECTIVITY` unsatisfied for hours.
- The scheduler now derives a network requirement from the confirmed tools but
  does not use a JobScheduler connectivity constraint that can deadlock on this
  device. Its worker waits at most five seconds for the app UID's network
  access before dispatching a network tool; unavailable access requests a
  WorkManager retry without overwriting the last valid card.
- Debug APK `202610151514`, SHA-256
  `f2c3cb16ef1bd4585f9e51789d81cd53d380b4b7ba249f1113e9b167ecb21eed`,
  installed at 15:21:38 with all eleven cached presentations preserved. The
  eight periodic definitions migrated to the new schedule identity and have
  no JobScheduler connectivity constraint. A locked-screen migration attempt
  still found the UID blocked; new workers deferred tool dispatch. Autonomous
  provider success remains unverified. See the active change's
  `evidence/2026-10-15-sms901e-periodic-reconciliation.md` for sanitized logs.
  A subsequent controlled process restart recovered all eight SystemJobs
  without changing the schedule generations.

### 2026-11-03 ranked-list authoring retry on SM-S901E

- On Android 16, Gemma 4 E4B with debug APK `202611022233` (SHA-256
  `0cdbeeaf8bfe923a9393ad63672a4338de6cafdb02835746c97e709160fab505`)
  accepted a corrected `collection_list` algorithm after previous attempts
  returned a post-call formatting transform or a one-item card. The accepted
  artifact had one `web_search_top_results` call and no transform; authoring
  advanced automatically to `call:step_1`.
- The next generation hit its 90-second watchdog with no captured artifact.
  The app retained the feasibility and algorithm checkpoints and stopped at
  `AwaitingRetry` for the call function. Android had killed an earlier attempt
  under swap pressure, but did not kill this observed retry. Thermal status was
  2 during timeout cleanup; causality is not established. No full draft or
  confirmed widget resulted. Sanitized traces are under
  `openspec/changes/auto-advance-widget-authoring/evidence/`.

### 2026-11-03 dedicated refresh-frequency stage installation

- The full `scripts/quality-gate.sh` passed, including 882 debug unit tests,
  lint, debug and releaseCandidate builds, artifact verification, and strict
  OpenSpec validation (12 items passed, none failed).
- Installed debug APK SHA-256
  `e5e5af7025e59cef4075fd3553de115261d1a55f2604fa4488b6d64c0cb2221f`
  on the connected SM-S901E with `adb install -r` (`Success`). The installed
  version code is `29895160`; original first-install time remained
  `2026-10-04 22:04:26`.
- Before and after installation, the app database contained 18 managed widgets,
  zero active authoring sessions, and 27 program revisions. The dedicated
  schedule-stage choice was covered by local integration tests, but a live
  on-device model selection for “4 vezes ao dia” was not performed in this
  installation check.

### 2026-11-04 reduced model choices and manual-refresh baseline

- Full `scripts/quality-gate.sh` passed, including 884 debug unit tests with
  zero failures, lint, debug and releaseCandidate builds, artifact checks, and
  strict OpenSpec validation (12 items passed, none failed).
- Debug APK SHA-256
  `c878e1b5a3bce5eccf2f32d3607c3033b3dfbc9b233f52928b3456fdb41e5111`
  installed with `adb install -r` (`Success`) on the connected SM-S901E. The
  installed version code is `29896094`; first-install time remained
  `2026-10-04 22:04:26`.
- Before and after the upgrade, the database had 18 managed widgets, zero
  active authoring sessions, and 27 program revisions. Unit tests cover the
  six model choices, numeric interval policy, and WorkManager baseline reset.
  A real model choice and a 24-hour background dispatch after a manual refresh
  remain unverified on the physical device.

### 2026-11-26 LiteRT-LM 0.14.0 upgrade baseline (partial)

- Samsung Galaxy S22 (SM-S901E), Android 16, installed debug app
  `202611252159` (version code `29927699`); installed APK hash not captured.
- Model Manager → model → Run benchmark, one run per installed Gemma 4 model.
  The app used its fixed prompt and 2,048-token context. Native logs confirmed
  GPU/OpenCL initialization in both runs. The process was not force-stopped
  between runs; the app measured engine loading, not cold process startup.
  Battery temperatures at start: 34.7 °C (E2B), 34.6 °C (E4B); Android thermal
  status was 0 in both runs.

| Model | Load | Runtime first token | Generation | Prefill | Decode | Highest observed PSS |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| E2B | 7,982 ms | 478 ms | 5,994 ms | 66.16 tok/s | 18.20 tok/s | 1.96 GiB |
| E4B | 16,010 ms | 652 ms | 7,844 ms | 48.48 tok/s | 13.33 tok/s | 3.65 GiB |

- Staged widget authoring with E4B: feasibility accepted in one attempt
  (41,939 ms, including recovery and runtime load). The refresh-frequency
  stage waited for thermal recovery; it was manually cancelled at thermal
  status 1 without timing out. No widget was published. This was not an
  end-to-end authoring pass.
- No sustained stability, CPU, long-context benchmark, multimodal, or
  post-upgrade physical results are claimed. Build the 0.20.0 candidate
  without installing it on the resting phone.

### 2026-11-26 LiteRT-LM 0.20.0 physical follow-up

- Same SM-S901E on Android 16. Installed debug `202611252312` (version
  code `29927772`, SHA-256
  `214d435fd10ef891b8dfc506122e4de7e657a500eef658f9f156d77a40705f36`)
  with `adb install -r`. First-install timestamp and both model files remained.
- Same in-app fixed prompt, GPU/OpenCL, 2,048-token context. Battery at start
  was 28.3 °C (E2B) and 29.6 °C (E4B), cooler than the baseline; thermal
  status was 0. One completed run each; installation/process and cache
  conditions were not controlled. These are observations, not isolated
  runtime performance estimates.

| Model | Load | Runtime first token | Generation | Prefill | Decode | Highest observed PSS |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| E2B | 14,001 ms | 384 ms | 5,528 ms | 84.10 tok/s | 19.51 tok/s | 2.10 GiB |
| E4B | 22,471 ms | 642 ms | 9,563 ms | 49.36 tok/s | 13.38 tok/s | 3.69 GiB |

- Leaving the second E4B diagnostic during generation cancelled it; native
  logs recorded successful conversation cancellation and no active generation
  at completion. A subsequent E4B authoring workload loaded and generated.
- Reprocessing the same synthetic widget request captured a tool call but
  failed feasibility validation (`InvalidFeasibilityTools`: one blank tool
  ID instead of an empty list, 35,378 ms). Retrying passed in 32,057 ms.
- Recovery then allowed refresh frequency (23,708 ms). Algorithm was
  initially rejected (`InvalidAlgorithm`, 35,959 ms), then accepted on retry
  (33,616 ms). Orchestration (69 ms), presentation (27,935 ms) and local
  assembly/preview passed. The result was left as an unconfirmed draft.
- CPU, multimodal, sustained load and installed-widget rendering were not
  covered by this run. Longer engine loads were observed for both models,
  but temperature, process and model-cache state differed across versions.

### 2026-12-03 — Dependency refresh smoke checks

- SM-S901E, Android 16; arm64 release candidate `202612022250` (29937830),
  APK SHA-256 `f06729265c3e1af9fe663194682b60cfe9c1d378c5e14501547150a2d6ed739d`.
- In-place update from 29930808 succeeded. Package version and update time
  changed, and first install time remained unchanged.
- Main screen rendered; the open-source licenses screen listed AboutLibraries.
- Voice Chat with Silero selected reached Listening with one-time microphone
  permission; stopped without a spoken turn. Speech detection and response
  generation were not verified.
- The installed Whisper Small Q5_1 opened its benchmark screen; no audio was
  recorded or transcribed. The runtime validator opened, but its 12-case
  matrix was not run.

### 2026-12-05 — Recorded audio as a Chat attachment

- SM-S901E, Android 16, LiteRT-LM 0.20.0. Installed over the existing package
  without clearing data; first-install time remained unchanged. Final debug
  version: `202612050212` (29940912), SHA-256
  `2129b26f0c2342c42bf7c13e1bbdf6e43cc294976c9001429453a411baec32d5`.
- Recorded through the Chat microphone UI; finishing left one attachment and
  editable text in the composer without submitting. Played the draft and
  verified that replacing or removing it deleted only the corresponding draft
  file. For inference, used a synthetic PCM WAV saying “Can you understand me?”
  for repeatable inference. Explicit send retained the audio and typed
  instruction, and local Whisper displayed the expected transcript.
- Real E2B and E4B accepted and processed audio plus text without a native
  request failure, but the translation acceptance example did not pass. E2B
  combined the spoken question with the typed request in its reasoning instead
  of treating the recording as material to translate. E4B answered the
  question with audio-first and with an experimental text-first APK. The
  initial APK used media-first order; the final implementation uses text, audio,
  then images.
  Image/audio/text part ordering is covered by the JVM test; the three-part
  combination was not exercised on this device.

### 2026-12-05 — Text → audio → image retest

SM-S901E, Android 16, debug build `202612051147` (29941487), SHA-256
`95c009ee789c634766f0986a706429790839e639c487616737c44e071c86b99f`.
Tested fresh Chat sessions with the synthetic “Can you understand me?” WAV,
a blue PNG, and “Translate the audio to Portuguese.” Whisper transcribed the
audio in both turns. E4B submitted the request, then Android killed the
foreground process with `LOW_MEMORY` before its first model callback. E2B
completed generation (~20.7 s after the runtime started the request), but
treated the image as the only attachment and did not translate the audio.
This is not a controlled comparison with earlier audio-only turns.
The targeted JVM test asserts the precise order for the three-part request.

### 2026-12-05 — Controlled text/audio order comparison

Confirmed an actual E4B Portuguese-to-English translation on the SM-S901E
with a fresh chat and no image. Repeated the same on-device recording and typed
instruction in four fresh chats with an instrumented debug build (29941505):
text/audio, audio/text, audio/text, text/audio. The order was logged at the
runtime call; each order translated successfully in both runs. The result
does not establish equivalence with images, other prompts, or other models.
The diagnostic switch was not retained in source.

### 2026-12-05 — Shared Ogg Opus attachment

SM-S901E, Android 16, debug build `202612051618` (29941758). Shared a
synthetic mono Ogg Opus clip from Android Files. ArarAI appeared in the
share sheet, opened the conversation picker, and prepared an app-owned WAV
as a removable draft attachment without sending. The player entered playback
state, and after explicit send Whisper displayed the expected transcription.
WhatsApp itself was not used as the sender.

### 2026-12-06 — Chat prompt actions

SM-S901E, Android 16, debug build `202612052012` (29941992). In a new
Chat, holding Send on a text draft offered Summarize, Explain, and Translate.
Summarize prepended an editable instruction, preserved the synthetic draft,
and did not send. A separate tap submitted the message and started generation.
In an audio-only draft, Transcribe audio added the instruction and retained
the audio without submitting. Image and mixed menus were not exercised on
this device; the JVM tests cover their action list.

The updated localized instructions were installed in place on the same Galaxy
S22 in debug build `202612060232` (29942372), APK SHA-256
`c7cb62f6b1d00e8e3dcf9e0d821307035bf8fd5a2a2e8472261844b70b636482`.
The package update time advanced without resetting its first-install time.
The user accepted their latest manual test results; no per-model response
measurements were recorded for this build. The automated gesture test was
built but not run on the data-bearing phone.
