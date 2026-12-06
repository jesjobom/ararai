## MODIFIED Requirements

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
