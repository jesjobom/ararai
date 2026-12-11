# voice-chat Specification

## Purpose
Define the local, stateless, half-duplex Voice Chat experience, including audio
capture, pause detection, incremental TTS playback, reading progress, settings,
lifecycle cleanup, and physical-device validation boundaries.

## Requirements

### Requirement: Voice Chat destination

The app SHALL expose Voice Chat as a dedicated conversation destination that
uses the app's current persisted conversation while retaining its focused
hands-free presentation, and SHALL prevent entry while no local chat model is
available.

#### Scenario: Open Voice Chat

- **GIVEN** the user is on the home screen
- **AND** a configured chat model is available locally
- **WHEN** the user activates any part of the Voice Chat card
- **THEN** Voice Chat resolves the current persisted conversation or creates one
  when none exists
- **AND** the idle screen centers a large action for starting the loop
- **AND** settings are available
- **AND** the current conversation and its session-management controls are
  available
- **AND** prior eligible conversation history is available to the shared
  coordinator without being required in the focused Voice Chat layout.

#### Scenario: Block Voice Chat without a chat model

- **GIVEN** no configured chat model is available locally
- **WHEN** the home screen is displayed
- **THEN** the Voice Chat card uses a disabled gray visual treatment
- **AND** activating the card does not open Voice Chat
- **AND** the app briefly tells the user to download a model.

#### Scenario: Manage conversations from Voice Chat

- **GIVEN** Voice Chat is idle
- **WHEN** the user opens its session controls
- **THEN** the user can create, select, rename, delete, or clear conversations
  through the same interaction used by normal Chat
- **AND** the selected conversation remains shared across both destinations
- **AND** session changes are unavailable while Voice Chat is active or loading.

#### Scenario: Distinguish conversation and utility destinations

- **WHEN** the home screen is displayed
- **THEN** Chat and Voice Chat use the same color scheme when both are available
- **AND** Models, Diagnostics, and Settings use the Model Management color scheme
- **AND** every available destination card is clickable without an internal action button.

#### Scenario: Selected model cannot accept audio

- **GIVEN** the selected model is locally available but does not declare audio
  input support
- **AND** local transcription is available
- **WHEN** Voice Chat is displayed
- **THEN** the start action is available
- **AND** completed audio turns are transcribed before text generation.

#### Scenario: Voice input cannot be routed

- **GIVEN** the selected model does not accept audio
- **AND** local transcription is unavailable
- **WHEN** Voice Chat is displayed
- **THEN** the start action is unavailable
- **AND** the screen explains that direct-audio support or a local transcription
  model is required
- **AND** it provides a path to model management.

#### Scenario: Prepare the selected model before starting

- **GIVEN** the selected model is locally available
- **AND** voice input can be routed through direct audio or local transcription
- **WHEN** Voice Chat is opened
- **THEN** the app prepares the required workload
- **AND** the start action remains disabled until required preparation completes
- **AND** the first captured turn does not perform avoidable model preparation
  while presenting the thinking state.

### Requirement: Central cancellation and lifecycle cleanup

The central stop action and foreground-owner disposal SHALL terminate all active
Voice Chat version 0 work and prevent stale callbacks from restarting it.

#### Scenario: Stop while listening

- **WHEN** the user activates stop during recording
- **THEN** microphone capture stops promptly
- **AND** the draft recording is deleted
- **AND** no generation starts from that recording
- **AND** Voice Chat returns to idle.

#### Scenario: Stop while processing or speaking

- **WHEN** the user activates stop during generation or speech
- **THEN** generation is canceled
- **AND** active and queued speech stops
- **AND** temporary audio is deleted
- **AND** stale callbacks cannot restart recording or playback
- **AND** Voice Chat returns to idle.

#### Scenario: Leave Voice Chat during active work

