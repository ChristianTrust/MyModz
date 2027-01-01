# Christian's Vault Tweaks

A Forge mod (mod ID `christiansvaulttweaks`) adding multiplayer quality-of-life tweaks for Vault Hunters Third Edition Remastered 4.0.4.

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
- **Insert button:** Styled like Gilded/Ornate's Deposit All and placed 2 pixels left and 1 pixel above that button, above the player inventory label. Plain Insert moves items from the player's main inventory (excluding the hotbar) into the chest, topping up existing matching stacks first, then filling empty slots filtered for that item, and only then using unfiltered empty slots. Hold **Shift** for filtered insert (moves only items matching something already in the chest or named by an active slot filter, including empty filtered slots). Filtered insert searches the same places as the Vault stash's **De-loot** button: the main inventory and the contents of supported containers there, plus the contents of supported containers in the hotbar, offhand, and Curios. It does not move items directly from the hotbar, offhand, armor, or Curios slots, and it leaves food reserved by backpack feeding upgrades. Never triggers Flesh chest overflow eating, and stays disabled inside vaults.
- **Optional Quark keybinds:** When Quark is installed, Quark's `sort_container` and `transfer_insert` (including Shift-modified filtered insert, modifiers, and mouse bindings) trigger these server-side actions on general storage chests without letting Quark's own sorter/transfer run. Works cleanly with or without Quark installed.

### Wardrobe Full Curios Support

Expands Vault Hunters' Wardrobe so the stored (right) side shows and accesses the exact same Curios slots as the player (left) side — fixing the 9-slot single-column cutoff that hid Vault Hunters Remastered's Vault Curios slots and the scroll bug that cleared right-side slots.

- **All active visible Curios slots on both sides:** Displays all 16 active visible Curios slots (`charm`, `blue_trinket`, `red_trinket`, `deck`, `head`, `necklace`, `back`, `belt`, `network_grid`, `battery`, `vault_charm`, `vault_magnet`, `vault_pendant`, `vault_pet`, `vault_potion`, `vault_pouch`) in a symmetrical 2-column × 8-row side panel on both the player and stored sides, alongside the existing Armor (4), Offhand (1), and Hotbar (9) slots. Vault's retired `compass` slot is hidden when empty and shown if it still holds a legacy item. If a server config adds more than 18 visible Curios slots, both sides scroll together by repositioning slots without shifting container slot indices.
- **Safe, transactional Curios swap:** Validates every Curios slot before mutating either inventory (checking player slot counts, Curios `isStackValid` / `canEquip` / `canUnequip`, `CurioEquipEvent` / `CurioUnequipEvent`, and Curse of Binding in survival), copies stacks before writing, and leaves out-of-range or invalid slots untouched rather than duplicating or deleting items.
- **Native NBT compatibility & toggle-off safety:** Stores all Curios items in the Wardrobe's existing native `curiosItems` NBT map, so existing Wardrobes load unchanged and removing the mod never loses data. Can be toggled via `enableWardrobeExtraSlots` in server config (default `true`); when disabled, the Wardrobe reverts to vanilla Vault Hunters display/swap while items already stored in extra Curios slots remain saved in NBT and still drop when the Wardrobe is broken.

### Vault Term Renames (Client-Side)

Client-side draw-time text replacement for Vault terminology, toggleable in **Vault Options -> Vault -> Text -> Rename Vault Terms** (enabled by default; takes effect immediately without restarting).

- Replaces whole words only while preserving case, possessives, formatting/colors, and indefinite articles (`a`/`an` directly before a replaced word):
  - `god` / `gods` -> `angel` / `angels`
  - `idol` / `idols` -> `token` / `tokens`
  - `altar` / `altars` -> `nexus` / `nexuses`
