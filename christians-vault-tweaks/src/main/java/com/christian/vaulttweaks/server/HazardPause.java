package com.christian.vaulttweaks.server;

import iskallia.vault.core.data.key.ThemeKey;
import iskallia.vault.core.vault.Vault;
import iskallia.vault.core.vault.VaultHazards;
import iskallia.vault.core.vault.VaultRegistry;
import iskallia.vault.core.vault.WorldManager;
import iskallia.vault.core.vault.hazard.Hazard;
import iskallia.vault.core.world.generator.theme.Theme;
import iskallia.vault.core.Version;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

/**
 * Harmonic Lock and Timed Sink hazards keep their timers on the hazard instance.
 * Vault.HAZARDS instances belong to one vault. Theme hazards are registry objects shared by every
 * vault of that theme, and the tick listener is registered once per vault.
 *
 * Freeze a hazard tick only when at least one vault that uses this instance is menu-paused and
 * no vault that uses it is unpaused. If a paused vault shares the instance with a running vault,
 * the tick is left running so the running vault is not frozen.
 */
public final class HazardPause {
    private HazardPause() {
    }

    public static boolean shouldFreeze(Hazard hazard) {
        if (hazard == null) {
            return false;
        }
        boolean pausedOwner = false;
        boolean runningOwner = false;
        for (Vault vault : iskallia.vault.world.data.ServerVaults.getAll()) {
            if (!uses(vault, hazard)) {
                continue;
            }
            if (MenuPauseManager.isVaultMenuPaused(vault)) {
                pausedOwner = true;
            } else {
                runningOwner = true;
            }
            if (pausedOwner && runningOwner) {
                return false;
            }
        }
        return pausedOwner && !runningOwner;
    }

    private static boolean uses(Vault vault, Hazard hazard) {
        VaultHazards hazards = vault.getOptional(Vault.HAZARDS).orElse(null);
        if (hazards != null && containsIdentity(hazards.getHazards(), hazard)) {
            return true;
        }
        WorldManager world = vault.getOptional(Vault.WORLD).orElse(null);
        if (world == null) {
            return false;
        }
        ResourceLocation themeId = world.getOptional(WorldManager.THEME).orElse(null);
        if (themeId == null) {
            return false;
        }
        ThemeKey key = (ThemeKey) VaultRegistry.THEME.getKey(themeId);
        if (key == null) {
            return false;
        }
        Version version = vault.get(Vault.VERSION);
        Theme theme = key.get(version);
        return theme != null && containsIdentity(theme.getHazards(), hazard);
    }

    private static boolean containsIdentity(List<Hazard> list, Hazard hazard) {
        if (list == null) {
            return false;
        }
        for (Hazard candidate : list) {
            if (candidate == hazard) {
                return true;
            }
        }
        return false;
    }
}
