package com.christian.vaulttweaks.mixin;

import com.christian.vaulttweaks.server.MenuPauseManager;
import com.christian.vaulttweaks.server.VaultSyncAccess;
import iskallia.vault.core.vault.Vault;
import iskallia.vault.core.world.storage.VirtualWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Skips a menu-paused vault's Vault.tickServer (world manager, objectives, clock, modifiers, listeners,
 * companion egg hunt, sound, hazards, spawner registry). Runs on the server thread at ServerTick END.
 * Also exposes Vault's client sync + diff-tree reset so beginMenuPause can push TickClock.PAUSED to
 * clients immediately without advancing the clock.
 */
@Mixin(value = Vault.class, remap = false)
public abstract class VaultMixin implements VaultSyncAccess {
    @Shadow
    private Vault.SyncResult syncClients() {
        throw new AssertionError();
    }

    @Shadow
    private void resetClockDiffTree() {
        throw new AssertionError();
    }

    @Shadow
    public abstract Vault resetDiffTree();

    @Inject(method = "tickServer", at = @At("HEAD"), cancellable = true, remap = false)
    private void vaulttweaks$skipMenuPausedVaultTick(VirtualWorld world, CallbackInfo ci) {
        if (MenuPauseManager.isVaultMenuPaused((Vault) (Object) this)) {
            ci.cancel();
        }
    }

    @Override
    public void vaulttweaks$syncAndReset() {
        Vault.SyncResult syncResult = this.syncClients();
        if (syncResult.resetFullDiffTree()) {
            this.resetDiffTree();
        } else if (syncResult.resetClockDiffTree()) {
            this.resetClockDiffTree();
        }
    }
}
