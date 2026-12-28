# Chat receipt splitting

## Why
Gemma can read the right numbers yet present a wrong total, or confuse a unit price with a line total.

## What Changes
- Add bundled Latin image OCR with selectable text, lines, and structured output in Chat and its independent Debug diagnostic.
- Provide a local, model-callable tool for exact itemized receipt splitting.
- Present calculated amounts directly in Chat without a separate workflow.

## Impact
Chat, registered local tools, LiteRT-LM E4B capability and device validation.
