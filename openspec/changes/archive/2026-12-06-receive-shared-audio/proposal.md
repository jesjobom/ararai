## Why

Audio clips received from other Android apps should use the same draft and
explicit send flow as recorded audio.

## What Changes

- Receive one shared audio stream and reuse the session picker.
- Copy and validate bounded PCM WAV input in app-owned storage.
- Decode mono or stereo Ogg Opus and Vorbis clips locally to the same WAV format.
- Keep other codecs and predefined actions outside this change.

## Capabilities

### Modified Capabilities

- `local-llm-hub`: receive Android shares in Chat.
