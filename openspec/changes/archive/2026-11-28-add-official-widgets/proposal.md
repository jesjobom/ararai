## Why

People should be able to use ready-made ArarAI widgets without downloading a
model, including on installations that already have custom widgets.

## What Changes

- Show the bundled Today in History and São Paulo/New York weather widgets at the end of
  the existing list, marked Official and off by default.
- Save an official widget only on first activation, then reuse normal refresh,
  scheduling and persistence. Protect the bundled definition from edits and
  deletion with an hourly schedule.
- Leave manual widgets and accepted revisions intact. Retire the local date
  preview without opting anyone into weather; upgrade existing history widgets
  in place without granting new external access.

## Impact

- Affected specs: managed-widgets
- Affected code: managed widget catalog, SQLite lifecycle and Compose screens
