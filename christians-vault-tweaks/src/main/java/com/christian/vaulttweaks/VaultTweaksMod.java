package com.christian.vaulttweaks;

import com.christian.vaulttweaks.network.PauseNetwork;
import com.christian.vaulttweaks.rename.TermRenameConfig;
import com.christian.vaulttweaks.storage.StorageChestConfig;
import com.mojang.logging.LogUtils;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import org.slf4j.Logger;

/**
 * Christian's Vault Tweaks (mod id: christiansvaulttweaks).
 *
 * <ul>
 *   <li>Pauses an individual vault on a (dedicated) server when every online Runner listener of that vault
 *       has its game menu open.</li>
 *   <li>Adds server-side Sort and Insert (with optional Quark keybind hooks) to the 7 general Vault Storage Chests.</li>
 *   <li>Expands the Vault Wardrobe to display all active visible Curios slots on both sides with validated transactional swapping.</li>
 *   <li>Client-side draw-time Vault term renames (toggleable in Vault Options) with optional JEI search aliases.</li>
 * </ul>
 * Required on both clients and server.
 */
@Mod(VaultTweaksMod.MOD_ID)
public class VaultTweaksMod {
    public static final String MOD_ID = "christiansvaulttweaks";
    public static final Logger LOGGER = LogUtils.getLogger();

    public VaultTweaksMod() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, StorageChestConfig.SERVER_SPEC);
        PauseNetwork.register();
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> TermRenameConfig::register);
    }
}
