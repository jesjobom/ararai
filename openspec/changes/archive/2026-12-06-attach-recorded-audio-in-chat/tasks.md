## 1. Implementation

- [x] 1.1 Attach, replay, replace and remove one recording in the Chat composer.
- [x] 1.2 Preserve the instruction across local storage, transcript fallback and LiteRT-LM input assembly.
- [x] 1.3 Update regression tests for draft, ordering and persistence.

## 2. Verification

- [x] 2.1 Run the quality gate and validate the OpenSpec delta. Build, tests and artifact checks pass; global strict OpenSpec reproduces the six baseline failures.
- [x] 2.2 Verify the draft and run real audio-plus-instruction turns on SM-S901E; the models did not reliably translate the sample. See docs/device-validation.md.
