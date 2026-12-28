package com.christian.vaulttweaks.mixin;

import com.christian.vaulttweaks.server.MenuPauseManager;
import iskallia.vault.event.PlayerActiveFlags;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;
import java.util.UUID;

/** Skips short combat-flag timeouts for one player in a menu-paused vault. */
@Mixin(value = PlayerActiveFlags.class, remap = false)
public abstract class PlayerActiveFlagsMixin {
    @Inject(method = "lambda$onTick$0(Ljava/util/UUID;Ljava/util/List;)V", at = @At("HEAD"), cancellable = true, remap = false)
    private static void vaulttweaks$freezeFlags(UUID playerId, List<?> flags, CallbackInfo ci) {
        if (MenuPauseManager.isUuidInMenuPausedVault(playerId)) {
            ci.cancel();
        }
    }
}
