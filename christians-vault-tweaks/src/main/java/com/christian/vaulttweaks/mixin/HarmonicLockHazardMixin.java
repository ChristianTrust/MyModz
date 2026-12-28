package com.christian.vaulttweaks.mixin;

import com.christian.vaulttweaks.server.HazardPause;
import iskallia.vault.core.vault.hazard.HarmonicLockHazard;
import net.minecraftforge.event.TickEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Skips Harmonic Lock stack decay when every vault using this hazard instance is menu-paused. */
@Mixin(value = HarmonicLockHazard.class, remap = false)
public abstract class HarmonicLockHazardMixin {
    @Inject(method = "lambda$initServer$4(Lnet/minecraftforge/event/TickEvent$ServerTickEvent;)V", at = @At("HEAD"), cancellable = true, remap = false)
    private void vaulttweaks$freezeDecay(TickEvent.ServerTickEvent event, CallbackInfo ci) {
        if (HazardPause.shouldFreeze((HarmonicLockHazard) (Object) this)) {
            ci.cancel();
        }
    }
}
