package com.christian.vaulttweaks.mixin;

import com.christian.vaulttweaks.wardrobe.WardrobeCuriosLayout;
import com.christian.vaulttweaks.wardrobe.WardrobeExtraSlotsAccess;
import iskallia.vault.client.gui.screen.block.WardrobeScreen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Widens the Wardrobe's left {@code CuriosElement} and right stored-Curios {@code NineSliceElement}
 * to 2 columns when the extra-slots layout is active, matching Vault's own 2-column Curios panels.
 */
@Mixin(value = WardrobeScreen.Gear.class, remap = false)
public abstract class WardrobeScreenGearMixin {
    @ModifyArg(
            method = "<init>",
            at = @At(
                    value = "INVOKE",
                    target = "Liskallia/vault/client/gui/screen/player/element/CuriosElement;<init>(Ljava/util/function/Supplier;ZIILjava/util/function/Consumer;)V"
            ),
            index = 3,
            remap = false
    )
    private int vaulttweaks$adjustLeftCurioColumns(int originalColumns) {
        if (((AbstractContainerScreen<?>) (Object) this).getMenu() instanceof WardrobeExtraSlotsAccess access
                && access.vaulttweaks$isExtraSlotsActive()) {
            return access.vaulttweaks$getCurioColumnCount();
        }
        return originalColumns;
    }

    @ModifyArg(
            method = "<init>",
            at = @At(
                    value = "INVOKE",
                    target = "Liskallia/vault/client/gui/framework/spatial/spi/IMutableSpatial;size(II)Liskallia/vault/client/gui/framework/spatial/spi/IMutableSpatial;"
            ),
            index = 0,
            remap = false
    )
    private int vaulttweaks$adjustRightCurioPanelWidth(int originalWidth) {
        if (((AbstractContainerScreen<?>) (Object) this).getMenu() instanceof WardrobeExtraSlotsAccess access
                && access.vaulttweaks$isExtraSlotsActive()) {
            return WardrobeCuriosLayout.panelWidth(access.vaulttweaks$getCurioColumnCount());
        }
        return originalWidth;
    }
}
