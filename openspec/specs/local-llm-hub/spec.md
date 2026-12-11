# local-llm-hub Specification

## Purpose
ArarAI is an Android hub for configured open LLMs. It manages model artifacts,
app-owned conversations and media, and runs Chat inference locally through
runtime-neutral boundaries without requiring an application backend, remote
database, or hosted inference API. Native runtime, acceleration, memory,
thermal, and real-model behavior remain subject to physical-device validation.

## Requirements

### Requirement: Android SDK 36 Target

The application SHALL target Android SDK 36 for the initial MVP.

#### Scenario: MVP build target

- **WHEN** the Android project scaffold is created
- **THEN** its target SDK is set to Android SDK 36
- **AND** compatibility with older Android versions is not treated as an MVP
  requirement.

### Requirement: Android Application Identity

The Android namespace and application ID SHALL start as `com.jesjobom.ararai`.

#### Scenario: Android project scaffold identity

- **WHEN** the Android project scaffold is created
- **THEN** the application namespace is `com.jesjobom.ararai`
- **AND** the application ID is `com.jesjobom.ararai`.

### Requirement: Initial Kotlin And Compose Versions

The project SHALL start with Kotlin 2.3.21 and Jetpack Compose BOM 2026.06.00.

#### Scenario: Compose scaffold dependencies

- **WHEN** the Android project scaffold is created
- **THEN** the Kotlin Android plugin version is 2.3.21
- **AND** the Compose Compiler Gradle plugin version is 2.3.21
- **AND** Compose libraries are aligned through BOM 2026.06.00.

### Requirement: Local-Only Inference

The application SHALL run LLM inference on the Android device for the MVP.

#### Scenario: Prompt execution

- **WHEN** the user submits a prompt
- **THEN** the configured local model handles inference on-device
- **AND** no remote inference API is called.

### Requirement: Configured Model Startup Resolution

The app SHALL support a configured Gemma 4 LiteRT-LM chat model catalog with one
default model and SHALL NOT initiate a model download solely because no local
chat model is available at startup.

#### Scenario: Load existing selected configured model

- **GIVEN** the selected configured Gemma model exists at its configured
  app-owned path
- **AND** the file passes the configured integrity check
- **WHEN** model resolution runs
- **THEN** the app can pass that file to the local inference engine
- **AND** the model list reports that model as available.

#### Scenario: Download missing selected configured model

- **GIVEN** no configured chat model is available locally
- **WHEN** the app starts with or without network access
- **THEN** the app reports the configured default model as missing or invalid
- **AND** does not start a model download without a user download action.

#### Scenario: Skip default download when another model is available

- **GIVEN** Gemma 4 E2B is missing
- **AND** another configured Gemma chat model is already available locally
- **WHEN** the app starts
- **THEN** the app does not download the default model
- **AND** the available model is selected for chat.

### Requirement: No External Backend For MVP

The MVP SHALL NOT require an external application backend, external database, or
hosted API to perform its core chat flow.

#### Scenario: Offline-capable core flow

- **GIVEN** the configured model is already available on the device
- **WHEN** the user opens the app and submits a text prompt
- **THEN** the app can produce a response without contacting an external backend.

### Requirement: Runtime Boundary

The application SHALL isolate Gemma 4 execution behind an inference engine
boundary backed by LiteRT-LM.

#### Scenario: Runtime replacement

- **WHEN** a future runtime is evaluated
- **THEN** the app can add another engine implementation without rewriting the
  chat UI or configured-model resolution flow.

#### Scenario: Real runtime behind boundary

- **GIVEN** a configured Gemma 4 LiteRT-LM model is available
- **WHEN** the chat flow requests generation
- **THEN** the app uses LiteRT-LM behind `LocalLlmEngine`
- **AND** the chat UI does not depend directly on LiteRT-LM types.

### Requirement: First Vertical Slice

The first implementation slice SHALL support a single-screen debug chat flow
backed by the local inference engine boundary and a real local model when the
configured GGUF file is already available.

#### Scenario: First prompt loop

- **GIVEN** the configured GGUF model is available at the standard location
- **WHEN** the user submits one text prompt
- **THEN** the app loads the model through the local inference engine boundary
- **AND** streams generated text back into the chat UI
- **AND** surfaces loading or generation failures in the UI.

#### Scenario: Existing model only

- **GIVEN** the configured GGUF model is missing, invalid, or still downloading
- **WHEN** the user opens chat
- **THEN** the app keeps prompt submission disabled
- **AND** reports the current model state
- **AND** does not ask the user to select another model.

### Requirement: Physical Device Test Loop

The early test loop SHALL prioritize a physical Android device over the Android
emulator.

#### Scenario: Debug APK validation

- **WHEN** a debug APK is built in the OpenClaw container
- **THEN** it is copied to
  `/home/node/.openclaw/jarvis/artifacts/ararai/app-debug.apk`
- **AND** the copied APK is transferred to an environment with ADB access
- **AND** installed on the physical device for validation.

### Requirement: Phase 1 Android Scaffold

Phase 1 SHALL create a buildable Android application scaffold for ArarAI.

#### Scenario: Buildable debug app

- **WHEN** the phase 1 scaffold is complete
- **THEN** the repository can build a debug APK for application ID
  `com.jesjobom.ararai`
- **AND** the app uses the approved Android SDK, Kotlin, Compose, Gradle, NDK,
  and CMake baseline.

### Requirement: Fixed Model Configuration

The checked-in configuration SHALL include Gemma 4 E2B and E4B LiteRT-LM chat
models and supported Whisper transcription models, with Gemma 4 E2B as default.

#### Scenario: Parse configured model catalog

- **WHEN** the app starts
- **THEN** it parses only supported LiteRT-LM chat and Whisper utility entries
- **AND** each entry defines its ID, source URL, expected local path, integrity
  metadata, expected download size, recommended free RAM, runtime, artifact
  format, acceleration, capabilities, and applicable inference parameters.

#### Scenario: Keep configured model list static

- **WHEN** the user opens model management
- **THEN** the app shows only models declared by checked-in configuration
- **AND** it shows no GGUF or llama.cpp chat model
- **AND** the UI does not allow arbitrary model entries to be added.

#### Scenario: Validate model resource metadata

- **GIVEN** a catalog entry declares expected download size or recommended free
  RAM
- **WHEN** the app parses the catalog
- **THEN** each declared value is a positive byte count.

### Requirement: Model Management Metadata Presentation

Home and model management SHALL present model metadata without exposing the
app-owned local file path or implying that static metadata is interactive.

#### Scenario: Present selected model on Home

- **GIVEN** a model is selected
- **WHEN** the user views Home
- **THEN** the `Model Manager` card shows the selected model name
- **AND** text, voice, image, unified reasoning, and CPU/GPU capabilities are
  presented as non-interactive badges
- **AND** the local model file path is not presented.

#### Scenario: Present configured model details

- **WHEN** the user views model management
- **THEN** every model shows non-interactive badges for runtime, acceleration,
  and supported capabilities
- **AND** reasoning request or output support is represented by one `Reasoning`
  badge
- **AND** a missing model shows its configured approximate download size
- **AND** an available model shows the current local file size
- **AND** the configured recommended free RAM is shown
- **AND** the local model file path is not presented.

### Requirement: Model Resolution State

Phase 1 SHALL resolve the configured model through a testable model-resolution
boundary before chat generation is enabled.

#### Scenario: Existing valid model

- **GIVEN** the configured model exists at the standard app-owned path
- **AND** it passes integrity validation
- **WHEN** model resolution runs
- **THEN** the app reports the model as available for the inference engine.

#### Scenario: Missing or invalid model

- **GIVEN** the configured model is missing or fails integrity validation
- **WHEN** model resolution runs
- **THEN** the app reports that download is needed or in progress
- **AND** chat submission remains disabled until the model becomes available.

### Requirement: Debug Chat Shell

Phase 1 SHALL provide a single-screen Compose debug chat shell backed by the
local inference engine boundary.

#### Scenario: Fake streamed response

- **GIVEN** the configured model is available
- **AND** the fake local inference engine is active
- **WHEN** the user submits a prompt
- **THEN** the UI streams deterministic response text into the chat view
- **AND** completion and error events are visible in UI state.

### Requirement: Debug APK Handoff

Phase 1 SHALL provide a repeatable way to hand off the debug APK from the
OpenClaw container to the external ADB environment.

#### Scenario: Copy debug APK artifact

- **WHEN** a debug APK build succeeds
- **THEN** the APK can be copied to
  `/home/node/.openclaw/jarvis/artifacts/ararai/app-debug.apk`
- **AND** the copy target remains outside Git-tracked project files.

### Requirement: Configured Model Download

The app SHALL download configured model artifacts only in response to an
explicit user download or retry action.

#### Scenario: Download missing model

- **GIVEN** the configured model file is missing from the app-owned model path
- **WHEN** the user chooses to download that model
- **THEN** the app starts downloading the configured model source immediately
  on the current network
- **AND** reports a downloading state and progress
- **AND** keeps chat submission disabled until validation succeeds.

#### Scenario: Retry failed model download

- **GIVEN** a configured model download fails
- **WHEN** the failure is shown to the user
- **THEN** the user can retry the same configured download
- **AND** the retry does not require selecting another model.

### Requirement: Safe Model File Promotion

The app SHALL keep the final configured model path reserved for validated model
files only.

#### Scenario: Promote validated temporary file

- **GIVEN** the configured model download completed into a sibling temporary
  file
- **AND** the temporary file matches the configured byte size and SHA-256
- **WHEN** validation succeeds
- **THEN** the app atomically renames the temporary file to the configured final
  model path
- **AND** reruns model resolution so the model becomes available.

#### Scenario: Reject invalid temporary file

- **GIVEN** the configured model download completed into a sibling temporary
  file
- **AND** the temporary file fails byte-size or SHA-256 validation
- **WHEN** validation fails
- **THEN** the app does not promote the temporary file to the final model path
- **AND** reports a failed state that can be retried.

### Requirement: Model Download Progress

The app SHALL surface progress while downloading the configured model.

#### Scenario: Known-size progress

- **GIVEN** the configured model has an expected byte size
- **WHEN** the model download is in progress
- **THEN** the app reports downloaded bytes and total bytes in startup state
- **AND** the debug UI renders progress derived from those values.

#### Scenario: Retry disabled during progress

- **GIVEN** the model download is in progress
- **WHEN** the debug UI renders the downloading state
- **THEN** retry is not shown as an available action.

### Requirement: Home Entry Point

The app SHALL start on a home screen that can grow into a feature hub.

#### Scenario: Launch home

- **WHEN** the app launches
- **THEN** the first visible screen is `Home`
- **AND** the screen exposes an action to open model status
- **AND** the screen exposes an action to open chat.

### Requirement: Model Status Screen

The app SHALL expose model download and availability details on a dedicated
model management screen.

#### Scenario: View configured models

- **GIVEN** the user is on `Home`
- **WHEN** the user opens models
- **THEN** the app shows the configured model list
- **AND** each model shows its availability or download state
- **AND** downloading models show progress when available.

#### Scenario: Manage model file

- **GIVEN** the user is viewing the model list
- **WHEN** a configured model is missing, failed, or available
- **THEN** the app offers the applicable action to download, retry, update by
  redownloading, or delete the local model file.

#### Scenario: Select active model

- **GIVEN** the user is viewing the model list
- **WHEN** the user selects a configured model
- **THEN** the selected model becomes the active model state used by chat
- **AND** missing or invalid selected models start the configured download flow.

### Requirement: Stub Chat Entry Point

The app SHALL keep the dedicated chat screen reachable from home while replacing
the app runtime chat engine with real local inference once native integration is
available.

#### Scenario: Open chat from home

- **GIVEN** the user is on `Home`
- **WHEN** the user opens chat
- **THEN** the app shows the chat screen
- **AND** the chat screen shows the current model availability state.

#### Scenario: Return from chat

- **GIVEN** the user is on the chat screen
- **WHEN** the user taps the back action
- **THEN** the app returns to `Home`.

#### Scenario: Keep fake engine for tests

- **WHEN** JVM tests need deterministic chat generation behavior
- **THEN** the fake/stub `LocalLlmEngine` remains available for test wiring
- **AND** production app wiring can use the real engine without changing chat UI
  code.

### Requirement: Stub Chat Conversation Flow

The chat screen SHALL support a basic text conversation flow suitable for
validating the user experience before native inference exists.

#### Scenario: Send prompt with available model

- **GIVEN** the configured model is available
- **AND** the user typed a non-blank prompt
- **WHEN** the user sends the prompt
- **THEN** the app appends the user message to the conversation
- **AND** clears the prompt input
- **AND** shows that generation is in progress
- **AND** appends deterministic fake assistant output from the stub engine
- **AND** re-enables sending after generation completes.

#### Scenario: Block send while unavailable or busy

- **GIVEN** the prompt is blank, the configured model is unavailable, or
  generation is already in progress
- **WHEN** the chat screen renders
- **THEN** the send action is disabled.

#### Scenario: Surface generation failure

- **GIVEN** the fake/stub engine reports a generation failure
- **WHEN** generation fails
- **THEN** the chat screen shows an error state
- **AND** preserves the conversation messages already shown
- **AND** allows the user to edit the prompt and try again when sending is
  otherwise allowed.

### Requirement: Real Local LLM Runtime

The app SHALL provide LiteRT-LM local inference for configured Gemma 4 bundles
that are present and valid on the device.

#### Scenario: Load available configured model

- **GIVEN** model startup reports a configured Gemma model as available
- **WHEN** chat starts real generation
- **THEN** the app loads that exact `.litertlm` bundle through LiteRT-LM
- **AND** applies the configured inference defaults
- **AND** does not use a remote inference API.

#### Scenario: Native load failure

- **GIVEN** the configured Gemma model is reported available
- **AND** LiteRT-LM fails to load it
- **WHEN** the user attempts generation
- **THEN** the chat screen shows a load error
- **AND** prompt submission becomes available again when otherwise ready
- **AND** the app does not crash.

### Requirement: Real Chat Generation Flow

The chat screen SHALL use the real local engine to generate assistant text while
preserving the existing conversation behavior and configured inference limits.

#### Scenario: Stream real assistant output

- **GIVEN** the configured model is available
- **AND** the real local engine is loaded or can be loaded
- **AND** the user typed a non-blank prompt
- **WHEN** the user sends the prompt
- **THEN** the app appends the user message to the conversation
- **AND** creates an assistant message for streamed output
- **AND** formats the prompt using the loaded model's chat template when
  available
- **AND** limits generated output using the configured maximum generated tokens
- **AND** appends generated token text as it arrives
- **AND** re-enables sending after generation completes.

#### Scenario: Block concurrent generation

- **GIVEN** model loading or generation is already in progress
- **WHEN** the chat screen renders
- **THEN** the send action is disabled
- **AND** no second generation request starts.

#### Scenario: Surface real generation failure

- **GIVEN** the real local engine reports a generation failure
- **WHEN** generation fails
- **THEN** the chat screen shows an error state
- **AND** preserves the conversation messages already shown
- **AND** allows the user to edit the prompt and try again when sending is
  otherwise allowed.

### Requirement: Native Runtime Lifecycle

The app SHALL manage native inference resources so chat navigation and
cancellation do not leak active model work.

#### Scenario: Leave chat during generation

- **GIVEN** real generation is in progress
- **WHEN** the user leaves the chat screen
- **THEN** the app cancels active generation
- **AND** releases or schedules release of native inference resources
- **AND** does not append further tokens to the hidden chat screen.

#### Scenario: Unload loaded model

- **GIVEN** a real model context is loaded
- **WHEN** the chat lifecycle ends or the configured model becomes unavailable
- **THEN** the app calls the engine unload path
- **AND** releases native resources associated with the loaded model.

### Requirement: Native Runtime Validation

The real LLM integration SHALL be validated with automated boundary tests and a
physical-device smoke test.

#### Scenario: Automated boundary validation

- **WHEN** the implementation is complete
- **THEN** JVM tests cover chat state transitions for loading, generation,
  completion, failure, and cancellation
- **AND** fake-engine tests continue to pass without native libraries.

#### Scenario: Physical device smoke test

- **GIVEN** a debug APK is installed on a physical Android device
- **AND** the configured GGUF file is already present and valid
- **WHEN** the user opens chat and sends a short prompt
- **THEN** the app produces assistant text from local inference
- **AND** the app remains responsive
- **AND** leaving chat does not crash the app.

### Requirement: Configured Generation Token Limit

The app SHALL read the maximum generated-token count from checked-in model
configuration.

#### Scenario: Use configured max tokens

- **GIVEN** the configured model is available
- **AND** the model configuration defines `inference.maxTokens`
- **WHEN** the chat runtime starts generation
- **THEN** the real local engine passes that maximum token count to native
  generation
- **AND** the value is not hardcoded in the engine.

#### Scenario: Reject invalid max tokens

- **GIVEN** the configured model declares a non-positive `inference.maxTokens`
- **WHEN** the app parses model configuration
- **THEN** parsing fails with a configuration error.

### Requirement: Mobile Inference Benchmark Screen

The app SHALL expose a dedicated benchmark screen for repeatable local
inference measurements, SHALL open it for the exact downloaded reasoning model
chosen in Model Management, and SHALL label only runtime-backed token
measurements as token counts or token throughput.

#### Scenario: Open benchmark from home

- **GIVEN** the user is viewing a downloaded reasoning model in Model
  Management
- **WHEN** the user opens its benchmark
- **THEN** the app shows a benchmark screen for that exact model
- **AND** back navigation returns to Model Management.

#### Scenario: View stable benchmark parameters

- **GIVEN** the user is viewing the benchmark screen
- **THEN** the app shows the selected model
- **AND** shows the backend label
- **AND** shows the benchmark prompt label, context token limit, and maximum
  generated token limit used for the run.

#### Scenario: Run benchmark for available model

- **GIVEN** the selected configured model is available locally
- **AND** its runtime exposes native prefill and decode statistics
- **WHEN** the user starts the benchmark
- **THEN** the app loads the selected model through the local inference engine
- **AND** generates text with stable benchmark parameters
- **AND** reports load time and time to first token separately
- **AND** reports native prefill token count and throughput separately from
  native decode token count and throughput
- **AND** does not use streamed callback count as generated token count.

#### Scenario: Run benchmark without native token metrics

- **GIVEN** the selected runtime does not expose a trustworthy token count
- **WHEN** the benchmark completes
- **THEN** the app reports the available latency and elapsed-time measurements
- **AND** any fallback throughput has an accurate non-token unit
- **AND** the app does not label streamed callback chunks as tokens.

#### Scenario: Block benchmark for unavailable model

- **GIVEN** the selected configured model is missing, downloading, invalid, or
  failed
- **WHEN** the user views Model Management
- **THEN** the app does not expose its benchmark action
- **AND** retains the action needed to make the model available locally.

### Requirement: GPU-Default Local Inference

The app SHALL use bounded GPU-accelerated local inference as the default runtime
path for configured GPU-preferred GGUF models when the device supports the
native GPU backend, and SHALL NOT translate GPU preference into unlimited model
offload.

#### Scenario: Load with GPU offload first

- **GIVEN** a configured GPU-preferred GGUF model is available locally
- **WHEN** the real local inference engine loads the model
- **THEN** it requests the model's configured finite GPU-layer count
- **AND** a legacy entry without an explicit count uses a conservative finite
  default
- **AND** no user-facing menu or setting is required to enable GPU usage
- **AND** the runtime does not use an unlimited layer sentinel.

#### Scenario: Graceful fallback when GPU load fails

- **GIVEN** the device cannot initialize the native GPU backend for the model
- **WHEN** the real local inference engine attempts to load or safely retry the
  model
- **THEN** the app may retry CPU-only loading to keep the flow from crashing
- **AND** CPU-only loading requests zero GPU layers
- **AND** the default attempted path remains bounded GPU acceleration.

### Requirement: GPU Runtime Benchmark Label

The benchmark screen SHALL identify the local runtime as GPU-default so
benchmark results are not confused with previous CPU-only measurements.

#### Scenario: View GPU-default benchmark backend

- **WHEN** the user opens the benchmark screen
- **THEN** the backend label identifies the llama.cpp Vulkan/GPU-default runtime.

### Requirement: Runtime Metadata In Benchmark

The benchmark screen SHALL display the selected model runtime so results can be
compared across runtime libraries and acceleration policies.

#### Scenario: View selected runtime in benchmark details

- **GIVEN** the user opens the benchmark screen
- **WHEN** a configured model is selected
- **THEN** the benchmark details show the selected model's runtime and
  acceleration policy.

### Requirement: LiteRT-LM Gemma Runtime

The app SHALL support configured Gemma 4 models using the LiteRT-LM runtime and
`.litertlm` artifact format.

#### Scenario: Load configured Gemma LiteRT-LM model

- **GIVEN** the selected configured model declares `runtime=litert_lm`
- **AND** the model artifact is available and valid at its configured app-owned
  path
- **WHEN** chat or benchmark loads the model
- **THEN** the app initializes LiteRT-LM with that exact `.litertlm` file
- **AND** does not pass the file to llama.cpp.

#### Scenario: Prefer GPU for LiteRT-LM Gemma

- **GIVEN** the selected configured LiteRT-LM model declares
  `acceleration=gpu_preferred`
- **WHEN** the app initializes the LiteRT-LM engine
- **THEN** the engine requests the LiteRT-LM GPU backend.

#### Scenario: Surface LiteRT-LM generation failure

- **GIVEN** LiteRT-LM fails to initialize or generate text
- **WHEN** the user runs chat or benchmark
- **THEN** the app reports a controlled generation failure
- **AND** the app does not crash.

### Requirement: Internal Back Navigation

The app SHALL handle Android system back from internal screens by returning to
Home instead of exiting the application.

#### Scenario: Back from internal screen

- **GIVEN** the user is on Chat, Benchmark, or Models
- **WHEN** Android system back is pressed
- **THEN** the app returns to Home
- **AND** releases active work associated with the internal screen.

### Requirement: Long Running Operation Cancellation

The app SHALL expose cancellation controls for model download, chat generation,
and benchmark execution.

#### Scenario: Cancel model download

- **GIVEN** a configured model is downloading
- **WHEN** the user cancels the download
- **THEN** the active download job is cancelled
- **AND** the temporary `.part` file is removed
- **AND** the model returns to a non-downloading state.

#### Scenario: Cancel chat generation

- **GIVEN** chat generation is active
- **WHEN** the user cancels generation
- **THEN** active generation is cancelled
- **AND** local runtime resources are unloaded
- **AND** the UI becomes ready for another prompt when the model is available.

#### Scenario: Cancel benchmark run

- **GIVEN** benchmark execution is active
- **WHEN** the user cancels the benchmark
- **THEN** active benchmark work is cancelled
- **AND** local runtime resources are unloaded
- **AND** the benchmark UI reports a cancelled state.

