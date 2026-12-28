package com.christian.vaulttweaks.storage;

import iskallia.vault.block.storage.VaultStorageChestKind;

import java.util.EnumSet;
import java.util.Set;

/**
 * Identifies the 7 general Vault Storage Chest kinds handled by our sort/insert tweaks.
 * Leaves GILDED and ORNATE (which have their own gear/jewel sorting and Deposit All) untouched.
 */
public final class StorageChestHelper {
    private static final Set<VaultStorageChestKind> GENERAL_KINDS = EnumSet.of(
            VaultStorageChestKind.HARDENED,
            VaultStorageChestKind.WOODEN,
            VaultStorageChestKind.FLESH,
            VaultStorageChestKind.LIVING,
            VaultStorageChestKind.TREASURE,
            VaultStorageChestKind.ENIGMA,
            VaultStorageChestKind.GREED
    );

    private StorageChestHelper() {
    }

    public static boolean isGeneralStorageChest(VaultStorageChestKind kind) {
        return kind != null && GENERAL_KINDS.contains(kind);
    }
}
