package com.christian.vaulttweaks.mixin;

import com.christian.vaulttweaks.rename.TermRenamer;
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
    private void vaulttweaks$enterNineSliceInput(IElementRenderer renderer, PoseStack poseStack, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        TermRenamer.enterTextInput();
    }

    @Inject(method = "render(Liskallia/vault/client/gui/framework/render/spi/IElementRenderer;Lcom/mojang/blaze3d/vertex/PoseStack;IIF)V", at = @At("RETURN"), remap = false)
    private void vaulttweaks$exitNineSliceInput(IElementRenderer renderer, PoseStack poseStack, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        TermRenamer.exitTextInput();
    }

    @Inject(method = "updateDisplayPos()V", at = @At("HEAD"), remap = false)
    private void vaulttweaks$enterNineSliceDisplayPos(CallbackInfo ci) {
        TermRenamer.enterTextInput();
    }

    @Inject(method = "updateDisplayPos()V", at = @At("RETURN"), remap = false)
    private void vaulttweaks$exitNineSliceDisplayPos(CallbackInfo ci) {
        TermRenamer.exitTextInput();
    }

    @Inject(method = "getCharIndexAtPosition(I)I", at = @At("HEAD"), remap = false)
    private void vaulttweaks$enterNineSliceCharIndex(int x, CallbackInfoReturnable<Integer> ci) {
        TermRenamer.enterTextInput();
    }

    @Inject(method = "getCharIndexAtPosition(I)I", at = @At("RETURN"), remap = false)
    private void vaulttweaks$exitNineSliceCharIndex(int x, CallbackInfoReturnable<Integer> ci) {
        TermRenamer.exitTextInput();
    }

}