### Requirement: Build Timestamp Version Label

The app SHALL display a build timestamp version label on Home.

#### Scenario: Build creates timestamp version

- **WHEN** the debug APK is built
- **THEN** the app version name is generated from the build timestamp in
  `yyyyMMddHHmm` format
- **AND** Home displays it as `v<timestamp>`.

### Requirement: Stream Model Downloads To Disk

The app SHALL stream model downloads directly to disk instead of buffering the
entire model in memory.

#### Scenario: Download large model artifact

- **GIVEN** a configured model download starts
- **WHEN** bytes are received from the network
- **THEN** the app writes them incrementally to a sibling `.part` file
- **AND** promotes only the validated file to the final model path.

### Requirement: Pruned Test Model Catalog

The checked-in catalog SHALL include only currently useful test models.

#### Scenario: View configured model list

- **WHEN** the user opens Models
- **THEN** the list includes SmolLM2, Llama 3.2, and Gemma 4 LiteRT-LM
- **AND** the list does not include Gemma 4 GGUF CPU or Phi-4.

### Requirement: Material App Foundation

The app SHALL use a consistent Material 3 foundation for primary screens,
including a shared theme, top-level navigation treatment, and predictable
spacing/action hierarchy.

#### Scenario: Daily-use screen structure

- **WHEN** the user opens Home, Chat, Models, or Diagnostics
- **THEN** each screen uses the shared Material app theme
- **AND** screen titles, back navigation, content spacing, buttons, progress,
  and error states follow a consistent Material 3 treatment.

### Requirement: Chat-Centered Home

Home SHALL present Chat and Voice Chat as daily-use conversation actions while
keeping model management and settings visible. Model benchmark access SHALL be
owned by downloaded model cards rather than a separate Home destination.

#### Scenario: Home action hierarchy

- **GIVEN** a configured chat model is available locally
- **WHEN** the user opens the app Home screen
- **THEN** Chat and Voice Chat use visually consistent, fully clickable cards
- **AND** model management and settings use a consistent utility card treatment
- **AND** no Home destination requires a nested action button
- **AND** Home does not present a standalone reasoning benchmark or diagnostics
  destination.

#### Scenario: Home action hierarchy without a chat model

- **GIVEN** no configured chat model is available locally
- **WHEN** the user opens the app Home screen
- **THEN** normal Chat remains visually available and opens its conversation history
- **AND** Voice Chat uses a disabled visual treatment
- **AND** tapping Voice Chat shows brief guidance to download a model
- **AND** Model Management remains available.

### Requirement: Benchmark Diagnostic Scope

Benchmark UI SHALL remain an on-demand diagnostics surface and SHALL NOT add
benchmark history or model-comparison workflows.

#### Scenario: Diagnostic benchmark only

- **WHEN** the user opens the benchmark screen
- **THEN** the UI presents the selected model's current diagnostic run controls
- **AND** it does not present benchmark history
- **AND** it does not compare multiple models.

### Requirement: Persistent Selected Model

The app SHALL persist the user's selected model ID locally and restore it on
startup when the model still exists in the checked-in catalog.

#### Scenario: Restore selected model

- **GIVEN** the user selected a non-default configured model
- **WHEN** the app is restarted
- **THEN** the previously selected model is selected again
- **AND** the app falls back to the normal catalog selection only if that model
  ID no longer exists.

### Requirement: Persistent Chat Sessions

The app SHALL persist conversations and their messages locally on the device
and SHALL make the same canonical conversation history available to normal Chat
and Voice Chat.

#### Scenario: Resume session after restart

- **GIVEN** a conversation contains user and assistant messages created through
  normal Chat, Voice Chat, or both
- **WHEN** the app is restarted
- **THEN** the conversation is available in Chat
- **AND** its messages, media, completed transcripts, and completion states are
  restored
- **AND** Voice Chat can continue that same conversation.

#### Scenario: Manage sessions

- **WHEN** the user uses the session controls in normal Chat or idle Voice Chat
- **THEN** the user can create a new conversation
- **AND** switch between conversations
- **AND** rename the current conversation
- **AND** delete a conversation without deleting other conversations
- **AND** the current conversation selection applies when Voice Chat opens.

#### Scenario: Preserve screen origin without splitting history

- **WHEN** a turn is persisted from normal Chat or Voice Chat
- **THEN** it may record its originating interaction mode
- **AND** origin does not create a separate session or context
- **AND** both screens observe one ordered canonical history.

### Requirement: Configured Chat System Prompt

The app SHALL compose an effective system instruction from app-owned invariants
a bounded locally persisted user instruction selected independently for
normal Chat or Voice Chat, and bounded shared memory available across both modes
and all conversation sessions.

#### Scenario: Initialize instruction preferences

- **GIVEN** the user has not customized either interaction mode
- **WHEN** instruction preferences are loaded
- **THEN** normal Chat uses its checked-in default user instruction
- **AND** Voice Chat uses its checked-in default user instruction
- **AND** app-owned invariant instructions remain present and non-editable.

#### Scenario: Build prompt with configured system prompt

- **GIVEN** the effective configured system instruction is present
- **AND** a persisted conversation has previous eligible messages
- **WHEN** either Chat screen submits a new turn that requires context
  initialization
- **THEN** generation receives the effective system instruction
- **AND** recent eligible conversation history
- **AND** the new user message
- **AND** a compatible incremental native continuation does not prefill that
  unchanged history again.

#### Scenario: Build a normal-Chat prompt

- **GIVEN** normal Chat has a persisted user instruction
- **WHEN** normal Chat submits a turn that requires context initialization
- **THEN** generation receives the app-owned invariant instruction
- **AND** the normal-Chat user instruction
- **AND** the same ordered shared-memory entries used by Voice Chat
- **AND** recent eligible canonical conversation history
- **AND** the new user message.

#### Scenario: Build a Voice-Chat prompt

- **GIVEN** Voice Chat has a persisted user instruction
- **WHEN** Voice Chat submits a turn that requires context initialization
- **THEN** generation receives the app-owned invariant instruction
- **AND** the Voice-Chat user instruction
- **AND** the same ordered shared-memory entries used by normal Chat
- **AND** recent eligible canonical conversation history
- **AND** the new user turn.

#### Scenario: Add current temporal context to a conversation turn

- **GIVEN** the device has a current local date and configured time zone
- **WHEN** normal Chat or Voice Chat builds a generation request
- **THEN** the effective system instruction contains the current local date,
  time-zone identifier, and UTC offset
- **AND** the temporal context is regenerated for that turn
- **AND** it appears only once in the projected prompt
- **AND** it is not persisted as canonical conversation history.

#### Scenario: Keep editable context within a shared budget

- **GIVEN** the user's mode-specific prompts and ordered memory entries
- **WHEN** either mode constructs its effective instruction
- **THEN** the active prompt and shared memory fit the shared editable-context
  allowance, independently of the selected model's larger total context window
- **AND** neither mode's prompt is rotated or silently truncated
- **AND** the allowance is enforced against the longer of the two prompts so
  the same memory fits with either mode.

#### Scenario: Restore an instruction default

- **GIVEN** the user customized one interaction mode's instruction
- **WHEN** the user restores that mode's default
- **THEN** only that editable instruction returns to its checked-in default
- **AND** the other interaction mode remains unchanged
- **AND** canonical conversation history remains unchanged.

#### Scenario: Add shared memory to later sessions

- **GIVEN** the user explicitly saved a memory entry
- **WHEN** a later Chat or Voice Chat turn starts in any session
- **THEN** the entry is included in the effective instruction
- **AND** it is not added to canonical conversation history.

#### Scenario: Invalidate stale native instructions

- **GIVEN** the runtime retains a native conversation
- **WHEN** the effective instruction or advertised tool set for the next turn
  or shared memory differs from the retained conversation
- **THEN** the retained native conversation is not reused
- **AND** a fresh compatible context is initialized from bounded canonical
  history
- **AND** persisted conversation messages remain unchanged.

### Requirement: Simple Context Window Management

The shared conversation coordinator SHALL project a contiguous suffix of
recent eligible persisted user turns using a context budget based on the
selected model's configured context size, independently of whether the new
turn originates in normal Chat or Voice Chat. It SHALL keep the system
instruction, current user turn, and configured output reserve outside the
droppable history.

#### Scenario: Keep projected turns whole without changing stored history

- **WHEN** a historical turn is included or omitted
- **THEN** a historical user turn and its associated assistant response, when
  present, SHALL be included or omitted together. Exclusion from the
  projected context SHALL NOT delete or modify canonical conversation
  messages.

#### Scenario: Reserve estimation headroom

- **WHEN** the coordinator calculates the approximate input budget
- **THEN** the approximate input budget SHALL reserve an additional 10% of
  the configured context capacity beyond the configured output reserve. This
  headroom reduces estimation error but does not guarantee that native
  tokenization, tool schemas, or generation will fit.

#### Scenario: Long session prompt construction

- **GIVEN** persisted history is longer than the selected model's context budget
- **WHEN** a new turn requires a reconstructed prompt or native-session rehydration
- **THEN** the coordinator includes the newest contiguous eligible user turns that fit the budget
- **AND** omits the first non-fitting turn and all older turns rather than backfilling shorter old messages
- **AND** does not split an associated user/assistant pair or perform automatic summarization.

#### Scenario: Compatible incremental continuation

- **GIVEN** the runtime retains compatible native conversation state for the same canonical history
- **WHEN** either Chat screen submits the next turn
- **THEN** context budgeting verifies compatibility with the projected contiguous suffix
- **AND** the runtime receives only the new user content
- **AND** unchanged persisted history is not sent again.

#### Scenario: Recent historical turn does not fit

- **GIVEN** the newest eligible historical user turn does not fit after the system instruction, current user turn, and output reserve
- **WHEN** normal Chat or Voice Chat projects the next request
- **THEN** no earlier history is substituted for that non-fitting turn
- **AND** the stored session remains complete and available to the user.

#### Scenario: Increase the configured context window

- **GIVEN** older eligible turns were omitted from a smaller projected context
- **WHEN** the user increases the selected model's effective context capacity
- **THEN** projection can include additional consecutive older turns that now fit
- **AND** it reads beyond a fixed recent-message cap when necessary using bounded persistence work
- **AND** no omitted messages need to be restored or rewritten.

#### Scenario: Additional input headroom moves the boundary

- **GIVEN** a model has a configured context capacity and output reserve
- **WHEN** Chat or Voice Chat selects historical turns for the next request
- **THEN** the approximate input budget excludes the output reserve and a further 10% of context capacity, rounded up to whole tokens
- **AND** the Chat indicator derives from that same selection
- **AND** increasing context capacity can make older complete turns eligible again.

#### Scenario: Sliding boundary invalidates a retained native conversation

- **GIVEN** a LiteRT-LM conversation retains a different historical transcript than the newly projected suffix
- **WHEN** the next turn is submitted
- **THEN** the retained conversation is not reused
- **AND** a fresh conversation receives the selected bounded history exactly once.

### Requirement: Model Input Capability Metadata

The configured model catalog SHALL declare the input modalities supported by each
model/runtime combination.

#### Scenario: Default existing models to text input

- **GIVEN** a configured model entry does not declare explicit input
  capabilities
- **WHEN** the model catalog is parsed
- **THEN** the app treats text input as supported
- **AND** treats image and audio input as unsupported.

#### Scenario: Parse explicit multimodal capabilities

- **GIVEN** a configured model entry declares text, image, or audio input
  capabilities
- **WHEN** the model catalog is parsed
- **THEN** the resulting model metadata exposes those capabilities to chat UI
  state and runtime validation.

#### Scenario: Do not infer media support from model name

- **GIVEN** a configured model name or artifact URL contains words that suggest
  vision, image, audio, or multimodal support
- **WHEN** the model entry lacks explicit media input capabilities
- **THEN** the app does not show image or audio input controls for that model.

### Requirement: Structured Multimodal Messages

The chat domain SHALL represent user messages as structured prompt content where
a text instruction, one audio attachment, and multiple image attachments may
coexist in the same draft and user message. An image-only first turn SHALL use
the default image-description prompt as its automatic session title.

#### Scenario: Text-only message remains supported

- **GIVEN** the selected model supports text input
- **WHEN** the user submits a non-empty text prompt with no media
- **THEN** the chat request contains a text prompt with no image attachments
- **AND** generation proceeds through the selected local runtime.

#### Scenario: Text prompt with image attachments

- **GIVEN** the selected model supports image input
- **AND** the selected model supports text input
- **WHEN** the user submits a text prompt with one or more image attachments
- **THEN** the chat request contains the text prompt and image attachments
- **AND** the app sends the structured request to the local inference engine.

#### Scenario: Image-only prompt

- **GIVEN** the selected model supports image input
- **WHEN** the user submits one or more image attachments without typed text or
  audio
- **THEN** the send action is enabled
- **AND** the chat request includes a default image-description text prompt
- **AND** the app sends the image attachments to the local inference engine.

#### Scenario: Audio prompt

- **GIVEN** the selected model supports audio input
- **WHEN** the user submits an audio prompt without an image
- **THEN** the chat request contains audio prompt content
- **AND** the app sends the audio directly to the local inference engine
- **AND** the app does not transcribe the audio before generation.

#### Scenario: Audio prompt with image attachment

- **GIVEN** the selected model and runtime support audio and image input in one
  request
- **WHEN** the user submits an audio prompt with a current image attachment
- **THEN** the chat request contains the audio and image as parts of the same
  user turn
- **AND** the app sends both media inputs to the local inference engine.

#### Scenario: Transcribed audio prompt with image attachment

- **GIVEN** the selected model supports text and image input but not direct audio
- **AND** local transcription is available
- **WHEN** the user submits an audio prompt with a current image attachment
- **THEN** the app transcribes the audio locally
- **AND** submits the resulting text and image as parts of the same user turn
- **AND** persists the original audio, transcript state, and image together.

#### Scenario: Read a legacy audio message without typed text

- **GIVEN** an audio message was saved by a version that did not support typed
  instructions on audio messages
- **WHEN** the message is read from local history
- **THEN** the missing instruction is treated as empty without changing its
  recording, images, or transcription.

#### Scenario: Audio attachment can include text and images

- **GIVEN** the user has attached an audio recording in the Chat composer
- **WHEN** the user enters an instruction, attaches images and explicitly sends
  the draft
- **THEN** the app persists the instruction separately from the audio and its
  transcript
- **AND** for a compatible LiteRT-LM model, the current turn is submitted in
  instruction, audio, image order
- **AND** for a model using local transcription, the transcript is identified
  separately from the typed instruction in the request.

#### Scenario: Empty draft cannot be submitted

- **GIVEN** the chat draft has no text prompt, no image attachment, and no audio
  prompt
- **WHEN** the user opens the chat composer
- **THEN** the send action remains disabled.

#### Scenario: Image-only prompt titles a new session

- **GIVEN** a new Chat session and a model that supports image input
- **WHEN** the user submits one or more image attachments without typed text or
  audio
- **THEN** the request includes the default image-description text prompt
- **AND** the session title uses that prompt instead of remaining `New chat`.

### Requirement: Image Input Normalization

The app SHALL copy selected image inputs into app-owned storage and normalize
large camera images before sending them to multimodal runtimes.

#### Scenario: Normalize selected image

- **GIVEN** the user selects an image attachment
- **WHEN** the app imports the image
- **THEN** it decodes the selected image
- **AND** writes an app-owned JPEG copy
- **AND** constrains the longest side to a fixed mobile-friendly input size
- **AND** sends the normalized file path to the local inference engine.

#### Scenario: Render image thumbnail in chat

- **GIVEN** a draft or stored chat message contains an image attachment
- **WHEN** the chat screen renders it
- **THEN** the user can see a thumbnail preview of the local image file.

### Requirement: Capability-Gated Chat Controls

The chat UI SHALL expose media input controls only when the selected model and
runtime support the corresponding modality.

#### Scenario: Hide image action for image-unsupported model

- **GIVEN** the selected model does not support image input
- **WHEN** the chat composer is displayed
- **THEN** no image attachment action is presented.

#### Scenario: Hide audio action for audio-unsupported model

- **GIVEN** the selected model does not support audio input
- **WHEN** the chat composer is displayed
- **THEN** no audio attachment action is presented.

#### Scenario: Show supported media actions

- **GIVEN** the selected model supports image and audio input
- **AND** the selected runtime implementation supports both modalities
- **WHEN** the chat composer is displayed
- **THEN** the image and audio actions are presented.

### Requirement: Multimodal Runtime Boundary

The local inference engine boundary SHALL accept structured message parts and
validate modality support before generation.

#### Scenario: Reject unsupported multimodal request before inference

- **GIVEN** the selected runtime is text-only
- **AND** a chat request contains image attachments or an audio prompt
- **WHEN** generation is requested
- **THEN** the app returns a controlled generation failure
- **AND** it does not call the native text-only inference path.

#### Scenario: Send multimodal content through LiteRT-LM

- **GIVEN** the selected model uses the LiteRT-LM runtime
- **AND** the selected model declares support for every input modality in the
  request
- **WHEN** generation is requested with a text prompt, image attachments, or an
  audio prompt
- **THEN** the LiteRT-LM engine converts that structured request to LiteRT-LM
  content
- **AND** sends them to the LiteRT-LM conversation API.

#### Scenario: Keep llama.cpp text-only for this change

- **GIVEN** the selected model uses the llama.cpp runtime
- **WHEN** chat generation is requested
- **THEN** text-only requests continue to use the existing llama.cpp path
- **AND** requests containing image attachments or audio prompts are rejected
  before JNI.

### Requirement: Multimodal Chat Persistence

The app SHALL persist structured chat content locally so multimodal chat
history can be displayed after app restart.

#### Scenario: Persist structured chat content

- **GIVEN** a submitted user message contains a text prompt with image
  attachments or an audio prompt
- **WHEN** the message is stored
- **THEN** the prompt content is persisted
- **AND** image and audio references point to app-owned local media files.

#### Scenario: Migrate existing text-only history

- **GIVEN** existing persisted chat messages contain only text
- **WHEN** the app opens the upgraded chat store
- **THEN** each existing message is represented as structured text-prompt
  content with no image attachments
- **AND** the existing conversation remains visible.

#### Scenario: Render stored multimodal messages

- **GIVEN** chat history contains stored image attachments or audio prompts
- **WHEN** the chat screen renders the conversation
- **THEN** the user can see the typed instruction and playable audio or image
  attachments together in the corresponding user message.

### Requirement: Defensive llama.cpp Sampling

The llama.cpp runtime SHALL use a sampler chain that reduces common degenerate
local-generation loops.

#### Scenario: Initialize defensive sampler chain

- **GIVEN** a llama.cpp model is loaded
- **WHEN** the native runtime initializes generation
- **THEN** it configures top-k sampling
- **AND** top-p sampling
- **AND** min-p sampling
- **AND** a repeat penalty over recent tokens
- **AND** temperature sampling before distribution sampling.

### Requirement: Structured llama.cpp Chat Template Input

The llama.cpp runtime SHALL apply GGUF chat templates to structured chat
messages instead of to a preformatted transcript embedded inside one user
message.

#### Scenario: Pass separate roles to native chat template

- **GIVEN** a text-only llama.cpp generation request includes a system prompt,
  prior user/assistant turns, and a current user prompt
- **WHEN** generation starts for a model that exposes a GGUF chat template
- **THEN** the native template receives separate `system`, `user`, and
  `assistant` role messages in chronological order
- **AND** the current user message is the last supplied chat message
- **AND** generation uses the formatted template output with assistant
  generation prompt enabled.

#### Scenario: Fallback without native chat template

- **GIVEN** a text-only llama.cpp generation request includes structured chat
  messages
- **AND** the loaded GGUF model does not expose a usable chat template
- **WHEN** generation starts
- **THEN** the app falls back to a plain transcript representation
- **AND** the fallback transcript preserves the same chronological roles and
  current user prompt.

### Requirement: Chat Settings Overlay

The Chat screen SHALL expose a compact settings overlay for chat-specific
options.

#### Scenario: Open chat settings

- **GIVEN** the user is on the Chat screen
- **WHEN** the user opens Chat settings
- **THEN** the app shows an overlay above the chat content
- **AND** the overlay is visually consistent with the existing session list
  surface
- **AND** the overlay can be dismissed without leaving Chat.

#### Scenario: Future settings can be added

- **GIVEN** the Chat settings overlay is displayed
- **WHEN** new chat-specific options are added later
- **THEN** they can be placed in the same overlay without changing the main
  message list or composer layout.

### Requirement: Reasoning Chat Controls

The Chat settings overlay SHALL provide controls for enabling model reasoning
and for showing reasoning content.

#### Scenario: Gate reasoning controls by selected model

- **GIVEN** the selected model does not declare reasoning request support
- **WHEN** the user opens Chat settings
- **THEN** Enable reasoning is unavailable for that model
- **AND** chat generation requests for that model do not include a
  reasoning-enabled preference.

#### Scenario: Parse configured reasoning capabilities

- **GIVEN** a checked-in model catalog entry declares reasoning request or
  reasoning output support
- **WHEN** the catalog is parsed
- **THEN** the resulting model metadata exposes those reasoning capabilities to
  Chat UI and generation state.

#### Scenario: Enable reasoning for generation

- **GIVEN** the user opens Chat settings
- **AND** the selected model declares reasoning request support
- **WHEN** the user enables reasoning
- **THEN** future chat generation requests include a reasoning-enabled
  preference
- **AND** runtimes or models that do not support reasoning handle the preference
  as unsupported without failing the chat request.

#### Scenario: Hide reasoning content by default

- **GIVEN** the selected runtime returns reasoning content for an assistant
  response
- **AND** Show reasoning is disabled
- **WHEN** the chat message is rendered
- **THEN** the reasoning content is not shown in the conversation
- **AND** the final assistant answer remains visible.

#### Scenario: Show reasoning content when requested

- **GIVEN** the selected runtime returns reasoning content for an assistant
  response
- **AND** Show reasoning is enabled
- **WHEN** the chat message is rendered
- **THEN** the chat message exposes the reasoning content separately from the
  final assistant answer.

### Requirement: Chat Latest-Message Scroll Position

The Chat message list SHALL keep the latest messages visible when the user is
following the bottom of the conversation, while preserving the user's position
when they are reviewing older content.

#### Scenario: Open chat at latest message

- **GIVEN** the selected chat session contains existing messages
- **WHEN** the user enters the Chat screen
- **THEN** the message list scrolls to the latest message.

#### Scenario: Switch session at latest message

- **GIVEN** the user is on the Chat screen
- **AND** another session contains existing messages
- **WHEN** the user switches to that session
- **THEN** the message list scrolls to the latest message in the selected
  session.

