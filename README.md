# Intrinsic Backpack

Extra storage that is part of the player instead of an item, split into upgradeable compartments with their own pickup filters.

Minecraft 1.12.2, Forge. Required on both the client and the server.

## Dependencies

**Inventory Button Bar is required.** This mod places no button on the inventory screen itself; it registers one with that mod, which arranges every mod's inventory buttons together.

Install it on both the client and the server. It does nothing on a server beyond satisfying the dependency. Version 1.0.0 or newer: [Inventory Button Bar on CurseForge](https://www.curseforge.com/minecraft/mc-mods/inventory-button-bar).

## Development

Built with [RetroFuturaGradle](https://github.com/GTNewHorizons/RetroFuturaGradle) via the supplied wrapper. Development uses a modern JDK; the mod targets Java 8 bytecode.

```bash
./gradlew build
```

Run configurations `runClient` and `runServer` are provided by the build.

## License

MIT. See [LICENSE](LICENSE). Third-party notices are in [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md).
