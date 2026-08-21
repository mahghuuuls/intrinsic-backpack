# Changelog

Follows the [Keep a Changelog](https://keepachangelog.com/en/1.1.0/) convention.

## [Unreleased]

### Added

- Four quick-transfer buttons on the items view: send everything, send only what the compartment already holds, take everything, take only what you already carry.

### Changed

- The inventory-screen button is now placed by Inventory Button Bar, which is a required dependency. This mod no longer draws a button of its own, so where it sits is arranged in that mod alongside every other mod's buttons.
- Configuration comments trimmed to what a server owner cannot infer.

### Known issues

- A dedicated server cannot start. Inventory Button Bar is `clientSideOnly`, so Forge discards it on a server before dependencies are resolved, and the requirement can never be satisfied there. Waiting on that project.