- **WHEN** the user leaves Voice Chat or its foreground owner is destroyed
- **THEN** recording, generation, language preparation, and speech stop
- **AND** platform audio and TTS resources are released
- **AND** temporary audio and in-memory diagnostic records are cleared.

#### Scenario: Microphone permission is denied

- **WHEN** microphone permission is denied or revoked
- **THEN** capture does not start or continue
- **AND** Voice Chat reports a controlled permission state
- **AND** navigation and settings remain usable.

### Requirement: Offline configurable voice-activity detection

Voice Chat version 0 SHALL detect speech and trailing pauses locally from the
16 kHz mono PCM stream through a replaceable VAD boundary.

#### Scenario: Compare VAD providers

- **WHEN** the user opens experimental diagnostics while the loop is idle
- **THEN** WebRTC VAD and Silero VAD are available as offline experimental
  providers
- **AND** Silero VAD in aggressive mode is the experimental test default
- **AND** the default remains subject to physical comparison before a production
  choice
- **AND** changing provider takes effect only after the next loop start.

#### Scenario: Sustained pause after speech

- **GIVEN** the selected VAD has detected speech
- **WHEN** it reports non-speech continuously for the configured pause duration
- **THEN** the recorder finalizes the current PCM WAV
- **AND** Voice Chat submits it as the current direct-audio turn
- **AND** enters processing.

#### Scenario: Confirm usable speech before submission

- **WHEN** candidate speech does not satisfy the configured confirmation and
  minimum-speech durations
- **THEN** no turn is submitted
- **AND** Voice Chat continues listening.

#### Scenario: Retain bounded audio before confirmed speech

- **WHEN** candidate speech becomes confirmed
- **THEN** the recording contains only the configured bounded pre-roll before
  that candidate and subsequent turn audio
- **AND** unbounded leading silence is not submitted to the model.

#### Scenario: Silence before speech

- **GIVEN** no speech has been detected in the current recording
- **WHEN** silence lasts longer than the configured pause duration
- **THEN** no turn is submitted
- **AND** Voice Chat remains listening.

#### Scenario: Empty or unusable capture

- **WHEN** finalization finds no usable speech audio
- **THEN** the draft is deleted
- **AND** the model is not invoked
- **AND** Voice Chat continues listening.

### Requirement: Experimental Android capture preprocessing

Voice Chat version 0 SHALL allow physical tests to compare supported Android
capture sources and optional native noise suppression without making either a
permanent product dependency.

#### Scenario: Select a capture source

- **WHEN** experimental audio settings are displayed while the loop is idle
- **THEN** the user can select `MIC`, `VOICE_RECOGNITION`, or
  `VOICE_COMMUNICATION`
- **AND** the selected source applies on the next loop start
- **AND** the diagnostics report the effective source.

#### Scenario: Enable available native noise suppression

- **GIVEN** Android reports native noise suppression as available for the active
  audio session
- **WHEN** the experimental noise-suppression option is enabled
- **THEN** the app attaches and enables `NoiseSuppressor` for that recorder
- **AND** reports whether the effect actually became active.

#### Scenario: Noise suppression is unavailable

- **GIVEN** native noise suppression is unavailable or cannot be enabled
- **WHEN** the user starts the loop with the option requested
- **THEN** recording continues without that effect
- **AND** diagnostics report that suppression was not effective
- **AND** the app does not claim that audio was filtered.

#### Scenario: Do not enable deferred effects

- **WHEN** Voice Chat version 0 configures capture
- **THEN** it does not explicitly enable automatic gain control
- **AND** it does not enable acoustic echo cancellation
- **AND** its audio-effect boundary remains extensible for a future full-duplex
  interruption experiment.

### Requirement: Incremental ordered response speech

Voice Chat SHALL convert only streamed final-answer text into ordered speech
segments and begin playback before the full response completes whenever a
segment becomes eligible.

#### Scenario: Follow the currently spoken response text

