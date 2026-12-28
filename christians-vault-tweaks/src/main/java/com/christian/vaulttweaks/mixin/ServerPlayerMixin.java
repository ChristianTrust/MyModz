package com.christian.vaulttweaks.mixin;

import com.christian.vaulttweaks.server.MenuPauseManager;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Cancels ServerPlayer#doTick (SRG m_9240_) while the player is inside a menu-paused vault.
 *
 * ServerGamePacketListenerImpl#tick invokes ServerPlayer#doTick from the network connection tick rather
 * than VirtualWorld#tick. doTick calls Player#tick, which fires Forge's PlayerTickEvent (driving Vault's
 * PlayerAbilitiesData cooldowns, PlayerEvents mana regeneration, talents/expertises/hazards) as well as
 * LivingEntity#tickEffects (potion durations), Player#cooldowns (item cooldowns), and FoodData#tick.
 * Players outside a menu-paused vault are unaffected.
 */
@Mixin(value = ServerPlayer.class, remap = false)
public abstract class ServerPlayerMixin {
    @Inject(method = "m_9240_()V", at = @At("HEAD"), cancellable = true, remap = false)
    private void vaulttweaks$skipDoTickInMenuPausedVault(CallbackInfo ci) {
        if (MenuPauseManager.isPlayerInMenuPausedVault((ServerPlayer) (Object) this)) {
            ci.cancel();
        }
    }
}
