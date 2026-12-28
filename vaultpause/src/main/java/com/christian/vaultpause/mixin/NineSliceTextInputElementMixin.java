package com.christian.vaultpause.mixin;

import com.christian.vaultpause.rename.TermRenamer;
import com.mojang.blaze3d.vertex.PoseStack;
import iskallia.vault.client.gui.framework.element.NineSliceTextInputElement;
import iskallia.vault.client.gui.framework.render.spi.IElementRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Suppresses term renames while Vault's NineSliceTextInputElement draws its text (render) and while it
 * measures text width outside render: updateDisplayPos() (called after typing, deleting, moving the cursor,
 * and setText) and getCharIndexAtPosition(int) (called on mouse click). Both call Font#width(String).
 */
@Mixin(value = NineSliceTextInputElement.class, remap = false)
public abstract class NineSliceTextInputElementMixin {
    @Inject(method = "render(Liskallia/vault/client/gui/framework/render/spi/IElementRenderer;Lcom/mojang/blaze3d/vertex/PoseStack;IIF)V", at = @At("HEAD"), remap = false)
    private void vaultpause$enterNineSliceInput(IElementRenderer renderer, PoseStack poseStack, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        TermRenamer.enterTextInput();
    }

    @Inject(method = "render(Liskallia/vault/client/gui/framework/render/spi/IElementRenderer;Lcom/mojang/blaze3d/vertex/PoseStack;IIF)V", at = @At("RETURN"), remap = false)
    private void vaultpause$exitNineSliceInput(IElementRenderer renderer, PoseStack poseStack, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        TermRenamer.exitTextInput();
    }

    @Inject(method = "updateDisplayPos()V", at = @At("HEAD"), remap = false)
    private void vaultpause$enterNineSliceDisplayPos(CallbackInfo ci) {
        TermRenamer.enterTextInput();
    }

    @Inject(method = "updateDisplayPos()V", at = @At("RETURN"), remap = false)
    private void vaultpause$exitNineSliceDisplayPos(CallbackInfo ci) {
        TermRenamer.exitTextInput();
    }

    @Inject(method = "getCharIndexAtPosition(I)I", at = @At("HEAD"), remap = false)
    private void vaultpause$enterNineSliceCharIndex(int x, CallbackInfoReturnable<Integer> ci) {
        TermRenamer.enterTextInput();
    }

    @Inject(method = "getCharIndexAtPosition(I)I", at = @At("RETURN"), remap = false)
    private void vaultpause$exitNineSliceCharIndex(int x, CallbackInfoReturnable<Integer> ci) {
        TermRenamer.exitTextInput();
    }

}
