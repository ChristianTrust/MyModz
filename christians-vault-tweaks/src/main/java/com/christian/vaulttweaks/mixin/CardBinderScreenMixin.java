package com.christian.vaulttweaks.mixin;

import com.christian.vaulttweaks.rename.TermRenamer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Suppresses term renames while the Card Binder draws its search OptionsTextField.
 */
@Mixin(value = iskallia.vault.client.gui.screen.block.cardbinder.CardBinderScreen.class, remap = false)
public abstract class CardBinderScreenMixin {
    @Inject(method = "drawSearch(J)V", at = @At("HEAD"), remap = false)
    private void vaulttweaks$enterCardBinderSearch(long now, CallbackInfo ci) {
        TermRenamer.enterTextInput();
    }

    @Inject(method = "drawSearch(J)V", at = @At("RETURN"), remap = false)
    private void vaulttweaks$exitCardBinderSearch(long now, CallbackInfo ci) {
        TermRenamer.exitTextInput();
    }

}
