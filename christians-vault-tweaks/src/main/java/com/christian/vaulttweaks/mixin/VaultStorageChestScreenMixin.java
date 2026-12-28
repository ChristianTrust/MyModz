package com.christian.vaulttweaks.mixin;

import com.christian.vaulttweaks.storage.client.StorageChestScreenButtons;
import iskallia.vault.client.gui.screen.block.VaultStorageChestScreen;
import iskallia.vault.container.VaultStorageChestContainer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Adds Sort and Insert buttons to the 7 general Vault Storage Chest screens.
 * Registered in the client-only mixin list in christiansvaulttweaks.mixins.json.
 */
@Mixin(value = VaultStorageChestScreen.class, remap = false)
public abstract class VaultStorageChestScreenMixin {
    @Inject(
            method = "<init>(Liskallia/vault/container/VaultStorageChestContainer;Lnet/minecraft/world/entity/player/Inventory;Lnet/minecraft/network/chat/Component;)V",
            at = @At("RETURN"),
            remap = false
    )
    private void vaulttweaks$addGeneralChestButtons(
            VaultStorageChestContainer menu,
            Inventory inventory,
            Component title,
            CallbackInfo ci
    ) {
        StorageChestScreenButtons.addButtons((VaultStorageChestScreen) (Object) this, menu);
    }
}
