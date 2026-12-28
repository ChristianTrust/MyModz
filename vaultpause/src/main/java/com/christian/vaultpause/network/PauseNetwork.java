package com.christian.vaultpause.network;

import com.christian.vaultpause.VaultPauseMod;
import com.christian.vaultpause.storage.ServerboundStorageChestActionPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public final class PauseNetwork {
    private static final String PROTOCOL = "1";

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(VaultPauseMod.MOD_ID, "main"),
            () -> PROTOCOL,
            // A client without this mod cannot report its menu state; it simply counts as "not paused".
            NetworkRegistry.acceptMissingOr(PROTOCOL),
            NetworkRegistry.acceptMissingOr(PROTOCOL));

    private PauseNetwork() {
    }

    public static void register() {
        CHANNEL.registerMessage(0, ServerboundMenuStatePacket.class,
                ServerboundMenuStatePacket::encode,
                ServerboundMenuStatePacket::decode,
                ServerboundMenuStatePacket::handle);
        CHANNEL.registerMessage(1, ServerboundStorageChestActionPacket.class,
                ServerboundStorageChestActionPacket::encode,
                ServerboundStorageChestActionPacket::decode,
                ServerboundStorageChestActionPacket::handle);
    }
}
