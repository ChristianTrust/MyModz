package com.christian.vaulttweaks.storage;

import net.minecraftforge.common.ForgeConfigSpec;

/**
 * Server-authoritative config for Vault Storage Chest tweaks.
 * Registered as ModConfig.Type.SERVER (stored in <world>/serverconfig/christiansvaulttweaks-server.toml)
 * so Forge automatically syncs it from the server to connecting clients.
 */
public final class StorageChestConfig {
    public static final ForgeConfigSpec SERVER_SPEC;
    public static final ForgeConfigSpec.BooleanValue ENABLE_GENERAL_CHEST_SORT;
    public static final ForgeConfigSpec.BooleanValue ENABLE_GENERAL_CHEST_INSERT;

    static {
        ForgeConfigSpec.Builder builder = new ForgeConfigSpec.Builder();
        builder.comment("Vault Storage Chest tweaks for the 7 general storage chests (Hardened, Wooden, Flesh, Living, Treasure, Enigma, Greed).")
                .push("storage_chests");

        ENABLE_GENERAL_CHEST_SORT = builder
                .comment("Add a Sort button and optional Quark sort_container keybind support to general Vault Storage Chests.")
                .define("enableGeneralChestSort", true);

        ENABLE_GENERAL_CHEST_INSERT = builder
                .comment("Add an Insert button (Shift for matching items only) and optional Quark transfer_insert keybind support to general Vault Storage Chests.")
                .define("enableGeneralChestInsert", true);

        builder.pop();
        SERVER_SPEC = builder.build();
    }

    private StorageChestConfig() {
    }

    public static boolean isGeneralChestSortEnabled() {
        return !SERVER_SPEC.isLoaded() || ENABLE_GENERAL_CHEST_SORT.get();
    }

    public static boolean isGeneralChestInsertEnabled() {
        return !SERVER_SPEC.isLoaded() || ENABLE_GENERAL_CHEST_INSERT.get();
    }
}
