package com.christian.vaultpause;

import com.christian.vaultpause.network.PauseNetwork;
import com.christian.vaultpause.storage.StorageChestConfig;
import com.mojang.logging.LogUtils;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import org.slf4j.Logger;

/**
 * Christian's Vault Tweaks (mod id: vaultpause).
 *
 * <ul>
 *   <li>Pauses an individual vault on a (dedicated) server when every online Runner listener of that vault
 *       has its game menu open.</li>
 *   <li>Adds server-side Sort and Insert (with optional Quark keybind hooks) to the 7 general Vault Storage Chests.</li>
 * </ul>
 * Required on both clients and server.
 */
@Mod(VaultPauseMod.MOD_ID)
public class VaultPauseMod {
    public static final String MOD_ID = "vaultpause";
    public static final Logger LOGGER = LogUtils.getLogger();

    public VaultPauseMod() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, StorageChestConfig.SERVER_SPEC);
        PauseNetwork.register();
    }
}
