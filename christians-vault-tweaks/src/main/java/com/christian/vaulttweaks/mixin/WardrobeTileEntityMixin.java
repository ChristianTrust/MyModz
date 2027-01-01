package com.christian.vaulttweaks.mixin;

import com.christian.vaulttweaks.storage.StorageChestConfig;
import com.christian.vaulttweaks.wardrobe.WardrobeSwapHelper;
import iskallia.vault.block.entity.WardrobeTileEntity;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

/**
 * Ensures {@link WardrobeTileEntity}'s equipment/curio maps remain mutable after NBT load and
 * upgrades {@code swapCuriosSlots} to a validated, transactional swap when enabled.
 */
@Mixin(value = WardrobeTileEntity.class, remap = false)
public abstract class WardrobeTileEntityMixin {
    @Shadow(remap = false)
    private Map<EquipmentSlot, ItemStack> equipmentSlots;

    @Shadow(remap = false)
    private Map<String, Map<Integer, ItemStack>> curiosItems;

    // BlockEntity.load(CompoundTag) -> m_142466_
    @Inject(method = "m_142466_(Lnet/minecraft/nbt/CompoundTag;)V", at = @At("TAIL"), remap = false)
    private void vaulttweaks$ensureMutableMapsAfterLoad(CompoundTag tag, CallbackInfo ci) {
        if (!(this.equipmentSlots instanceof EnumMap)) {
            EnumMap<EquipmentSlot, ItemStack> mutable = new EnumMap<>(EquipmentSlot.class);
            if (this.equipmentSlots != null) {
                mutable.putAll(this.equipmentSlots);
            }
            this.equipmentSlots = mutable;
        }
        if (!(this.curiosItems instanceof HashMap)) {
            HashMap<String, Map<Integer, ItemStack>> mutableOuter = new HashMap<>();
            if (this.curiosItems != null) {
                this.curiosItems.forEach((key, inner) -> mutableOuter.put(key, inner == null ? new HashMap<>() : new HashMap<>(inner)));
            }
            this.curiosItems = mutableOuter;
        }
    }

    @Inject(method = "swapCuriosSlots(Lnet/minecraft/world/entity/player/Player;Z)V", at = @At("HEAD"), cancellable = true, remap = false)
    private void vaulttweaks$transactionalCurioSwap(Player player, boolean swapEverything, CallbackInfo ci) {
        if (!StorageChestConfig.isWardrobeExtraSlotsEnabled()) {
            return;
        }
        WardrobeSwapHelper.swapCuriosTransactional((WardrobeTileEntity) (Object) this, player, swapEverything);
        ci.cancel();
    }
}
