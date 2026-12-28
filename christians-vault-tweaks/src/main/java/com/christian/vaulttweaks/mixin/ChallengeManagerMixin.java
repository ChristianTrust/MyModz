package com.christian.vaulttweaks.mixin;

import com.christian.vaulttweaks.server.MenuPauseManager;
import iskallia.vault.core.vault.challenge.base.ChallengeManager;
import iskallia.vault.core.world.storage.VirtualWorld;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.event.TickEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The registered SERVER_TICK lambda calls the virtual onTick, including subclass overrides.
 * Skip that call when the challenge world is a menu-paused vault.
 */
@Mixin(value = ChallengeManager.class, remap = false)
public abstract class ChallengeManagerMixin {
    @Inject(method = "lambda$registerEvents$5(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraftforge/event/TickEvent$ServerTickEvent;)V", at = @At("HEAD"), cancellable = true, remap = false)
    private void vaulttweaks$freezeChallenge(ServerLevel world, TickEvent.ServerTickEvent event, CallbackInfo ci) {
        if (world instanceof VirtualWorld vw && MenuPauseManager.isWorldMenuPaused(vw)) {
            ci.cancel();
        }
    }
}
