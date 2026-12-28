package com.christian.vaulttweaks.mixin;

import com.christian.vaulttweaks.server.MenuPauseManager;
import iskallia.vault.network.message.ServerboundAirJumpMessage;
import net.minecraftforge.network.NetworkEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = ServerboundAirJumpMessage.class, remap = false)
public abstract class ServerboundAirJumpMessageMixin {
    @Inject(method = "lambda$handle$0", at = @At("HEAD"), cancellable = true, remap = false)
    private static void vaulttweaks$ignoreInMenuPausedVault(NetworkEvent.Context ctx, CallbackInfo ci) {
        if (MenuPauseManager.isPlayerInMenuPausedVault(ctx.getSender())) {
            ci.cancel();
        }
    }
}
