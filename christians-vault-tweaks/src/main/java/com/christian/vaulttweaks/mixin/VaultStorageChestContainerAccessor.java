package com.christian.vaulttweaks.mixin;

import iskallia.vault.block.storage.VaultStorageChestInventory;
import iskallia.vault.container.VaultStorageChestContainer;
import net.minecraft.sounds.SoundEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(value = VaultStorageChestContainer.class, remap = false)
public interface VaultStorageChestContainerAccessor {
    @Accessor(value = "storage", remap = false)
    VaultStorageChestInventory vaulttweaks$getStorage();

    @Invoker(value = "playOrganiseSound", remap = false)
    void vaulttweaks$playOrganiseSound(SoundEvent sound);
}
