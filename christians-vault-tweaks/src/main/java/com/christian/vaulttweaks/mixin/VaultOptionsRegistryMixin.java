package com.christian.vaulttweaks.mixin;

import com.christian.vaulttweaks.LegacySettingsMigration;
import iskallia.vault.options.VaultOptionsRegistry;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Migrates the saved rename toggle before Vault reads vault-settings/vaultOptions.json. */
@Mixin(value = VaultOptionsRegistry.class, remap = false)
public abstract class VaultOptionsRegistryMixin {
    @Inject(method = "loadOptions()V", at = @At("HEAD"), remap = false)
    private static void vaulttweaks$migrateClientOptions(CallbackInfo ci) {
        LegacySettingsMigration.migrateClientOptions();
    }
}
