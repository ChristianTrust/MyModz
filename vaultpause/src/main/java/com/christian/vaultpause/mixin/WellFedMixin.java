package com.christian.vaultpause.mixin;

import com.christian.vaultpause.server.MenuPauseManager;
import iskallia.vault.gear.unique.WellFed;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.food.FoodData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Well Fed refills food every 20 server ticks, using the server tick count rather than a per-player counter.
 * Redirect the food lookup so a player in a menu-paused vault is filled into a discarded FoodData.
 */
@Mixin(value = WellFed.class, remap = false)
public abstract class WellFedMixin {
    private static final FoodData vaultpause$discarded = new FoodData();

    @Redirect(method = "feedWellFedParties(Lnet/minecraftforge/event/TickEvent$ServerTickEvent;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerPlayer;m_36324_()Lnet/minecraft/world/food/FoodData;"),
            remap = false)
    private static FoodData vaultpause$skipPausedFood(ServerPlayer player) {
        if (MenuPauseManager.isPlayerInMenuPausedVault(player)) {
            return vaultpause$discarded;
        }
        return player.getFoodData();
    }
}
