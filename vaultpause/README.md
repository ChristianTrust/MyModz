# Christian's Vault Tweaks

A Forge mod (mod ID `vaultpause`) adding multiplayer quality-of-life tweaks for Vault Hunters Third Edition Remastered 4.0.4.

**Target:** Vault Hunters Third Edition Remastered 4.0.4 (Minecraft 1.18.2, Forge 40.3.11, Java 17).

## Features

### Vault Menu Pause

Pauses a vault on a multiplayer server the same way a single-player world pauses when you open the game menu: when **every online runner in a vault has the game menu open**, that vault pauses. When any of those runners closes the menu, the vault resumes.

- Pauses a vault only when every online runner of that vault has the game menu open. Other vaults and the rest of the world keep running.
- While a vault is paused, its timer, the vault world, mobs, and runner timers (ability cooldowns, mana, potion effects, downed-player bleed-out, and other vault timers) stop.
- Movement, item use, abilities, and revive attempts from players in a paused vault are ignored until it resumes.
- A vault is not paused while a runner is dead or dying, so deaths are still processed normally.
- A runner who doesn't have this mod installed blocks the pause for their vault.

### General Vault Storage Chest Sorting & Insert

Adds server-side **Sort** and **Insert** to the seven general Vault Storage Chests: **Hardened, Wooden, Flesh, Living, Treasure, Enigma, and Greed** (leaving Gilded and Ornate's existing gear/jewel sorting and Deposit All untouched).

- **Sort button:** Styled like the Gilded/Ornate sort button and placed in the top bar without overlapping the Slot Filter button or Enigma's Pipes toggle. Merges matching stacks (same item, NBT, and capabilities, including identical unstackables) up to each chest's oversized slot limit, orders items by item ID, name, and larger stacks first, and verifies exact item conservation before committing. Active slot filters stay in place (filtered slots may be topped up from unfiltered slots without moving or clearing filters).
- **Insert button:** Placed above the player inventory label (same position and style as Gilded/Ornate's Deposit All). Moves items from the player's main inventory (excluding the hotbar) into the chest, topping up existing matching stacks first, then filling empty slots filtered for that item, and only then using unfiltered empty slots. Hold **Shift** for filtered insert (moves only items matching something already in the chest or named by an active slot filter, including empty filtered slots). Never triggers Flesh chest overflow eating, and stays disabled inside vaults.
- **Optional Quark keybinds:** When Quark is installed, Quark's `sort_container` and `transfer_insert` (including Shift-modified filtered insert, modifiers, and mouse bindings) trigger these server-side actions on general storage chests without letting Quark's own sorter/transfer run. Works cleanly with or without Quark installed.

### Vault Term Renames (Client-Side)

Client-side draw-time text replacement for Vault terminology, toggleable in **Vault Options -> Vault -> Text -> Rename Vault Terms** (enabled by default; takes effect immediately without restarting).

- Replaces whole words only while preserving case, possessives, formatting/colors, and indefinite articles (`a`/`an` directly before a replaced word):
  - `god` / `gods` -> `angel` / `angels`
  - `idol` / `idols` -> `token` / `tokens`
  - `altar` / `altars` -> `nexus` / `nexuses`
- Also applies the approved extra renames (longer phrases win over single words, plurals included):
  - Names: `Necromancy` -> `Bone Magic`, `Necromancer` -> `Bone Mage`, `Necro` -> `Bony`, `Army of the Dead` -> `Bone Brigade`, `Sorcery` -> `Mana Power`, `Sorcerer` -> `Mana Mage`, `Witchery` -> `Magic Flow`, `Witch` -> `Arcanist`, `Shamanic` -> `Rallying`, `Hexmark` -> `Spitemark`, `Book of Shadows` -> `Book of Eventide`, `Grimoire` -> `Spellbook`, `Covenant of Blood` -> `Blood Bond`, `Phylactery` -> `Locket`, `Crystal Ball` -> `Mana Orb`, `Totem` / `Totemic` -> `Plinth` / `Plinthbound`, `Effigy` -> `Replica`, `Shrine` -> `Storehouse`, `Temple` -> `Gallery`, `Divine` -> `Starbright`, `Devil` / `Demon` -> `Horned`, `Devilguise` -> `Horned Guise`, `Demonic` -> `Fiendish`, `Smite` -> `Thunderstrike`, `Archon` -> `Stormform`.
  - `Devotion` -> `Commitment` only for the capitalised modifier name; the lowercase gear lore "Woven with devotion" is left alone.
  - Nazar relics: `Nazar Boncuğu` / `Nazar Boncugu` -> `Glass Eye`; fragments `Şer` -> `Azure Shard`, `Kem Göz` -> `Cobalt Shard`, `Kader` -> `Sapphire Shard`, `Kısmet` -> `Indigo Shard`, `Nazarlık` -> `Cerulean Shard`; "It will protect you from the evil eye" -> "A trinket of blue glass".
  - Lore lines: `The Omniscient` -> `The Perceptive`, "Neither good nor bad, they are;" -> "Each with a charge of their own, they are;", "Creation bends to our will." -> "The ground yields to our charge.", "Cherish this mote of my might." -> "Take this share of strength.", "Harness my wrath to awaken the dormant." -> "Use this force to awaken the dormant.", "choice and predestination" -> "choice and chance", "You become closer to the gods!" -> "You earn the angels' trust!".
  - Multi-word phrases are rewritten before chat, tooltip, quest, expertise, and antique-book text is wrapped, so a phrase split across a line break is still renamed. Text that was already wrapped updates on the next relayout after the toggle changes. Single-word renames still happen at draw time.
- Leaves compound words like `Godaxe` and `Godsword` untouched, leaves known Botania phrases (such as `Runic Altar` and Lexica Botania references) untouched, and skips rewriting inside text input fields (chat, signs, anvils, search bars, Vault options inputs) so typing and cursor positioning stay exact.
- **Optional JEI search support:** When JEI (10.2.1.1009) is installed, JEI indexes each ingredient's renamed display name alongside its original display name (using the same word rules and Botania denylist) regardless of the toggle state. Both original and renamed terms (including partial words, such as `nexus` or `altar`) match in JEI search without duplicating results, changing JEI sorting/display, or requiring an index rebuild when toggling. Works cleanly with or without JEI installed.

## Configuration

Server-authoritative config at `<world>/serverconfig/vaultpause-server.toml` (automatically synced by Forge to connecting clients so buttons hide when disabled):

```toml
[storage_chests]
    enableGeneralChestSort = true
    enableGeneralChestInsert = true
```

Client-side option in **Vault Options -> Vault -> Text -> Rename Vault Terms** (saved in Vault Hunters' client options as `vaultpause:rename_vault_terms`, default `true`).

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