- **GIVEN** Voice Chat is speaking a generated response
- **WHEN** the native TTS engine reports the source range it is about to speak
- **THEN** the screen highlights the corresponding word or text range
- **AND** a fixed two-line response viewport follows that range
- **AND** an engine that omits precise ranges falls back to highlighting and
  following the active speech segment.

#### Scenario: Inspect the complete response while speech continues

- **GIVEN** the response viewport contains generated text
- **WHEN** the user activates it
- **THEN** a scrollable expanded overlay displays the complete current response
- **AND** the active spoken range remains highlighted and visible
- **AND** opening or closing the overlay does not stop or restart TTS.

#### Scenario: Preserve the final reading position

- **WHEN** speech playback completes
- **THEN** the active highlight is cleared
- **AND** the two-line viewport continues to display the final response lines
- **AND** the response is cleared only when the next voice response begins or
  the Voice Chat foreground owner is disposed.

#### Scenario: Accumulate an eligible segment

- **GIVEN** final-answer text is streaming
- **WHEN** unspoken complete words reach the configured minimum
- **THEN** Voice Chat waits for a sentence-ending punctuation mark or line break
- **AND** short adjacent sentences may be grouped until the minimum is reached
- **AND** normal incremental playback does not split an unfinished sentence at
  an arbitrary word boundary
- **AND** local language preparation and TTS preserve segment order.

#### Scenario: Bound an exceptionally long unfinished sentence

- **GIVEN** streamed text has no natural segment boundary within 500 source
  characters
- **WHEN** retaining more text could exceed that limit
- **THEN** Voice Chat splits at the nearest preceding clause punctuation when
  possible
- **AND** otherwise splits at a preceding word boundary
- **AND** no submitted speech segment exceeds the configured safe limit.

#### Scenario: Keep one language throughout a streamed response

- **GIVEN** the first eligible response segment has been language-identified
- **WHEN** later segments contain names, technical terms, or foreign words
- **THEN** every segment in that response uses the language selected for the
  first segment
- **AND** language identification resets before the next voice turn.

#### Scenario: Flush residual text

- **GIVEN** generation completes with non-blank unspoken text below the word
  minimum
- **WHEN** the stream completes
- **THEN** all residual final-answer text is spoken
- **AND** no words are discarded solely because they are below the minimum.

#### Scenario: Exclude reasoning and formatting controls

- **WHEN** generation emits reasoning or speech-normalizable formatting
- **THEN** reasoning is never queued for speech
- **AND** formatting is normalized for speech.

#### Scenario: Speech preparation or playback fails

- **WHEN** language identification or native TTS cannot prepare or play a segment
- **THEN** active and queued speech stops
- **AND** Voice Chat deletes temporary audio
- **AND** reports a recoverable error
- **AND** does not persist the generated response.

### Requirement: Persistent product settings

Voice Chat SHALL locally persist validated product settings for reasoning,
pause duration, minimum response words, TTS speech rate, VAD mode,
speech-confirmation duration, pre-roll, minimum usable speech duration, capture
source, and requested noise suppression. Its settings dialog SHALL initially
show only reasoning enablement and TTS reading speed, and SHALL place every other
product control behind an advanced disclosure that is collapsed by default.

#### Scenario: Present compact Voice Chat settings

- **WHEN** the user opens Voice Chat settings
- **THEN** the reasoning toggle and TTS reading-speed control are visible
- **AND** reasoning remains gated by the selected model's declared capability
- **AND** an accessible `Advanced` disclosure is visible and collapsed
- **AND** pause duration, minimum response words, VAD provider, VAD sensitivity,
  speech-confirmation duration, pre-roll, minimum usable speech duration,
  capture source, noise suppression, and their supporting experimental text are
  not displayed.

#### Scenario: Expand advanced settings

- **GIVEN** Voice Chat settings are open with `Advanced` collapsed
- **WHEN** the user expands `Advanced`
- **THEN** every existing non-primary Voice Chat control is displayed
- **AND** the pause control is labelled `Pause before answer` and explains that
  it measures trailing silence before submission
