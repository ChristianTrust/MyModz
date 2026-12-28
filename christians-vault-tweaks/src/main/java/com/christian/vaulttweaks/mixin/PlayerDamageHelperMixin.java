package com.christian.vaulttweaks.mixin;

import com.christian.vaulttweaks.server.MenuPauseManager;
import iskallia.vault.util.damage.PlayerDamageHelper;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;
import java.util.UUID;

/** Skips timed damage-multiplier countdown for one player in a menu-paused vault. */
@Mixin(value = PlayerDamageHelper.class, remap = false)
public abstract class PlayerDamageHelperMixin {
    @Inject(method = "lambda$onServerTick$4(Lnet/minecraft/server/MinecraftServer;Ljava/util/UUID;Ljava/util/Map;)V", at = @At("HEAD"), cancellable = true, remap = false)
    private static void vaulttweaks$freezeMultipliers(MinecraftServer server, UUID playerId, Map<?, ?> multipliers, CallbackInfo ci) {
        if (MenuPauseManager.isUuidInMenuPausedVault(playerId)) {
            ci.cancel();
        }
    }
}
