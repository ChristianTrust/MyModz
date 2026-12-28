package com.christian.vaulttweaks.mixin;

import com.christian.vaulttweaks.rename.TermRenamer;
import iskallia.vault.client.gui.screen.options.ui.OptionsTextField;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Suppresses term renames while the Vault Stash screen draws its search / share-search OptionsTextField
 * (drawn directly, not through OptionsWidgets#textField), including fitText/textWidth measurements.
 */
@Mixin(value = iskallia.vault.client.gui.screen.block.vaultstash.VaultStashScreen.class, remap = false)
public abstract class VaultStashScreenMixin {
    @Inject(method = "drawSearch(Liskallia/vault/client/gui/screen/options/ui/OptionsTextField;Ljava/lang/String;IIJ)V", at = @At("HEAD"), remap = false)
    private void vaulttweaks$enterStashSearch(OptionsTextField field, String hitId, int x, int width, long now, CallbackInfo ci) {
        TermRenamer.enterTextInput();
    }

    @Inject(method = "drawSearch(Liskallia/vault/client/gui/screen/options/ui/OptionsTextField;Ljava/lang/String;IIJ)V", at = @At("RETURN"), remap = false)
    private void vaulttweaks$exitStashSearch(OptionsTextField field, String hitId, int x, int width, long now, CallbackInfo ci) {
        TermRenamer.exitTextInput();
    }

}
