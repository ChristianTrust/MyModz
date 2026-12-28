package com.christian.vaulttweaks.server;

import com.christian.vaulttweaks.VaultTweaksMod;
import iskallia.vault.core.vault.Vault;
import iskallia.vault.core.vault.objective.DeathObjective;
import iskallia.vault.core.vault.objective.Objectives;
import iskallia.vault.core.vault.player.Listeners;
import iskallia.vault.core.vault.player.Runner;
import iskallia.vault.core.vault.time.TickClock;
import iskallia.vault.core.world.storage.VirtualWorld;
import iskallia.vault.world.data.ServerVaults;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.server.ServerLifecycleHooks;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Server-side menu-pause state.
 *
 * <ul>
 *   <li>playerMenuOpen: UUID -> true if that player's client last reported a pause screen. Absent = not paused
 *       (covers clients without the mod).</li>
 *   <li>menuPausedVaults: vault id -> record of vaults currently menu-paused, with what we did to TickClock.PAUSED.</li>
 *   <li>menuPausedWorlds: dimension ids of menu-paused vault worlds. Read from the concurrent vault tick pool,
 *       hence a concurrent set holding immutable keys.</li>
 * </ul>
 *
 * All mutation happens on the server thread (packet handlers via enqueueWork, Forge server events).
 */
public final class MenuPauseManager {
    private static final Map<UUID, Boolean> PLAYER_MENU_OPEN = new ConcurrentHashMap<>();
    private static final Map<UUID, PauseRecord> MENU_PAUSED_VAULTS = new HashMap<>();
    private static final Set<ResourceLocation> MENU_PAUSED_WORLDS = ConcurrentHashMap.newKeySet();

    private MenuPauseManager() {
    }

    private static final class PauseRecord {
        final ResourceLocation worldId;
        /** True if the clock did NOT have PAUSED before the menu pause, i.e. we added it for the HUD. */
        final boolean addedClockPause;

        PauseRecord(ResourceLocation worldId, boolean addedClockPause) {
            this.worldId = worldId;
            this.addedClockPause = addedClockPause;
        }
    }

    public static void setPlayerMenuOpen(UUID player, boolean open) {
        if (open) {
            PLAYER_MENU_OPEN.put(player, Boolean.TRUE);
        } else {
            PLAYER_MENU_OPEN.remove(player);
        }
        update();
    }

    public static void clearPlayer(UUID player) {
        PLAYER_MENU_OPEN.remove(player);
        update();
    }

    public static boolean isPlayerMenuOpen(UUID player) {
        return Boolean.TRUE.equals(PLAYER_MENU_OPEN.get(player));
    }

    /** Called from the VirtualWorld.tick mixin, possibly on a concurrent pool thread. Read-only. */
    public static boolean isWorldMenuPaused(VirtualWorld world) {
        if (MENU_PAUSED_WORLDS.isEmpty()) {
            return false;
        }
        return MENU_PAUSED_WORLDS.contains(world.dimension().location());
    }

    /**
     * True if the given player is currently inside a menu-paused vault world.
     * Players outside that vault (overworld, other dimensions, other unpaused vaults) return false.
     */
    public static boolean isPlayerInMenuPausedVault(ServerPlayer player) {
        if (player == null || MENU_PAUSED_WORLDS.isEmpty()) {
            return false;
        }
        return player.level instanceof VirtualWorld vw && isWorldMenuPaused(vw);
    }

    /** True if the vault with this id is currently menu-paused. */
    public static boolean isVaultIdMenuPaused(UUID id) {
        return id != null && !MENU_PAUSED_VAULTS.isEmpty() && MENU_PAUSED_VAULTS.containsKey(id);
    }

