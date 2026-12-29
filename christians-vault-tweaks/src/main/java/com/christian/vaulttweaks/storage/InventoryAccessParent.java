package com.christian.vaulttweaks.storage;

import iskallia.vault.util.InventoryUtil;

/** Parent container of a nested Vault inventory item, added by InventoryItemAccessMixin. */
public interface InventoryAccessParent {
    InventoryUtil.ItemAccess vaulttweaks$getParent();

    void vaulttweaks$setParent(InventoryUtil.ItemAccess parent);
}
