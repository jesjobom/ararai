## ADDED Requirements

### Requirement: Offline conversational tool availability
Chat and Voice Chat SHALL omit internet-dependent tools from the model's tool list and instructions when Android has not validated internet access on the application's default network at turn start. This SHALL NOT change the saved tool preferences or widget tool eligibility.

#### Scenario: Start a turn without validated internet
- **WHEN** a conversational turn starts without a validated default network
- **THEN** the model receives only otherwise eligible local tools
- **AND** a retained model conversation with a different tool list is not reused.

#### Scenario: Network returns or is available in airplane mode
- **WHEN** Android validates internet access on the default network
- **THEN** subsequent turns offer otherwise eligible online tools regardless of airplane mode.

#### Scenario: Network changes during a turn
- **WHEN** the network changes after a turn starts
- **THEN** that turn keeps its tool list and uses existing execution error handling
- **AND** the next turn uses the updated network state.
