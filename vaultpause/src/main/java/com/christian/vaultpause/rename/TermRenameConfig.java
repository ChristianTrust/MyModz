package com.christian.vaultpause.rename;

import com.christian.vaultpause.VaultPauseMod;
import iskallia.vault.client.gui.screen.options.OptionsMenuTab;
import iskallia.vault.client.gui.screen.options.entry.OptionBindings;
import iskallia.vault.client.gui.screen.options.entry.OptionsCatalogue;
import iskallia.vault.options.VaultOption;
import iskallia.vault.options.VaultOptionsRegistry;
import net.minecraft.resources.ResourceLocation;

/**
 * Client-only Vault Options toggle for draw-time Vault term renames.
 * Registered during mod construction (before FMLClientSetupEvent loads vault_options.json).
 */
public final class TermRenameConfig {
    private static VaultOption<Boolean> renameOption;

    private TermRenameConfig() {
    }

    public static void register() {
        if (renameOption != null) {
            return;
        }
        renameOption = VaultOptionsRegistry.registerBoolean(
                new ResourceLocation(VaultPauseMod.MOD_ID, "rename_vault_terms"),
                true
        );
        OptionsCatalogue.register(entries -> entries.add(
                OptionBindings.toggle(
                        renameOption,
                        OptionsMenuTab.VAULT,
                        "Text",
                        "Rename Vault Terms",
                        "Show the approved replacement names and lore wording in place of the original Vault terms."
                )
        ));
    }

    public static boolean isEnabled() {
        return renameOption == null || Boolean.TRUE.equals(renameOption.getValue());
    }
}
