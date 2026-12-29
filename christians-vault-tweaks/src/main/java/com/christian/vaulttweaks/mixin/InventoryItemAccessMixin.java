package com.christian.vaulttweaks.mixin;

import com.christian.vaulttweaks.storage.InventoryAccessParent;
import iskallia.vault.util.InventoryUtil;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.BiConsumer;

/** Records which container holds each nested item, so filtered insert can skip contents of a container it moved. */
@Mixin(value = InventoryUtil.ItemAccess.class, remap = false)
public abstract class InventoryItemAccessMixin implements InventoryAccessParent {
    @Unique
    private InventoryUtil.ItemAccess vaulttweaks$parent;

    @Inject(
            method = "chain(Lnet/minecraft/world/item/ItemStack;Ljava/util/function/BiConsumer;)Liskallia/vault/util/InventoryUtil$ItemAccess;",
            at = @At("RETURN"),
            remap = false
    )
    private void vaulttweaks$recordParent(ItemStack containedItem, BiConsumer<ItemStack, ItemStack> setter,
                                          CallbackInfoReturnable<InventoryUtil.ItemAccess> cir) {
        ((InventoryAccessParent) (Object) cir.getReturnValue())
                .vaulttweaks$setParent((InventoryUtil.ItemAccess) (Object) this);
    }

    @Override
    public InventoryUtil.ItemAccess vaulttweaks$getParent() {
        return vaulttweaks$parent;
    }

    @Override
    public void vaulttweaks$setParent(InventoryUtil.ItemAccess parent) {
        vaulttweaks$parent = parent;
    }
}