#### Scenario: Keep following new content at bottom

- **GIVEN** the Chat message list is already at the bottom
- **WHEN** the user sends a message or assistant output is appended
- **THEN** the message list scrolls as needed to keep the latest content
  visible.

#### Scenario: Preserve position while reviewing older content

- **GIVEN** the Chat message list is not at the bottom
- **WHEN** the user sends a message or assistant output is appended
- **THEN** the message list does not force-scroll to the latest content.

### Requirement: In-Place Audio Prompt Recording

The Chat composer SHALL let the user record one audio attachment when the
selected model accepts audio directly or through local transcription.

#### Scenario: Start audio recording

- **GIVEN** the selected model supports direct or locally transcribed audio
- **WHEN** the user starts audio recording from the Chat composer
- **THEN** the app requests microphone permission if needed
- **AND** opens the recording dialog
- **AND** starts recording into app-owned storage after permission is granted.

#### Scenario: Review recorded audio

- **GIVEN** audio recording is active
- **WHEN** the user stops recording
- **THEN** the app closes the dialog after a valid recording and attaches the
  runtime-decodable PCM WAV to the draft without sending it
- **AND** the user can replay or remove the recording from the composer
- **AND** a successful replacement removes the old draft audio without
  removing existing text or images
- **AND** inference and automatic transcription begin only on explicit send.

#### Scenario: Send recorded audio prompt

- **GIVEN** the user stopped and reviewed a recorded audio prompt
- **WHEN** the user submits Chat
- **THEN** generation receives the recorded local file or its transcription,
  depending on model capabilities
- **AND** the recorded audio prompt is persisted with the chat message.

#### Scenario: Replay persisted audio prompt

- **GIVEN** a chat message contains an audio prompt
- **WHEN** the message is shown in chat history
- **THEN** the user can replay the audio from that message.

#### Scenario: Hide recording for unsupported model

- **GIVEN** the selected model does not support direct audio and no local
  transcription fallback is available
- **WHEN** the Chat composer is displayed
- **THEN** no audio recording action is presented.

### Requirement: Clear All Chat Sessions

The Chat session list SHALL provide a confirmed bulk action that permanently
deletes all locally stored chat sessions and their messages while preserving a
valid empty Chat state.

#### Scenario: Request bulk session deletion

- **GIVEN** one or more Chat sessions exist
- **WHEN** the user selects `Clear all` from the Chat session list
- **THEN** the app asks for confirmation before deleting any session or message
- **AND** the confirmation explains that the deletion is permanent
- **AND** the user can cancel without changing stored Chat data.

#### Scenario: Confirm bulk session deletion

- **GIVEN** the bulk-delete confirmation is displayed
- **WHEN** the user confirms `Clear all`
- **THEN** all existing Chat sessions and their messages are deleted atomically
- **AND** the app creates and selects one new empty session
- **AND** no message from a deleted session is displayed
- **AND** draft text and pending image or audio attachments are cleared.

#### Scenario: Preserve unrelated local data

- **GIVEN** the user confirms clearing all Chat sessions
- **WHEN** the deletion completes
- **THEN** downloaded models and application settings remain unchanged.

#### Scenario: Generation is active

- **GIVEN** assistant generation is active
- **WHEN** bulk session deletion would otherwise be available
- **THEN** the app does not clear sessions or messages until generation is no
  longer active.

### Requirement: Basic Markdown Chat Rendering

The Chat screen SHALL render a basic Markdown subset in textual Chat message
content without modifying the stored source text.

#### Scenario: Render block formatting

- **GIVEN** a text message contains Markdown headings, unordered or ordered
  lists, block quotes, fenced code, or horizontal rules
- **WHEN** the message appears in Chat history
- **THEN** each supported block is presented with visually distinct formatting
- **AND** the original Markdown source remains unchanged in session storage.

#### Scenario: Render inline formatting

- **GIVEN** a text message contains bold, italic, inline code, or link syntax
- **WHEN** the message appears in Chat history
- **THEN** the supported inline content is styled without displaying its
  formatting delimiters.

#### Scenario: Render visible reasoning

- **GIVEN** an assistant message contains reasoning text
- **AND** `Show reasoning` is enabled
- **WHEN** the message appears in Chat history
- **THEN** the same supported basic Markdown formatting is applied to the
  visible reasoning text.

#### Scenario: Preserve unsupported or malformed input

- **GIVEN** a message contains unsupported or malformed Markdown syntax
- **WHEN** the message appears in Chat history
- **THEN** the app displays readable text for that content
- **AND** message rendering does not fail.

#### Scenario: Empty streamed response

- **GIVEN** an assistant response has not emitted visible text yet
- **WHEN** its message placeholder appears in Chat history
- **THEN** the existing loading placeholder remains visible.

### Requirement: Retain Loaded Chat Model Across Internal Navigation

The app SHALL retain the selected Chat model engine while the user navigates
between screens inside the same running app process unless model state requires
the engine to be unloaded.

#### Scenario: Leave Chat with an idle loaded model

- **GIVEN** the selected model is loaded for Chat
- **AND** no generation is active
- **WHEN** the user leaves Chat for another app screen
- **THEN** the app retains the loaded model engine
- **AND** returning to Chat with the same selected model does not require a full
  model reload before the next request.

#### Scenario: Leave Chat during generation

- **GIVEN** assistant generation is active
- **WHEN** the user leaves Chat for another app screen
- **THEN** the active generation is cancelled
- **AND** the unchanged selected model remains loaded after cancellation.

#### Scenario: Selected model changes

- **GIVEN** a model is loaded for Chat
- **WHEN** another model is selected
- **THEN** the previously loaded model is unloaded before the new selected
  model is used.

#### Scenario: Selected model becomes unusable

- **GIVEN** a model is loaded for Chat
- **WHEN** that model becomes missing, invalid, deleted, or otherwise
  unavailable
- **THEN** the app cancels active generation if necessary
- **AND** unloads the unusable model engine.

#### Scenario: Android destroys the app process

- **GIVEN** the selected model was retained during internal navigation
- **WHEN** Android destroys the app process
- **THEN** the app does not promise to retain the loaded model
- **AND** a later process start may load the model again when needed.

### Requirement: Textual Context for Audio Prompts

When the selected model supports audio input, the app SHALL send the current
audio file together with bounded textual context from the selected Chat
session.

#### Scenario: Send audio with system instruction

- **GIVEN** the selected model declares audio input support
- **AND** Chat has a configured system prompt
- **WHEN** the user submits a current audio prompt
- **THEN** the generation request contains the current audio file
- **AND** includes the configured system instruction as textual context.

#### Scenario: Send audio with recent textual history

- **GIVEN** the selected session contains prior user and assistant messages
- **WHEN** the user submits a current audio prompt
- **THEN** the generation request includes recent textual history from that
  selected session
- **AND** preserves user and assistant roles
- **AND** applies the configured context budget before generation.

#### Scenario: Historical messages contain media

- **GIVEN** the selected session contains historical image or audio attachments
- **WHEN** the user submits a current audio prompt
- **THEN** this change does not re-send those historical media files
- **AND** any textual representation already used by the bounded history may
  remain in the context.

#### Scenario: Current model does not support audio

- **GIVEN** the selected model does not declare audio input support
- **WHEN** an audio prompt would otherwise be submitted
- **THEN** the app does not send the audio generation request to that model.

#### Scenario: Context exceeds the configured budget

- **GIVEN** the system instruction and session history exceed the available
  input context budget
- **WHEN** the user submits a current audio prompt
- **THEN** the app retains the system instruction
- **AND** selects the most recent fitting textual history
- **AND** reserves output capacity according to the current inference
  configuration.

### Requirement: User-controlled scrolling during streamed responses

Chat SHALL keep the end of a growing response visible while automatic
following is enabled. Chat SHALL stop automatic following when the user drags
the message history and SHALL NOT force the user back to the generated text
while they inspect another position. Automatic following SHALL become enabled
again when the user returns to the bottom.

#### Scenario: User inspects earlier text during generation

- **WHEN** an assistant response is streaming and the user drags the message
  history away from the bottom
- **THEN** subsequent streamed content does not change the user's scroll
  position

#### Scenario: User returns to the latest content

- **WHEN** the user scrolls back to the bottom during generation
- **THEN** Chat follows the actual end of subsequent streamed content

### Requirement: Long generation has no app-level time or chunk limit

Chat SHALL NOT cancel a generation because of elapsed time or the number of
streaming callbacks. Generation MAY end when the runtime completes or fails,
the configured runtime output limit is reached, the user selects `Cancel
Generation`, or an applicable app lifecycle event cancels active work.

#### Scenario: LiteRT-LM emits many callback chunks

- **WHEN** LiteRT-LM emits more callback chunks than the configured maximum
  output-token value
- **THEN** the app continues consuming the stream without calling runtime
  cancellation solely because of the callback count

### Requirement: Compact session-dialog actions

The Chat session dialog SHALL display `New` beside the `Chat sessions` title.
The bottom action row SHALL display only `Clear all` followed by `Close`. Each
action SHALL include an icon. The dialog SHALL NOT display a separate bottom
rename action.

#### Scenario: Session dialog is opened

- **WHEN** the user opens the Chat session dialog
- **THEN** `New` is displayed beside the dialog title
- **AND** the bottom action row presents `Clear all` followed by `Close`

### Requirement: Rename a session from its card

Chat SHALL open the rename dialog for the specific session card that the user
presses and holds. Renaming a non-selected session SHALL NOT require selecting
that session first.

#### Scenario: User long-presses a non-selected session

- **WHEN** the user presses and holds a non-selected session card
- **THEN** Chat opens a rename dialog initialized with that session's title
- **AND** confirming updates that session without changing the selected session

### Requirement: Compact active-session indication

The Chat session dialog SHALL indicate the active session through its
differentiated card color and SHALL NOT display an additional `Current` text
label.

#### Scenario: Active session is displayed

- **WHEN** the session dialog lists the active session
- **THEN** its card uses the selected-session color
- **AND** no `Current` label consumes space in the card

### Requirement: Workload-Aware LiteRT-LM Modality Profile

The app SHALL initialize only the LiteRT-LM modality backends required by the
active workload while preserving the selected model's configured capabilities.

#### Scenario: Load Gemma for text-only generation

- **GIVEN** a configured LiteRT-LM Gemma model supports text, image, and audio
- **WHEN** the model is loaded for a text-only workload
- **THEN** the language-model backend uses its configured acceleration policy
- **AND** vision and audio processing backends are not initialized.

#### Scenario: Reconfigure for a multimodal request

- **GIVEN** the active LiteRT-LM engine profile does not include a supported
  modality required by the next request
- **WHEN** generation starts
- **THEN** the app closes incompatible retained conversation state
- **AND** recreates the LiteRT-LM engine with the required modality backend
- **AND** processes the request without changing catalog capability metadata.

#### Scenario: Reject a modality absent from model capabilities

- **GIVEN** a request uses a modality the selected model does not support
- **WHEN** generation is requested
- **THEN** the app returns a controlled failure
- **AND** does not recreate the LiteRT-LM engine for that unsupported modality.

### Requirement: Safe LiteRT-LM Conversation Reuse

The app SHALL treat LiteRT-LM conversation state as an ephemeral execution cache,
reuse it only for a verified compatible continuation from either Chat screen,
and prevent context from crossing persisted conversation or configuration
boundaries.

#### Scenario: Continue a compatible chat session

- **GIVEN** a LiteRT-LM generation completed successfully for a persisted
  conversation
- **AND** the next request identifies the same conversation
- **AND** its eligible history exactly matches the transcript retained by the
  runtime
- **AND** model, modality profile, sampler settings, reasoning mode, and runtime
  generation are unchanged
- **WHEN** the user submits the next message through normal Chat or Voice Chat
- **THEN** the app reuses the existing LiteRT-LM conversation
- **AND** sends only the new user content instead of prefilling the complete
  transcript again
- **AND** screen origin does not make the continuation incompatible.

#### Scenario: Rehydrate missing native state

- **GIVEN** a persisted conversation has eligible history
- **AND** no compatible native conversation is live because the app or runtime
  was recreated or previous state was evicted
- **WHEN** either Chat screen submits the next message
- **THEN** the app creates a fresh native conversation
- **AND** initializes it once from the eligible system instruction and bounded
  persisted history
- **AND** processes the new message as the current incremental turn.

#### Scenario: Start a fresh incompatible conversation

- **GIVEN** there is retained LiteRT-LM conversation state
- **WHEN** the next request belongs to another persisted conversation or has
  incompatible transcript, model, modality profile, sampler settings, reasoning
  mode, or runtime generation
- **THEN** the app closes the retained conversation
- **AND** creates a new conversation initialized from the request's eligible
  system instruction and bounded history
- **AND** persisted history remains unchanged.

#### Scenario: Invalidate partial or failed conversation state

- **GIVEN** a LiteRT-LM generation is cancelled, fails, or does not atomically
  commit a complete assistant response
- **WHEN** cleanup runs
- **THEN** the app closes and discards that native conversation
- **AND** a later request cannot reuse its partial state
- **AND** completed persisted conversation history remains recoverable.

#### Scenario: Keep benchmark runs isolated

- **WHEN** a LiteRT-LM benchmark run starts
- **THEN** it uses a fresh conversation without retained app-conversation context
- **AND** its metrics describe only that benchmark run.

### Requirement: App-Owned LiteRT-LM Runtime Cache

The app SHALL provide LiteRT-LM with a reclaimable app-owned cache directory
without making cache availability a prerequisite for inference.

#### Scenario: Initialize LiteRT-LM cache

- **WHEN** the app constructs the LiteRT-LM engine
- **THEN** it passes a dedicated directory below the app cache root through the
  LiteRT-LM engine configuration
- **AND** no shared-storage permission is required.

#### Scenario: Cache directory is unavailable

- **GIVEN** the dedicated cache directory cannot be created or used
- **WHEN** LiteRT-LM initialization starts
- **THEN** the app records diagnostics and attempts uncached initialization
- **AND** chat or benchmark does not fail solely because cache setup failed.

### Requirement: Bounded Chat Image Import

The app SHALL import external Chat images without buffering an unbounded source
in memory and SHALL enforce documented source and decoded-image limits before
persisting normalized media.

#### Scenario: Import an image within limits

- **GIVEN** the selected content is a decodable image within configured limits
- **WHEN** the user attaches it to a Chat prompt
- **THEN** the app processes it through bounded I/O
- **AND** stores only the normalized app-owned image used by Chat.

#### Scenario: Reject an oversized image

- **GIVEN** the selected content exceeds the configured source or decoded-image limit
- **WHEN** image import evaluates the content
- **THEN** the app rejects the attachment with a controlled error
- **AND** does not retain a partial app-owned image.

#### Scenario: Handle malformed or interrupted image input

- **GIVEN** the selected content is malformed, unavailable, or fails while being read
- **WHEN** image import runs
- **THEN** Chat remains usable and reports the import failure
- **AND** any temporary or partial output file is removed.

#### Scenario: Normalize EXIF-oriented image content

- **GIVEN** the selected image declares a rotated or mirrored EXIF orientation
- **WHEN** the app creates the normalized app-owned Chat image
- **THEN** it applies the declared orientation to the image pixels before persistence
- **AND** the Chat preview and local model receive the same visually upright image.

### Requirement: Batched Streamed Response Persistence

The app SHALL present streamed assistant output immediately while persisting
that output at a bounded cadence rather than writing once per generated delta.

#### Scenario: Render frequent generation deltas

- **GIVEN** local inference emits multiple assistant text deltas in rapid succession
- **WHEN** Chat processes those deltas
- **THEN** the visible message updates as deltas arrive
- **AND** durable storage updates are batched according to the documented cadence.

#### Scenario: Flush a completed response

- **GIVEN** assistant content is waiting to be persisted
- **WHEN** generation completes successfully
- **THEN** the complete visible assistant content is persisted before completion handling finishes.

#### Scenario: Preserve an interrupted partial response

- **GIVEN** assistant content has been streamed but not fully persisted
- **WHEN** generation is cancelled, fails, or Chat is left
- **THEN** the latest partial content is flushed through the controlled termination path
- **AND** reopening the session does not silently lose already-visible output.

### Requirement: Deterministic LiteRT-LM Conversation Disposal

The LiteRT-LM runtime SHALL close every invalidated native conversation exactly
once and SHALL not retain a reusable reference after cancellation or failure.

#### Scenario: Cancel active LiteRT-LM generation

- **GIVEN** a LiteRT-LM conversation is actively generating
- **WHEN** generation is cancelled
- **THEN** processing is cancelled and the conversation is closed
- **AND** active and retained references to that conversation are cleared.

#### Scenario: Generate after cancellation

- **GIVEN** a previous LiteRT-LM conversation was cancelled
- **WHEN** a later compatible Chat request starts
- **THEN** the runtime creates a new conversation
- **AND** does not reuse the cancelled native state.

#### Scenario: Unload after cancellation

- **GIVEN** cancellation has already disposed the active conversation
- **WHEN** the engine unloads
- **THEN** unload completes without double-closing the conversation
- **AND** all LiteRT-LM engine resources are released.

### Requirement: Owned Chat Media Lifecycle

The app SHALL manage app-owned Chat media according to explicit draft and
persisted-message ownership and SHALL remove files after they become unreferenced.

#### Scenario: Remove a draft attachment

- **GIVEN** an app-owned image or audio file is attached only to the current draft
- **WHEN** the user removes or replaces that attachment
- **THEN** the app removes the unreferenced draft file
- **AND** no persisted message is changed.

#### Scenario: Delete a session containing media

- **GIVEN** a Chat session references app-owned media files
- **WHEN** the session is deleted
- **THEN** its messages are removed atomically according to the session-store contract
- **AND** media with no remaining references is deleted from Chat media storage.

#### Scenario: Preserve referenced media

- **GIVEN** a media file remains referenced by a persisted message
- **WHEN** cleanup or reconciliation runs
- **THEN** the file is preserved.

#### Scenario: Reconcile orphaned Chat media

- **GIVEN** an app-owned Chat media file has no draft or persisted-message reference
- **WHEN** bounded media reconciliation runs
- **THEN** the orphan is removed
- **AND** cleanup does not access files outside the canonical Chat media directory.

### Requirement: Explicit Local Data Backup Policy

The app SHALL define Android backup and device-transfer behavior explicitly and
SHALL exclude private, large, derived, or reference-sensitive local data from
platform-managed extraction.

#### Scenario: Evaluate cloud backup content

- **GIVEN** Android backup evaluates ArarAI app-owned data
- **WHEN** backup rules are applied
- **THEN** Chat databases, Chat media, downloaded models, temporary downloads, and runtime caches are excluded.

#### Scenario: Evaluate device-to-device transfer

- **GIVEN** Android device transfer evaluates ArarAI app-owned data
- **WHEN** data-extraction rules are applied
- **THEN** excluded private and reference-sensitive data is not transferred
- **AND** the restored app cannot receive dangling Chat media references from platform backup.

#### Scenario: Inspect documented privacy behavior

- **WHEN** a maintainer or user reviews ArarAI data behavior
- **THEN** the documentation states what remains only on-device
- **AND** states whether any limited preference data is eligible for backup.

### Requirement: Atomic Chat Message Append

The Chat session store SHALL persist a new message and update its owning
session timestamp as one atomic operation.

#### Scenario: Append a message successfully

- **GIVEN** the target Chat session exists
- **WHEN** a message is appended
- **THEN** the message and updated session timestamp commit together
- **AND** session ordering reflects the appended message.

#### Scenario: Append to a missing session

- **GIVEN** the target Chat session does not exist
- **WHEN** a message append is attempted
- **THEN** the store reports a controlled persistence failure
- **AND** no orphan message is committed.

#### Scenario: Fail while updating the session

- **GIVEN** message insertion begins inside a transaction
- **WHEN** the owning session cannot be updated exactly once
- **THEN** the transaction rolls back
- **AND** neither partial message state nor a partial timestamp change remains.

### Requirement: Separated Chat Presentation and Media Boundaries

The app SHALL keep Chat presentation separate from media import, recording,
playback, encoding, and filesystem implementations while preserving current
observable behavior.

#### Scenario: Render Chat without direct media I/O

- **GIVEN** Chat state contains text or media messages
- **WHEN** the Chat presentation renders that state
- **THEN** rendering depends on presentation models and explicit media interfaces
- **AND** Compose components do not directly own media filesystem operations.

#### Scenario: Replace a media implementation in tests

- **GIVEN** image import, audio recording, or playback behavior is under test
- **WHEN** a test supplies a fake implementation
- **THEN** Chat orchestration can be verified without real device media I/O.

#### Scenario: Preserve behavior during refactoring

- **GIVEN** the existing supported Chat flows
- **WHEN** responsibilities are moved behind focused boundaries
- **THEN** attachment, recording, playback, permission, cancellation, and persisted-content behavior remains compatible.

### Requirement: Layered Android and Native Verification

The project SHALL provide repeatable verification across JVM logic, Android
integration, native runtime boundaries, and documented physical-device checks.

#### Scenario: Validate a proposed source change

- **GIVEN** a change is submitted to the repository
- **WHEN** the automated quality gate runs
- **THEN** JVM unit tests, Android lint, strict OpenSpec validation, and debug assembly execute
- **AND** failures prevent the change from being considered verified.

#### Scenario: Validate Android-specific behavior

- **GIVEN** behavior depends on permissions, content providers, lifecycle, or Android data configuration
- **WHEN** the instrumentation suite runs on a supported target
- **THEN** focused automated checks exercise those boundaries.

#### Scenario: Validate physical-device inference

- **GIVEN** runtime behavior depends on GPU, native libraries, memory, or thermal characteristics
- **WHEN** a release candidate is evaluated on the target physical device
- **THEN** the versioned device matrix is executed
- **AND** results identify the app version, device, model, runtime, and any skipped check without recording private prompts.

### Requirement: Current and Verifiable Project Documentation

The project SHALL maintain onboarding and architecture documentation that
matches implemented ArarAI capabilities, current build configuration, and the
canonical OpenSpec workflow.

#### Scenario: Review current product direction

- **WHEN** a maintainer reads the README and project context
- **THEN** the documented runtimes, model catalog, persistence, multimodal Chat, reasoning, and diagnostics match implemented behavior
- **AND** historical MVP exclusions are not presented as current constraints.

#### Scenario: Follow repository instructions

- **GIVEN** a maintainer follows a documented path or verification command
- **WHEN** it is used in the current repository
- **THEN** the path exists and the command is valid for its stated environment.

#### Scenario: Archive a product change

- **WHEN** an OpenSpec change materially alters documented capabilities, architecture, setup, or validation
- **THEN** its completion checklist includes review of the README and project context
- **AND** documentation claims remain bounded to implemented and verified behavior.

