package com.christian.vaultpause.mixin;

import com.christian.vaultpause.rename.TermRenamer;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Suppresses term renames while the Skill Altar build list draws its build-rename OptionsTextField.
 */
@Mixin(targets = "iskallia.vault.client.gui.screen.block.skillaltar.SkillAltarBuildList", remap = false)
public abstract class SkillAltarBuildListMixin {
    @Inject(method = "drawRenameField(FFFJ)V", at = @At("HEAD"), remap = false)
    private void vaultpause$enterBuildRename(float x, float y, float width, long now, CallbackInfo ci) {
        TermRenamer.enterTextInput();
    }

    @Inject(method = "drawRenameField(FFFJ)V", at = @At("RETURN"), remap = false)
    private void vaultpause$exitBuildRename(float x, float y, float width, long now, CallbackInfo ci) {
        TermRenamer.exitTextInput();
    }

}
