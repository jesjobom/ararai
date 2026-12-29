## Why
Avoid offering internet-dependent tools to conversational models while Android has no validated internet.

## What Changes
- Observe the application's default network, without polling or changing user preferences.
- Filter external tools when building Chat and Voice Chat turns. Preserve existing in-flight error handling and widget behavior.
