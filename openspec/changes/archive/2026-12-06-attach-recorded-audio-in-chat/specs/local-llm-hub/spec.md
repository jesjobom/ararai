## MODIFIED Requirements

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
