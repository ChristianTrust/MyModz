# MyModz

Custom Minecraft mods by Christian Martin.

| Folder | Mod | Target |
|---|---|---|
| [`christians-vault-tweaks/`](christians-vault-tweaks/) | Christian's Vault Tweaks | Vault Hunters Third Edition Remastered 4.0.4 (Minecraft 1.18.2, Forge 40.3.11) |

Each mod lives in its own folder and is built with Java 17.

## Releases

Built jars are published as [GitHub Releases](https://github.com/ChristianTrust/MyModz/releases). Christian's Vault Tweaks releases are tagged `christians-vault-tweaks-v<version>`. Each release contains only `christians-vault-tweaks-<version>.jar`.

## Getting releases

Releases are on the [Releases page](https://github.com/ChristianTrust/MyModz/releases), tagged `christians-vault-tweaks-v<version>`. Each release publishes only the versioned jar, `christians-vault-tweaks-<version>.jar`.

- Latest release: <https://github.com/ChristianTrust/MyModz/releases/latest>
- Latest release metadata: <https://api.github.com/repos/ChristianTrust/MyModz/releases/latest>
- A specific version: `https://github.com/ChristianTrust/MyModz/releases/download/christians-vault-tweaks-v<version>/christians-vault-tweaks-<version>.jar`

When a change is merged into `main`, GitHub Actions builds the mod. If `mod_version` in `gradle.properties` has no release yet, it publishes one with only `christians-vault-tweaks-<version>.jar`. To publish a new version, bump `mod_version` before merging.

### Updating a server with the download script

Stop the server and run `update-christians-vault-tweaks.sh`. The script queries `https://api.github.com/repos/ChristianTrust/MyModz/releases/latest` and reads the `name` and `browser_download_url` of the `christians-vault-tweaks-*.jar` asset. It uses `curl`, `grep`, and `sed`, with `python3` as a fallback for parsing, so it does not need `jq`.

- If that exact jar is already in `$HOME/minecraft-server/mods/`, the script does nothing and exits successfully.
- Otherwise, it downloads the jar to a temporary file and moves it into `$HOME/minecraft-server/mods/`. Only after that succeeds does it delete the other `christians-vault-tweaks-*.jar` files and the unversioned jar from releases published under the mod's previous name.
- If the release lookup or the download fails, the script exits with an error and leaves the existing jars untouched.

The script is in [`scripts/update-christians-vault-tweaks.sh`](scripts/update-christians-vault-tweaks.sh).

Start the server again after updating.

## Upgrading from version 1.1.0 or earlier

Version 1.2.0 changes the mod ID to `christiansvaulttweaks` and the network channel to `christiansvaulttweaks:main`. Remove the previous mod jar from the server and every client, and update the server and all clients together. Clients and servers on different sides of this rename cannot communicate.

Existing settings are carried over automatically:

- Before Forge loads the server config, the previous mod's server config in `<world>/serverconfig/` is copied to `<world>/serverconfig/christiansvaulttweaks-server.toml`, unless the new file already exists.
- Before Vault Hunters loads `vault-settings/vaultOptions.json`, the saved Rename Vault Terms value is moved to `christiansvaulttweaks:rename_vault_terms`, unless that key already has a value.
