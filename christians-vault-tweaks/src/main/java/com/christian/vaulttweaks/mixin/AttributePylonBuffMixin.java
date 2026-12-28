package com.christian.vaulttweaks.mixin;

import com.christian.vaulttweaks.server.MenuPauseManager;
import iskallia.vault.core.vault.pylon.AttributePylonBuff;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Freezes this pylon buff's duration counter while its vault is menu-paused. */
@Mixin(value = AttributePylonBuff.class, remap = false)
public abstract class AttributePylonBuffMixin {
    @Inject(method = "onTick(Lnet/minecraft/server/MinecraftServer;)V", at = @At("HEAD"), cancellable = true, remap = false)
    private void vaulttweaks$freezePylon(MinecraftServer server, CallbackInfo ci) {
        if (MenuPauseManager.isVaultIdMenuPaused(((PylonBuffAccessor) this).vaulttweaks$getVaultUuid())) {
            ci.cancel();
        }
    }
}
