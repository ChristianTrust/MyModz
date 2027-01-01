package com.christian.vaulttweaks.wardrobe;

import iskallia.vault.block.entity.WardrobeTileEntity;
import net.minecraft.world.Container;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Single-slot {@link Container} backed by one {@link EquipmentSlot} of a {@link WardrobeTileEntity}.
 */
public final class WardrobeEquipmentSlotContainer implements Container {
    private final WardrobeTileEntity wardrobe;
    private final EquipmentSlot equipmentSlot;

    public WardrobeEquipmentSlotContainer(WardrobeTileEntity wardrobe, EquipmentSlot equipmentSlot) {
        this.wardrobe = wardrobe;
        this.equipmentSlot = equipmentSlot;
    }

    @Override
    public int getContainerSize() {
        return 1;
    }

    @Override
    public boolean isEmpty() {
        return this.getItem().isEmpty();
    }

    @Override
    public ItemStack getItem(int index) {
        return this.getItem();
    }

    private ItemStack getItem() {
        return this.wardrobe.getEquipment(this.equipmentSlot);
    }

    @Override
    public ItemStack removeItem(int index, int count) {
        if (count < 1) {
            return ItemStack.EMPTY;
        }
        return this.removeItemNoUpdate(index);
    }

    @Override
    public ItemStack removeItemNoUpdate(int index) {
        ItemStack result = this.getItem();
        if (!result.isEmpty()) {
            this.wardrobe.setEquipmentSlot(this.equipmentSlot, ItemStack.EMPTY);
        }
        return result;
    }

    @Override
    public void setItem(int index, ItemStack stack) {
        this.wardrobe.setEquipmentSlot(this.equipmentSlot, stack);
    }

    @Override
    public void setChanged() {
        this.wardrobe.setChanged();
    }

    @Override
    public boolean stillValid(Player player) {
        return true;
    }

    @Override
    public void clearContent() {
        this.wardrobe.setEquipmentSlot(this.equipmentSlot, ItemStack.EMPTY);
    }

    @Override
    public int getMaxStackSize() {
        return 1;
    }
}
