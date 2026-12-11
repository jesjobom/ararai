## Why

A fresh installation shows a generic refresh failure when a widget tool is off. On the Android home screen the official weather widget also gives the first city more visual emphasis than the second.

## What Changes

- Distinguish a tool disabled in widget settings from other execution failures and show how to resolve it.
- Use the localized official weather name as the launcher title and show both city readings as body text, including existing cached results.

## Capabilities

### Modified Capabilities

- `managed-widgets`: actionable refresh feedback and official weather launcher layout.

## Impact

Widget execution diagnostics, management screens and launcher projection. No change to permissions, schedules, widget revisions or stored presentations.
