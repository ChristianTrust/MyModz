package com.christian.vaulttweaks.mixin;

import com.christian.vaulttweaks.server.MenuPauseManager;
import iskallia.vault.world.data.DownedPlayerManager;
import net.minecraftforge.event.TickEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * Freezes bleed-out and revive progress for downed players whose vault is menu-paused.
 *
 * DownedPlayerManager.onServerTick runs on every SERVER_TICK END, outside Vault.tickServer.
 * At HEAD, downed entries whose vault id is menu-paused are moved out of the private map, so the
 * per-player loop, expiry, revive completion, and handleAllPlayersDown do not touch them.
 * They are put back at RETURN. Other vaults stay in the map and keep ticking.
 * The handler itself is not cancelled.
 */
@Mixin(value = DownedPlayerManager.class, remap = false)
public abstract class DownedPlayerManagerMixin {
    @Shadow
    private static Map<UUID, DownedPlayerManager.DownedPlayerState> downedPlayers;

    private static final Map<UUID, DownedPlayerManager.DownedPlayerState> vaulttweaks$held = new HashMap<>();

    @Inject(method = "onServerTick(Lnet/minecraftforge/event/TickEvent$ServerTickEvent;)V", at = @At("HEAD"), remap = false)
    private static void vaulttweaks$holdPausedDowned(TickEvent.ServerTickEvent event, CallbackInfo ci) {
        if (event.phase != TickEvent.Phase.END || downedPlayers.isEmpty()) {
            return;
        }
        Iterator<Map.Entry<UUID, DownedPlayerManager.DownedPlayerState>> it = downedPlayers.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, DownedPlayerManager.DownedPlayerState> entry = it.next();
            DownedPlayerManager.DownedPlayerState state = entry.getValue();
            if (state != null && MenuPauseManager.isVaultIdMenuPaused(state.vaultId)) {
                vaulttweaks$held.put(entry.getKey(), state);
                it.remove();
            }
        }
    }

    @Inject(method = "onServerTick(Lnet/minecraftforge/event/TickEvent$ServerTickEvent;)V", at = @At("RETURN"), remap = false)
    private static void vaulttweaks$restorePausedDowned(TickEvent.ServerTickEvent event, CallbackInfo ci) {
        if (vaulttweaks$held.isEmpty()) {
            return;
        }
        downedPlayers.putAll(vaulttweaks$held);
        vaulttweaks$held.clear();
    }
}