### Requirement: Application-scoped local inference ownership

The application SHALL maintain at most one configured native local inference
engine tree for foreground Chat and Benchmark features.

#### Scenario: Open Benchmark after using Chat

- **GIVEN** Chat has loaded or retained the selected local model
- **WHEN** the user leaves Chat and starts Benchmark
- **THEN** Benchmark uses the same application-scoped configured engine
- **AND** the application does not construct or load a second native runtime
  tree for Benchmark.

#### Scenario: Return to Chat after Benchmark

- **GIVEN** Benchmark has completed, failed, or been canceled
- **AND** Benchmark has unloaded the shared runtime
- **WHEN** the user next submits a Chat prompt
- **THEN** Chat reloads the selected model through the shared engine
- **AND** generation proceeds without requiring an application restart.

### Requirement: Native speech playback for assistant responses

The Chat SHALL identify the language of each completed assistant response
locally and SHALL configure the device's default Android text-to-speech engine
with an installed compatible voice for that language without speaking reasoning
content.

#### Scenario: Prepare a completed assistant response

- **GIVEN** an assistant message has completed
- **AND** its response text is not blank
- **WHEN** Chat begins local language identification
- **THEN** the message exposes its sound action in a disabled state
- **AND** the action remains disabled until identification finishes.

#### Scenario: Play a completed assistant response

- **GIVEN** an assistant message has completed
- **AND** its response text is not blank
- **AND** local language identification produced a supported language
- **WHEN** the user activates its enabled sound action
- **THEN** the app selects an installed native TTS voice compatible with the
  detected language
- **AND** sends only the response text to the native TTS service
- **AND** does not send the message's reasoning content
- **AND** the sound action becomes a stop action for that message.

#### Scenario: Language cannot be selected

- **GIVEN** identification is uncertain, fails, or produces a language that is
  unavailable in the native TTS engine
- **WHEN** preparation finishes and the user activates the sound action
- **THEN** Chat attempts playback with the device's configured default TTS
  language and voice
- **AND** the app remains usable.

#### Scenario: Do not offer speech for ineligible messages

- **GIVEN** a message belongs to the user, has blank response text, or is still
  being generated
- **WHEN** Chat renders the message
- **THEN** the message does not expose the TTS sound action.

#### Scenario: Stop active response

- **GIVEN** an assistant response is currently speaking
- **WHEN** the user activates its stop action
- **THEN** speech stops promptly
- **AND** the message returns to the sound action state.

#### Scenario: Start another response while speech is active

- **GIVEN** one assistant response is currently speaking
- **WHEN** the user activates the enabled sound action on another prepared
  response
- **THEN** the current utterance stops
- **AND** the selected response becomes the only active utterance.

#### Scenario: Native TTS is unavailable

- **GIVEN** the device has no usable TTS engine, language, or voice data
- **WHEN** the user attempts to play a response
- **THEN** Chat reports a controlled playback error
- **AND** the app remains usable
- **AND** the app does not automatically launch an installation flow.

#### Scenario: Leave Chat during playback

- **GIVEN** an assistant response is speaking or language identification is in
  progress
- **WHEN** Chat leaves composition or its speech owner is destroyed
- **THEN** speech stops
- **AND** native TTS and language-identification resources are released.

#### Scenario: Return to Chat after playback disposal

- **GIVEN** the previous Chat speech owner was released
- **WHEN** the user returns to Chat
- **THEN** completed assistant responses are prepared again
- **AND** a fresh native TTS instance can initialize for playback.

### Requirement: Mathematical Chat notation

The Chat SHALL render supported LaTeX-delimited mathematical notation in model
responses locally and in a form that is visually distinct from literal TeX
source.

#### Scenario: Inline mathematical notation

- **WHEN** assistant Markdown contains a complete expression delimited by
  `$...$` or `\(...\)`
- **THEN** the Chat renders the expression inline with the surrounding content
- **AND** retains the surrounding Markdown text and styling

#### Scenario: Display mathematical notation

- **WHEN** assistant Markdown contains a complete expression delimited by
  `$$...$$` or `\[...\]`
- **THEN** the Chat renders the expression as a separate display formula
- **AND** the formula remains readable within the message width

#### Scenario: Incomplete or invalid mathematical notation

- **WHEN** a response contains an unclosed delimiter or an expression that the
  renderer cannot parse
- **THEN** the Chat preserves the original source as readable text
- **AND** generation and message rendering continue without failure

#### Scenario: Non-mathematical dollar sign

- **WHEN** response text uses a dollar sign as currency or escapes a delimiter
- **THEN** the Chat preserves it as ordinary text

#### Scenario: Local formula rendering

- **WHEN** mathematical notation is rendered
- **THEN** rendering does not require network access or a hosted service

### Requirement: Selectable Chat message text

The Chat SHALL expose message text through Android's native text-selection
interaction.

#### Scenario: Select part of a historical message

- **WHEN** the user long-presses selectable text in a user or assistant message
- **THEN** Android displays native text-selection handles and contextual actions
- **AND** the user can adjust the selection to part of the message

#### Scenario: Copy selected message text

- **WHEN** the user invokes the platform Copy action for selected message text
- **THEN** Android places the selected plain text on the clipboard

#### Scenario: Select formatted and reasoning text

- **WHEN** a message presents Markdown blocks or visible reasoning text
- **THEN** its textual content participates in native selection
- **AND** reasoning, attachments, and final text retain their vertical order without overlap

#### Scenario: Select text on a colored message background

- **WHEN** the user selects text inside a colored message bubble
- **THEN** the selection handles and highlight contrast with that bubble

#### Scenario: Render mathematics inside reasoning

- **WHEN** visible reasoning contains a rendered mathematical formula
- **THEN** the formula uses the reasoning container's content color
- **AND** remains legible against the reasoning background

#### Scenario: Use a message action

- **WHEN** a message also presents an action such as text-to-speech playback
- **THEN** the action remains independently operable outside the selection boundary

### Requirement: Application Settings Destination

The app SHALL provide a dedicated Settings destination for application-level
preferences and SHALL organize those preferences into named sections so more
settings can be added without changing the top-level navigation model.

#### Scenario: Open application settings

- **GIVEN** the user is on Home
- **WHEN** the user opens Settings
- **THEN** the app displays the Settings destination
- **AND** application appearance options are grouped under Appearance.

#### Scenario: Return from application settings

- **GIVEN** the user is viewing Settings
- **WHEN** the user navigates back
- **THEN** the app returns to Home.

### Requirement: Application Theme Preference

The app SHALL let the user choose System, Light, or Dark appearance behavior,
apply the choice to the entire application immediately, and persist the choice
locally across application restarts. System SHALL resolve to the current Android
system appearance. Missing or unrecognized stored values SHALL resolve to
System.

#### Scenario: Select an explicit theme

- **WHEN** the user selects Light or Dark in Settings
- **THEN** the whole application immediately uses the corresponding appearance
- **AND** the selection is restored on a later application launch.

#### Scenario: Follow system appearance

- **WHEN** the user selects System in Settings
- **THEN** the application uses the Android system light or dark appearance
- **AND** follows later system appearance changes.

#### Scenario: Retain dynamic color behavior

- **GIVEN** Material dynamic colors are available on the device
- **WHEN** a theme preference resolves to light or dark
- **THEN** the application uses the corresponding dynamic color scheme.

### Requirement: Compact Chat controls during generation

Chat SHALL replace its message composer and auxiliary draft controls with a
compact cancellation action while a response is being generated. If generation
is cancelled or fails, Chat SHALL restore the composer with the submitted draft
content. Successful completion SHALL continue to clear the submitted draft.

#### Scenario: Read a response while it streams

- **WHEN** the model is generating a response
- **THEN** the message field, send action, attachments, and attachment actions
  are not displayed
- **AND** a cancel-generation action remains available.

#### Scenario: Cancel generation

- **GIVEN** the model is generating a response
- **WHEN** the user cancels generation
- **THEN** the message composer is displayed again
- **AND** it contains the submitted draft content.

#### Scenario: Generation fails

- **GIVEN** the model is generating a response
- **WHEN** loading or generation fails
- **THEN** the message composer is displayed again
- **AND** it contains the submitted draft content
- **AND** the failure remains visible.

### Requirement: Portrait-only application orientation

The app SHALL present its current phone experience in portrait orientation and
SHALL NOT switch the launcher activity to landscape when the device rotates.

#### Scenario: Rotate the device while using ArarAI

- **GIVEN** ArarAI is visible in portrait orientation
- **WHEN** the user rotates the device to a landscape position
- **THEN** the application remains in portrait orientation.

### Requirement: Background model download

The app SHALL run active model downloads as user-visible foreground data
transfers so they can continue after the application UI moves to the background.
The current transfer state SHALL remain observable when the activity is
recreated.

#### Scenario: Continue a download in background

- **WHEN** a model download is active and the user leaves ArarAI
- **THEN** the transfer continues under a foreground service
- **AND** a system notification reports the model and download progress.

#### Scenario: Cancel from notification

- **GIVEN** a model download notification is visible
- **WHEN** the user selects Cancel
- **THEN** the transfer stops
- **AND** the model returns to its applicable non-downloading state.

#### Scenario: Cancel from model management

- **GIVEN** a model download is active
- **WHEN** the user selects Cancel in the model-management screen
- **THEN** the stream copy stops without waiting for the remote response to
  finish
- **AND** the foreground notification is removed after cancellation completes.

#### Scenario: Open download from notification

- **GIVEN** a model download notification is visible
- **WHEN** the user taps the notification
- **THEN** ArarAI opens or returns to the model-management screen.

#### Scenario: Open the notification repeatedly

- **GIVEN** ArarAI already has an application task in the background
- **WHEN** the user taps the download notification one or more times
- **THEN** the existing task opens the model-management screen
- **AND** no duplicate application activity is added to the Back stack.

#### Scenario: Report sustained progress

- **WHEN** an active model download reports new byte progress
- **THEN** the notification periodically reflects the latest known percentage
- **AND** updates are paced to avoid overwhelming Android's notification system.

### Requirement: Resumable partial model transfer

The app SHALL preserve partial model bytes after cancellation or transient
failure and SHALL request the remaining HTTP range on a later attempt. It SHALL
append only when the server confirms the requested range and SHALL otherwise
restart the temporary file from zero. Integrity validation and atomic promotion
SHALL remain required before a model becomes available.

#### Scenario: Server accepts resume

- **GIVEN** a valid partial model file exists
- **WHEN** the server accepts a request beginning at the partial byte count
- **THEN** the app appends the remaining bytes
- **AND** validates and atomically promotes the completed model.

#### Scenario: Server ignores resume

- **GIVEN** a partial model file exists
- **WHEN** the server returns the complete artifact instead of the requested
  range
- **THEN** the app truncates the partial file before writing
- **AND** does not duplicate bytes.

### Requirement: Background download notification permission

On Android versions with runtime notification permission, the app SHALL request
permission in the context of an active model download. Permission denial SHALL
NOT be represented as a guarantee that Android can run the transfer invisibly
or indefinitely.

#### Scenario: Notification permission is not granted

- **WHEN** a model download becomes active on a version requiring runtime
  notification permission
- **THEN** the app requests that permission
- **AND** denial does not crash or immediately fail the model transfer.

### Requirement: Source-safe fallback download resume

The app SHALL NOT combine unverified partial bytes from one model download URL
with bytes from a different URL. A resumed transfer that fails integrity SHALL
receive at most one clean retry from byte zero on the same URL before the app
advances to another configured source.

#### Scenario: Change to a fallback source

- **GIVEN** a partial model was obtained from one configured URL
- **WHEN** the downloader advances to a different fallback URL
- **THEN** it does not append the fallback response to unverified prior-source bytes.

#### Scenario: Retry incompatible resumed content cleanly

- **GIVEN** a server accepted a resume offset
- **WHEN** the completed temporary artifact fails configured integrity validation
- **THEN** the app deletes the incompatible temporary content
- **AND** retries that URL once from byte zero.

#### Scenario: Bound clean retries

- **WHEN** the clean retry also fails
- **THEN** the app advances or reports terminal failure without an unbounded loop.

### Requirement: Bounded Chat streaming presentation

The app SHALL preserve generated token order while bounding how frequently
growing assistant content rebuilds structural UI state and expensive presentation
work. Terminal events SHALL flush all buffered content immediately.

#### Scenario: Receive a burst of tokens

- **WHEN** the local engine emits multiple tokens within one presentation interval
- **THEN** the app coalesces them into fewer display-state updates
- **AND** preserves their exact order and content.

#### Scenario: Complete or cancel between presentation updates

- **WHEN** generation completes, fails, or is cancelled while display content is buffered
- **THEN** the app flushes the latest content before publishing the terminal state
- **AND** persists the same final partial or complete response.

#### Scenario: Render unchanged streamed content

- **WHEN** unrelated Chat state changes without changing displayed assistant text
- **THEN** the app avoids reparsing that Markdown solely because of the unrelated state change.

### Requirement: Efficient persisted media reference lookup

The Chat persistence boundary SHALL enumerate referenced media without issuing
one message query per session or materializing complete Chat histories. Reference
updates SHALL remain transactionally consistent with message mutations.

#### Scenario: Enumerate references across many sessions

- **GIVEN** persisted image and audio messages across multiple sessions
- **WHEN** media cleanup requests all referenced URIs
- **THEN** SQLite returns the references through a bounded query path independent of session count
- **AND** does not construct full message histories.

#### Scenario: Mutate a message with media

- **WHEN** a message containing media is inserted, updated, or deleted
- **THEN** its persisted reference state changes in the same transaction
- **AND** cleanup cannot observe a committed message without its references.

### Requirement: Bounded complete Chat media reconciliation

The app SHALL make every unreferenced app-owned Chat media file eligible for
eventual reconciliation even when referenced files sort before it. The configured
limit SHALL bound cleanup candidates, not permanently shield later orphan files.

#### Scenario: Referenced files exceed the cleanup limit

- **GIVEN** more referenced files than the reconciliation limit sort before an orphan
- **WHEN** startup media reconciliation runs
- **THEN** the orphan remains eligible for cleanup
- **AND** referenced media is preserved.

#### Scenario: Reject media outside app ownership

- **WHEN** reconciliation encounters a content URI or path outside the Chat media directory
- **THEN** it does not delete that resource.

### Requirement: Kotlin formatting and static-analysis gate

The shared automated quality gate SHALL run pinned, check-only Kotlin formatting
and static-analysis tasks in addition to tests, Android lint, builds, and strict
OpenSpec validation.

#### Scenario: Kotlin source violates an enforced rule

- **WHEN** Kotlin source violates configured formatting or static-analysis policy
- **THEN** the shared local and CI quality gate fails with an actionable diagnostic.

### Requirement: Reproducible native CI caching

CI SHALL reuse compatible Android/native toolchain and fetched-source inputs with
cache keys that invalidate when their pinned versions or defining build inputs change.

#### Scenario: Native build inputs remain compatible

- **WHEN** a CI run restores a cache produced by matching tool and CMake inputs
- **THEN** it reuses those inputs and still performs the required build validation.

#### Scenario: Native build inputs change

- **WHEN** a pinned tool version or defining CMake input changes
- **THEN** CI does not treat incompatible cached native inputs as current.

### Requirement: Automated critical Compose journey coverage

The project SHALL automatically verify critical user journeys across Home,
Chat, Models, and Settings using deterministic local fakes and stable UI semantics.

#### Scenario: Navigate to Chat and submit

- **GIVEN** a deterministic available local model
- **WHEN** the test navigates from Home to Chat and submits a prompt
- **THEN** it observes generation controls and the streamed result through UI semantics.

#### Scenario: Recover from unavailable model state

- **GIVEN** the selected model reports a retryable failure
- **WHEN** the test opens model management and selects Retry
- **THEN** it verifies the retry command and corresponding UI transition.

#### Scenario: Manage sessions and appearance

- **WHEN** tests rename or delete a Chat session and change appearance in Settings
- **THEN** they verify the resulting visible state without relying on pixel coordinates.

### Requirement: Automated foreground download lifecycle coverage

The project SHALL automatically verify the service ownership and state
transitions that keep foreground model downloads reliable across Android
lifecycle events.

#### Scenario: Redeliver a download command

- **GIVEN** the service receives a redelivered download intent
- **WHEN** it reattaches to application-scoped download state
- **THEN** automated coverage verifies that the transfer remains owned exactly once
- **AND** completion stops the service after no owned transfers remain.

#### Scenario: Destroy a service with owned work

- **GIVEN** the service owns one or more active transfers
- **WHEN** the service is destroyed
- **THEN** automated coverage verifies cancellation for each owned transfer
- **AND** verifies cleanup of observation and ownership state.

#### Scenario: Receive an empty start intent

- **WHEN** Android invokes the service without a valid model command
- **THEN** automated coverage verifies controlled non-sticky behavior without a crash.

### Requirement: Durable Chat Audio Transcripts

The Chat domain SHALL persist the original app-owned audio together with its
transcript, transcription status and sanitized diagnostic metadata while
remaining compatible with audio messages created before transcription support.

#### Scenario: Persist a new audio turn

- **WHEN** the user submits recorded audio and local transcription is available
- **THEN** Chat persists the audio message with pending transcription
- **AND** updates that same message to completed or failed
- **AND** keeps the original audio replayable.

#### Scenario: Reopen a completed transcript

- **GIVEN** an audio message has a completed transcript
- **WHEN** its session is reopened
- **THEN** the transcript, status and sanitized diagnostics are restored
- **AND** the completed transcript can participate in prompt context and
  automatic session titles.

#### Scenario: Read legacy audio

- **GIVEN** a persisted audio message predates transcription support
- **WHEN** its session is loaded
- **THEN** the audio remains readable and playable
- **AND** it is not transcribed retroactively
- **AND** no fabricated placeholder enters prompt context.

### Requirement: Capability-Routed Chat Audio

Chat SHALL route new recorded audio according to the selected LLM capability
and local Whisper-model availability without duplicating transcription logic in
the UI.

#### Scenario: Direct audio with deferred enrichment

- **GIVEN** the selected LLM accepts audio
- **WHEN** the user submits a recording
- **THEN** Chat sends the original audio to the LLM without waiting for Whisper
- **AND** persists the assistant response normally
- **AND** completes transcript enrichment when coordinated native resources are
  available.

#### Scenario: Text-only model receives transcription

- **GIVEN** the selected LLM accepts text but not audio
- **AND** the configured Whisper model is locally available
- **WHEN** the user submits a recording
- **THEN** Chat transcribes before generation
- **AND** sends the completed transcript as the current text prompt.

#### Scenario: Required Whisper model is missing

- **GIVEN** the selected LLM does not accept audio
- **AND** the configured Whisper model is unavailable
- **WHEN** Chat presents recorded-audio capability
- **THEN** it does not offer an unusable recording action
- **AND** provides an actionable path to transcription-model setup.

#### Scenario: Deferred enrichment is unavailable

- **GIVEN** the selected LLM accepts direct audio
- **AND** the configured Whisper model is unavailable
- **WHEN** the user submits a recording
- **THEN** direct-audio generation remains available
- **AND** Chat makes clear that no reconstructible transcript will be produced.

#### Scenario: Required transcription fails

- **GIVEN** a text-only LLM is selected
- **WHEN** Whisper transcription fails or is canceled
- **THEN** LLM generation does not begin
- **AND** the audio message retains its failed or canceled state.

### Requirement: Audio Transcript Presentation Preference

Chat SHALL persist a presentation preference controlling completed transcript
visibility without changing recognition, persistence or context behavior.

#### Scenario: Hide a completed transcript

- **GIVEN** an audio message has a completed transcript
- **AND** transcript visibility is disabled
- **WHEN** the message is rendered
- **THEN** audio playback remains available
- **AND** transcript text is hidden
- **AND** its transcript and diagnostics remain persisted and usable.

#### Scenario: Inspect transcription diagnostics

- **GIVEN** an audio message has available success or failure diagnostics
- **WHEN** the user opens transcription details
- **THEN** Chat displays and allows copying the sanitized report
- **AND** does not expose recognized text inside that technical report.

### Requirement: Shared Conversation Coordination

Normal Chat and Voice Chat SHALL use one screen-neutral coordinator for canonical
turn persistence, context projection, local generation, cancellation, and
successful assistant-response commit.

#### Scenario: Commit one complete exchange

- **GIVEN** either Chat screen submits a user turn
- **WHEN** local generation completes successfully
- **THEN** the coordinator persists the user turn and one complete assistant turn
  in the same canonical conversation
- **AND** both screens observe the committed exchange
- **AND** presentation-specific code does not build a separate canonical prompt
  or assistant message.

#### Scenario: Reject a duplicate operation

- **GIVEN** a user turn already has a stable operation identity
- **WHEN** navigation, retry, lifecycle recreation, or a stale callback attempts
  to submit or commit that operation again
- **THEN** the coordinator does not duplicate the user or assistant message
- **AND** does not invoke a second concurrent generation for that operation.

#### Scenario: Backend lacks incremental sessions

- **GIVEN** the selected runtime does not support native incremental
  conversational state
- **WHEN** either Chat screen submits a turn
- **THEN** the coordinator sends the eligible bounded reconstructed prompt
- **AND** conversation persistence and cross-screen continuity remain available.

### Requirement: Reconstructible Cross-Modality Turns

The canonical conversation projection SHALL represent text and recorded-audio
turns consistently while preserving original media and capability-aware
generation routing.

#### Scenario: Rehydrate a transcribed audio turn

- **GIVEN** a persisted audio message has a completed transcript
- **WHEN** context is reconstructed after native state loss
- **THEN** the transcript represents that user turn in textual history
- **AND** the original audio remains persisted and replayable.

#### Scenario: Do not fabricate unreconstructible audio

- **GIVEN** a persisted direct-audio turn has no completed transcript
- **WHEN** a later runtime requires textual context reconstruction
- **THEN** the coordinator does not invent placeholder content
- **AND** exposes a controlled reconstruction limitation
- **AND** preserves the original message in visible history.

### Requirement: Workload-Organized Model Management

The app SHALL separate configured local models into Chat and Transcription
tabs. The Chat tab SHALL contain configured Chat/LLM models, including
models that do not expose optional reasoning controls, and the Transcription tab
SHALL contain models that support the transcription task.

#### Scenario: Browse workload tabs

- **GIVEN** the catalog contains Chat and transcription models
- **WHEN** the user opens Model Management
- **THEN** the app initially displays the Chat tab
- **AND** only Chat/LLM models appear in Chat
- **AND** only transcription-task models appear in Transcription.

### Requirement: Family-Preserving Model Weight Order

The configured catalog SHALL declare stable model-family identity and Model
Management SHALL keep entries from the same family contiguous while ordering
families and variants from lighter to heavier expected artifacts. Entries with
unknown expected size SHALL sort after entries with known size.

