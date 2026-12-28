package com.christian.vaulttweaks.mixin;

import com.christian.vaulttweaks.rename.TermRenamer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Suppresses term renames while the Etching Application Table draws its search OptionsTextField.
 */
@Mixin(value = iskallia.vault.client.gui.screen.block.EtchingApplicationTableScreen.class, remap = false)
public abstract class EtchingApplicationTableScreenMixin {
    @Inject(method = "drawSearch(J)V", at = @At("HEAD"), remap = false)
    private void vaulttweaks$enterEtchingSearch(long now, CallbackInfo ci) {
        TermRenamer.enterTextInput();
    }

    @Inject(method = "drawSearch(J)V", at = @At("RETURN"), remap = false)
    private void vaulttweaks$exitEtchingSearch(long now, CallbackInfo ci) {
        TermRenamer.exitTextInput();
    }

}
