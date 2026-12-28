package com.christian.vaulttweaks.mixin;

import com.christian.vaulttweaks.server.MenuPauseManager;
import iskallia.vault.task.GodAltarTask;
import iskallia.vault.task.TimedTask;
import net.minecraftforge.event.TickEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * TimedTask counts server ticks and does not check TickClock.PAUSED.
 * The only in-vault use found is the child timer of GodAltarTask. Freeze that child while its vault is menu-paused.
 * Other TimedTask instances, such as out-of-vault tasks, are left alone.
 */
@Mixin(value = TimedTask.class, remap = false)
public abstract class TimedTaskMixin {
    @Inject(method = "lambda$onAttach$0(Lnet/minecraftforge/event/TickEvent$ServerTickEvent;)V", at = @At("HEAD"), cancellable = true, remap = false)
    private void vaulttweaks$freezeGodAltarTimer(TickEvent.ServerTickEvent event, CallbackInfo ci) {
        if (((TimedTask) (Object) this).getParent() instanceof GodAltarTask altar) {
            java.util.UUID vaultId = ((GodAltarTaskAccessor) altar).vaulttweaks$getVaultUuid();
            if (MenuPauseManager.isVaultIdMenuPaused(vaultId)) {
                ci.cancel();
            }
        }
    }
}
