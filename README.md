# Intrinsic Backpack

Extra storage that is part of the player instead of an item, split into upgradeable compartments with their own pickup filters.

Minecraft 1.12.2, Forge. Player-facing description: [MOD-PAGE.md](MOD-PAGE.md). Release notes: [CHANGELOG.md](CHANGELOG.md).

## Identity

- Mod ID: `intrinsicbackpack`
- Required on both the client and the server. Every decision is made server side; the client only renders and asks.
- Requires [Inventory Button Bar](https://www.curseforge.com/minecraft/mc-mods/inventory-button-bar) 1.0.0 or newer. This mod places no inventory-screen button of its own; it registers one with that mod.
- Opens with B by default, or the backpack button. The key is changeable under Controls.

## Configuration

`config/intrinsicbackpack.cfg`, generated on first run. Every key is commented in the file.

- `compartment_count` (1 to 5, default 3). Lowering it hides compartments without deleting their contents; raising it brings them back.
- `starting_tiers`. One entry per compartment: `none`, `common`, `uncommon`, `rare` or `epic`. Applies only to compartments that do not exist yet, so it never alters an existing player's backpack.
- `keep_contents_on_death` (default true). Tiers survive death regardless.
- `blocked_items`. Registry names, or a whole namespace with `modid:*`. Blocking stops insertion only; an item already stored can still be taken out.
- `enable_recipes` (default true). When false the items stay registered but nothing crafts them; takes effect on restart.
- `diagnostic_mode` (default false). Logs why each picked-up item went where it did. For investigating a player report; switch it off afterwards.

The `/backpack` command reports a player's compartments, tiers and filter state. It never changes anything, and an operator may query another player.

## For pack authors

- Contents are retained through every configuration change. This mod never deletes a stored item on its own.
- Stack-size mods are fine: storage is a standard Forge item handler, and Stack Up! has been used with it.
- There is no config GUI. Changing a value means editing the file and restarting.

## Development

Built with [RetroFuturaGradle](https://github.com/GTNewHorizons/RetroFuturaGradle) via the supplied wrapper. Development uses a modern JDK; the mod targets Java 8 bytecode. Inventory Button Bar is fetched from CurseMaven by the build; nothing needs to be placed by hand.

## License

MIT. See [LICENSE](LICENSE). Third-party notices are in [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md).
