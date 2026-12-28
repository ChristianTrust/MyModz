package com.christian.vaulttweaks.client;

import com.christian.vaulttweaks.VaultTweaksMod;
import com.christian.vaulttweaks.network.PauseNetwork;
import com.christian.vaulttweaks.network.ServerboundMenuStatePacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.NetworkDirection;

/**
 * Watches the local screen/overlay and tells the server when the player enters or leaves a pause screen.
 * Uses the same test vanilla uses for single-player pausing: Screen#isPauseScreen / Overlay#isPauseScreen.
 * Inventories, chat, etc. override isPauseScreen() to return false, so they do not count.
 */
@Mod.EventBusSubscriber(modid = VaultTweaksMod.MOD_ID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ClientMenuTracker {
    private static boolean lastReported = false;

    private ClientMenuTracker() {
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        ClientPacketListener connection = mc.getConnection();
        if (connection == null || mc.player == null) {
            lastReported = false;
            return;
        }
        boolean menuOpen = (mc.screen != null && mc.screen.isPauseScreen())
                || (mc.getOverlay() != null && mc.getOverlay().isPauseScreen());
        if (menuOpen != lastReported) {
            lastReported = menuOpen;
            if (connection.getConnection().isConnected()) {
                PauseNetwork.CHANNEL.sendTo(new ServerboundMenuStatePacket(menuOpen),
                        connection.getConnection(), NetworkDirection.PLAY_TO_SERVER);
            }
        }
    }

    @SubscribeEvent
    public static void onLoggingIn(ClientPlayerNetworkEvent.LoggedInEvent event) {
        lastReported = false;
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggedOutEvent event) {
        lastReported = false;
    }
}
