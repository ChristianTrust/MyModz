package com.christian.vaultpause;

import com.christian.vaultpause.network.PauseNetwork;
import com.mojang.logging.LogUtils;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;

/**
 * Vault Menu Pause.
 *
 * Pauses an individual vault on a (dedicated) server when every online Runner listener of that vault
 * has its game menu open. Required on both the clients and the server.
 */
@Mod(VaultPauseMod.MOD_ID)
public class VaultPauseMod {
    public static final String MOD_ID = "vaultpause";
    public static final Logger LOGGER = LogUtils.getLogger();

    public VaultPauseMod() {
        PauseNetwork.register();
    }
}
