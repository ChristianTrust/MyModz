package com.christian.vaulttweaks.mixin;

import iskallia.vault.core.vault.pylon.PylonBuff;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.UUID;

@Mixin(value = PylonBuff.class, remap = false)
public interface PylonBuffAccessor {
    @Accessor(value = "vaultUuid", remap = false)
    UUID vaulttweaks$getVaultUuid();
}
