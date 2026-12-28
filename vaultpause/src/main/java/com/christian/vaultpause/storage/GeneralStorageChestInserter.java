package com.christian.vaultpause.storage;

import com.christian.vaultpause.mixin.VaultStorageChestContainerAccessor;
import iskallia.vault.block.storage.VaultStorageChestInventory;
import iskallia.vault.container.VaultStorageChestContainer;
import iskallia.vault.container.oversized.OverSizedItemStack;
import iskallia.vault.world.data.ServerVaults;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Server-side Insert (and Shift-filtered Insert) for the 7 general Vault Storage Chest kinds.
 *
 * <ul>
 *   <li>Disabled inside a vault, matching Vault Hunters' MixinInventoryTransferHandler rule.</li>
 *   <li>Moves items from the player's main inventory (excluding the hotbar, slots 9..35) into the chest
 *       through VaultStorageChestInventory#insert so oversized limits and slot filters apply.</li>
 *   <li>VaultStorageChestInventory#insert never triggers Flesh's EATS_WHAT_DOES_NOT_FIT; any remainder
 *       that does not fit is left in the player's inventory.</li>
 *   <li>When filtered (Shift), moves only items that match an item already in the chest (same rules as
 *       Quark's smartTransfer) or an item named by an active slot filter (including empty filtered slots).</li>
 * </ul>
 */
public final class GeneralStorageChestInserter {
    private GeneralStorageChestInserter() {
    }

    public static boolean insert(ServerPlayer player, VaultStorageChestContainer menu, boolean filtered) {
        if (!StorageChestHelper.isGeneralStorageChest(menu.getKind()) || !menu.stillValid(player)) {
            return false;
        }
        // Respect Vault Hunters' rule: transfer is disabled inside a vault.
        if (ServerVaults.get(player.level).isPresent()) {
            return false;
        }

        VaultStorageChestInventory storage = ((VaultStorageChestContainerAccessor) menu).vaultpause$getStorage();

        List<ItemStack> existingStacks = null;
        Set<Item> filteredItems = null;
        if (filtered) {
            existingStacks = new ArrayList<>();
            for (OverSizedItemStack entry : storage.getOverSizedContents()) {
                if (entry != null && entry.amount() > 0 && !entry.stack().isEmpty()) {
                    existingStacks.add(entry.stack().copy());
                }
            }
            filteredItems = new HashSet<>();
            int size = storage.getContainerSize();
            for (int slot = 0; slot < size; slot++) {
                Item slotFilter = storage.getSlotFilter(slot);
                if (slotFilter != null) {
                    filteredItems.add(slotFilter);
                }
            }
            if (existingStacks.isEmpty() && filteredItems.isEmpty()) {
                return false;
            }
        }

        Inventory playerInv = player.getInventory();
        boolean movedAny = false;
        for (int i = Inventory.getSelectionSize(); i < playerInv.items.size(); i++) {
            ItemStack stackAt = playerInv.getItem(i);
            if (stackAt.isEmpty()) {
                continue;
            }
            if (filtered && !matchesSmartFilter(stackAt, existingStacks, filteredItems)) {
                continue;
            }
            int beforeCount = stackAt.getCount();
            // VaultStorageChestInventory#insert respects oversized slot limits and slot filters,
            // marks storage dirty (tile entity or EnigmaChestData), and never eats overflow.
            ItemStack remainder = storage.insert(stackAt);
            if (remainder.getCount() != beforeCount) {
                playerInv.setItem(i, remainder);
                movedAny = true;
            }
        }

        if (movedAny) {
            playerInv.setChanged();
            player.inventoryMenu.broadcastChanges();
            menu.broadcastChanges();
            ((VaultStorageChestContainerAccessor) menu).vaultpause$playOrganiseSound(SoundEvents.ITEM_PICKUP);
        }
        return movedAny;
    }

    /**
     * Mirrors Quark's InventoryTransferHandler.Transfer#smartTransfer matching rules,
     * plus matching any Item named by an active (including empty) slot filter.
     */
    private static boolean matchesSmartFilter(ItemStack stack, List<ItemStack> existingStacks, Set<Item> filteredItems) {
        if (filteredItems.contains(stack.getItem())) {
            return true;
        }
        for (ItemStack stackAt : existingStacks) {
            boolean itemEqual = stack.getItem() == stackAt.getItem();
            boolean damageEqual = stack.getDamageValue() == stackAt.getDamageValue();
            boolean nbtEqual = ItemStack.tagMatches(stackAt, stack);
            if (itemEqual && damageEqual && nbtEqual) {
                return true;
            }
            if (stack.isDamageableItem() && stack.getMaxStackSize() == 1 && itemEqual && nbtEqual) {
                return true;
            }
        }
        return false;
    }
}