    /** True if the online player with this UUID is inside a menu-paused vault. Offline players return false. */
    public static boolean isUuidInMenuPausedVault(UUID id) {
        if (id == null || MENU_PAUSED_WORLDS.isEmpty()) {
            return false;
        }
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) {
            return false;
        }
        return isPlayerInMenuPausedVault(server.getPlayerList().getPlayer(id));
    }

    /** Called from the Vault.tickServer mixin on the server thread. */
    public static boolean isVaultMenuPaused(Vault vault) {
        if (MENU_PAUSED_VAULTS.isEmpty()) {
            return false;
        }
        UUID id = vault.get(Vault.ID);
        return id != null && MENU_PAUSED_VAULTS.containsKey(id);
    }

    /** Re-evaluates every vault. Server thread only. */
    public static void update() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null || !server.isSameThread()) {
            return;
        }
        Set<UUID> seen = new HashSet<>();
        for (Vault vault : ServerVaults.getAll()) {
            UUID id = vault.get(Vault.ID);
            if (id == null) {
                continue;
            }
            seen.add(id);
            boolean shouldPause = !vault.has(Vault.FINISHED) && allOnlineRunnersInMenu(vault) && !deathHandlingPending(vault);
            boolean isPaused = MENU_PAUSED_VAULTS.containsKey(id);
            if (shouldPause && !isPaused) {
                beginMenuPause(vault, id);
            } else if (!shouldPause && isPaused) {
                endMenuPause(vault, id);
            }
        }
        // Forget vaults that no longer exist.
        Iterator<Map.Entry<UUID, PauseRecord>> it = MENU_PAUSED_VAULTS.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, PauseRecord> e = it.next();
            if (!seen.contains(e.getKey())) {
                MENU_PAUSED_WORLDS.remove(e.getValue().worldId);
                it.remove();
            }
        }
    }

    /**
     * True if the vault has at least one online Runner listener and every online Runner listener has reported
     * the pause menu. Spectators are not listeners, so they neither count nor block.
     */
    private static boolean allOnlineRunnersInMenu(Vault vault) {
        Listeners listeners = vault.getOptional(Vault.LISTENERS).orElse(null);
        if (listeners == null) {
            return false;
        }
        int online = 0;
        for (Runner runner : listeners.getAll(Runner.class)) {
            if (!runner.isOnline()) {
                continue;
            }
            online++;
            if (!isPlayerMenuOpen(runner.getId())) {
                return false;
            }
        }
        return online > 0;
    }

    /**
     * True while Vault.tickServer still has death handling to do for this vault:
     * <ul>
     *   <li>an online Runner listener's player is dead or dying. DeathObjective.tickListener (run from
     *       Vault.tickServer via Objectives.tickServer) marks the runner FAILED, removes the listener, clears the
     *       inventory, and, if KILL_ALL_STACK > 0, sets KILL_ALL; or</li>
     *   <li>a DeathObjective (including nested child objectives) has KILL_ALL set, so DeathObjective.tickListener
     *       still has to kill the remaining runners with DMG_VAULT_TIMER.</li>
     * </ul>
     * A dead runner stays on the player list (online) and its death screen can be reported as a pause screen, so
     * without this check the vault would be menu-paused and the death would never be processed.
     */
    private static boolean deathHandlingPending(Vault vault) {
        Listeners listeners = vault.getOptional(Vault.LISTENERS).orElse(null);
        if (listeners != null) {
            for (Runner runner : listeners.getAll(Runner.class)) {
                ServerPlayer player = runner.getPlayer().orElse(null);
                if (player != null && player.isDeadOrDying()) {
                    return true;
                }
            }
        }
        Objectives objectives = vault.getOptional(Vault.OBJECTIVES).orElse(null);
        if (objectives != null) {
            for (DeathObjective death : objectives.getAll(DeathObjective.class)) {
                if (death.has(DeathObjective.KILL_ALL)) {
                    return true;
                }
            }
        }
        return false;
    }

    private static void beginMenuPause(Vault vault, UUID id) {
        ResourceLocation worldId = ServerVaults.getWorldId(vault);
        TickClock clock = vault.getOptional(Vault.CLOCK).orElse(null);
        boolean added = false;
        if (clock != null && !clock.has(TickClock.PAUSED)) {
            clock.set(TickClock.PAUSED);
            added = true;
        }
        MENU_PAUSED_VAULTS.put(id, new PauseRecord(worldId, added));
        MENU_PAUSED_WORLDS.add(worldId);
        if (added) {
            // Vault.tickServer is now skipped, so push the paused clock state to clients immediately
            // using Vault's own syncClients() + diff-tree reset, without advancing the clock.
            ((VaultSyncAccess) (Object) vault).vaulttweaks$syncAndReset();
        }
        VaultTweaksMod.LOGGER.debug("Menu-pausing vault {} ({})", id, worldId);
    }

    private static void endMenuPause(Vault vault, UUID id) {
        PauseRecord record = MENU_PAUSED_VAULTS.remove(id);
        if (record == null) {
            return;
        }
        MENU_PAUSED_WORLDS.remove(record.worldId);
        if (record.addedClockPause) {
            TickClock clock = vault.getOptional(Vault.CLOCK).orElse(null);
            Listeners listeners = vault.getOptional(Vault.LISTENERS).orElse(null);
            // Only undo the PAUSED flag we added ourselves, and only if some runner is still online. If nobody is
            // online any more, the vault's own logout / empty-vault logic owns PAUSED and it must stay.
            if (clock != null && listeners != null && listeners.countOnlineRunners() > 0) {
                clock.remove(TickClock.PAUSED);
            }
        }
        VaultTweaksMod.LOGGER.debug("Menu-resuming vault {} ({})", id, record.worldId);
    }

    public static void reset() {
        PLAYER_MENU_OPEN.clear();
        MENU_PAUSED_VAULTS.clear();
        MENU_PAUSED_WORLDS.clear();
    }
}
