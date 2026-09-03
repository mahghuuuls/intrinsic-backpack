# Changelog

Follows the [Keep a Changelog](https://keepachangelog.com/en/1.1.0/) convention.

## [1.0.1] - 2026-08-23

### Fixed

- Crash on launch under Cleanroom. The jar declared a mixin configuration file it did not contain; plain Forge ignored the declaration and Cleanroom did not. No gameplay change.

## [1.0.0] - 2026-08-23

First release.

### Added

- A backpack every player owns as part of themselves. It is not an item and cannot be dropped, stolen or lost.
- Three compartments by default, each unlocked with a Backpack Compartment and upgraded through Common, Uncommon, Rare and Epic: 26, 52, 78 and 91 slots.
- Autopick per compartment, with a filter on each: mark items, choose whitelist or blacklist, and picked-up items go straight in. When every compartment that wants an item is full, it falls back to the normal inventory.
- Four quick-transfer buttons: store everything, store only what the compartment already holds, take everything, take only what you already carry.
- Press B to open the backpack, or use the backpack button placed by Inventory Button Bar. The key can be changed under Controls.
- Crafting recipes for the Backpack Compartment and the three upgrades, switchable off in the config.
- Server configuration for compartment count, starting tiers, keeping contents on death, and a blocked-item list. Nothing stored is ever deleted by a configuration change.
- A read-only `/backpack` command, and a diagnostic mode that logs why each picked-up item went where it did.

### Compatibility

- Requires Inventory Button Bar 1.0.0 or newer.
- Works with Stack Up!.

### Known issues

- An Epic compartment does not fit on a 1080p screen at GUI Scale Auto. Set GUI Scale to Large or smaller.
