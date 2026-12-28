package com.christian.vaultpause.mixin;

import com.christian.vaultpause.rename.TermRenamer;
import net.minecraft.client.StringSplitter;
import net.minecraft.network.chat.FormattedText;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Rewrites approved multi-word phrases before text is split into lines, so a phrase that would
 * otherwise be broken across a line break is still renamed. Single-word renames stay at draw time.
 *
 * <p>Both split entry points are covered:
 * <ul>
 *   <li>{@code splitLines(FormattedText, ...)} is used by {@code Font.split} (expertise panel,
 *       antique collector book via TextWrap, quest screen, tooltips) and by chat through
 *       {@code ComponentRenderUtils.wrapComponents}.</li>
 *   <li>{@code splitLines(String, ...)} is used by string wrapping such as the bounty HUD.</li>
 * </ul>
 */
@Mixin(value = StringSplitter.class, remap = false)
public abstract class StringSplitterMixin {
    // splitLines(FormattedText, int, Style, BiConsumer) -> void
    @ModifyVariable(
            method = "m_92393_(Lnet/minecraft/network/chat/FormattedText;ILnet/minecraft/network/chat/Style;Ljava/util/function/BiConsumer;)V",
            at = @At("HEAD"),
            argsOnly = true,
            ordinal = 0,
            remap = false
    )
    private FormattedText vaultpause$rewritePhrasesBeforeSplit(FormattedText text) {
        return TermRenamer.rewritePhrasesFormattedText(text);
    }

    // splitLines(String, int, Style, boolean, LinePosConsumer) -> void
    @ModifyVariable(
            method = "m_92364_(Ljava/lang/String;ILnet/minecraft/network/chat/Style;ZLnet/minecraft/client/StringSplitter$LinePosConsumer;)V",
            at = @At("HEAD"),
            argsOnly = true,
            ordinal = 0,
            remap = false
    )
    private String vaultpause$rewritePhrasesBeforeStringSplit(String text) {
        return TermRenamer.rewritePhrasesString(text);
    }
}
