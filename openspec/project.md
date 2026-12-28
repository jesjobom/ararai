# Project Context

## Purpose

ArarAI is an Android hub for configured open LLMs. It manages local model
artifacts and runs Chat inference on-device without requiring hosted inference.
Optional user-initiated content and diagnostic reporting use a narrowly bounded
Firebase backend but are not required for local Chat. The project favors small,
validated increments and explicit runtime boundaries because mobile native
inference remains device-, driver-, model-, and workload-dependent.

## Current product

- The application starts at a Compose home hub with Chat, Models, and Settings
  destinations. Appearance can follow the system or use an
  explicitly selected light or dark theme.
- A checked-in static catalog defines every manageable model, artifact URL and
  hash, runtime, acceleration policy, input/reasoning capabilities, and default
  inference settings.
- Users can browse configured models in Chat and Transcription tabs,
  grouped by family and ordered from lighter to heavier artifacts. They can
  download, retry, cancel, update, delete, and select configured models.
  Startup never downloads a missing model without consent: a one-time prompt
  identifies the default model and approximate transfer size, while explicit
  download actions continue immediately on the current network. Without a local
  Chat model, normal Chat history remains accessible with submission blocked and
  Voice Chat remains visibly unavailable.
  Downloaded model cards open workload-specific benchmarks, and models whose
  declared RAM requirement fits currently available device memory are marked as
  recommended. Downloads are resumable foreground data transfers with
  notification progress, and the selected model persists locally.
- The Chat supports streamed generation, cancellation, persistent and
  renameable sessions, per-model conversational context and temperature
  overrides, bounded context with 10% estimation headroom beyond the output
  reserve, selectable Markdown and local LaTeX math output, settings, and
  capability-gated reasoning, plus language-aware native speech playback for
  completed assistant responses.
- Android single-item sharing accepts plain text, an image, or supported audio.
  It reuses the Chat session selector and places content in the composer without
  submitting it.
- Assistant configuration groups mode-specific instructions, optional tools,
  per-model conversational generation controls, and a global local-transcription
  language preference. LiteRT-LM total context is
  applied to its KV-cache capacity; unsupported independent response limits are
  disclosed rather than simulated. Runtime-backed last-turn metrics are
  ephemeral and benchmark runs retain fixed isolated parameters.
- Assistant configuration's Context tab shows mode-specific prompts and ordered,
  locally persisted memory shared across Chat and Voice Chat sessions. Eligible
  models may write one memory entry on an explicit user request when the Tools-tab
  memory-write switch is on (the default); disabling writes does not hide or
  delete stored memory. The model decides whether the user requested a memory
  write; the dispatcher gates the tool by user enablement and model capability.
  Prompts and
  memory share a bounded editable-content allowance; only whole oldest memory
  entries rotate. E4B tool writing and cross-session recall passed on the
  SM-S901E; Voice Chat and physical capacity rotation remain untested.
- Application tools are registered once with stable versioned contracts,
  independently declared model/widget eligibility, user enablement, credential
  readiness, and bounded structured dispatch. `wikipedia_pages@1` provides
  direct stable page lookup and `wikipedia_on_this_day@1` provides actual
  historical events for a calendar date; both are typed contracts available to
  verified models and widgets. The legacy `wikipedia_search@1` binding remains
  registered for compatibility.
- Opt-in Open-Meteo `weather_forecast@1` supplies bounded current and forecast
  data to eligible models and widgets. Chat and widget enablement are separate;
  calls require an explicit place name and never access device location.
  Missing-place requests return a controlled prompt for a target place.
  Explicit place names are geocoded. Provider attribution is displayed with
  weather widget results.
- Chat web search uses a focused-evidence `web_search@1` contract with Exa/Tavily
  fallback. Its complete model-visible result is budgeted per call to 25% of
  the effective total context tokens at four characters per token; this is an
  approximation and does not prevent native context exhaustion. Managed widgets
  may use `web_search_top_results@1` for up to ten
  ranked title/HTTPS URL results or `web_search_content@1` for up to three
  results with bounded excerpts. Widget web-search
  enablement defaults off, shares verified provider credentials but not Chat's
  enable switches. The top-results tool does not extract page content; the
  content tool reuses the Exa/Tavily provider chain with its own unchanged
  1,800-character reference and 500-character excerpt limits.