- Also applies the approved extra renames (longer phrases win over single words, plurals included):
  - Names: `Necromancy` -> `Bone Magic`, `Necromancer` -> `Bone Mage`, `Necro` -> `Bony`, `Army of the Dead` -> `Bone Brigade`, `Sorcery` -> `Mana Power`, `Sorcerer` -> `Mana Mage`, `Witchery` -> `Magic Flow`, `Witch` -> `Arcanist`, `Shamanic` -> `Rallying`, `Hexmark` -> `Spitemark`, `Book of Shadows` -> `Book of Eventide`, `Grimoire` -> `Folio`, `Covenant of Blood` -> `Blood Bond`, `Phylactery` -> `Locket`, `Crystal Ball` -> `Mana Orb`, `God Altar` -> `Angel Beacon`, `God Altars` -> `Angel Beacons`, `Idona Altar`/`Tenos Altar`/`Velara Altar`/`Wendarr Altar` (and their plurals, possessive forms such as Idona's altars and Tenos' altar, and named God Altar forms such as Idona God Altar) -> the same name followed by `Beacon`/`Beacons`, `Totem` / `Totemic` -> `Plinth` / `Plinthbound`, `Effigy` -> `Replica`, `Shrine` -> `Storehouse`, `Temple` -> `Gallery`, `Divine` -> `Starbright`, `Devil` / `Demon` -> `Horned`, `Devilguise` -> `Horned Guise`, `Demonic` -> `Fiendish`, `Smite` -> `Thunderstrike`, `Archon` -> `Stormform`.
  - `Devotion` -> `Commitment` only for the capitalised modifier name; the lowercase gear lore "Woven with devotion" is left alone.
  - Nazar relics: `Nazar Boncuğu` / `Nazar Boncugu` -> `Glass Eye`; fragments `Şer` -> `Azure Shard`, `Kem Göz` -> `Cobalt Shard`, `Kader` -> `Sapphire Shard`, `Kısmet` -> `Indigo Shard`, `Nazarlık` -> `Cerulean Shard`; "It will protect you from the evil eye" -> "A trinket of blue glass".
  - Lore lines: `The Omniscient` -> `The Perceptive`, "Neither good nor bad, they are;" -> "Each with a charge of their own, they are;", "Creation bends to our will." -> "The ground yields to our charge.", "Cherish this mote of my might." -> "Take this share of strength.", "Harness my wrath to awaken the dormant." -> "Use this force to awaken the dormant.", "choice and predestination" -> "choice and chance", "You become closer to the gods!" -> "You earn the angels' trust!".
  - Multi-word phrases are rewritten before chat, tooltip, quest, expertise, and antique-book text is wrapped, so a phrase split across a line break is still renamed. Text that was already wrapped updates on the next relayout after the toggle changes. Single-word renames still happen at draw time.
- Accepts both straight (') and curly (’) apostrophes in possessives and keeps the original apostrophe. God's Altar and God's Altars become Angel's Beacon and Angel's Beacons; Gods Altars becomes Angels Beacons. Leaves Patchouli $(...) commands and link targets, resource locations, and paths unchanged in every rewrite hook; visible text outside those commands is still renamed.
- Leaves compound words like `Godaxe` and `Godsword` untouched, leaves known Botania phrases (such as `Runic Altar` and Lexica Botania references) untouched, and skips rewriting inside text input fields (chat, signs, anvils, search bars, Vault options inputs) so typing and cursor positioning stay exact.
- **Optional JEI search support:** When JEI (10.2.1.1009) is installed, JEI indexes each ingredient's renamed display name alongside its original display name (using the same word rules and Botania denylist) regardless of the toggle state. Both original and renamed terms (including partial words, such as `nexus` or `altar`) match in JEI search without duplicating results, changing JEI sorting/display, or requiring an index rebuild when toggling. Works cleanly with or without JEI installed.

## Configuration

Server-authoritative config at `<world>/serverconfig/christiansvaulttweaks-server.toml` (automatically synced by Forge to connecting clients so buttons hide when disabled):

```toml
[storage_chests]
    enableGeneralChestSort = true
    enableGeneralChestInsert = true

[wardrobe]
    enableWardrobeExtraSlots = true
```

Client-side option in **Vault Options -> Vault -> Text -> Rename Vault Terms** (saved in Vault Hunters' client options as `christiansvaulttweaks:rename_vault_terms`, default `true`).

## Installation

The mod must be installed **on the server and on each player's client**. Put `christians-vault-tweaks-<version>.jar` in the `mods` folder of the server and of every player's game, next to the Vault Hunters mod.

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

The script is in [`scripts/update-christians-vault-tweaks.sh`](../scripts/update-christians-vault-tweaks.sh).

Start the server again after updating.

## Upgrading from version 1.1.0 or earlier

Version 1.2.0 changes the mod ID to `christiansvaulttweaks` and the network channel to `christiansvaulttweaks:main`. Remove the previous mod jar from the server and every client, and update the server and all clients together. Clients and servers on different sides of this rename cannot communicate.

Existing settings are carried over automatically:

- Before Forge loads the server config, the previous mod's server config in `<world>/serverconfig/` is copied to `<world>/serverconfig/christiansvaulttweaks-server.toml`, unless the new file already exists.
- Before Vault Hunters loads `vault-settings/vaultOptions.json`, the saved Rename Vault Terms value is moved to `christiansvaulttweaks:rename_vault_terms`, unless that key already has a value.

## Building from source

Requires JDK 17.

```bash
cd christians-vault-tweaks
./scripts/download-vault-dep.sh   # fetches the Vault Hunters jar into libs/ (not stored in this repo)
./gradlew build
```

The built jar is `build/libs/christians-vault-tweaks-<version>.jar`.

The build compiles against the Vault Hunters mod jar (`the_vault-1.18.2-22.0.4-remastered.7307.jar`, CurseForge project 458203, file 10573607). That jar belongs to the Vault Hunters team, so it is not committed here. `scripts/download-vault-dep.sh` downloads it from CurseForge, saves it as `libs/the_vault-1.18.2-22.0.4-remastered-7307.jar`, and checks its sha256.
