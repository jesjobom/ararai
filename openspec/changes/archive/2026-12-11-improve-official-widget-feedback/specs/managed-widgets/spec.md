## ADDED Requirements

### Requirement: Actionable feedback for disabled widget tools

The application SHALL distinguish a refresh rejected because a required widget tool is disabled from provider or network failures.

#### Scenario: Refresh requires a disabled tool

- **WHEN** a refresh is rejected because a necessary tool is disabled
- **THEN** the widget list and details tell the user to enable the required tool in Widget tools
- **AND** an existing cached result remains available.

### Requirement: Official weather launcher title

The Android launcher projection of the official weather widget SHALL use its localized widget name as the title without promoting either city reading to a headline.

#### Scenario: Display the official weather result on the Android home screen

- **WHEN** a launcher instance displays an existing or new official two-city weather result
- **THEN** both city readings appear as body text under the title
- **AND** Open-Meteo attribution is preserved.