- Managed widgets provide bounded multi-round model authorship, strict
  staged validation, automatic advancement through successful stages, explicit
  retries and source/permission/schedule consent, immutable local
  revisions, unique inexact WorkManager schedules, manual refresh, stale cache,
  bounded observations and sanitized runs, and fixed Compose rendering. Android
  launcher instances may display a fixed projection of validated cached results,
  including a scrollable list of individual validated links; launcher rendering
  never executes model-authored code. A model
  runs only during a user-started foreground authoring workflow. Official Today in
  History and São Paulo/New York weather widgets come bundled in the same list,
  off until activated, without altering existing manual widgets on upgrade.
  Their bundled programs are read-only and refresh hourly. Refreshes execute
  the confirmed program without model inference. Eligibility is declared through
  `widget_authoring_pipeline_v1` for Gemma 4 E4B in the checked-in catalog;
  physical-device inference and full workflow behavior still require validation.
  Authoring discloses full tool and render contracts only after capability
  selection. Simple array cards use model-authored typed configuration and
  application-generated JavaScript; custom render source and existing accepted
  checkpoints remain supported.
- The widget runtime validates strict JSON manifests and separately hashed
  JavaScript, then executes bounded `plan` and `render` phases in fresh data-only
  QuickJS isolates. Plans reach only confirmed widget-eligible tools through the
  gateway. Presentations are validated renderer-neutral trees; canonical
  Wikipedia and web-result links must be result-proven and pass a second
  application-owned destination policy before a user gesture opens them.
- The optional calculator uses EvalEx 3.7.0 behind an application-owned bounded
  grammar and generic local-compute tool boundary. It is enabled by default
  unless explicitly disabled by the user,
  capability-gated per model, runs without network access, and never persists
  raw tool protocol or intermediate values.
- Chat with Gemma 4 E4B can use bundled Latin image OCR and a local receipt
  split tool under the calculator preference. The model supplies explicit
  allocations; the app validates receipt arithmetic, apportions in cents and
  displays the result directly. Real model and OCR behavior requires physical
  device validation. `read_image_text@1` returns concatenated ML Kit text by
  default, geometrically ordered rows for receipt splitting, or structured
  blocks and line bounding boxes. Debug Chat accepts `/ocr [text|lines|structured]`
  with one image to inspect the OCR independently of the LLM and splitter.
- Reasoning-only terminal generations are persisted as incomplete assistant
  responses. Normal Chat can show partial reasoning and labels a possible
  context-capacity cause only when cumulative native conversation tokens are near the configured
  limit. A non-blank answer whose native count reaches or exceeds the limit is
  retained with a yellow possible-incompleteness warning, not a confirmed stop
  reason. If a tool completed without a final answer, Chat identifies that
  sequence without guessing why the model stopped. Voice Chat avoids empty TTS and
  recovers its loop.
- Structured prompts can combine typed instructions, one recorded or shared audio
  attachment, and normalized images. For compatible LiteRT-LM models the order
  is text, audio, then images. Recordings remain in the draft until explicit send.
  Long-pressing Send prepares an editable, localized instruction appropriate to
  the draft without sending it. Audio-capable models receive audio directly. With a valid downloaded
  Whisper model, text-only models receive a locally produced transcript
  instead, and new audio messages persist transcript state for reconstructible
  context.
- Experimental Voice Chat runs contextual half-duplex turns for direct-audio
  models or text models backed by local Whisper transcription, compares offline
  WebRTC/Silero VAD and Android capture preprocessing, speaks streamed answers
  incrementally, and shares persisted conversations with normal Chat. Its
  per-turn in-app camera keeps audio capture and VAD active, restarts the silence
  window at camera interactions, and can capture automatically at the next valid
  pause or preserve a manually fixed photo.
- Per-model diagnostics expose model/runtime metadata and local benchmark
  measurements.
- Conversations, preferences, models, runtime caches, and Chat media are local.
  Android backup and device transfer are disabled for the application.
