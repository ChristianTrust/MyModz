package com.christian.vaultpause.mixin;

import com.christian.vaultpause.rename.TermRenamer;
import iskallia.vault.client.gui.screen.options.ui.OptionsTextField;
import iskallia.vault.client.gui.screen.options.ui.OptionsWidgets;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Suppresses draw-time term renames while rendering Vault's OptionsWidgets#textField.
 */
@Mixin(value = OptionsWidgets.class, remap = false)
public abstract class OptionsWidgetsMixin {
    @Inject(
            method = "textField(Ljava/lang/String;Liskallia/vault/client/gui/screen/options/ui/OptionsTextField;Ljava/lang/String;FFFFLjava/lang/Runnable;)V",
            at = @At("HEAD"),
            remap = false
    )
    private void vaultpause$enterOptionsTextField(
            String id,
            OptionsTextField field,
            String placeholder,
            float x,
            float y,
            float width,
            float height,
            Runnable onChange,
            CallbackInfo ci
    ) {
        TermRenamer.enterTextInput();
    }

    @Inject(
            method = "textField(Ljava/lang/String;Liskallia/vault/client/gui/screen/options/ui/OptionsTextField;Ljava/lang/String;FFFFLjava/lang/Runnable;)V",
            at = @At("RETURN"),
            remap = false
    )
    private void vaultpause$exitOptionsTextField(
            String id,
            OptionsTextField field,
            String placeholder,
            float x,
            float y,
            float width,
            float height,
            Runnable onChange,
            CallbackInfo ci
    ) {
        TermRenamer.exitTextInput();
    }
}
