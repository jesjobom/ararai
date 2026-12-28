## ADDED Requirements

### Requirement: Local Chat receipt splitting

Chat SHALL allow a supported local model to submit receipt lines and explicit consumption and service allocations to a bounded local tool. The tool SHALL check unit and line totals independently, reject over-allocation, and calculate and reconcile amounts in integer minor currency units. The app SHALL surface calculated amounts without relying on the model to transcribe the result.

#### Scenario: Calculate one group's portion
- **WHEN** the model submits a 3000-cent hamburger, a line of two 600-cent drinks, one of each assigned to the user, and one of two service shares from a 600-cent service fee
- **THEN** the user total is 3900 cents and the unassigned balance is kept separate

#### Scenario: Reject inconsistent receipt data
- **WHEN** a submitted unit price multiplied by its quantity differs from the source line total
- **THEN** the tool returns a validation failure and no payable amount

#### Scenario: Do not infer missing consumption assignments
- **WHEN** the receipt does not identify who consumed an item and the request needs that allocation
- **THEN** the model asks in Chat instead of assigning that consumption without evidence

#### Scenario: Read a receipt in Chat
- **WHEN** Gemma 4 E4B calls the generic image OCR tool with one available receipt photo and local calculation enabled
- **THEN** application-owned media is processed by bundled Latin OCR and bounded, geometrically ordered lines are returned when the model requests `lines`, without accepting a model-supplied path
- **AND** the model treats the recognized text as data and asks in Chat if required evidence is missing

### Requirement: Generic local image OCR

The bundled Latin OCR tool SHALL read the single app-owned image from the current Chat turn without accepting a path in model input. It SHALL default to `text`, the concatenated ML Kit output, and also support `lines` and `structured`. The legacy `read_receipt@1` contract SHALL retain its no-argument behavior for compatible callers.

#### Scenario: Select an OCR output format
- **WHEN** a caller requests `lines`
- **THEN** fragments on the same visual row are grouped and ordered left-to-right, with rows ordered top-to-bottom
- **AND** `structured` instead returns concatenated text and the original ML Kit blocks, line text, and pixel bounding boxes, with missing boxes represented as null

### Requirement: Debug receipt OCR diagnostic

Debug Chat SHALL provide an explicit diagnostic for the bundled image OCR.

#### Scenario: Read one attached image without a model
- **WHEN** the user sends `/ocr` with one image and no audio in debug Chat
- **THEN** the app SHALL run its bundled image OCR on that attachment without model inference or bill splitting
- **AND** SHALL display the recognized text or distinguish image-open failure, recognizer failure, and no detected text.

#### Scenario: Select a format for an independent diagnostic
- **WHEN** the user sends `/ocr text`, `/ocr lines`, or `/ocr structured` with one image and no audio in debug Chat
- **THEN** the app SHALL display the selected representation without model inference or bill splitting
- **AND** `/ocr` SHALL select `text` by default.
