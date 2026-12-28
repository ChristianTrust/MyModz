package com.christian.vaulttweaks.mixin;

import com.christian.vaulttweaks.rename.TermRenamer;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Client-side draw-time and measurement-time text rewrites for Vault term renames.
 * Hooks Font's leaf draw/width entry points (verified non-reentrant with each other) and leaves
 * line-wrapping (split) untouched so toggling the option takes effect immediately everywhere.
 */
@Mixin(value = Font.class, remap = false)
public abstract class FontMixin {
    // drawInternal(String, float, float, int, boolean, Matrix4f, MultiBufferSource, boolean, int, int, boolean) -> int
    @ModifyVariable(
            method = "m_92908_(Ljava/lang/String;FFIZLcom/mojang/math/Matrix4f;Lnet/minecraft/client/renderer/MultiBufferSource;ZIIZ)I",
            at = @At("HEAD"),
            argsOnly = true,
            ordinal = 0,
            remap = false
    )
    private String vaulttweaks$rewriteDrawString(String text) {
        return TermRenamer.rewriteString(text);
    }

    // drawInternal(FormattedCharSequence, float, float, int, boolean, Matrix4f, MultiBufferSource, boolean, int, int) -> int
    @ModifyVariable(
            method = "m_92866_(Lnet/minecraft/util/FormattedCharSequence;FFIZLcom/mojang/math/Matrix4f;Lnet/minecraft/client/renderer/MultiBufferSource;ZII)I",
            at = @At("HEAD"),
            argsOnly = true,
            ordinal = 0,
            remap = false
    )
    private FormattedCharSequence vaulttweaks$rewriteDrawSequence(FormattedCharSequence text) {
        return TermRenamer.rewriteSequence(text);
    }

    // drawInBatch8xOutline(FormattedCharSequence, float, float, int, int, Matrix4f, MultiBufferSource, int) -> void
    @ModifyVariable(
            method = "m_168645_(Lnet/minecraft/util/FormattedCharSequence;FFIILcom/mojang/math/Matrix4f;Lnet/minecraft/client/renderer/MultiBufferSource;I)V",
            at = @At("HEAD"),
            argsOnly = true,
            ordinal = 0,
            remap = false
    )
    private FormattedCharSequence vaulttweaks$rewriteOutlineSequence(FormattedCharSequence text) {
        return TermRenamer.rewriteSequence(text);
    }

    // width(String) -> int
    @ModifyVariable(
            method = "m_92895_(Ljava/lang/String;)I",
            at = @At("HEAD"),
            argsOnly = true,
            ordinal = 0,
            remap = false
    )
    private String vaulttweaks$rewriteWidthString(String text) {
        return TermRenamer.rewriteString(text);
    }

    // width(FormattedText) -> int
    @ModifyVariable(
            method = "m_92852_(Lnet/minecraft/network/chat/FormattedText;)I",
            at = @At("HEAD"),
            argsOnly = true,
            ordinal = 0,
            remap = false
    )
    private FormattedText vaulttweaks$rewriteWidthFormattedText(FormattedText text) {
        return TermRenamer.rewriteFormattedText(text);
    }

    // width(FormattedCharSequence) -> int
    @ModifyVariable(
            method = "m_92724_(Lnet/minecraft/util/FormattedCharSequence;)I",
            at = @At("HEAD"),
            argsOnly = true,
            ordinal = 0,
            remap = false
    )
    private FormattedCharSequence vaulttweaks$rewriteWidthSequence(FormattedCharSequence text) {
        return TermRenamer.rewriteSequence(text);
    }
}
