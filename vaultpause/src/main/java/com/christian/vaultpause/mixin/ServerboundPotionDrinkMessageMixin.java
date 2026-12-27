package com.christian.vaultpause.mixin;

import com.christian.vaultpause.server.MenuPauseManager;
import iskallia.vault.network.message.potion.ServerboundPotionDrinkMessage;
import net.minecraftforge.network.NetworkEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ServerboundPotionDrinkMessage.class, remap = false)
public abstract class ServerboundPotionDrinkMessageMixin {
    @Inject(method = "lambda$handle$0", at = @At("HEAD"), cancellable = true, remap = false)
    private static void vaultpause$ignoreInMenuPausedVault(NetworkEvent.Context ctx, CallbackInfo ci) {
        if (MenuPauseManager.isPlayerInMenuPausedVault(ctx.getSender())) {
            ci.cancel();
        }
    }
}