- **AND** VAD provider, VAD sensitivity, and capture source use dropdown controls
- **AND** every advanced value retains its current persisted setting.

#### Scenario: Collapse advanced settings

- **GIVEN** the advanced section is expanded
- **WHEN** the user collapses it
- **THEN** the advanced controls are hidden
- **AND** no Voice Chat setting is reset or changed
- **AND** reasoning and reading speed remain visible.

#### Scenario: Reopen Voice Chat settings

- **GIVEN** the user previously expanded the advanced section
- **WHEN** the settings dialog is closed and later opened again
- **THEN** the advanced section starts collapsed
- **AND** all persisted primary and advanced values remain unchanged.

#### Scenario: Configure pause duration

- **WHEN** the user selects 500 through 5,000 milliseconds in 250-millisecond
  increments
- **THEN** the value is persisted locally
- **AND** applies from the next listening cycle
- **AND** defaults to 1,500 milliseconds when no valid value is stored.

#### Scenario: Configure minimum response words

- **WHEN** the user selects 1 through 100 words
- **THEN** the value is persisted locally
- **AND** applies from the next response
- **AND** defaults to 25 words when no valid value is stored.

#### Scenario: Configure TTS speech rate

- **WHEN** the user selects a speech-rate multiplier from 0.5x through 2.0x in
  0.1x increments
- **THEN** the value is persisted locally
- **AND** applies to subsequent Voice Chat speech segments
- **AND** defaults to 1.0x when no valid value is stored.

#### Scenario: Restore invalid settings

- **WHEN** a stored product setting is missing, corrupt, or outside its range
- **THEN** that setting uses its defined default
- **AND** Voice Chat remains usable.

### Requirement: Local ephemeral experiment diagnostics

Voice Chat version 0 SHALL expose bounded local measurements for comparing the
effective audio/VAD pipeline without retaining audio or conversational content.

#### Scenario: Measure an exchange

- **WHEN** a voice exchange starts, completes, fails, or is canceled
- **THEN** diagnostics record bounded timing events for speech/pause detection,
  audio finalization, inference, first generated output, first TTS, and completion
- **AND** record the selected VAD, effective audio source/effects, coarse level
  summaries, and failure category
- **AND** do not record PCM, prompt text, response text, or a stable user ID.

#### Scenario: Keep diagnostics out of the product screen

- **WHEN** Voice Chat is displayed
- **THEN** raw diagnostic counts, timings, and reset controls are not displayed
- **AND** bounded in-memory measurements remain available to automated and
  physical engineering validation.

### Requirement: Temporary local audio ownership

Voice Chat version 0 SHALL keep direct-audio processing local and SHALL delete
temporary recordings after their current exchange no longer needs them.

#### Scenario: Complete, fail, or cancel an exchange

- **WHEN** the current exchange completes, fails, or is canceled
- **THEN** its temporary WAV is deleted idempotently
- **AND** no hosted transcription, speech, inference, database, or media service
  is required.

#### Scenario: Reconcile stale temporary audio

- **GIVEN** abnormal process death left an unreferenced Voice Chat temporary file
- **WHEN** Voice Chat temporary storage is next initialized
- **THEN** stale files are removed without deleting Chat-owned media.

### Requirement: Contextual half-duplex voice loop

Voice Chat SHALL process turns through the shared persisted conversation using
its Voice-Chat-specific effective instruction and the selected model's
effective conversational generation settings, keep microphone capture inactive
during model processing, tool execution, and TTS playback, and recover without
speaking empty output when generation is incomplete.

#### Scenario: Start the voice loop

- **GIVEN** voice input can be routed to the selected locally available model
- **AND** Voice Chat is idle
- **WHEN** the user activates the central control
- **THEN** the app requests microphone permission if needed
- **AND** starts app-owned audio capture after permission is granted
- **AND** presents the listening state
- **AND** changes the central control to a stop action.

