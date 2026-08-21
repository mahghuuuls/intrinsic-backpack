# Intrinsic Backpack

Extra storage that is part of the player instead of an item, split into upgradeable compartments with their own pickup filters.

Minecraft 1.12.2, Forge. Required on both the client and the server.

## Dependencies

**Inventory Button Bar is required.** This mod places no button on the inventory screen itself; it registers one with that mod, which arranges every mod's inventory buttons together.

That mod is not published yet, so **this mod cannot be installed by anyone else at the moment**, and there is an unresolved problem with the arrangement: Inventory Button Bar is currently `clientSideOnly`, which Forge discards on a dedicated server before dependencies are resolved, so a server cannot satisfy the requirement even with the jar present. Resolution is waiting on that project.

## Development

Built with [RetroFuturaGradle](https://github.com/GTNewHorizons/RetroFuturaGradle) via the supplied wrapper. Development uses a modern JDK; the mod targets Java 8 bytecode.

The build needs `libs/inventorybuttonbar-1.0.0-dev.jar`, which is not in this repository and has no repository to come from yet. Build it from the Inventory Button Bar checkout and copy its `build/libs/*-dev.jar` here; the build stops with that instruction if the file is missing. The same jar goes in `run/mods/` for the development client.

```bash
./gradlew build
```

Run configurations `runClient` and `runServer` are provided by the build.

## License

MIT. See [LICENSE](LICENSE). Third-party notices are in [THIRD-PARTY-NOTICES.md](THIRD-PARTY-NOTICES.md).
