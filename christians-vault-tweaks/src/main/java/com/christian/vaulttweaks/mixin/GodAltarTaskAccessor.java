package com.christian.vaulttweaks.mixin;

import iskallia.vault.task.GodAltarTask;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.UUID;

@Mixin(value = GodAltarTask.class, remap = false)
public interface GodAltarTaskAccessor {
    @Accessor(value = "vaultUuid", remap = false)
    UUID vaulttweaks$getVaultUuid();
}
