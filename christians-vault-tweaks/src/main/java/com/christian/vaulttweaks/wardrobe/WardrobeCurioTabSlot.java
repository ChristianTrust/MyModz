package com.christian.vaulttweaks.wardrobe;

import iskallia.vault.block.entity.WardrobeTileEntity;
import iskallia.vault.container.slot.CurioTabSlot;
import net.minecraft.core.NonNullList;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;
import top.theillusivec4.curios.api.type.inventory.IDynamicStackHandler;

import javax.annotation.Nullable;

/**
 * Curio slot for the Wardrobe container that supports scrolling via {@link #moveOrigin(int, int)}
 * (deactivating when moved off-screen) and optionally enforces wardrobe ownership for stored slots.
 */
public class WardrobeCurioTabSlot extends CurioTabSlot {
    @Nullable
    private final WardrobeTileEntity wardrobeTile;
    private final Player slotPlayer;

    public WardrobeCurioTabSlot(
            Player player,
            IDynamicStackHandler handler,
            int index,
            String identifier,
            int xPosition,
            int yPosition,
            NonNullList<Boolean> renders,
            @Nullable WardrobeTileEntity wardrobeTile
    ) {
        super(player, handler, index, identifier, xPosition, yPosition, renders);
        this.slotPlayer = player;
        this.wardrobeTile = wardrobeTile;
    }

    @Override
    public boolean isActive() {
        return this.y >= 0 && super.isActive();
    }

    @Override
    public boolean mayPlace(@NotNull ItemStack stack) {
        if (this.wardrobeTile != null && !this.wardrobeTile.isOwner(this.slotPlayer)) {
            return false;
        }
        return super.mayPlace(stack);
    }

    @Override
    public boolean mayPickup(Player playerIn) {
        if (this.wardrobeTile != null && !this.wardrobeTile.isOwner(this.slotPlayer)) {
            return false;
        }
        return super.mayPickup(playerIn);
    }
}
