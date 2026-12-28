package com.christian.vaultpause.mixin;

import com.christian.vaultpause.rename.TermRenamer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Phrase-only rewrite before BoardCard wraps display text on board cards.
 */
@Mixin(targets = "iskallia.vault.client.gui.screen.player.board.BoardCard", remap = false)
public abstract class BoardCardWrapMixin {
    @ModifyVariable(
            method = "wrap(Ljava/lang/String;)Ljava/util/List;",
            at = @At("HEAD"),
            argsOnly = true,
            ordinal = 0,
            remap = false
    )
    private static String vaultpause$rewritePhrasesBeforeWrap(String text) {
        return TermRenamer.rewritePhrasesString(text);
    }
}
