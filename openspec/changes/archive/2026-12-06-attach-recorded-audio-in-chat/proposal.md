## Why

Recorded audio currently replaces the text draft and can be sent from its
recording dialog. This prevents explicit tasks about the recording and makes
audio behave differently from images.

## What Changes

- Attach one locally recorded clip without sending or removing typed text or images.
- Send and retain audio, image attachments and the typed instruction in one turn.
- Preserve direct audio, local transcription fallback, and existing audio history.
- Do not change Voice Chat, Android sharing, or add predefined actions.

## Capabilities

### Modified Capabilities

- `local-llm-hub`: Chat recording, draft, structured requests and local history.

## Impact

Chat composer, audio history, request projection and the LiteRT-LM adapter.
