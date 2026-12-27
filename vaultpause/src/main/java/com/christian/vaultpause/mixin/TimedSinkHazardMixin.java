package com.christian.vaultpause.mixin;

import com.christian.vaultpause.server.HazardPause;
import iskallia.vault.core.vault.hazard.TimedSinkHazard;
import iskallia.vault.core.world.storage.VirtualWorld;
import net.minecraftforge.event.TickEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Skips Timed Sink timers when the captured world is menu-paused, unless this hazard instance is
 * shared with an unpaused vault.
 */
@Mixin(value = TimedSinkHazard.class, remap = false)
public abstract class TimedSinkHazardMixin {
    @Inject(method = "lambda$initServer$2(Liskallia/vault/core/world/storage/VirtualWorld;Lnet/minecraftforge/event/TickEvent$ServerTickEvent;)V", at = @At("HEAD"), cancellable = true, remap = false)
    private void vaultpause$freezeSink(VirtualWorld world, TickEvent.ServerTickEvent event, CallbackInfo ci) {
        if (com.christian.vaultpause.server.MenuPauseManager.isWorldMenuPaused(world)
                && HazardPause.shouldFreeze((TimedSinkHazard) (Object) this)) {
            ci.cancel();
        }
    }
}
