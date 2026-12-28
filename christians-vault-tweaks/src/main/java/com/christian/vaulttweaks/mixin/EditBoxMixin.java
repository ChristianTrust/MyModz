package com.christian.vaulttweaks.mixin;

import com.christian.vaulttweaks.rename.TermRenamer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.components.EditBox;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Suppresses draw-time term renames while rendering vanilla EditBox (and Vault TextInputElement,
 * which delegates to EditBox#renderButton) so typed text and cursor math stay exact.
 */
@Mixin(value = EditBox.class, remap = false)
public abstract class EditBoxMixin {
    @Inject(
            method = "m_6303_(Lcom/mojang/blaze3d/vertex/PoseStack;IIF)V",
            at = @At("HEAD"),
            remap = false
    )
    private void vaulttweaks$enterEditBox(PoseStack poseStack, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        TermRenamer.enterTextInput();
    }

    @Inject(
            method = "m_6303_(Lcom/mojang/blaze3d/vertex/PoseStack;IIF)V",
            at = @At("RETURN"),
            remap = false
    )
    private void vaulttweaks$exitEditBox(PoseStack poseStack, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        TermRenamer.exitTextInput();
    }
}