#### Scenario: Process one contextual turn

- **GIVEN** a valid audio turn has completed
- **WHEN** Voice Chat submits it through the shared conversation coordinator
- **THEN** the user turn is persisted in the current conversation
- **AND** generation uses the Voice-Chat-specific effective instruction
- **AND** generation uses the selected model's effective context window and
  temperature
- **AND** an audio-capable model may receive direct audio while transcription
  enriches the persisted turn
- **AND** a text-only model receives the completed local transcript
- **AND** compatible native conversation state receives only the new user turn
- **AND** otherwise bounded persisted history initializes generation context
- **AND** a successful assistant response is persisted in the same conversation.

#### Scenario: Title the first voice turn

- **GIVEN** the current conversation still has the default title
- **WHEN** its first audio message receives a completed transcript
- **THEN** the transcript supplies the automatic conversation title
- **AND** asynchronous assistant persistence does not prevent that title update.

#### Scenario: Preserve the spoken language

- **GIVEN** local Whisper transcription is used for a Voice Chat turn
- **WHEN** the user speaks a Whisper-supported language
- **THEN** transcription uses automatic language detection
- **AND** the transcript remains in the detected spoken language rather than
  being forced to Portuguese.

#### Scenario: Research during a voice turn

- **GIVEN** Wikipedia is enabled and registered for the selected model
- **WHEN** the model requests Wikipedia while processing a voice turn
- **THEN** Voice Chat enters a bounded research state without asking for a
  per-turn confirmation or command phrase
- **AND** microphone capture remains inactive
- **AND** intermediate tool protocol and raw results are not spoken
- **AND** the final synthesized response is queued for speech
- **AND** validated sources remain available in the shared conversation.

#### Scenario: Preserve voice reasoning for shared history

- **GIVEN** Voice Chat reasoning is enabled for a capable model
- **WHEN** the model emits reasoning and completes the assistant response
- **THEN** Voice Chat does not render or speak the reasoning
- **AND** persists it with the completed assistant message
- **AND** normal Chat displays it when `Show reasoning` is enabled.

#### Scenario: Recover the voice loop after research failure

- **GIVEN** a voice turn requested Wikipedia
- **WHEN** the request fails, times out, or is cancelled
- **THEN** Voice Chat does not announce that research succeeded
- **AND** does not speak internal diagnostics or protocol content
- **AND** the turn follows its normal controlled completion or cancellation path
- **AND** the loop can return to listening when the exchange finishes.

#### Scenario: Finish reasoning without a speakable answer

- **GIVEN** Voice Chat generation emits reasoning but no usable final answer
- **WHEN** the runtime reaches its terminal completion callback
- **THEN** Voice Chat persists an incomplete assistant message with partial
  reasoning in the shared conversation
- **AND** does not queue reasoning, empty text, protocol output, or an ellipsis
  for TTS
- **AND** presents a brief controlled incomplete-response notice
- **AND** the active loop returns to its next valid state.

#### Scenario: Review an incomplete voice response in normal Chat

- **GIVEN** Voice Chat persisted an incomplete assistant response
- **WHEN** the user opens the same session in normal Chat
- **THEN** normal Chat displays its incomplete status
- **AND** displays partial reasoning when `Show reasoning` is enabled
- **AND** does not duplicate the voice turn.

#### Scenario: Resume listening after one exchange

- **GIVEN** current generation, eligible tool execution, and every queued speech
  segment have completed or the response ended incomplete
- **AND** the loop has not been stopped
- **WHEN** the contextual exchange finishes
- **THEN** non-canonical temporary capture and tool-result resources are deleted
- **AND** canonical conversation media, messages, completion status, and bounded
  source metadata remain persisted
- **AND** a fresh recording starts
- **AND** Voice Chat returns to listening with accumulated conversation context.

#### Scenario: Continue the same conversation in normal Chat