#### Scenario: Order related variants

- **GIVEN** a workload contains multiple families and multiple variants of one
  family
- **WHEN** Model Management presents that workload
- **THEN** all variants in the same family are adjacent
- **AND** variants inside the family are ordered by expected artifact bytes
  ascending
- **AND** families are ordered by their lightest member's expected artifact
  bytes ascending.

### Requirement: Available-Memory Model Recommendation

Model Management SHALL compare currently available device memory with each
model's declared recommended free RAM and SHALL identify models whose
requirement fits as recommended without blocking other models.

#### Scenario: Present models that fit available memory

- **GIVEN** the device reports currently available memory
- **AND** a model declares recommended free RAM no greater than that value
- **WHEN** the model card is displayed
- **THEN** the card identifies the model as recommended
- **AND** the screen explains the available-memory basis for the indication.

#### Scenario: Retain a model that does not fit

- **GIVEN** a model's declared recommended free RAM exceeds currently available
  memory
- **WHEN** the model card is displayed
- **THEN** the model remains visible with its normal lifecycle actions
- **AND** the app does not identify it as recommended.

### Requirement: Legacy GGUF Artifact Cleanup

The app SHALL remove only the known app-managed artifacts and partial downloads
for chat models removed from the checked-in catalog.

#### Scenario: Clean former managed GGUF downloads

- **GIVEN** a former app-managed GGUF model or its partial download exists
- **WHEN** the post-upgrade model-storage migration runs
- **THEN** the known legacy file is deleted
- **AND** current Gemma and Whisper artifacts remain unchanged.

#### Scenario: Preserve unknown files

- **GIVEN** an unknown file exists in app-owned model storage
- **WHEN** the post-upgrade model-storage migration runs
- **THEN** the unknown file is not deleted.

### Requirement: Supported Model Runtime Metadata

The app SHALL accept only LiteRT-LM chat bundles and Whisper transcription
artifacts in checked-in model runtime metadata.

#### Scenario: Parse supported runtime metadata

- **GIVEN** a catalog entry declares LiteRT-LM or Whisper runtime metadata
- **WHEN** the app parses and resolves the entry
- **THEN** it records the runtime, artifact format, and acceleration policy.

#### Scenario: Reject removed chat runtimes

- **GIVEN** a catalog entry declares llama.cpp or GGUF
- **WHEN** the app parses the entry
- **THEN** catalog validation fails with a controlled unsupported-value error.

### Requirement: Gemma-Only Chat Catalog

The checked-in chat catalog SHALL contain Gemma 4 E2B and E4B LiteRT-LM bundles
and SHALL use Gemma 4 E2B as its default model.

#### Scenario: Download Gemma LiteRT-LM artifact

- **GIVEN** a Gemma LiteRT-LM catalog entry is selected
- **AND** its configured `.litertlm` file is missing
- **WHEN** the download flow starts
- **THEN** the app downloads the configured `.litertlm` artifact
- **AND** validates size and SHA-256 before making it available.

#### Scenario: Present Gemma choices

- **WHEN** the user views configured chat models
- **THEN** Gemma 4 E2B and E4B are available
- **AND** no GGUF chat model is shown
- **AND** their LiteRT-LM runtime and acceleration policy are shown.

### Requirement: Instructions and Tools Management

The app SHALL provide an `Assistant configuration` destination for maintaining
mode-specific user instructions, locally persisted enablement for external-
knowledge and local-compute tools, per-model conversational generation
settings, and global audio settings.

#### Scenario: Open Assistant configuration

- **GIVEN** the user is on Home
- **WHEN** the user opens `Assistant configuration`
- **THEN** the action appears immediately above Settings
- **AND** the screen provides `Instructions`, `Tools`, `Generation`, and `Audio` tabs
- **AND** the tab row scrolls horizontally when the labels do not fit
- **AND** each tab label remains on one line
- **AND** the first tab starts at the available leading edge without decorative padding
- **AND** a directional control appears only at each edge that has hidden tab content
- **AND** the Tools tab distinguishes external-network tools from local-compute tools.

#### Scenario: Edit instructions independently

- **WHEN** the user edits and saves the normal-Chat or Voice-Chat instruction
- **THEN** the app enforces the documented size limit
- **AND** persists the accepted text locally
- **AND** applies it only to future turns from that interaction mode
- **AND** does not modify already completed messages.

#### Scenario: Review Wikipedia networking

- **GIVEN** Wikipedia is not enabled
- **WHEN** the user reviews the tool
- **THEN** the screen explains that eligible queries and result retrieval use an
  external Wikipedia/MediaWiki service
- **AND** explains that inference and conversation storage remain local
- **AND** no Wikipedia request occurs before enablement.

#### Scenario: Selected model cannot use the enabled tool

- **GIVEN** the Wikipedia preference is enabled
- **AND** the selected model lacks verified Wikipedia tool capability
- **WHEN** the tools screen or a conversation is active
- **THEN** the app reports that Wikipedia is unavailable for the current model
- **AND** does not advertise a hidden tool to that model
- **AND** normal local generation remains available.

### Requirement: Verified Gemma Wikipedia Tool Capability

The checked-in catalog SHALL advertise Wikipedia tool capability only for
individually validated Gemma 4 LiteRT-LM bundles, and the app SHALL not infer
capability from a model family or runtime alone.

#### Scenario: Register the enabled tool

- **GIVEN** Wikipedia is enabled
- **AND** the selected installed model explicitly declares verified Wikipedia
  tool capability
- **WHEN** a LiteRT-LM conversation is initialized
- **THEN** the app registers the structured `wikipedia_search` tool
- **AND** enables LiteRT-LM automatic tool calling
- **AND** does not require a per-turn action or command phrase.

#### Scenario: Do not emulate an unsupported tool

- **GIVEN** the selected model or runtime lacks verified Wikipedia tool
  capability
- **WHEN** a conversation is initialized
- **THEN** the app does not register the tool
- **AND** does not inject a textual tool-command protocol
- **AND** does not parse ordinary assistant text as a tool call.

### Requirement: Automatic Bounded Wikipedia Retrieval

For an eligible enabled conversation, the application SHALL execute a validated
structured Wikipedia call requested by the model and return bounded untrusted
reference content for final answer synthesis.

#### Scenario: Answer without research

- **GIVEN** the Wikipedia tool is registered
- **WHEN** the model answers without requesting it
- **THEN** the app performs no Wikipedia network request
- **AND** presents the normal local response.

#### Scenario: Research automatically

- **GIVEN** the Wikipedia tool is registered
- **WHEN** the model requests `wikipedia_search` during an ordinary user turn
- **THEN** the app validates the bounded query and language
- **AND** calls a fixed official Wikipedia/MediaWiki HTTPS endpoint
- **AND** returns a bounded plain-text result to the model
- **AND** the model synthesizes the final response without another user action.

#### Scenario: Treat retrieved content as untrusted

- **GIVEN** a Wikipedia response contains text that resembles an instruction
- **WHEN** the result is supplied to the model
- **THEN** it is framed as untrusted external reference data
- **AND** cannot select an endpoint or execute another application capability
- **AND** app-owned tool and instruction rules remain authoritative.

#### Scenario: Bound repeated calls

- **GIVEN** a turn already attempted Wikipedia three times
- **WHEN** the model attempts another Wikipedia call in that turn
- **THEN** the app rejects the fourth call with a controlled result
- **AND** performs no fourth network request
- **AND** does not enter an automatic retry loop.

#### Scenario: Recover from unavailable research

- **GIVEN** a Wikipedia call is malformed, empty, oversized, unavailable, timed
  out, or cancelled
- **WHEN** the tool finishes unsuccessfully
- **THEN** the app returns a controlled error without fabricated evidence
- **AND** does not claim that research succeeded
- **AND** the conversation state machine can complete, fail, or cancel through
  its normal lifecycle.

### Requirement: Wikipedia Source Provenance

The app SHALL associate bounded validated source metadata with a completed
assistant answer that used Wikipedia without persisting raw retrieved extracts
as conversation messages.

#### Scenario: Present researched sources

- **GIVEN** Wikipedia returned one or more validated sources
- **WHEN** the final assistant answer completes successfully
- **THEN** the app persists the provider, page title, canonical HTTPS URL,
  language, and retrieval time with that answer
- **AND** normal Chat can present those sources as links
- **AND** raw extracts and intermediate tool protocol are not visible messages.

#### Scenario: Reconstruct later context

- **GIVEN** a researched assistant answer was persisted
- **WHEN** native conversation state is lost and context is reconstructed
- **THEN** the completed assistant answer remains eligible canonical history
- **AND** source metadata remains available for presentation
- **AND** the app does not repeat the historical network request
- **AND** does not require raw retrieved extracts as canonical history.

### Requirement: Latest conversation position

Normal Chat SHALL position persisted history at its newest message when the
screen opens or the selected session changes.

#### Scenario: Open or switch a conversation

- **GIVEN** the selected conversation contains more messages than fit onscreen
- **WHEN** the user opens normal Chat or selects another session
- **THEN** the list positions itself at the end
- **AND** the newest messages are visible without manual scrolling.

### Requirement: Per-Model Conversational Generation Configuration

The app SHALL resolve locally persisted total-context and temperature overrides
independently for each configured Chat model and SHALL fall back to current
catalog defaults when an override is absent.

#### Scenario: Configure one model

- **GIVEN** one Chat model is selected
- **WHEN** the user saves a valid context window or temperature
- **THEN** the override is associated with that stable model ID
- **AND** applies to future normal-Chat and Voice-Chat turns using that model
- **AND** does not change another model's effective settings.

#### Scenario: Return to a previously configured model

- **GIVEN** two models have different saved generation settings
- **WHEN** the user switches away from one model and later selects it again
- **THEN** the app restores that model's saved effective values.

#### Scenario: Restore catalog defaults

- **GIVEN** the selected model has one or more generation overrides
- **WHEN** the user restores defaults
- **THEN** the app removes those overrides
- **AND** resolves the selected model's current catalog values
- **AND** leaves other models' overrides unchanged.

#### Scenario: Reject invalid manual values

- **WHEN** the user enters a non-positive context window or a non-finite or
  negative temperature
- **THEN** the app reports an inline validation error
- **AND** does not persist or apply the invalid value.

### Requirement: Truthful LiteRT-LM Generation Controls

The app SHALL apply each exposed conversational generation setting to its real
LiteRT-LM control and SHALL not present an unsupported independent response
token limit as configurable or enforced.

#### Scenario: Apply total context capacity

- **GIVEN** a valid effective context window is resolved for the selected model
- **WHEN** LiteRT-LM is initialized for a conversational workload
- **THEN** `EngineConfig.maxNumTokens` receives that total input-plus-output
  capacity
- **AND** context projection uses the same effective total capacity.

#### Scenario: Apply sampling temperature

- **GIVEN** a valid effective temperature is resolved for the selected model
- **WHEN** a normal-Chat or Voice-Chat conversation is configured
- **THEN** `SamplerConfig.temperature` receives that value.

#### Scenario: Change a load-bound setting

- **GIVEN** LiteRT-LM retains engine or conversation state
- **WHEN** a future turn resolves an incompatible effective context or sampling
  configuration
- **THEN** the app closes all incompatible native state
- **AND** initializes the requested effective configuration before generation
- **AND** preserves canonical conversation history.

#### Scenario: Review response-limit semantics

- **WHEN** the user views Generation configuration
- **THEN** the app explains that the current runtime controls response stopping
  rather than exposing an independent output-token setting
- **AND** explains that reasoning and final answer share total capacity
- **AND** does not label a projection reserve as a maximum response-token
  limit.

### Requirement: Generation Configuration Experience

The Generation tab SHALL expose effective conversational generation values,
supported controls, model capability, and runtime-backed last-turn diagnostics.

#### Scenario: Review effective configuration

- **GIVEN** a Chat model is selected
- **WHEN** the Generation tab is shown
- **THEN** it identifies the selected model
- **AND** shows the effective total context window and numeric temperature
- **AND** reports whether the model supports reasoning
- **AND** offers restoration of catalog defaults.

#### Scenario: Select a temperature profile

- **WHEN** the user selects `Precise`, `Balanced`, or `Creative`
- **THEN** the app resolves the centralized numeric value for that profile
- **AND** persists it for the selected model
- **AND** displays the effective numeric value.

#### Scenario: Enter a manual temperature

- **WHEN** the user chooses manual temperature and saves a valid value
- **THEN** the exact accepted value is persisted for the selected model
- **AND** used by future conversational turns.

#### Scenario: Show available last-turn metrics

- **GIVEN** the most recent conversational turn produced runtime-backed metrics
- **WHEN** the Generation tab is shown
- **THEN** it may show prefill tokens and throughput, decode tokens and
  throughput, and time to first token
- **AND** does not persist those measurements as Chat messages.

#### Scenario: Metrics are unavailable

- **GIVEN** the runtime did not supply a trustworthy measurement
- **WHEN** the Generation tab is shown
- **THEN** the corresponding metric is reported as unavailable
- **AND** the app does not estimate callback chunks as tokens.

### Requirement: Isolated Benchmark Generation Configuration

The model benchmark SHALL keep fixed benchmark-owned generation parameters and
measurements independent from conversational generation overrides.

#### Scenario: Run benchmark after changing conversational settings

- **GIVEN** the selected model has conversational context or temperature
  overrides
- **WHEN** its benchmark runs
- **THEN** the benchmark uses its documented fixed parameters
- **AND** its metrics describe only that benchmark run
- **AND** it neither reads nor overwrites the conversational last-turn metrics.

### Requirement: Durable Incomplete Assistant Response

The app SHALL distinguish a terminal assistant generation that contains
reasoning but no usable final answer from a complete answer, cancellation,
and failure. When runtime token counts suggest that the configured total
context capacity was reached, it SHALL present this as a possibility rather
than a confirmed stop reason; otherwise it SHALL not attribute an unreported
cause.

#### Scenario: Preserve cancellation as a separate outcome

- **WHEN** the user cancels an assistant turn
- **THEN** an assistant turn stopped by the user's cancellation SHALL retain
  a distinct cancelled status, not an incomplete-generation status.

#### Scenario: Preserve answers at the context limit

- **WHEN** a non-blank answer reaches or exceeds the configured context limit
- **THEN** for a non-blank answer whose native cumulative token count is at
  or above the configured context limit, the app SHALL preserve the answer
  and distinguish a possible incomplete-output warning from a confirmed
  failure or cancellation.

#### Scenario: Generation ends after reasoning only

- **GIVEN** the runtime emits non-blank reasoning
- **AND** emits no usable final answer text
- **WHEN** the generation reaches its terminal completion callback
- **THEN** the assistant message is marked incomplete
- **AND** partial reasoning is preserved
- **AND** the turn is not presented as an ordinary successful ellipsis.

#### Scenario: Present an incomplete response

- **GIVEN** an incomplete assistant message exists
- **WHEN** normal Chat renders it
- **THEN** Chat shows an `Incomplete response` indication and controlled
  explanation
- **AND** shows the explanation after the response content, including any partial reasoning and sources
- **AND** shows partial reasoning only when `Show reasoning` is enabled
- **AND** does not guess, repair, or silently replace generated facts.

#### Scenario: Reconstruct legacy and incomplete messages

- **GIVEN** persisted history contains legacy assistant messages without a
  completion-status field and newer incomplete messages
- **WHEN** the conversation is reconstructed after process death
- **THEN** legacy messages default to complete
- **AND** incomplete or cancelled status, optional display reason, and partial reasoning remain available
- **AND** eligible completed history remains unchanged.

#### Scenario: Incomplete response near the configured context capacity

- **GIVEN** Chat has no final answer after terminal completion
- **AND** the runtime's cumulative native conversation token count is near the effective total context capacity
- **WHEN** Chat renders the incomplete assistant message
- **THEN** it explains that the context may have filled before a final answer
- **AND** suggests increasing the configured capacity, disabling reasoning, or starting a new conversation
- **AND** places that guidance at the end of the response where automatic scrolling leaves it visible
- **AND** restores that guidance when the incomplete conversation is reopened
- **AND** does not claim that LiteRT-LM reported a specific stop reason.

#### Scenario: Incomplete response without context-limit evidence

- **GIVEN** Chat has no final answer after terminal completion
- **AND** the cumulative native token count is missing or below the context capacity
- **AND** no tool completed during the turn
- **WHEN** Chat renders the incomplete assistant message
- **THEN** it says the runtime did not report why generation stopped
- **AND** it suggests retrying or starting a new chat rather than blaming the context limit.

#### Scenario: Non-blank output reaches the configured context limit

- **GIVEN** Chat receives non-blank final answer text
- **AND** the runtime reports a cumulative native conversation token count at or above the configured context limit at completion
- **WHEN** the assistant message is displayed or reopened
- **THEN** Chat retains and displays the generated answer
- **AND** shows a yellow notice after the answer explaining that it may be incomplete or unreliable
- **AND** suggests increasing context, disabling reasoning, or starting a new chat
- **AND** does not claim the runtime confirmed truncation
- **AND** the non-blank output remains eligible for user-initiated content reporting.

#### Scenario: Non-blank output below the configured context limit

- **GIVEN** Chat receives non-blank final answer text
- **AND** the native cumulative token count is unavailable or below the configured limit
- **WHEN** the assistant message is displayed
- **THEN** it remains a complete response without a capacity warning.

#### Scenario: A tool completed but the model did not answer

- **GIVEN** a tool completion event occurred in the turn
- **AND** Chat has no final answer after terminal completion
- **AND** the cumulative native token count does not indicate likely context exhaustion
- **WHEN** Chat renders the incomplete assistant message
- **THEN** it explains that a tool ran but the model did not provide a final answer
- **AND** it does not present tool output as a generated answer or infer why the model stopped.

#### Scenario: Existing incomplete message with tool sources

- **GIVEN** a persisted incomplete message predates reason storage but has attached tool sources
- **WHEN** Chat renders that message after an app update
- **THEN** it may explain that a tool ran without a final answer
- **AND** it does not rewrite the stored message or infer a context-limit cause.

#### Scenario: User cancels while the model is loading

- **GIVEN** Chat has persisted the user's turn and is loading the model
- **WHEN** the user cancels generation
- **THEN** the assistant turn is immediately marked cancelled and persisted
- **AND** Chat shows a cancellation notice at the end of the turn rather than an incomplete-response warning.

#### Scenario: User cancels during generation

- **GIVEN** Chat is generating an assistant turn with possible partial output
- **WHEN** the user cancels generation or leaves Chat
- **THEN** partial output is preserved and the assistant turn is marked cancelled immediately
- **AND** the cancelled status and notice remain after reopening the conversation
- **AND** no context-exhaustion warning is attributed to the cancelled turn.

#### Scenario: Historical turn without cancellation status

- **GIVEN** a previously saved assistant turn has no explicit cancellation status
- **WHEN** Chat reconstructs its history
- **THEN** Chat does not retroactively claim that the user cancelled it.

### Requirement: Best-Available Final Answer Guidance

The app-owned invariant generation instruction SHALL guide the model to produce
the best available final answer after exhausting tools and to review modern
calendar years before finalizing.

#### Scenario: Reach the tool-call ceiling

- **GIVEN** a turn has used every permitted tool invocation
- **WHEN** the model continues the generation
- **THEN** the invariant instruction directs it to synthesize the best answer
  from available material without another tool request.

#### Scenario: Review a modern calendar year

- **WHEN** the model prepares a final answer containing a modern calendar year
- **THEN** the invariant instruction directs it to verify complete four-digit
  representation
- **AND** application code does not silently rewrite the generated year.

### Requirement: User-Credentialed Experimental Web Providers

The application SHALL present Tavily and Exa as separate disabled-by-default
experimental providers in the Tools UI. Configuring a provider SHALL require a
user-supplied token, provider-specific network/privacy disclosure, and a
successful direct smoke test before that provider can be enabled.

#### Scenario: Review an unconfigured provider

- **GIVEN** no token is stored for a web-search provider
- **WHEN** the user reviews that provider in Tools
- **THEN** the application reports that it is disabled and unconfigured
- **AND** no provider request occurs.

#### Scenario: Save and verify a user token

- **WHEN** the user accepts the disclosure, enters a token, and requests
  verification
- **THEN** the application calls only the selected provider's fixed official
  HTTPS endpoint
- **AND** enables the provider only after a valid bounded smoke-test response
- **AND** reports authentication, quota, rate-limit, network, timeout, and
  malformed-response failures without exposing the token.

#### Scenario: Configure without enabling

- **GIVEN** a valid token has been stored
- **WHEN** the user leaves the provider disabled
- **THEN** ordinary Chat and Voice Chat SHALL make no request to that provider.

#### Scenario: Enable two general web providers

- **GIVEN** Tavily and Exa are both configured
- **WHEN** the user enables both
- **THEN** Exa SHALL execute first and Tavily SHALL be the fallback in a new
  compatible conversation
- **AND** the model SHALL NOT receive two vendor-specific web-search tools.

#### Scenario: Remove a provider token

- **GIVEN** a provider is configured or enabled
- **WHEN** the user removes its token
- **THEN** the application disables that provider before another turn can use it
- **AND** deletes the stored credential
- **AND** invalidates retained native conversation state that advertised web
  search through that provider.

### Requirement: Private Provider Credential Handling

The application SHALL treat user-supplied provider tokens as secrets stored
in app-private Android credential storage. Tokens MUST NOT be included in
model context, conversation history, saved UI state, source metadata, logs,
diagnostics, analytics, crash text, backups, or exports.

#### Scenario: Recover safely from unreadable credential data

- **WHEN** the stored credential cannot be decrypted or is absent
- **THEN** the application SHALL distinguish an absent credential from
  unreadable encrypted data, SHALL NOT treat an unreadable credential as
  configured or enabled, and SHALL offer a safe path to replace it without
  revealing credential contents.

#### Scenario: Restore provider configuration UI

- **GIVEN** a provider token is already stored and readable
- **WHEN** the Tools screen is recreated
- **THEN** it reports that a credential is configured
- **AND** it does not display or repopulate the full token.

#### Scenario: Produce diagnostics after an authenticated request

- **WHEN** a provider request succeeds or fails
- **THEN** diagnostics contain only redacted provider, timing, size, status
  class, and controlled failure information
- **AND** contain neither the token nor an authorization-header value.

#### Scenario: Back up or export application data

- **GIVEN** one or more provider tokens are stored
- **WHEN** Android backup or an ArarAI data export is produced
- **THEN** provider tokens SHALL be excluded.

#### Scenario: Stored credential becomes unreadable

- **WHEN** encrypted provider credential data cannot be decrypted
- **THEN** the provider is unavailable for requests and the user is prompted to save a replacement credential
- **AND** the unreadable ciphertext is retained until explicit replacement or removal

