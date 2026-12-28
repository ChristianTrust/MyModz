package com.christian.vaultpause.mixin;

import com.christian.vaultpause.rename.TermRenamer;
import com.mojang.blaze3d.vertex.PoseStack;
import iskallia.vault.client.gui.framework.element.NineSliceTextInputElement;
import iskallia.vault.client.gui.framework.render.spi.IElementRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Suppresses draw-time term renames while rendering Vault's NineSliceTextInputElement.
 */
@Mixin(value = NineSliceTextInputElement.class, remap = false)
public abstract class NineSliceTextInputElementMixin {
    @Inject(
            method = "render(Liskallia/vault/client/gui/framework/render/spi/IElementRenderer;Lcom/mojang/blaze3d/vertex/PoseStack;IIF)V",
            at = @At("HEAD"),
            remap = false
    )
    private void vaultpause$enterNineSliceInput(IElementRenderer renderer, PoseStack poseStack, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        TermRenamer.enterTextInput();
    }

    @Inject(
            method = "render(Liskallia/vault/client/gui/framework/render/spi/IElementRenderer;Lcom/mojang/blaze3d/vertex/PoseStack;IIF)V",
            at = @At("RETURN"),
            remap = false
    )
    private void vaultpause$exitNineSliceInput(IElementRenderer renderer, PoseStack poseStack, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        TermRenamer.exitTextInput();
    }
}
