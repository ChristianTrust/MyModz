# Vault Menu Pause

A Forge mod that pauses a vault on a multiplayer server the same way a single-player world pauses when you open the game menu: when **every online runner in a vault has the game menu open**, that vault pauses. When any of those runners closes the menu, the vault resumes.

**Target:** Vault Hunters Third Edition Remastered 4.0.4 (Minecraft 1.18.2, Forge 40.3.11, Java 17).

## What it does

- Pauses a vault only when every online runner of that vault has the game menu open. Other vaults and the rest of the world keep running.
- While a vault is paused, its timer, the vault world, mobs, and runner timers (ability cooldowns, mana, potion effects, downed-player bleed-out, and other vault timers) stop.
- Movement, item use, abilities, and revive attempts from players in a paused vault are ignored until it resumes.
- A vault is not paused while a runner is dead or dying, so deaths are still processed normally.
- A runner who doesn't have this mod installed blocks the pause for their vault.

## Installation

The mod must be installed **on the server and on each player's client**. Put `vaultpause-<version>.jar` in the `mods` folder of the server and of every player's game, next to the Vault Hunters mod.

## Getting releases

Releases are on the [Releases page](https://github.com/ChristianTrust/MyModz/releases), tagged `vaultpause-v<version>`.

- Latest version, stable filename: <https://github.com/ChristianTrust/MyModz/releases/latest/download/vaultpause.jar>
- A specific version: `https://github.com/ChristianTrust/MyModz/releases/download/vaultpause-v<version>/vaultpause-<version>.jar`

When a change is merged into `main`, GitHub Actions builds the mod. If `mod_version` in `gradle.properties` has no release yet, it publishes one with `vaultpause-<version>.jar` and a copy named `vaultpause.jar`. To publish a new version, bump `mod_version` before merging.

## Building from source

Requires JDK 17.

```bash
cd vaultpause
./scripts/download-vault-dep.sh   # fetches the Vault Hunters jar into libs/ (not stored in this repo)
./gradlew build
```

The built jar is `build/libs/vaultpause-<version>.jar`.

The build compiles against the Vault Hunters mod jar (`the_vault-1.18.2-22.0.4-remastered.7307.jar`, CurseForge project 458203, file 10573607). That jar belongs to the Vault Hunters team, so it is not committed here. `scripts/download-vault-dep.sh` downloads it from CurseForge, saves it as `libs/the_vault-1.18.2-22.0.4-remastered-7307.jar`, and checks its sha256.