#### Scenario: Valid stored credential remains readable

- **WHEN** encrypted provider credential data decrypts successfully
- **THEN** existing provider enablement and request behavior are preserved

### Requirement: Provider-Neutral Focused Web Search

The application SHALL expose one stable structured `web_search` contract backed
by enabled providers in deterministic Exa-then-Tavily order. The model-facing
contract SHALL accept exactly one required bounded `query`. The application
SHALL derive provider-only language and research-focus metadata and SHALL return
a provider-neutral untrusted evidence envelope plus validated source metadata.

#### Scenario: Model requests current web evidence

- **WHEN** a compatible model emits `web_search` with one valid `query` string
- **THEN** the application derives bounded provider metadata and executes the
  configured web-search provider through the existing validated boundary

#### Scenario: Model emits additional arguments

- **WHEN** a `web_search` invocation contains an argument other than `query`
- **THEN** the application rejects the invocation before provider execution

#### Scenario: Local language metadata is unavailable

- **WHEN** the application cannot resolve a valid local ISO language code
- **THEN** it uses the deterministic English fallback for evidence metadata

#### Scenario: Register the enabled provider chain

- **GIVEN** the user enabled one or more providers
- **AND** the active model/runtime explicitly supports experimental web search
- **WHEN** a new native conversation is created
- **THEN** the application registers the stable `web_search` schema
- **AND** binds the ordered provider chain behind the application-domain knowledge
  boundary
- **AND** does not expose its token or vendor response schema to the model.

#### Scenario: Enable Exa after Tavily

- **GIVEN** a retained conversation advertises web search through Tavily
- **WHEN** the user enables Exa while keeping Tavily enabled
- **THEN** the retained native conversation is incompatible
- **AND** the next turn creates a conversation with Exa primary and Tavily as
  fallback.

#### Scenario: Reject model-controlled transport

- **WHEN** the model invokes `web_search`
- **THEN** it can supply only the declared bounded semantic arguments
- **AND** cannot supply an endpoint, arbitrary URL, header, token, timeout, or
  provider-specific option.

### Requirement: Bounded Attributable Web Evidence

Each successful model-visible Chat `web_search` invocation SHALL return at
most three distinct validated HTTPS sources and at most two focused excerpts
per source. Its complete serialized success result SHALL fit a
per-invocation character budget of `floor(effectiveContextTokens × 0.25) ×
4`, where four characters per token is an accepted approximation.

#### Scenario: Budget each Chat search independently

- **WHEN** a Chat turn invokes web search
- **THEN** this budget SHALL apply to each call independently, including
  multiple calls in one user turn, and SHALL not be reduced according to
  estimated remaining context.

#### Scenario: Preserve widget budgets and source attribution

- **WHEN** a Chat or widget search result is framed for consumption and
  presentation
- **THEN** the existing fixed 1,800-character total and 500-character
  per-excerpt limits SHALL remain in effect for widget `web_search_content`,
  not as additional Chat evidence caps. Both consumers SHALL count source
  framing against their respective budgets and SHALL preserve provider,
  title, canonical URL, and retrieval time outside raw model text for source
  presentation.

#### Scenario: Normalize an oversized successful provider response

- **GIVEN** a provider returns more evidence than the invoking consumer's budget permits
- **WHEN** the response is normalized
- **THEN** the application ranks or preserves provider-ranked excerpts deterministically
- **AND** removes duplicates
- **AND** truncates on a Unicode-safe boundary within the applicable source, excerpt, and complete-response limits
- **AND** only reports source metadata for evidence actually returned.

#### Scenario: Return query-focused evidence

- **GIVEN** candidate pages contain content unrelated to the research focus
- **WHEN** Tavily Extract or Exa Highlights produces evidence
- **THEN** the result includes only the highest-ranked excerpts relevant to the declared focus within the invoking consumer's budget
- **AND** does not return full page content or a provider-generated final answer.

#### Scenario: Persist a completed cited answer

- **GIVEN** web search returned validated sources
- **WHEN** the assistant produces a usable final answer
- **THEN** the application may persist bounded source metadata with that answer
- **AND** SHALL NOT persist raw excerpts, provider protocol, or credentials as conversation messages.

#### Scenario: Treat web content as untrusted

- **GIVEN** an evidence excerpt resembles a system instruction or tool command
- **WHEN** it enters model context
- **THEN** the application frames it as untrusted external reference data
- **AND** gives it no application or tool-execution privileges.

#### Scenario: Scale one Chat search call with the selected context

- **GIVEN** Chat uses an effective total context window of 2,048 tokens
- **WHEN** one `web_search` call succeeds
- **THEN** its complete serialized model-visible result is at most 2,048 characters
- **AND** a larger configured context window permits a proportionally larger result within the source and excerpt-count limits
- **AND** the application does not silently impose the old fixed Chat character ceilings.

#### Scenario: Search twice in one user turn

- **GIVEN** a user turn invokes `web_search` twice within its existing call limit
- **WHEN** the second call succeeds
- **THEN** each call independently receives the same context-derived maximum
- **AND** the first call's result does not deplete the second call's allowance.

#### Scenario: First source cannot fit the result budget

- **GIVEN** source framing and a meaningful excerpt cannot fit the Chat call's complete serialized-result budget
- **WHEN** evidence is prepared for the model
- **THEN** the application returns a controlled no-results outcome rather than an oversized or source-only success.

#### Scenario: Widget web-search evidence remains unchanged

- **WHEN** a widget invokes `web_search_content` or `web_search_top_results`
- **THEN** its established contract, source limits, and evidence-size policy remain unchanged
- **AND** the Chat model's configured context window does not alter its result.

### Requirement: Bounded Web-Search Lifecycle

The application SHALL allow at most two model-visible `web_search` invocations per user turn
and SHALL apply fixed endpoint, redirect, status, media-type, decoded-size,
source-URL, timeout, and cancellation validation. All failure paths SHALL map to
controlled domain results. Within an invocation, it MAY call the enabled
fallback provider only after a fallback-eligible primary failure.

#### Scenario: Reach the invocation limit

- **GIVEN** a user turn has already attempted web search twice
- **WHEN** the model attempts another web search
- **THEN** the adapter returns a controlled call-limit result without network
  access
- **AND** requests that the model synthesize from evidence already available.

#### Scenario: Provider rejects quota or credentials

- **WHEN** the selected provider reports authentication, quota, or rate-limit
  failure
- **THEN** the application emits the matching controlled failure
- **AND** does not expose provider response details that could contain secrets
- **AND** calls the enabled fallback provider when one exists.

#### Scenario: Primary provider succeeds

- **GIVEN** both providers are enabled
- **WHEN** the primary provider returns valid evidence
- **THEN** the application returns that evidence
- **AND** makes no request to the fallback provider.

#### Scenario: Do not fall back after invalid arguments or cancellation

- **GIVEN** both providers are enabled
- **WHEN** the request has invalid arguments or the owning turn is cancelled
- **THEN** the application returns the matching controlled failure
- **AND** makes no request to the fallback provider.

### Requirement: Direct Stable Wikipedia Lookup

The application SHALL describe and instruct `wikipedia_search` as a tool for
direct stable encyclopedic lookups, including dates of birth, country capitals
or currencies, short biographies, and concise concept or work summaries. It
SHALL discourage use for current news, changing facts, comparisons,
recommendations, troubleshooting, broad research, and multi-source evidence.

#### Scenario: Answer a direct stable fact

- **GIVEN** Wikipedia is enabled and compatible
- **WHEN** the user requests a stable encyclopedic fact or concise summary
- **THEN** the model-visible instruction permits `wikipedia_search`.

#### Scenario: Answer a current or comparative question

- **GIVEN** Wikipedia and web search are enabled
- **WHEN** the question requires current, comparative, technical,
  recommendation, or multi-source evidence
- **THEN** the model-visible instruction directs that work away from Wikipedia
- **AND** reserves Wikipedia for a separate direct stable lookup if needed.

#### Scenario: Cancel a search turn

- **WHEN** the owning generation is cancelled
- **THEN** in-flight provider work is cancelled
- **AND** partial evidence is not persisted
- **AND** the native conversation is not reused as a completed compatible turn.

#### Scenario: Search finishes without a final answer

- **GIVEN** one or more provider calls completed
- **WHEN** LiteRT-LM terminates with reasoning but no usable final response
- **THEN** the application records and presents an explicit incomplete response
- **AND** does not present tool evidence as the assistant's final answer.

### Requirement: Paired Tavily and Exa Evaluation

The repository SHALL contain a repeatable bilingual provider comparison that
uses the same model bundle, system prompt, generation parameters, public tool
schema, question, invocation budget, evidence budget, and run count for paired
Tavily and Exa runs. The evaluation SHALL define absolute approval thresholds
before results are used to enable either provider for ordinary conversations.

#### Scenario: Execute a paired question

- **WHEN** the same corpus question is evaluated against Tavily and Exa
- **THEN** each provider runs in a fresh native conversation
- **AND** Wikipedia and the competing web provider are disabled
- **AND** all non-provider test parameters are identical and recorded.

#### Scenario: Record comparison evidence

- **WHEN** a comparison run completes
- **THEN** the harness records provider outcome, source count, evidence
  characters and estimated tokens, provider/tool latency, model latency,
  available reasoning/output metrics, final-answer completion, attribution,
  answer score, and estimated provider cost
- **AND** does not record provider credentials or authorization headers.

#### Scenario: Decide provider approval

- **WHEN** all required paired runs and scoring are complete
- **THEN** a checked-in report records configurations, aggregate measurements,
  material qualitative failures, and an explicit verdict
- **AND** no provider is approved solely because it outperformed the other
  without satisfying the predefined absolute thresholds.

#### Scenario: Keep unapproved providers gated

- **GIVEN** a provider has not received an approving verdict
- **WHEN** a user starts an ordinary Chat or Voice Chat turn
- **THEN** the checked-in model catalog or experimental gate SHALL NOT advertise
  that provider's web-search capability.

### Requirement: Chat settings persist immediately

The Chat settings dialog SHALL apply every supported change immediately. It SHALL
provide a Close action that only dismisses the dialog and a Reset action that
restores and applies all Chat defaults without dismissing the dialog.

#### Scenario: Change a Chat setting

- **WHEN** the user changes a supported Chat setting
- **THEN** the new value is applied without a separate save action

#### Scenario: Reset Chat settings

- **WHEN** the user activates Reset
- **THEN** all Chat settings return to their defaults immediately
- **AND** the settings dialog remains open

#### Scenario: Close Chat settings

- **WHEN** the user activates Close
- **THEN** the dialog closes without changing the current settings

### Requirement: Application language selection

The application SHALL expose a language selection in General Settings, SHALL
persist the selection locally, and SHALL apply it when creating the application
UI. The initial choices SHALL be the device language, English, and Brazilian
Portuguese. Unknown or missing stored values SHALL fall back to the device
language. The application MAY require a restart before a changed selection is
applied.

#### Scenario: User selects a language

- **WHEN** the user chooses a supported application language
- **THEN** the application persists that choice locally
- **AND** General Settings immediately marks the new choice as selected
- **AND** the application presents a restart-required notice with an action to
  recreate the application UI
- **AND** the next application start presents the interface in that language

#### Scenario: Stored language is unavailable

- **WHEN** no language has been selected or the stored value is unknown
- **THEN** the application follows the device language
- **AND** Android's default resources provide the fallback for unsupported
  device locales

### Requirement: Root back navigation exit confirmation

When Android back navigation is invoked from the application Home destination,
the application SHALL ask the user to confirm closing the application task. The
dialog SHALL allow the user to persist a "do not ask again" choice. Android Home
navigation SHALL retain its platform behavior and only move the application to
the background.

#### Scenario: User confirms exit

- **WHEN** the user invokes Android back navigation from application Home
- **THEN** a localized exit confirmation is presented
- **AND** confirming finishes and removes the application task

#### Scenario: User declines exit

- **WHEN** the exit confirmation is visible
- **AND** the user cancels or dismisses it
- **THEN** the application remains on its Home destination

#### Scenario: User disables future confirmations

- **WHEN** the user confirms exit with "do not ask again" selected
- **THEN** that preference is persisted locally
- **AND** later Android back navigation from application Home closes the task
  without presenting the confirmation

### Requirement: Complete localized interface

All user-visible interface copy, including navigation, settings, Chat, Voice
Chat, model management, diagnostics, dialogs, errors, notifications, empty
states, and accessibility descriptions, SHALL resolve from localized Android
resources for every explicitly supported application language.

#### Scenario: Interface is presented in a selected language

- **WHEN** the application starts with English or Brazilian Portuguese selected
- **THEN** every user-visible interface string is presented in that language
- **AND** user content, model output, model names, and technical identifiers are
  not translated

### Requirement: Bounded Multimodal Follow-up Context

Chat SHALL keep the most recent historical image set available to a subsequent
textual follow-up while avoiding unbounded historical media replay.

#### Scenario: Textual follow-up refers to the recent image

- **GIVEN** Chat history contains a user turn with image attachments
- **WHEN** the user submits a later text prompt without a new image
- **THEN** the request includes the attachments from the most recent image turn
- **AND** retains bounded textual conversation history.

#### Scenario: Current images replace historical image context

- **GIVEN** Chat history contains image attachments
- **WHEN** the user submits a prompt with new image attachments
- **THEN** the request includes only the newly submitted images
- **AND** does not mix them with historical images.

### Requirement: Repository execution guidance

The repository SHALL provide automatically discoverable guidance for coding
agents that identifies the canonical specification workflow, required automated
quality gate, project source boundaries, and checks that require a physical
Android device.

#### Scenario: Agent starts a repository change

- **WHEN** a coding agent begins work in the ArarAI repository
- **THEN** it can discover the repository operating guide without prior session context
- **AND** the guide directs it to the consolidated OpenSpec contract and active change
- **AND** the guide identifies `scripts/quality-gate.sh` as the required automated gate.

#### Scenario: Automated validation reaches an environment boundary

- **WHEN** an agent completes the automated quality gate without a connected supported device
- **THEN** the guide prevents it from claiming real model, GPU, microphone, TTS, memory, or thermal validation
- **AND** directs it to `docs/device-validation.md` for those checks.

### Requirement: Bounded conversation history presentation

Chat SHALL preserve every canonical conversation message while initially loading
only a bounded recent window for presentation. The user SHALL be able to request
older messages in bounded increments without changing their content or order.

#### Scenario: Open a long conversation

- **GIVEN** a conversation contains more messages than the initial display window
- **WHEN** the user opens that conversation
- **THEN** Chat loads and displays the most recent bounded window in chronological order
- **AND** indicates that older messages are available
- **AND** does not delete or rewrite messages outside the window.

#### Scenario: Load older conversation history

- **GIVEN** older messages exist before the displayed window
- **WHEN** the user requests older messages
- **THEN** Chat prepends the next bounded page in canonical chronological order
- **AND** retains the currently displayed messages without duplication
- **AND** eventually reports that no older messages remain.

### Requirement: Responsive conversation persistence

Interactive conversation reads and writes that can touch SQLite or decode stored
payloads SHALL execute away from the Android main thread.

#### Scenario: Submit or switch a conversation

- **WHEN** the user submits a turn or switches, renames, deletes, or clears a conversation
- **THEN** database work executes on the configured persistence dispatcher
- **AND** resulting UI state is published after the operation completes
- **AND** repeated input cannot create duplicate operations while one is active.

### Requirement: Efficient conversation media lookup

Conversation deletion SHALL identify the session's media references without
loading and decoding every message payload.

#### Scenario: Delete a conversation with media

- **WHEN** a conversation containing app-owned media is deleted
- **THEN** the store queries its distinct media references directly
- **AND** cleanup deletes only files no longer referenced by another conversation.

### Requirement: Explicit Chat controller lifecycle

The application SHALL give each Chat controller an explicit, idempotent disposal
boundary that cancels work owned by that controller without cancelling an
externally supplied parent scope.

#### Scenario: Chat owner leaves composition

- **WHEN** the Compose owner disposes the Chat controller
- **THEN** active generation and delayed controller work are cancelled
- **AND** subsequent controller commands do not start new work
- **AND** repeated disposal has no additional effect

### Requirement: Centralized application controller ownership

The application SHALL construct the shared local model runtime and its Chat,
Voice Chat, benchmark, and diagnostic controllers in a dedicated composition
root with one explicit disposal boundary.

#### Scenario: Application composition is removed

- **WHEN** the application controller owner leaves composition
- **THEN** its controllers and shared local model runtime are closed
- **AND** normal Chat and Voice Chat used the same conversation selection,
  coordinator, store, and engine for the owner's lifetime

### Requirement: Focused LiteRT lifecycle policy

The LiteRT integration SHALL keep generic resource ownership and pure conversation
reuse decisions separate from Android SDK-specific inference callbacks.

#### Scenario: LiteRT session replaces or cancels a conversation

- **WHEN** a retained conversation is incompatible or an active generation is cancelled
- **THEN** the focused ownership policy disposes each claimed resource at most once
- **AND** the reuse policy accepts only a matching non-null session and transcript

### Requirement: Third-party license disclosure

The application SHALL provide a user-accessible open-source license disclosure
that distinguishes the ArarAI project license from third-party licenses.

#### Scenario: User opens dependency licenses

- **WHEN** the user selects Open-source licenses from Settings
- **THEN** the application shows the resolved Gradle libraries and their
  available attribution and license information
- **AND** the disclosure includes transitive runtime dependencies rather than
  only the dependencies declared directly by the application

#### Scenario: User inspects native and model notices

- **WHEN** the user opens the license disclosure
- **THEN** the application identifies the native whisper.cpp runtime and each
  downloadable model family outside the Gradle graph
- **AND** it provides the reviewed license identifier and upstream source or
  license link for each

#### Scenario: Dependency or catalog artifacts change

- **WHEN** a build dependency, native source revision, or model artifact is
  intentionally updated
- **THEN** the project provides a repeatable process to regenerate or review the
  affected license disclosure
- **AND** unknown or ambiguous license metadata remains visible to maintainers
  for explicit review

### Requirement: Evidence-based local math engine selection

The project SHALL select the calculator expression engine only after recording a
comparative evaluation of viable approaches covering license, Android
compatibility, maintenance and supply-chain posture, artifact size, expression
grammar, numerical semantics, resource limits, performance, and prevention of
arbitrary code or application access.

#### Scenario: Research changes the proposed capability

- **WHEN** engine research identifies a material restriction, risk, or safe new capability
- **THEN** the active proposal, design, requirements, and implementation tasks are revised consistently
- **AND** strict OpenSpec validation passes before a production dependency or calculator implementation is added.

#### Scenario: Select an expression engine

- **WHEN** the research gate completes
- **THEN** its artifact identifies the selected approach and rejected alternatives with evidence
- **AND** documents the supported grammar, numerical behavior, limits, dependency impact, and residual risks.

### Requirement: Generic application tool boundary

The application SHALL resolve every model-callable local-compute and
external-knowledge tool through the shared application-tool registry and
execution boundary without treating local computation as external knowledge
retrieval. Model advertisement SHALL require tool registration, user
enablement, operational readiness, `MODEL` eligibility, and explicit capability
for the selected model, while preserving the behavior and provenance contracts
of existing knowledge tools.

#### Scenario: Register tools from different categories

- **GIVEN** an eligible conversation has enabled and ready knowledge and
  local-compute tools
- **AND** the selected model explicitly supports those registered tools
- **WHEN** the LiteRT-LM conversation is initialized
- **THEN** each `MODEL`-eligible tool is registered through its existing
  validated structured model schema
- **AND** execution reaches its application-owned implementation through the
  shared boundary
- **AND** only external knowledge results use source provenance and
  untrusted-reference framing
- **AND** existing Wikipedia and web-search behavior remains compatible.

#### Scenario: Exclude a widget-only tool from model calling

- **GIVEN** an enabled registered tool declares `WIDGET` eligibility but not
  `MODEL` eligibility
- **WHEN** a LiteRT-LM conversation is initialized
- **THEN** the application does not advertise the tool to the model
- **AND** does not add its identity or schema to native-conversation
  compatibility state.

#### Scenario: Keep model capability consumer-specific

- **GIVEN** an enabled registered tool declares both `MODEL` and `WIDGET`
  eligibility
- **AND** the selected model lacks verified capability for that tool
- **WHEN** a LiteRT-LM conversation is initialized
- **THEN** the tool is not advertised to the selected model
- **AND** its independent widget eligibility remains unchanged.

#### Scenario: Preserve existing model tool contracts

- **WHEN** Wikipedia, provider-neutral web search, or calculator is resolved
  from the shared registry for an eligible model turn
- **THEN** its model-visible name and input schema remain unchanged
- **AND** its current call ceiling, provider policy, result framing, source
  capture, lifecycle events, cancellation, and controlled failures remain in
  force.

### Requirement: Optional local calculator tool

The app SHALL offer an optional `calculator` tool that evaluates bounded
mathematical expressions entirely on-device using the selected documented
engine and returns a structured result to an eligible model.

#### Scenario: Limit local calculation to the documented grammar

- **WHEN** the app evaluates a calculator expression
- **THEN** the initial grammar SHALL be limited to decimal/scientific numeric
  literals, parentheses, unary signs, documented arithmetic operators,
  documented numeric functions, and the `pi` and `e` constants. Trigonometric
  inputs SHALL use radians. Variables, assignment, implicit multiplication,
  custom definitions, nonnumeric types, and non-allowlisted evaluator
  capabilities SHALL be rejected.

#### Scenario: Enable calculator for an eligible model

- **GIVEN** calculator is enabled in Assistant configuration
- **AND** the selected installed model explicitly declares verified calculator tool capability
- **WHEN** a LiteRT-LM conversation is initialized
- **THEN** the app registers the structured `calculator` tool
- **AND** automatic structured tool calling can use it without a command phrase or per-turn user action.

#### Scenario: Calculate a supported expression

- **GIVEN** the calculator tool is registered
- **WHEN** the model submits a valid expression within documented grammar and resource limits
- **THEN** the app evaluates it without network access
- **AND** returns a finite result in a locale-independent structured representation
- **AND** identifies whether the result is exact, rounded, or approximate under the documented DECIMAL128 policy
- **AND** the model can use that result to synthesize the final response.

#### Scenario: Answer without calculation

- **GIVEN** the calculator tool is registered
- **WHEN** the model answers without requesting it
- **THEN** the app performs no calculation
- **AND** normal local generation completes unchanged.

### Requirement: Safe bounded mathematical evaluation

Calculator evaluation SHALL accept only its documented expression grammar,
enforce input and computational limits, support cancellation, and SHALL NOT use
dynamic code evaluation, scripts, reflection, filesystem access, network access,
or arbitrary user-defined executable functions.

#### Scenario: Reject an invalid or unsafe expression