- Unexpected recoverable Chat generation failures can offer a consent-based,
  allowlisted diagnostic report. The app makes one authenticated and
  App-Check-protected Firestore REST commit with no persistence or retry;
  Firestore Rules validate and store accepted reports privately.
- Settings exposes generated license and attribution metadata for the resolved
  Gradle graph plus reviewed disclosures for native and downloadable artifacts.
- Local first-visit spotlight tours provide sequential, capability-aware guidance
  in Chat, Voice Chat, Model Management, and Assistant configuration. Home keeps
  only its first-model consent onboarding. Tour completion or dismissal is
  persisted per screen and can be restored from Settings.

Model downloads start at the artifact URLs declared in the catalog and follow
only bounded HTTPS redirects. A valid local model is sufficient for the core
Chat inference flow.

## Supported implementation baseline

- Namespace/application ID: `com.jesjobom.ararai`
- Android min SDK 28; compile and target SDK 36; arm64-v8a
- Kotlin 2.3.21; Jetpack Compose BOM 2026.06.00
- Canonical Android Gradle runtime: JDK 17; Firebase Emulator runtime: JDK 21;
  Android Gradle Plugin 9.2.x; Gradle 9.4.1
- Build Tools 36.0.0; Whisper and QuickJS use NDK 28.2.13676358 and CMake 3.22.1
- LiteRT-LM 0.20.0 for configured Gemma 4 LiteRT-LM bundles
- whisper.cpp 1.9.6 through JNI/NDK for transcription artifacts
- QuickJS 2026-06-04 through a project-owned data-only JNI bridge for bounded
  in-memory widget-program fixtures
- Bundled ML Kit Language ID 17.0.6 for offline response-language detection
- EvalEx 3.7.0 for bounded DECIMAL128 local calculation
- CameraX 1.5.0 for lifecycle-aware in-app photo preview and capture
- Android VAD 2.0.10 WebRTC/Silero adapters and ONNX Runtime Android 1.28.0 for
  experimental offline pause-detection comparison
- Plain SQLite for Chat sessions/messages and local preferences for model
  selection
- Debug builds use debug signing. Release builds require an external, explicitly
  configured upload keystore and password files; signing material is never
  stored in the repository.
- Production release and reproducible release-candidate builds use optimized
  R8/resource shrinking. Release mappings and related diagnostics are verified
  automatically; critical shrunk-runtime behavior still requires the physical
  smoke matrix in `docs/release-shrinking.md`.

Exact dependency versions and Android settings come from the checked-in Gradle
configuration. Exact Gemma 4 and Whisper model support comes from
`app/src/main/res/raw/fixed_model.properties`. Acceleration and real-model
behavior require physical multi-turn memory, responsiveness, ANR, and thermal
evidence.
Resolved Gradle graphs are locked per project, downloaded artifacts are verified
against checked-in SHA-256 metadata, and the wrapper distribution checksum is
pinned. Intentional updates follow `docs/dependency-updates.md`.

## Architecture

Local inference is isolated behind `LocalLlmEngine`, backed by LiteRT-LM for the
configured Gemma 4 chat models. UI and ViewModels consume runtime-neutral generation
events and structured message content rather than JNI or LiteRT-specific types.

The principal boundaries are:

- `model/`: catalog parsing, selection, resolution, integrity, and download;
- application-scoped model download coordination is hosted by an Android
  foreground data-sync service so activity recreation does not own transfers;
- `engine/`: runtime-neutral contracts plus the LiteRT-LM adapter;
- `engine/` keeps retained-resource ownership and conversation-reuse policy
  separate from Android LiteRT SDK callbacks;
- `chat/`: session state, bounded history presentation and context construction,
  dispatcher-isolated SQLite persistence, streaming durability, media ownership,
  replaceable local audio transcription and
  direct-audio/transcript routing;
- `voice/`: contextual voice-loop coordination, PCM capture/VAD, experimental
  preprocessing and diagnostics, response segmentation, and sequential TTS;
- `tools/`: stable application-tool contracts, registry, operational readiness,
  consumer eligibility, typed execution bindings, and bounded dispatch shared by
  model adapters and future non-model consumers;
