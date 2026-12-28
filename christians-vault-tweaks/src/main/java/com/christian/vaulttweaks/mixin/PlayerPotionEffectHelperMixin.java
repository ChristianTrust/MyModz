package com.christian.vaulttweaks.mixin;

import com.christian.vaulttweaks.server.MenuPauseManager;
import iskallia.vault.util.PlayerPotionEffectHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;
import java.util.UUID;

/** Skips the 80-tick debuff immunity countdown for one player in a menu-paused vault. */
@Mixin(value = PlayerPotionEffectHelper.class, remap = false)
public abstract class PlayerPotionEffectHelperMixin {
    @Inject(method = "lambda$onTick$0(Ljava/util/UUID;Ljava/util/Map;)V", at = @At("HEAD"), cancellable = true, remap = false)
    private static void vaulttweaks$freezeImmunity(UUID playerId, Map<?, ?> immunities, CallbackInfo ci) {
        if (MenuPauseManager.isUuidInMenuPausedVault(playerId)) {
            ci.cancel();
        }
    }
}
