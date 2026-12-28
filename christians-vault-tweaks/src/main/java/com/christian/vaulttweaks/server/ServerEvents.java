package com.christian.vaulttweaks.server;

import com.christian.vaulttweaks.VaultTweaksMod;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = VaultTweaksMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class ServerEvents {
    private ServerEvents() {
    }

    /** Start of the server tick, before connections are irrelevant and before any world (incl. vault worlds) ticks. */
    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase == TickEvent.Phase.START) {
            MenuPauseManager.update();
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getPlayer() != null && !event.getPlayer().level.isClientSide) {
            MenuPauseManager.clearPlayer(event.getPlayer().getUUID());
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getPlayer() != null && !event.getPlayer().level.isClientSide) {
            // A freshly joined player has not reported anything: counts as not paused.
            MenuPauseManager.clearPlayer(event.getPlayer().getUUID());
        }
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        MenuPauseManager.reset();
    }
}
