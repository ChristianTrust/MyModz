package com.christian.vaulttweaks.mixin;

import com.christian.vaulttweaks.server.MenuPauseManager;
import iskallia.vault.core.world.storage.VirtualWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.BooleanSupplier;

/**
 * Skips ticking a menu-paused vault world (entities, mobs, block ticks, players in that world, ability cooldowns).
 * VirtualWorld overrides ServerLevel#tick (SRG m_8793_). Vault worlds are created with ThreadingMode.CONCURRENT
 * (ServerVaults.add), so this can run on the vault thread pool; the check only reads a concurrent set.
 */
@Mixin(value = VirtualWorld.class, remap = false)
public abstract class VirtualWorldMixin {
    @Inject(method = "m_8793_(Ljava/util/function/BooleanSupplier;)V", at = @At("HEAD"), cancellable = true, remap = false)
    private void vaulttweaks$skipMenuPausedWorldTick(BooleanSupplier hasTimeLeft, CallbackInfo ci) {
        if (MenuPauseManager.isWorldMenuPaused((VirtualWorld) (Object) this)) {
            ci.cancel();
        }
    }
}