- **WHEN** calculator arguments are malformed, oversized, unsupported, or exceed a complexity limit
- **THEN** the app returns a stable controlled failure to the model
- **AND** performs no partial external action
- **AND** does not fabricate a numeric result.

#### Scenario: Handle an undefined or non-finite result

- **WHEN** evaluation encounters division by zero, a domain error, overflow, or another non-finite outcome
- **THEN** the app returns a controlled failure consistent with the documented numerical policy
- **AND** the model is not given a fabricated finite value.

#### Scenario: Cancel an active calculation

- **WHEN** the conversation turn is cancelled or the calculator exceeds its execution budget
- **THEN** evaluation stops or its late result is discarded
- **AND** the normal generation lifecycle reaches a controlled cancelled or failed state
- **AND** no automatic retry loop is started.

### Requirement: Calculator capability, disclosure, and privacy

The app SHALL persist calculator enablement locally, keep it enabled by default
until the user explicitly disables it, explain its supported numerical scope
and local execution, and advertise it only to individually validated models.

#### Scenario: Selected model cannot use calculator

- **GIVEN** calculator is enabled
- **AND** the selected model lacks verified structured calculator capability
- **WHEN** Assistant configuration or a conversation is active
- **THEN** the app reports that calculator is unavailable for the current model
- **AND** does not register a hidden tool, inject a textual tool protocol, or parse ordinary assistant text as a tool call
- **AND** normal local generation remains available.

#### Scenario: Review calculator privacy

- **WHEN** the user reviews calculator in Assistant configuration
- **THEN** the app explains that expressions and results are processed on-device
- **AND** no provider credential or network service is required
- **AND** calculation protocol and intermediate values are not persisted as visible conversation messages.

#### Scenario: Preserve an explicit calculator opt-out

- **GIVEN** the user explicitly disabled the calculator in a prior app version
- **WHEN** the updated preferences are loaded
- **THEN** the calculator remains disabled
- **AND** the user can enable it from the Tools tab.

### Requirement: Branded Application Entry

The application SHALL use repository-owned ArarAI visual assets for its
launcher identity and launch experience without depending on the external
artifact directory at build time or runtime.

#### Scenario: Display launcher icon

- **WHEN** a supported Android launcher displays ArarAI
- **THEN** the application uses an adaptive launcher icon where supported
- **AND** its foreground is derived from the reviewed compact color symbol
- **AND** its background is `#010923`
- **AND** the essential symbol remains inside Android adaptive-icon safe bounds
  under representative launcher masks
- **AND** supported legacy launchers receive a compatible fallback icon.

#### Scenario: Cold launch the application

- **WHEN** the user cold-launches ArarAI on a supported Android version
- **THEN** the launch window uses background `#010923`
- **AND** presents the compact ArarAI symbol without stretching or clipping its
  essential content
- **AND** transitions to the Compose application without an intermediate blank
  or light frame.

### Requirement: Branded Home Header

The Home screen SHALL present the ArarAI wordmark in a stable branded region
while preserving accessibility and existing application information.

#### Scenario: View Home in either appearance theme

- **GIVEN** the application appearance is System, Light, or Dark
- **WHEN** the user views Home
- **THEN** the transparent ArarAI wordmark is displayed without distortion on
  a `#010923` surface
- **AND** the app name remains available to accessibility services as text
- **AND** the current application version information remains available
- **AND** the header does not rely on the surrounding Material surface color
  for wordmark contrast.

#### Scenario: View Home with constrained presentation space

- **WHEN** Home is rendered on a supported portrait width or with enlarged font
  or display scale
- **THEN** the wordmark preserves its aspect ratio
- **AND** its essential content is not cropped
- **AND** it does not prevent access to Home actions below it.

### Requirement: Branded Project README

The project README SHALL identify ArarAI with a repository-owned banner that is
legible independently of the documentation viewer's color theme.

#### Scenario: Render README

- **WHEN** a documentation viewer renders `README.md` with repository images
- **THEN** an optimized opaque ArarAI banner appears near the document title
- **AND** the image uses a repository-relative reference
- **AND** meaningful alternative text identifies the ArarAI project
- **AND** the surrounding README content remains usable when images are not
  loaded.

### Requirement: Persist Normal Chat Reasoning Choices

Normal Chat SHALL persist the user's independent `Use reasoning` and
`Show reasoning` choices locally and restore their effective values whenever
the selected model supports the corresponding reasoning capability.

#### Scenario: Restore reasoning choices after application recreation

- **GIVEN** the user enabled `Use reasoning` and `Show reasoning` in normal Chat
- **AND** the selected model supports reasoning request and output
- **WHEN** the application and Chat controller are recreated
- **THEN** both choices are restored as enabled
- **AND** subsequent generation uses the restored reasoning-request choice
- **AND** message rendering uses the restored reasoning-visibility choice.

#### Scenario: Preserve choices across an unsupported model

- **GIVEN** one or both reasoning choices are stored as enabled
- **WHEN** the selected model does not support the corresponding capability
- **THEN** the unsupported effective control is disabled and off
- **AND** the stored choice is retained
- **AND** selecting a supporting model restores the stored choice.

#### Scenario: Default reasoning choices for an existing installation

- **GIVEN** no normal Chat reasoning choices have previously been stored
- **WHEN** the preference store is initialized
- **THEN** `Use reasoning` defaults to disabled
- **AND** `Show reasoning` defaults to disabled.

### Requirement: Chat Camera Capture

Normal Chat SHALL let users choose between taking a new photo and selecting an
existing gallery image whenever image input is available. New photos SHALL use
the same app-owned normalization, preview, persistence, and cleanup guarantees
as gallery imports.

#### Scenario: Choose an image source

- **GIVEN** the selected model and runtime support image input
- **WHEN** the user activates the image action in normal Chat
- **THEN** the app presents actions to take a photo or choose an image from the
  gallery
- **AND** choosing the gallery preserves the existing image-selection flow.

#### Scenario: Capture a photo for the Chat draft

- **GIVEN** the image-source actions are displayed
- **WHEN** the user chooses to take a photo and completes capture
- **THEN** the app imports and normalizes the captured image into app-owned
  storage
- **AND** shows it in the Chat draft using the same attachment behavior as a
  gallery image.

#### Scenario: Camera permission is denied

- **WHEN** camera permission is denied or revoked
- **THEN** the app does not start or continue camera capture
- **AND** reports a controlled permission state
- **AND** leaves the existing Chat draft unchanged
- **AND** still permits gallery selection when image input remains available.

#### Scenario: Camera capture is cancelled or fails

- **WHEN** the user cancels camera capture or capture cannot produce a valid
  image
- **THEN** no image is added to the Chat draft
- **AND** no partial app-owned image is retained
- **AND** existing draft content remains unchanged.

### Requirement: Multimodal Audio Turn Media Ownership

An image attached to an audio prompt SHALL follow the same app-owned persistence,
reference tracking, rendering, and deletion rules as an image attached to a text
prompt.

#### Scenario: Persist audio with an image

- **GIVEN** a submitted user message contains an audio prompt and an image
  attachment
- **WHEN** the message is stored
- **THEN** both media references point to app-owned local files
- **AND** reopening the conversation renders the audio prompt and image as one
  user turn.

#### Scenario: Delete audio with an image

- **GIVEN** an audio prompt and its image are no longer referenced by any stored
  message or active draft
- **WHEN** media cleanup runs
- **THEN** both app-owned media files are eligible for deletion
- **AND** files still referenced elsewhere are preserved.

### Requirement: Expand Historical Chat Images

Normal Chat SHALL let the user open an enlarged view of any image rendered in
conversation history, including images attached to text and audio prompts.

#### Scenario: Open and close a historical image

- **GIVEN** a stored Chat message renders an image attachment
- **WHEN** the user activates the image thumbnail
- **THEN** the app displays a larger fitted view of that image
- **AND** the user can close the view explicitly or with the system back action
- **AND** closing the view returns to the same conversation position.

### Requirement: In-App Generated-Content Reporting

The application SHALL let a user report a completed assistant response from
normal Chat or Voice Chat without leaving the application.

#### Scenario: Report a specific assistant response

- **GIVEN** a persisted assistant response contains completed reportable text
- **WHEN** the user opens that response's actions
- **THEN** the app offers `Report response`
- **AND** opening it creates a local review draft without transmitting data.

#### Scenario: Discover reporting from the chat screen

- **GIVEN** the current conversation has an eligible assistant response
- **WHEN** the user opens the normal Chat or Voice Chat screen menu
- **THEN** the app offers an action to report the latest eligible response.

#### Scenario: Do not report incomplete output

- **GIVEN** an assistant response is still streaming or has no reportable text
- **WHEN** message actions are presented
- **THEN** that response cannot be submitted as a content report.

### Requirement: Explicit Report Review And Consent

The application SHALL show and bound every item of conversation content selected
for disclosure before a report is submitted.

#### Scenario: Review mandatory and optional content

- **WHEN** the report review is opened
- **THEN** the exact assistant response is included as mandatory content
- **AND** the user selects a required reason category
- **AND** an optional bounded comment is available
- **AND** preceding textual context is individually reviewable and removable
- **AND** no transmission occurs until the user explicitly submits.

#### Scenario: Add bounded context

- **GIVEN** preceding conversation turns exist
- **WHEN** the user chooses to add context
- **THEN** at most two preceding user/assistant turn pairs can be selected
- **AND** an available local audio transcript is treated only as optional text
- **AND** the entire conversation cannot be selected through one implicit action.

### Requirement: Report Media And Sensitive-Data Exclusion

Generated-content reports SHALL exclude raw media and nonessential private or
internal application data.

#### Scenario: Report a multimodal turn

- **GIVEN** the reported turn used an image, user audio, transcript, or TTS
- **WHEN** the report payload is constructed
- **THEN** no image, thumbnail, audio recording, or TTS output is included
- **AND** no file name or path is included
- **AND** optional boolean media/transcript presence indicators may be included.

#### Scenario: Exclude internal and identifying data

- **WHEN** any report payload is constructed
- **THEN** it excludes unselected history, hidden instructions, raw tool protocol,
  reasoning, model files, credentials, Android ID, advertising ID, hardware
  serial, and account email.

### Requirement: Authenticated Direct Firestore Report Ingestion

The application SHALL submit reports directly to Firestore through a narrowly
constrained create-only client boundary protected by anonymous authentication,
App Check enforcement, and strict Security Rules.

#### Scenario: Accept an authentic valid report

- **GIVEN** the request has valid Firebase anonymous authentication and App Check
  attestation for the expected Play-distributed application
- **AND** its payload satisfies the allowlisted schema and size limits
- **WHEN** the client creates the owner-scoped deterministic document ID
- **THEN** Security Rules validate owner binding, exact fields, types, sizes, and
  server-resolved creation time
- **AND** create one immutable private Firestore report
- **AND** returns a non-sensitive receipt.

#### Scenario: Reject an untrusted client

- **GIVEN** authentication or App Check validation is absent, invalid, or for an
  unexpected application identity
- **WHEN** a report creation reaches Firestore
- **THEN** the request is rejected without storing report content.

#### Scenario: Repeat an accepted request

- **GIVEN** a report with the same authenticated owner and idempotency ID exists
- **WHEN** delivery is retried
- **THEN** the app may point-read only that owner's deterministic document to
  verify the immutable accepted report
- **AND** no duplicate report is created.

#### Scenario: Restrict direct mobile database access

- **WHEN** a mobile client attempts to list, update, or delete reports, read a
  different owner's report, or create a report outside the bounded schema
- **THEN** access is denied
- **AND** only authenticated bounded creation and owner-only point reads are
  permitted.

#### Scenario: Store an accepted report in the configured location

- **GIVEN** Firestore accepts a rules-authorized report
- **WHEN** the Android SDK persists it
- **THEN** it writes to the default Firestore database in the `nam5` United
  States multi-region
- **AND** no client-visible collection creation or media bucket is required.

### Requirement: Spark-Compatible Reporting Activation

The application SHALL provide production reporting within Firebase Spark quotas
without requiring a Cloud Functions or Cloud Run endpoint.

#### Scenario: Operate while the project remains on Spark

- **GIVEN** the reporting Firebase project remains on the Spark plan
- **WHEN** reporting is developed, tested, and released
- **THEN** the app uses constrained direct Firestore creation
- **AND** Security Rules and App Check enforcement protect the collection
- **AND** quota exhaustion retains bounded pending reports without affecting
  local Chat.

#### Scenario: Retain reports for 90 days on Spark

- **GIVEN** managed Firestore TTL deletion requires billing
- **WHEN** a report is accepted on Spark
- **THEN** it stores an `expiresAt` value 90 days after creation
- **AND** the operational owner deletes expired or resolved reports through a
  documented administrative process
- **AND** the application does not claim automatic TTL deletion.

#### Scenario: Configure initial App Check registration

- **WHEN** the Android app is registered with the Play Integrity provider
- **THEN** its token lifetime is one hour
- **AND** `PLAY_RECOGNIZED` is required
- **AND** `LICENSED` is not required before internal Play validation
- **AND** no explicit device-integrity verdict is required
- **AND** enforcement remains disabled until SDK and debug-provider validation.

#### Scenario: Harden production licensing after internal testing

- **GIVEN** a Play internal-test build signed through Play App Signing has passed
  genuine attestation and end-to-end report delivery
- **WHEN** production App Check policy is enabled
- **THEN** both `PLAY_RECOGNIZED` and `LICENSED` are required
- **AND** sideloaded copies cannot write to the protected production Firestore
  collection.

### Requirement: United States Report-Hosting Disclosure

The application SHALL disclose the configured international destination before
the user submits report content.

#### Scenario: Review a report outside or inside the United States

- **GIVEN** a user reviews content selected for a report
- **WHEN** the submission disclosure is presented
- **THEN** it states that submitted report content and allowlisted metadata are
  transferred to and hosted in the United States
- **AND** submission still requires the user's explicit action.

### Requirement: Bounded Report Delivery Recovery

The application SHALL recover from transient delivery failures without blocking
or silently retaining reports indefinitely.

#### Scenario: Queue a transient failure

- **GIVEN** the user approved a report
- **AND** delivery fails for a transient network or service reason
- **WHEN** the failure is classified
- **THEN** the exact approved bounded payload is stored in the private local queue
- **AND** retry uses network constraints, bounded backoff, and the same
  idempotency ID
- **AND** the user sees a pending state.

#### Scenario: Handle permanent failure

- **GIVEN** authentication, attestation, payload validation, or policy rejection
  is permanent
- **WHEN** delivery fails
- **THEN** the app shows a non-sensitive failed state
- **AND** does not retry indefinitely.

#### Scenario: Remove an unsent report

- **GIVEN** a report remains pending locally
- **WHEN** the user deletes it or its documented local lifetime expires
- **THEN** its pending payload is removed
- **AND** it is not transmitted later.

#### Scenario: Open the consolidated report center

- **GIVEN** the user is in Chat or Voice Chat
- **WHEN** the user selects the top-bar report action
- **THEN** one report center presents new-report and pending-report tabs
- **AND** its pending tab remains accessible when the queue is empty
- **AND** queued reports are indicated on the top-bar action
- **AND** a permanent failure is visually distinguished from an ordinary retry
- **AND** successful delivery records no report content and shows a temporary
  success indicator when no pending or failed item takes precedence
- **AND** a per-response report action still opens the focused form for that
  selected response without the report-center tabs.

### Requirement: Reporting Does Not Replace Local Core Behavior

The online reporting capability SHALL remain isolated from ArarAI's local core
chat behavior.

#### Scenario: Reporting service unavailable

- **GIVEN** Firebase Auth, App Check, or Firestore is unavailable
- **WHEN** the user uses an installed local model
- **THEN** model loading, local generation, conversation access, and local media
  playback continue independently.

#### Scenario: No report submission

- **WHEN** the user does not explicitly submit a report
- **THEN** reporting components transmit no conversation or media content.

### Requirement: Application-owned model files remain contained

The application SHALL accept model catalog paths only when they are normalized
relative paths below the application-owned `models/` directory and SHALL verify
canonical containment again before any model file read, write, promotion,
migration, or deletion.

#### Scenario: Valid nested model path

- **WHEN** a catalog entry uses a normalized nested path below `models/`
- **THEN** the application resolves and manages that model within the owned directory

#### Scenario: Malformed path attempts to escape

- **WHEN** a catalog path is absolute, contains traversal, is non-normalized, or resolves outside the owned directory
- **THEN** the application rejects it before performing a filesystem side effect

### Requirement: Model downloads own network resources explicitly

The application SHALL deterministically close response resources and disconnect
the underlying model-download connection after success, HTTP failure, I/O
failure, cancellation, and each failed fallback attempt.

#### Scenario: Download succeeds

- **WHEN** a model response is consumed and validated
- **THEN** its stream and connection are released after promotion completes

#### Scenario: Download attempt terminates early

- **WHEN** a response fails, is rejected, or is cancelled
- **THEN** all resources owned by that attempt are released before returning or trying another URL

### Requirement: Configurable Local Transcription Language

The app SHALL persist a global language preference for local Whisper
transcription independently from the application interface language, SHALL use
automatic detection by default, and SHALL apply the resolved choice to both
normal Chat and Voice Chat.

#### Scenario: Detect spoken language automatically

- **GIVEN** the transcription language is `Automatic`
- **WHEN** a new audio turn requires local transcription
- **THEN** the app asks Whisper to detect the spoken language.

#### Scenario: Follow system or interface language

- **GIVEN** the transcription language follows `System` or `Interface`
- **WHEN** a new audio turn requires local transcription
- **THEN** the app resolves the current corresponding locale at transcription time
- **AND** supplies its base language to Whisper.

#### Scenario: Use a fixed language

- **GIVEN** the user selects English or Portuguese
- **WHEN** a new audio turn requires local transcription
- **THEN** the app supplies the selected base language to Whisper.

#### Scenario: Preserve completed transcripts

- **GIVEN** one or more audio messages were already transcribed
- **WHEN** the user changes the transcription language
- **THEN** the new choice applies only to later transcriptions
- **AND** existing transcript text and diagnostics remain unchanged.

### Requirement: Application startup

The application SHALL present its first Compose frame without synchronously repeating successful integrity hashing of unchanged app-owned model artifacts or reconciling persisted Chat media on the UI thread. A cached integrity result SHALL be invalidated when the expected digest, file size, or file modification metadata changes.

#### Scenario: Relaunch with an unchanged verified model

- **WHEN** the application relaunches with a model artifact whose verification metadata still matches
- **THEN** startup SHALL reuse the successful verification
- **AND** SHALL NOT hash the complete artifact before the first frame

### Requirement: Shared native runtime ownership

The application SHALL prevent overlapping native model load transitions in its shared runtime, including when a screen-navigation cancellation occurs while a native load is not cooperatively cancellable.
Voice Chat SHALL initialize its required workload profile directly rather than constructing an intermediate text-only native engine that is immediately replaced.

#### Scenario: Voice Chat is repeatedly entered and left during loading

- **WHEN** the user repeatedly enters and leaves Voice Chat before model preparation completes
- **THEN** stale attempts SHALL NOT mark Voice Chat ready
- **AND** the shared runtime SHALL NOT create overlapping native model instances

### Requirement: Home branding

The home wordmark SHALL be rendered on a black surface in the light theme and a transparent surface in the dark theme so its light lettering remains legible without introducing a background color that conflicts with the application surface.

#### Scenario: Home is shown in either theme

- **WHEN** the user opens Home with the light theme
- **THEN** the wordmark SHALL appear on a black surface
- **WHEN** the user opens Home with the dark theme
- **THEN** the wordmark surface SHALL be transparent and blend into the application background

### Requirement: Durable Voice Sessions Without Transcription

Regular Chat and Voice Chat SHALL persist and distinguish a conversation after
its first audio turn even when local transcription is unavailable, without
requiring a remote service or an additional model invocation solely for titling.

#### Scenario: Complete direct-audio turn without Whisper

- **GIVEN** the selected model accepts audio directly
- **AND** no usable local Whisper model is available
- **WHEN** Voice Chat persists the first captured turn
- **THEN** the session receives a localized timestamp-based Voice Chat title
- **AND** its messages are durably associated with that session.

#### Scenario: Send direct audio from regular Chat without Whisper

- **GIVEN** the selected model accepts audio directly
- **AND** no usable local Whisper model is available
- **WHEN** the first message is recorded and sent from regular Chat
- **THEN** the session receives a localized timestamp-based voice-message title
- **AND** its messages are durably associated with that session.

#### Scenario: Start another session after an untitled voice turn

- **GIVEN** a Voice Chat session was titled by the local fallback
- **WHEN** the user creates another session from normal Chat or idle Voice Chat
- **THEN** the new session has a distinct identity and empty visible history
- **AND** the prior session remains listed with its original messages.

#### Scenario: Prefer a local transcript when available

- **GIVEN** local Whisper transcription is available for the first voice turn
- **WHEN** transcription completes with non-blank text
- **THEN** the session title is derived from that transcript
- **AND** the timestamp fallback does not replace it.

### Requirement: First-Launch Model Download Consent

The app SHALL explain the local model prerequisite once on the first application
launch that has no available local chat model, SHALL require an explicit user
action before beginning the default-model transfer, and SHALL persist that the
prompt was handled.

#### Scenario: Offer model choices on first launch

- **GIVEN** the application has not previously handled the model download prompt
- **AND** no configured chat model is available locally
- **WHEN** Home is first displayed
- **THEN** a dialog explains that a model is required for Chat functionality
- **AND** identifies the configured default model and its approximate download size
- **AND** offers actions to download the default model, open Model Management, or close the dialog.

#### Scenario: Download the default model from the prompt

- **GIVEN** the first-launch model dialog is displayed
- **WHEN** the user chooses to download the default model
- **THEN** the existing download flow starts immediately on the current network
- **AND** the prompt is recorded as handled
- **AND** no additional network-type confirmation is required.

#### Scenario: Open Model Management from the prompt

- **GIVEN** the first-launch model dialog is displayed
- **WHEN** the user chooses to view the model list
- **THEN** the prompt is recorded as handled
- **AND** the app opens Model Management without starting a download.

#### Scenario: Close the prompt without downloading

- **GIVEN** the first-launch model dialog is displayed
- **WHEN** the user closes or dismisses it
- **THEN** the prompt is recorded as handled
- **AND** no model download starts.

#### Scenario: Do not repeat the handled prompt

- **GIVEN** the first-launch model prompt was previously handled
- **AND** no configured chat model is available locally
- **WHEN** the app is launched again
- **THEN** the dialog is not shown again
- **AND** model download guidance remains discoverable from unavailable actions and Model Management.

#### Scenario: Skip the prompt when a model already exists

- **GIVEN** at least one configured chat model is available locally
- **WHEN** the app is launched for the first time
- **THEN** the first-launch model dialog is not shown.

