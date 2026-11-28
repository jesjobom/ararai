## ADDED Requirements

### Requirement: Bundled official widgets

The existing managed widget list SHALL show bundled widgets after manually
created widgets, marked Official. Each bundled widget SHALL have a stable
reserved ID and work without a model download or inference. The catalog SHALL
include Today in History and São Paulo/New York weather, refreshed hourly
when enabled.

#### Scenario: Fresh installation or existing installation sees the catalog

- **WHEN** a user opens the widget list before activating a bundled widget
- **THEN** the official item is displayed disabled without writing its
  definition to the database, queuing work, or creating a launcher instance
- **AND** the list describes the result, details disclose data use, and
  execution honors existing widget tool settings
- **AND** any existing manual widget keeps its identity, ordering, state,
  schedule, cached output, history, and launcher bindings, even if its name matches

#### Scenario: Activate, disable and reactivate an official widget

- **WHEN** the user first enables an official widget
- **THEN** a single active instance and revision are persisted and the normal
  scheduler reconciles the chosen schedule
- **AND** disabling it cancels future work, keeps its state and settings, and
  re-enabling it reuses the same instance and revision

#### Scenario: Inspect an official widget

- **WHEN** the user opens the widget details
- **THEN** the original program can be inspected but cannot be edited, replaced,
  or deleted through management or authoring
- **AND** when enabled both official widgets use a fixed hourly schedule

#### Scenario: Upgrade an installation with activated official widgets

- **WHEN** an app update adds or changes catalog content
- **THEN** new entries start off, the local date widget is retired without deleting
  its data, and existing history widgets keep their ID and enablement with a
  corrected revision; no additional external tool is granted

#### Scenario: Refresh a historical event

- **WHEN** the widget refreshes for the device calendar day
- **THEN** it randomly selects an available event, avoiding the previously
  displayed title and year when another is available, and shows the original
  Wikipedia title with the year, summary, and link from the same item

#### Scenario: Refresh the weather comparison

- **WHEN** the widget refreshes
- **THEN** one result shows two city rows with current temperature and the
  next-hour rain probability for each city, using each city's local forecast
- **AND** missing readings are labelled unavailable without hiding the other city

## MODIFIED Requirements

### Requirement: Dedicated in-app widget management

Home SHALL expose the managed-widget list with creation, status, detail and
a widget-tools action. Users SHALL be able to inspect, enable, disable and
refresh enabled widgets, and to edit, duplicate and delete manually created
widgets. Managed widgets SHALL render inside ArarAI; users MAY also place a
bounded snapshot of an existing widget on the Android launcher.

#### Scenario: Open Widgets from Home

- **WHEN** the user opens Widgets from Home
- **THEN** the application shows the managed-widget list with its creation action and a top-right icon for widget tools.

#### Scenario: Open an empty manager

- **WHEN** the user opens Widgets before creating any widget
- **THEN** the application shows the official widgets and an action to start prompt-based creation.

#### Scenario: Inspect a managed widget

- **WHEN** the user opens an existing widget
- **THEN** the application shows its current presentation or empty state, enabled/schedule status, last execution status and time, declared tools and capabilities, active revision, and available management actions.

#### Scenario: Open from an Android launcher instance

- **WHEN** the user taps a launcher instance bound to an existing managed widget
- **THEN** the application opens that widget's detail directly.

#### Scenario: Open widget tools from the list

- **WHEN** the user activates the top-right tools icon on the Widgets list
- **THEN** the application opens widget tool management
- **AND** Back returns to the Widgets list.

#### Scenario: Observe and cancel multi-round authorship

- **WHEN** a user starts prompt-based creation or editing
- **THEN** the screen identifies the active feasibility, tool-selection,
  algorithm, call-generation N/M, orchestration, presentation, validation,
  repair, or draft-ready stage as it changes
- **AND** exposes cancellation while clearly marking all intermediate work as
  unsaved and non-executable.
