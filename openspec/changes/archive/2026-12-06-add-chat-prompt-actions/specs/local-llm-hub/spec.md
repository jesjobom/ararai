## ADDED Requirements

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