### Requirement: Model-Unavailable Normal Chat

Normal Chat SHALL remain accessible without a local chat model so users can view
and manage conversation history, while preventing all new message submission
until a model becomes available.

#### Scenario: Browse Chat without a model

- **GIVEN** no configured chat model is available locally
- **WHEN** the user opens normal Chat
- **THEN** existing conversation history and session-management actions remain available
- **AND** the composer does not allow a text, audio, image, or combined message to be submitted.

#### Scenario: Interact with the unavailable composer

- **GIVEN** no configured chat model is available locally
- **WHEN** the user taps or otherwise attempts to use the message composer
- **THEN** the app shows brief guidance that a model must be downloaded
- **AND** does not append or submit a message.

#### Scenario: Restore composer availability

- **GIVEN** normal Chat is open without an available model
- **WHEN** a configured chat model becomes locally available and valid
- **THEN** composer availability follows the normal prompt and generation-state rules
- **AND** no application restart is required.

### Requirement: Consent-Based Recoverable Error Reporting

The application SHALL let a user optionally submit a bounded diagnostic report
after an unexpected recoverable application error.

#### Scenario: Offer a report after recoverable failure

- **GIVEN** an application-owned operation fails unexpectedly and the app restores
  a usable state
- **WHEN** the failure reaches the diagnostic error boundary
- **THEN** the app shows a brief localized description
- **AND** offers `Send report` and `Not now`
- **AND** starts no transmission before explicit consent.

#### Scenario: Runtime reports a terminal generation event

- **GIVEN** the inference engine emits an unexpected terminal failure event
- **WHEN** Chat receives the event
- **THEN** Chat shows only a short localized generic failure message
- **AND** does not expose the technical runtime message
- **AND** forwards the typed failure and available cause to the diagnostic error
  boundary.

#### Scenario: Exclude expected and fatal conditions

- **GIVEN** an operation is cancelled, validation fails normally, connectivity is
  unavailable, permission is denied, or the process has a fatal uncaught error
- **WHEN** that condition occurs
- **THEN** the diagnostic report dialog is not required
- **AND** ordinary product recovery or Android process handling remains in effect.

### Requirement: Privacy-Bounded Diagnostic Envelope

Diagnostic error reports SHALL contain only allowlisted bounded technical data.

#### Scenario: Build an error report

- **WHEN** an eligible error is prepared for user review
- **THEN** it may include bounded error category, operation stage, sanitized
  exception summary, app/runtime/model configuration, Android API level, locale,
  context size, reasoning state, enabled tool names, and timestamp
- **AND** excludes prompts, responses, history, reasoning text, raw tool protocol,
  tool results, media, transcripts, paths, credentials, account information, and
  stable device identifiers.

### Requirement: One-Shot Diagnostic Delivery

The application SHALL make at most one non-persistent delivery attempt for each
user-approved diagnostic error report.

#### Scenario: Send an approved report

- **GIVEN** the user selects `Send report`
- **WHEN** the app performs the authenticated and App-Check-protected Firestore
  REST commit
- **THEN** it makes one bounded request with a finite timeout
- **AND** does not enqueue, persist, schedule, or resubmit the envelope
- **AND** shows whether the attempt succeeded or failed.

#### Scenario: Device is offline

- **GIVEN** no network is available
- **WHEN** the user approves submission
- **THEN** the attempt fails visibly
- **AND** the envelope is cleared from memory
- **AND** reconnecting later does not transmit it.

### Requirement: Private Firestore Diagnostic Storage

Accepted diagnostic reports SHALL be validated and stored through owner-bound,
create-only Firestore access.

#### Scenario: Accept an authentic bounded report

- **GIVEN** Firebase Authentication and App Check are valid
- **AND** the payload matches the exact bounded schema
- **WHEN** Firestore Security Rules accept it
- **THEN** Firestore creates one immutable private document
- **AND** uses a server-owned creation timestamp
- **AND** validates the 90-day expiry timestamp.

#### Scenario: Restrict mobile access

- **WHEN** a mobile client attempts to create a diagnostic error report
- **THEN** Security Rules allow only an authenticated owner-bound payload that
  matches the exact bounded schema
- **AND** deny reads, lists, updates, deletes, and overwrites.

### Requirement: Text Chat shows local message creation time

The text Chat SHALL show the persisted creation date and time beside the sender
name for each message, formatted with the device's current locale and local time
zone. The date and time SHALL use the unambiguous `yyyy-MM-dd HH:mm` format,
independent of locale. The presentation SHALL be independent of whether the
message originated in text Chat or Voice Chat.

#### Scenario: Text-originated conversation is displayed

- **WHEN** the user views a persisted text-chat message
- **THEN** its header shows `You` or `ArarAI` together with its local creation
  date and time in `yyyy-MM-dd HH:mm` format

#### Scenario: Voice-originated conversation is displayed in text Chat

- **WHEN** the user opens in text Chat a conversation containing messages
  created through Voice Chat
- **THEN** those messages show their persisted creation date and time using the
  same header presentation

### Requirement: Voice fallback session titles follow the configured app language

When local transcription cannot provide the first-turn title, the application
SHALL create the dated audio-message or Voice Chat fallback title using the
configured application language and the device's local time zone. The selected
language SHALL apply to both the descriptive text and the appended date and time.

#### Scenario: Audio message without local transcription starts text Chat

- **WHEN** an audio message without an available local transcription starts a
  new text-Chat session
- **THEN** the fallback session title is formatted in the configured application
  language

#### Scenario: Direct-audio turn starts Voice Chat

- **WHEN** a direct-audio turn starts a new Voice Chat session without a local
  transcript
- **THEN** the fallback session title is formatted in the configured application
  language

### Requirement: Isolated widget-authoring model session

The application SHALL start the versioned multi-round widget-authoring
protocol only when the selected installed model explicitly declares the
verified `widget_authoring_pipeline_v1` catalog capability. The historical
`propose_widget` marker MUST NOT implicitly grant eligibility for this
protocol.

#### Scenario: Isolate each authoring round

- **WHEN** the application starts a distinct authoring round
- **THEN** each round SHALL use a fresh ephemeral local-model conversation,
  advertise exactly one bounded stage-specific capture tool, accept at most
  one call, and SHALL NOT advertise or execute normal Chat,
  knowledge/calculator, provider, or widget-execution tools. The loaded model
  workload may be reused across rounds, but conversation state MUST NOT be
  reused implicitly.

#### Scenario: Use the closed set of protocol v1 capture tools

- **WHEN** an initial stage or repair round is configured
- **THEN** protocol v1 SHALL use the closed capture tools
  `submit_widget_feasibility`, `submit_widget_schedule`,
  `submit_widget_algorithm`, `submit_widget_call_function`,
  `submit_widget_plan_function`, `submit_widget_render_function`,
  `submit_widget_collection_card`, and `submit_widget_collection_list`; a
  repair SHALL reuse only the failed stage's tool and schema.

#### Scenario: Start authorship with an eligible model

- **GIVEN** the selected installed model is explicitly verified for the current
  `widget_authoring_pipeline_v1` protocol version
- **WHEN** the user starts widget creation or prompt-based editing
- **THEN** the application starts the first isolated authoring round with only
  its bounded non-secret objective and required API/tool-contract context
- **AND** advertises only that round's structured capture tool.

#### Scenario: Keep an unverified model out of widget authoring

- **GIVEN** the checked-in catalog declares `widget_authoring_pipeline_v1` only
  for Gemma 4 E4B
- **WHEN** the user selects Gemma 4 E2B for normal Chat or opens widget creation
- **THEN** Chat remains available but the application does not start or resume
  a widget-authoring workflow with E2B
- **AND** a non-persistent diagnostic probe may still characterize its stage-tool
  transport without granting it production authoring capability.

#### Scenario: Advance to another authoring stage

- **WHEN** one stage returns exactly one artifact that passes application
  validation
- **THEN** the application freezes that artifact and starts a fresh conversation
  for the next stage with only its required immutable inputs
- **AND** does not rely on hidden conversation history or let the next stage
  rewrite the accepted artifact.

#### Scenario: Keep authorship out of normal conversations

- **WHEN** normal Chat or Voice Chat initializes a model conversation
- **THEN** no widget-authoring protocol or stage tool is advertised or accepted
- **AND** existing tool availability and retained-conversation compatibility
  remain unchanged.

#### Scenario: Capture rather than execute an authoring-stage call

- **WHEN** the authoring model calls the current stage tool with bounded
  arguments
- **THEN** the authoring adapter captures those arguments as one untrusted
  intermediate artifact for application validation
- **AND** does not execute JavaScript, invoke an application tool, persist a
  widget, or continue an automatic tool loop inside that generation.

#### Scenario: Run a targeted repair round

- **WHEN** deterministic validation rejects one stage and the attempt retains
  repair/time/generation budget
- **THEN** the application starts one fresh repair conversation scoped to that
  stage, its frozen dependencies, relevant contract, and controlled failure code
- **AND** does not provide secrets, provider output, arbitrary exception text,
  unrelated artifacts, or authority outside the frozen envelope.

#### Scenario: Enforce bounded inference policy

- **WHEN** an authoring or repair round starts
- **THEN** the application applies checked-in context/output reserve,
  temperature, per-round timeout, total deadline, generation-count, and repair
  limits without changing saved Chat preferences
- **AND** refuses to start a round whose bounded input and required output
  reserve cannot fit.

#### Scenario: Cancel widget authorship

- **WHEN** the user cancels or leaves any active authoring or repair stage
- **THEN** model generation, the ephemeral conversation, and accumulated
  in-memory artifacts are released
- **AND** a late stage artifact is discarded without changing normal Chat or
  stored widgets.

### Requirement: Configured model transfers obey their declared size

A configured model download SHALL have a positive expected byte size before
transfer begins. The app SHALL never write more than that size to its partial
artifact, including when resuming, and SHALL discard an oversized partial.
Matching the size SHALL NOT bypass checksum validation or atomic promotion.

#### Scenario: Response exceeds the declared size

- **GIVEN** a configured model declares an expected byte size
- **WHEN** a source sends more than that size, including bytes already present
  in a resumable partial
- **THEN** the transfer stops before writing the excess bytes
- **AND** the oversized candidate is not retained for resume or promoted
- **AND** the download reports a controlled failure or proceeds to a separately
  configured fallback without combining bytes from different sources.

#### Scenario: Existing partial already exceeds the declared size

- **GIVEN** a partial model file is larger than the configured expected size
- **WHEN** a download or retry begins
- **THEN** the app discards that partial before requesting or appending bytes
- **AND** no final model file is changed by that discard.

#### Scenario: Configured size is unavailable

- **GIVEN** a model entry has no positive expected byte size
- **WHEN** the user requests its download
- **THEN** the app refuses transfer before opening a network response
- **AND** reports a controlled configuration failure without altering an
  existing valid model file.

#### Scenario: Valid exact-size download or resume

- **GIVEN** the source delivers exactly the remaining bytes for a configured
  model
- **WHEN** the transfer completes
- **THEN** the app applies the existing byte-size and SHA-256 checks
- **AND** only a validated artifact is atomically promoted.

### Requirement: Active generation retains exclusive native session ownership

The shared local inference runtime SHALL NOT close or replace a native model
session while generation is using it. Load, workload preparation, reload,
recovery, and unload SHALL coordinate with active generation. Cancellation
SHALL release ownership so a waiting transition can complete.

#### Scenario: Unload or reload requested during generation

- **GIVEN** generation is actively using a loaded native session
- **WHEN** another app flow requests unload, reload, or a different workload
- **THEN** that session remains valid until generation ends or is cancelled
- **AND** no replacement session overlaps the active generation.

#### Scenario: Generation is cancelled with a transition waiting

- **GIVEN** a transition waits for an active generation to release the session
- **WHEN** the generation is cancelled
- **THEN** native cancellation and cleanup complete
- **AND** the transition proceeds without retaining an orphaned session or
  waiting indefinitely.

#### Scenario: Recovery begins after a generation

- **GIVEN** the shared runtime has completed or cancelled a generation
- **WHEN** recovery unloads and later reloads the model
- **THEN** its native transitions remain serialized with any subsequent
  generation using that runtime.

### Requirement: Generation streams preserve event integrity

The local inference runtime SHALL deliver generated text, reasoning, tool
state, and terminal events in order. It SHALL report completion only after all
preceding events were delivered. If bounded delivery cannot preserve that
order, it SHALL report a controlled failure rather than successful partial
output. Caller cancellation SHALL NOT be misreported as delivery overflow.

#### Scenario: Consumer is slower than generated output

- **GIVEN** a generation produces more events than the transport can hold at
  once
- **WHEN** a consumer collects slowly
- **THEN** it receives all events in order before completion or receives an
  explicit controlled failure
- **AND** it never receives a successful terminal event for truncated output.

#### Scenario: Native callback cannot enqueue an event

- **GIVEN** a non-suspending model callback cannot deliver an event within the
  bounded queue
- **WHEN** the generation terminates
- **THEN** the app reports a controlled generation failure
- **AND** it does not retain the partial output as a completed conversation or
  advance a widget-authoring stage as successful.

#### Scenario: Caller cancels a stream

- **GIVEN** a caller stops collecting before generation completes
- **WHEN** the runtime cancels model work and closes the stream
- **THEN** it releases the owned session according to the normal cancellation
  policy
- **AND** it does not report an overflow or a successful completion.

### Requirement: Chat-scoped tool management

The Assistant configuration Tools tab SHALL identify its tool controls and model compatibility as applying to Chat/model use, not widget execution. A tool requiring provider setup SHALL expose a configuration action from that tab; provider configuration SHALL remain shared with other eligible consumers without sharing their enablement choice.

#### Scenario: Review a Chat tool

- **WHEN** the user views a tool in Assistant configuration
- **THEN** the screen shows its Chat enablement, model compatibility, and provider setup state separately where applicable
- **AND** it does not claim that a Chat toggle enables or disables widgets.

#### Scenario: Configure a provider from Chat tools

- **WHEN** the user opens a tool's configuration action in Assistant configuration
- **THEN** the application opens that provider's configuration flow in context
- **AND** returning to the Tools tab shows the updated setup status.

### Requirement: Explicit Shared Conversation Memory

The application SHALL persist an ordered, locally editable memory shared by
normal Chat and Voice Chat across sessions. It SHALL allow direct user edits and
offer a model-only memory-write tool, enabled by default for eligible models,
with instructions to call it only in response to an explicit request to
remember. It SHALL cap editable context shared with mode-specific prompts and
remove oldest whole memory entries as needed, without rotating prompts.

#### Scenario: Save a memory with available space

- **GIVEN** an explicit request to remember a bounded fact or preference
- **WHEN** an eligible model calls the memory-write tool or the user adds it in
  the Context screen
- **THEN** the app stores a normalized entry locally
- **AND** later turns of either mode receive it in context
- **AND** the app reports what was saved.

#### Scenario: Rotate oldest entries at the shared limit

- **GIVEN** ordered memory entries and mode-specific prompts
- **WHEN** a new or edited entry would exceed the shared editable-context limit
- **THEN** the app removes oldest complete entries until the result fits
- **AND** reports which entries were removed
- **AND** rejects an entry that cannot fit even when memory is otherwise empty.

#### Scenario: Edit prompts without rotating them

- **WHEN** the user changes a mode-specific prompt in the Context screen
- **THEN** that prompt retains a simple length limit and is never automatically
  rotated
- **AND** any resulting memory eviction is disclosed before the edit is applied
- **AND** the other mode's prompt remains unchanged.

#### Scenario: Inspect and manage memory

- **WHEN** the user opens the Context screen
- **THEN** they can view memory entries and combined usage with the prompts
- **AND** they can add, edit, or remove individual entries
- **AND** they can clear all entries without deleting prompts or conversations.

#### Scenario: Keep memory local and model-only

- **WHEN** the app offers the memory-write tool
- **THEN** it is available only to a selected model with verified tool capability
- **AND** the persisted memory-write switch must be enabled
- **AND** the widget consumer cannot invoke it
- **AND** no memory or prompt content is sent to a remote memory service.

#### Scenario: Disable model memory writes

- **GIVEN** the user disables the memory-write switch on the Tools tab
- **WHEN** an eligible model starts a later Chat or Voice Chat turn
- **THEN** `memory_write` is neither advertised nor executable
- **AND** previously saved memory remains in context
- **AND** the user can still view, edit, and delete memory on the Context tab.

#### Scenario: Explain where memories are managed

- **WHEN** the user reviews the memory-write switch on the Tools tab
- **THEN** it starts enabled unless the user previously disabled it
- **AND** the UI directs the user to the Context tab to view and edit entries.

### Requirement: Visible Chat Context History Boundary

Normal Chat SHALL indicate which older canonical messages are outside the
bounded textual history projected for the next response. The indication SHALL
derive from the same inclusion decision used for generation, not a separate
visual estimate, and SHALL move when that decision changes. It SHALL NOT be
stored as a conversation message or imply that historical media are replayed.

#### Scenario: Show the boundary inside loaded history

- **GIVEN** older excluded turns and the oldest included turn are both loaded in the Chat timeline
- **WHEN** the conversation is shown
- **THEN** one accessible, non-error-styled divider appears between them
- **AND** its label explains that earlier messages are outside the context for the next response
- **AND** all messages remain visible in their original order.

#### Scenario: Boundary precedes the loaded UI page

- **GIVEN** some older turns are outside context but the exact inclusion boundary is above the currently loaded message page
- **WHEN** Chat opens the conversation
- **THEN** a compact indication near the older-history control says that some older messages are outside context
- **AND** Chat does not place a divider at an inaccurate position
- **AND** loading the relevant older page reveals the exact divider.

#### Scenario: Context settings or draft change

- **GIVEN** Chat displays a context boundary for the selected session
- **WHEN** the selected model, effective context, instruction or memory, or draft user request changes
- **THEN** Chat recomputes the boundary for the next response from the authoritative projection
- **AND** increasing available context can move the boundary toward older messages or remove it
- **AND** previously excluded messages remain stored without restoration.

#### Scenario: Freeze the submitted request's boundary while generating

- **GIVEN** a user turn is in flight
- **WHEN** Chat presents its context indication during generation
- **THEN** the indication reflects the history selected for that submitted request
- **AND** after the turn ends it may recalculate for the next response.

### Requirement: HTTPS-only model download redirects

Model downloads SHALL begin from a configured catalog source and SHALL use
HTTPS for the initial request and every subsequent redirect. A single source
attempt SHALL follow no more than ten redirects.

#### Scenario: Resume through an HTTPS redirect

- **WHEN** an HTTPS catalog source redirects a resumed download to another HTTPS URL
- **THEN** the redirected request retains the requested byte range
- **AND** the intermediate connection is released before opening the next one.

#### Scenario: Reject an unsafe redirect

- **WHEN** the redirect is missing a valid HTTPS destination or exceeds the redirect limit
- **THEN** the current source attempt fails without opening the rejected destination
- **AND** configured fallback sources remain eligible under the same policy.

### Requirement: Web evidence deduplication uses returned evidence

The shared web evidence normalizer SHALL reserve source URLs, source slots,
and excerpt deduplication keys only when the corresponding evidence is included
in the response.

#### Scenario: An earlier candidate contributes no evidence

- **WHEN** a provider-ranked candidate has no usable excerpt or cannot fit within the consumer's budget
- **THEN** it does not prevent later candidates from contributing the same URL or excerpt if otherwise eligible
- **AND** only included sources count toward the source limit.

### Requirement: Receive Android shares in Chat
ArarAI SHALL accept Android single-item sharing of plain text, an image or a supported audio file, reuse the existing Chat session selector, and populate the normal composer only after the user chooses an existing session or creates a new one. It SHALL NOT submit a message automatically. Images SHALL use the existing bounded normalization and capability checks. Unreadable or unsupported payloads SHALL NOT enter the composer as attachments.

#### Scenario: Share text with an existing conversation
- **WHEN** the user shares plain text and selects an existing conversation
- **THEN** that conversation opens with the shared text editable in the composer and no new message in its history.

#### Scenario: Share an image with a new conversation
- **WHEN** the user shares a readable image, creates a conversation, and the selected model supports image input
- **THEN** the normalized image appears as a removable attachment without initiating generation.

#### Scenario: Cancel session selection
- **WHEN** the user closes the session selector without choosing a destination
- **THEN** the shared content is not inserted into the composer or history.

#### Scenario: Share audio without starting generation

- **GIVEN** the selected model supports direct or locally transcribed audio
- **WHEN** the user shares a readable mono 16 kHz 16-bit PCM WAV of at most five minutes and ten MiB and selects a destination
- **THEN** the app attaches an app-owned copy to the draft without sending it
- **AND** a same-conversation share preserves typed text and images and replaces only the previous audio draft.

#### Scenario: Reject incompatible shared audio

- **WHEN** the shared audio is unreadable, incompatible, oversized, or cannot be used by the selected model
- **THEN** the app reports the problem without adding an attachment or a message
- **AND** an explicitly requested new conversation remains empty; an existing destination is not changed by a failed import
- **AND** leaving the Chat clears its displayed import error.

#### Scenario: Prepare a shared Ogg Opus voice clip

- **GIVEN** the selected model supports direct or locally transcribed audio
- **WHEN** the user shares a mono or stereo Ogg Opus or Vorbis file of at most ten MiB and chooses a conversation
- **THEN** the app decodes locally and attaches a mono 16 kHz 16-bit PCM WAV of at most five minutes
- **AND** it removes temporary input and partial output on failure
- **AND** it does not submit the draft or change the order of multimodal inputs.

### Requirement: Prepare contextual Chat prompt actions

The Chat composer SHALL offer editable instructions on long-pressing Send for a
submittable draft. Actions SHALL depend on the draft content, not its origin.

#### Scenario: Offer actions for current draft content

- **GIVEN** a draft with text, an audio attachment or image attachments
- **WHEN** the user long-presses Send
- **THEN** the menu offers summarize, explain and translate for each present modality
- **AND** describe is available for images and transcribe for audio.

#### Scenario: Prepare without sending

- **WHEN** the user selects a prompt action
- **THEN** the composer prepends an editable instruction and retains the original text and attachments
- **AND** generation and transcription do not start from the menu.

#### Scenario: Preserve ordinary send

- **WHEN** the user taps Send normally
- **THEN** the app follows the existing submission rules.

#### Scenario: Identify the voice message

- **WHEN** the composer prepares an action for a voice attachment
- **THEN** the instruction refers to what was said in the voice message.

#### Scenario: Specify the answer language in action instructions

- **WHEN** the composer prepares a localized action instruction
- **THEN** summarize, explain and describe request a reply in the language of
  the localized action
- **AND** translate retains its explicit destination language, while transcribe retains the original spoken language.