- **GIVEN** Voice Chat committed one or more exchanges
- **WHEN** the user opens normal Chat
- **THEN** those exchanges appear in the current persisted conversation
- **AND** the next normal Chat turn continues the same eligible context
- **AND** a compatible live native session can be reused without resending its
  retained transcript.

#### Scenario: Continue a normal Chat conversation by voice

- **GIVEN** normal Chat committed one or more exchanges
- **WHEN** the user opens Voice Chat and submits a turn
- **THEN** Voice Chat uses the same current persisted conversation
- **AND** does not duplicate or resubmit the latest committed normal Chat turn.

### Requirement: Experimental Web Search in Voice Chat

Voice Chat SHALL use the same enabled, credentialed `web_search` provider chain
and bounded evidence lifecycle as normal Chat while preserving the
uninterrupted half-duplex loop. It SHALL NOT speak credentials, tool protocol,
raw evidence envelopes, or source URLs.

#### Scenario: Search during a voice turn

- **GIVEN** an approved web provider is enabled and compatible
- **WHEN** the model requests web search during Voice Chat
- **THEN** Voice Chat may present or announce a short research state
- **AND** keeps capture inactive while the tool and generation own the turn
- **AND** speaks only the usable final assistant answer.

#### Scenario: Web provider fails during a voice turn

- **WHEN** the preferred provider returns a controlled authentication, quota,
  rate-limit, timeout, network, malformed-response, or cancellation failure
- **THEN** Voice Chat calls the enabled fallback for fallback-eligible failures
- **AND** reports a short safe failure or the model's usable response if the
  provider chain cannot return evidence
- **AND** returns to the listening loop without speaking protocol details.

#### Scenario: Web-assisted voice turn has no final answer

- **GIVEN** web search returned or failed
- **WHEN** generation ends without a speakable final answer
- **THEN** Voice Chat SHALL NOT start empty TTS
- **AND** persists the shared explicit incomplete response
- **AND** reports the incomplete outcome briefly before resuming the loop.

#### Scenario: Provider changes between voice turns

- **GIVEN** a retained Voice Chat conversation is bound to one web provider
- **WHEN** the user disables it, removes its token, or enables Exa while Tavily
  was the only enabled provider
- **THEN** the retained native conversation is invalidated before the next
  voice turn
- **AND** no request uses the previous provider or credential.

### Requirement: Voice Chat settings persist immediately

The Voice Chat settings dialog SHALL persist every supported change immediately.
It SHALL provide a Close action that only dismisses the dialog and a Reset action
that restores and persists all Voice Chat defaults without dismissing the dialog.
Advanced-section visibility SHALL be transient presentation state and SHALL NOT
change product-setting persistence.

#### Scenario: Change a Voice Chat setting

- **WHEN** the user changes a supported primary or advanced Voice Chat setting
- **THEN** the new value is persisted without a separate save action.

#### Scenario: Reset Voice Chat settings

- **WHEN** the user activates Reset
- **THEN** all primary and advanced Voice Chat settings return to their defaults
  and are persisted
- **AND** the settings dialog remains open
- **AND** Reset does not expand or collapse the advanced section.

#### Scenario: Reset Voice Chat settings while advanced is collapsed

- **GIVEN** one or more advanced settings differ from their defaults
- **AND** the advanced section is collapsed
- **WHEN** the user activates Reset
- **THEN** all primary and advanced Voice Chat settings return to their defaults
  and are persisted
- **AND** the settings dialog remains open
- **AND** the advanced section remains collapsed.

#### Scenario: Reset Voice Chat settings while advanced is expanded

- **GIVEN** the advanced section is expanded
- **WHEN** the user activates Reset
- **THEN** all Voice Chat settings return to their defaults and are persisted
- **AND** the settings dialog remains open
- **AND** the advanced section remains expanded with default values displayed.

#### Scenario: Close Voice Chat settings

