package com.christian.vaulttweaks.mixin;

import com.christian.vaulttweaks.rename.TermRenamer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Phrase-only rewrite before Vault's OptionsCanvas wraps display text, including the modern
 * expertise panel title. This wrapper is not used for editable text.
 */
@Mixin(targets = "iskallia.vault.client.gui.screen.options.ui.OptionsCanvas", remap = false)
public abstract class OptionsCanvasWrapMixin {
    @ModifyVariable(
            method = "wrap(Ljava/lang/String;I)Ljava/util/List;",
            at = @At("HEAD"),
            argsOnly = true,
            ordinal = 0,
            remap = false
    )
    private String vaulttweaks$rewritePhrasesBeforeWrap(String text) {
        return TermRenamer.rewritePhrasesString(text);
    }
}