- `widget/`: the model-independent tool gateway, strict program/capability/
  two-phase runtime contracts, managed SQLite repository, execution leases,
  scheduling, authorship/consent pipeline, constrained presentation decoder, and
  lifecycle controllers;
- `quickjs-runtime/`: vendored QuickJS library subset and data-only JNI adapter
  with fresh contexts, memory/stack/deadline/output limits, and cancellation;
- `ui/`: navigation, fixed widget rendering/management/authorship screens, and
  Compose presentation, with injectable adapters around
  a dedicated controller composition root that owns the shared local-LLM runtime,
  image import, audio recording/playback, response language identification,
  native text-to-speech, decoding, and draft cleanup;
- `benchmark/`: diagnostic state and inference measurement.

The native runtime may remain loaded across internal navigation when compatible,
but cancellation, replacement, and unload must retain clear ownership and
idempotent cleanup. Media files are app-owned and removed only when safe with
respect to remaining message references.

## Historical baseline

The project began as a single-screen, text-only llama.cpp/GGUF MVP with one
automatically downloaded configured model and no history, model picker, voice,
or image input. Those statements describe the first implementation slice only;
they are not current product constraints. Archived OpenSpec changes preserve
that history.

## Development and validation

Use TDD by default where an automated test is practical: establish the failing
behavior, implement the smallest complete change, then refactor without changing
the contract. Domain logic, ViewModels, persistence, catalog/download behavior,
media boundaries, and runtime ownership belong in automated tests.

`scripts/quality-gate.sh` is the common local/CI gate. Run it with JDK 17 active
and `FIREBASE_JAVA_HOME` pointing to a full JDK 21 installation. The Firebase
wrapper temporarily selects JDK 21 only for emulator tests; Gradle remains on
the canonical JDK 17 baseline. The gate runs pinned Kotlin
formatting and static analysis, unit/Robolectric tests, lint, debug app and
instrumentation builds, optimized release-candidate app and QuickJS
instrumentation builds, host-native execution of the shared QuickJS sandbox
core under ASan/UBSan and optimized release, verification of the
release-candidate-only manual runtime validator, and `openspec validate --all
--strict`. Android instrumentation execution requires a connected arm64 device:

```sh
./gradlew connectedDebugAndroidTest
```

When ADB is unavailable, the optimized release-candidate APK provides a
separate self-service QuickJS/runtime launcher that exports bounded device,
artifact, timing, termination, and process-memory evidence. Building that APK
does not replace a passing physical run. See `docs/device-validation.md`.

Physical validation remains mandatory for real-model inference, actual GPU
backend selection/fallback, JNI/vendor behavior, lifecycle under load, memory,
thermal behavior, permissions, media/storage cleanup, and backup/transfer.
Follow `docs/device-validation.md`; never infer these results from a successful
CI build.

The OpenClaw container builds and validates source. After a debug build,
`scripts/copy-debug-apk.sh` copies the APK to
`/home/node/.openclaw/jarvis/artifacts/ararai/app-debug.apk` for installation in
the environment with ADB access.

## Specification workflow and precedence

1. `openspec/specs/local-llm-hub/spec.md` is the canonical consolidated product
   contract.
2. An approved active change under `openspec/changes/<name>/` defines its pending
   delta until it is archived and merged into the consolidated spec.
3. Source code, resources, manifests, Gradle files, and tests define exact
   implemented configuration and provide implementation evidence.
4. This project context and the README summarize those sources for maintainers;
   they do not supersede them.
5. Archived changes are historical records and must not be linked as active
   plans.

Before completing or archiving a change, review whether it materially changes
capabilities, architecture, setup, validation, privacy, or supported workflows.
If it does, update the README and this context in the same change. Documentation
must distinguish implemented automated evidence from checks that require a
physical device.

## Known constraints and open work

- The model catalog is static; arbitrary user-provided model entries are not
  supported.
- Release signing supports a locally controlled external upload key. Automated
  production release publication is not configured.
- The generic GitHub runner builds the instrumentation APK but does not execute
  device tests.
- Runtime compatibility and acceleration vary by device and require the
  versioned physical-device matrix.
- Export/import of conversations and a user-facing storage/privacy dashboard
  are potential future capabilities, not implemented features.