- **WHEN** the user activates Close
- **THEN** the dialog closes without changing the current settings.

### Requirement: Automated Voice Chat controller characterization

The project SHALL automatically verify the core Voice Chat controller lifecycle
using deterministic local fakes without requiring a microphone, model artifact,
network provider, or text-to-speech engine.

#### Scenario: Prepare an eligible model

- **GIVEN** an available direct-audio model and deterministic local engine
- **WHEN** Voice Chat is entered
- **THEN** automated coverage verifies model loading and audio-workload preparation
- **AND** start remains disabled until preparation completes.

#### Scenario: Complete a direct-audio turn

- **GIVEN** prepared Voice Chat and a deterministic captured turn
- **WHEN** generation emits answer tokens and completes
- **THEN** automated coverage verifies app-owned audio persistence and shared conversation history
- **AND** verifies ordered speech queueing and return to listening.

#### Scenario: Stop or fail an active turn

- **GIVEN** Voice Chat has an active capture or generation
- **WHEN** the user stops the loop or generation fails
- **THEN** automated coverage verifies cancellation, controlled state, and temporary capture cleanup
- **AND** no real platform service is required.

### Requirement: Atomic Voice Chat media ownership

Voice Chat SHALL append an audio user turn to canonical conversation history only
after its recording has been copied successfully from temporary capture storage
into app-owned Chat media storage.

#### Scenario: Persist a captured audio turn

- **GIVEN** Voice Chat has produced a valid temporary recording
- **WHEN** app-owned Chat media storage accepts the copy
- **THEN** the canonical user message references the app-owned copy
- **AND** normal temporary-capture cleanup does not remove persisted audio.

#### Scenario: App-owned media copy fails

- **GIVEN** Voice Chat has produced a valid temporary recording
- **WHEN** app-owned Chat media storage cannot create or copy the destination
- **THEN** Voice Chat enters a controlled error state
- **AND** deletes the temporary capture
- **AND** does not append a user message or media reference for that turn
- **AND** does not submit generation with the temporary path.

### Requirement: Voice Chat Photo Capture

Voice Chat SHALL let the user open an in-app camera during listening without
interrupting microphone capture or VAD. Opening or closing the camera and
completing a manual capture SHALL restart only the trailing-silence window
while preserving prior audio and confirmed speech. A valid pause SHALL
automatically capture the current frame when no manual photo is pending.

#### Scenario: Clear camera state between audio turns

- **WHEN** the current audio turn completes
- **THEN** voice Chat SHALL associate at most one photo with the current
  completed audio turn and SHALL NOT reopen the camera for the next turn.

#### Scenario: Show the Voice Chat camera action

- **GIVEN** voice input can be routed for the selected model
- **AND** the selected model and runtime support image input
- **WHEN** Voice Chat is listening
- **THEN** a camera action is available
- **AND** the action remains usable while audio recording is active.

#### Scenario: Hide the Voice Chat camera action

- **GIVEN** the selected model or runtime cannot accept an image with the routed
  voice turn
- **WHEN** Voice Chat is displayed
- **THEN** the camera action is not available.

#### Scenario: Capture a photo while listening

- **GIVEN** Voice Chat is recording the current turn
- **WHEN** the user opens the in-app camera
- **THEN** microphone capture continues without being stopped or restarted
- **AND** captured audio continues to be retained in the current recording
- **AND** VAD continues processing new audio frames
- **AND** prior confirmed speech and voiced duration are preserved
- **AND** the consecutive-speech and trailing-silence counters restart.

#### Scenario: Automatically capture at the end of speech

- **GIVEN** the in-app camera is open
- **AND** no manual photo is pending or in flight
- **WHEN** VAD completes a valid audio turn after the configured trailing pause
- **THEN** Voice Chat captures the current camera frame automatically
- **AND** closes the camera
- **AND** normalizes and submits the frame with that completed audio turn.

