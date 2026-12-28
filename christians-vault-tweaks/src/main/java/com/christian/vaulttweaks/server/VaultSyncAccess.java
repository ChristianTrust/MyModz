package com.christian.vaulttweaks.server;

/**
 * Bridge implemented by VaultMixin so MenuPauseManager can trigger Vault's own client sync
 * and diff-tree reset when starting a menu pause, without advancing the clock or vault tick.
 */
public interface VaultSyncAccess {
    void vaulttweaks$syncAndReset();
}
