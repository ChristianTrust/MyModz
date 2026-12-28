package com.christian.vaulttweaks.mixin;

import com.christian.vaulttweaks.server.MenuPauseManager;
import iskallia.vault.network.message.ServerboundReviveAttemptMessage;
import net.minecraftforge.network.NetworkEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Ignores revive-attempt messages from a player inside a menu-paused vault. Runs inside enqueueWork. */
@Mixin(value = ServerboundReviveAttemptMessage.class, remap = false)
public abstract class ServerboundReviveAttemptMessageMixin {
    @Inject(method = "lambda$handle$0", at = @At("HEAD"), cancellable = true, remap = false)
    private static void vaulttweaks$ignoreReviveWhilePaused(NetworkEvent.Context ctx, ServerboundReviveAttemptMessage message, CallbackInfo ci) {
        if (MenuPauseManager.isPlayerInMenuPausedVault(ctx.getSender())) {
            ci.cancel();
        }
    }
}