#### Scenario: Capture a manual photo before the end of speech

- **GIVEN** the in-app camera is open during an active audio turn
- **WHEN** the user activates manual capture successfully
- **THEN** that frame becomes the fixed pending photo for the current turn
- **AND** the camera closes
- **AND** prior audio and confirmed speech remain intact
- **AND** the trailing-silence window restarts
- **AND** the user may continue speaking until the next valid pause.

#### Scenario: Manual capture takes precedence

- **GIVEN** manual capture is complete or in flight
- **WHEN** VAD completes the current audio turn
- **THEN** Voice Chat uses the manual capture for that turn
- **AND** does not request or retain a competing automatic frame.

#### Scenario: Submit direct audio and photo together

- **GIVEN** the selected model supports direct audio and image input together
- **AND** Voice Chat has a pending photo
- **WHEN** pause detection completes the current audio turn
- **THEN** the app submits the audio and photo as the same user turn
- **AND** persists both media inputs in the shared conversation.

#### Scenario: Submit transcribed audio and photo together

- **GIVEN** the selected model supports text and image input but not direct audio
- **AND** local transcription is available
- **AND** Voice Chat has a pending photo
- **WHEN** pause detection completes the current audio turn
- **THEN** the app transcribes the audio locally
- **AND** submits the transcript and photo as the same user turn
- **AND** persists the original audio, transcript state, and photo in the shared
  conversation.

#### Scenario: Replace a pending photo

- **GIVEN** Voice Chat already has a pending photo for the current turn
- **WHEN** the user captures another valid photo before that turn is submitted
- **THEN** the newer photo replaces the pending photo
- **AND** the replaced app-owned file is deleted when it has no other reference.

#### Scenario: Remove a pending photo

- **GIVEN** Voice Chat has a pending photo for the current turn
- **WHEN** the user removes it before turn submission
- **THEN** the audio recording continues
- **AND** the photo is excluded from the turn
- **AND** its app-owned file is deleted when it has no other reference.

#### Scenario: Camera permission is denied during listening

- **WHEN** camera permission is denied or revoked while Voice Chat is listening
- **THEN** photo capture does not start or continue
- **AND** microphone capture continues
- **AND** silence detection resumes when the permission flow closes without
  counting the suspended interval
- **AND** Voice Chat reports a controlled camera-permission state without
  stopping the voice loop.

#### Scenario: Capture is cancelled or fails during listening

- **WHEN** the user cancels photo capture or capture cannot produce a valid image
- **THEN** no pending photo is added or replaced
- **AND** microphone capture continues
- **AND** the trailing-silence window restarts without discarding prior audio
- **AND** no partial app-owned image is retained.

#### Scenario: Automatic capture fails after audio completion

- **GIVEN** VAD completed a valid audio turn while the camera was open
- **WHEN** automatic capture fails or exceeds its bounded wait
- **THEN** Voice Chat closes the camera and submits the completed audio without
  an image
- **AND** reports a recoverable camera-specific notice
- **AND** does not lose or repeat the audio turn.

#### Scenario: Do not carry camera state into the next turn

- **WHEN** a Voice Chat turn with visual context is submitted
- **THEN** its pending photo is consumed
- **AND** the camera is closed
- **AND** the next listening turn starts without camera preview or pending image
- **AND** visual context requires a new explicit camera action.

#### Scenario: Stop with a pending photo

- **GIVEN** Voice Chat has a pending photo that has not been submitted
- **WHEN** the user stops the loop or leaves Voice Chat
- **THEN** the pending photo is cleared
- **AND** its app-owned file is deleted when it has no other reference
- **AND** no generation starts from that photo.

#### Scenario: Silence does not consume the pending photo

- **GIVEN** Voice Chat has a pending photo
- **WHEN** silence or unusable speech does not produce a submitted audio turn
- **THEN** the pending photo remains available for the next valid audio turn
- **AND** it is not submitted by itself.
