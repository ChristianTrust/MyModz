package com.christian.vaulttweaks.storage;

import com.christian.vaulttweaks.mixin.VaultStorageChestContainerAccessor;
import iskallia.vault.block.storage.VaultStorageChestInventory;
import iskallia.vault.container.VaultStorageChestContainer;
import iskallia.vault.container.oversized.OverSizedItemStack;
import iskallia.vault.util.InventoryUtil;
import iskallia.vault.world.data.ServerVaults;
import net.minecraft.core.NonNullList;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.ItemHandlerHelper;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

/**
 * Server-side Insert (and Shift-filtered Insert) for the 7 general Vault Storage Chest kinds.
 *
 * <ul>
 *   <li>Disabled inside a vault, matching Vault Hunters' MixinInventoryTransferHandler rule.</li>
 *   <li>Plain Insert moves items from the player's main inventory (excluding the hotbar, slots 9..35).
 *       Filtered Insert scans the same items as Vault's stash De-loot button (InventoryUtil.findAllItemsInBag).
 *       Both prefer existing matching stacks first, then empty slots filtered for that item, and only then
 *       unfiltered empty slots.</li>
 *   <li>Never triggers Flesh's EATS_WHAT_DOES_NOT_FIT; any remainder that does not fit stays in the
 *       player's inventory.</li>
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

        VaultStorageChestInventory storage = ((VaultStorageChestContainerAccessor) menu).vaulttweaks$getStorage();

        List<ItemStack> existingStacks = null;
        Set<Item> filteredItems = null;
        if (filtered) {
            existingStacks = new ArrayList<>();
            for (OverSizedItemStack entry : storage.getOverSizedContents()) {
                if (!isEmptyEntry(entry)) {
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
        if (filtered) {
            movedAny = insertFiltered(player, storage, existingStacks, filteredItems);
        } else {
            for (int i = Inventory.getSelectionSize(); i < playerInv.items.size(); i++) {
                ItemStack stackAt = playerInv.getItem(i);
                if (stackAt.isEmpty()) {
                    continue;
                }
                int beforeCount = stackAt.getCount();
                ItemStack remainder = insertPreferringFilteredSlots(storage, stackAt);
                if (remainder.getCount() != beforeCount) {
                    playerInv.setItem(i, remainder);
                    movedAny = true;
                }
            }
        }

        if (movedAny) {
            playerInv.setChanged();
            player.inventoryMenu.broadcastChanges();
            menu.broadcastChanges();
            ((VaultStorageChestContainerAccessor) menu).vaulttweaks$playOrganiseSound(SoundEvents.ITEM_PICKUP);
        }
        return movedAny;
    }

    /**
     * Uses the same scan as VaultStash.depositAll: main inventory and its containers, plus the contents
     * of containers in the hotbar, offhand, and Curios. Food reserved for a backpack feeding upgrade is skipped.
     */
    private static boolean insertFiltered(ServerPlayer player, VaultStorageChestInventory storage,
                                          List<ItemStack> existingStacks, Set<Item> filteredItems) {
        boolean movedAny = false;
        Set<InventoryUtil.ItemAccess> movedContainers =
                Collections.newSetFromMap(new IdentityHashMap<>());
        for (InventoryUtil.ItemAccess access : InventoryUtil.findAllItemsInBag(player)) {
            // Vault lists a container before its contents. If the container was moved, its old accessors
            // must not be written back, which would duplicate items.
            InventoryUtil.ItemAccess parent = ((InventoryAccessParent) (Object) access).vaulttweaks$getParent();
            if (parent != null && movedContainers.contains(parent)) {
                movedContainers.add(access);
                continue;
            }
            if (access.isBackpackFood()) {
                continue;
            }
            ItemStack stackAt = access.getStack();
            if (stackAt.isEmpty() || !matchesSmartFilter(stackAt, existingStacks, filteredItems)) {
                continue;
            }
            int beforeCount = stackAt.getCount();
            ItemStack remainder = insertPreferringFilteredSlots(storage, stackAt);
            if (remainder.getCount() != beforeCount) {
                access.setStack(remainder.isEmpty() ? ItemStack.EMPTY : remainder);
                movedAny = true;
                // If this item holds other items, the chest now has a copy with the original contents.
                // Do not also extract those contents from this container.
                movedContainers.add(access);
            }
        }
        return movedAny;
    }

    /**
     * Inserts into the chest in three passes without modifying VaultStorageChestInventory#insert for
     * other callers:
     * 1. Top up existing matching stacks up to getMaxCountInSlot.
     * 2. Fill empty slots explicitly filtered for this item.
     * 3. Fill unfiltered empty slots.
     * Never triggers Flesh overflow eating; returns whatever did not fit.
     */
    private static ItemStack insertPreferringFilteredSlots(VaultStorageChestInventory storage, ItemStack stack) {
        if (stack.isEmpty() || !storage.getKind().accepts(stack)) {
            return stack;
        }
        ItemStack left = stack.copy();
        NonNullList<OverSizedItemStack> contents = storage.getOverSizedContents();
        int size = storage.getContainerSize();

        // Pass 1: existing matching stacks
        for (int slot = 0; slot < size && !left.isEmpty(); slot++) {
            OverSizedItemStack entry = contents.get(slot);
            if (isEmptyEntry(entry) || !ItemHandlerHelper.canItemStacksStack(entry.stack(), left)) {
                continue;
            }
            int moved = Math.min(left.getCount(), storage.getMaxCountInSlot(entry.stack()) - entry.amount());
            if (moved <= 0) {
                continue;
            }
            storage.setOverSizedStack(slot, entry.addCopy(moved));
            left.shrink(moved);
        }

        // Pass 2: empty slots explicitly filtered for this item
        for (int slot = 0; slot < size && !left.isEmpty(); slot++) {
            OverSizedItemStack entry = contents.get(slot);
            Item slotFilter = storage.getSlotFilter(slot);
            if (!isEmptyEntry(entry) || slotFilter == null || !left.is(slotFilter)) {
                continue;
            }
            int moved = Math.min(left.getCount(), storage.getMaxCountInSlot(left));
            if (moved <= 0) {
                continue;
            }
            storage.setOverSizedStack(slot, new OverSizedItemStack(ItemHandlerHelper.copyStackWithSize(left, 1), moved));
            left.shrink(moved);
        }

        // Pass 3: unfiltered empty slots
        for (int slot = 0; slot < size && !left.isEmpty(); slot++) {
            OverSizedItemStack entry = contents.get(slot);
            if (!isEmptyEntry(entry) || storage.getSlotFilter(slot) != null) {
                continue;
            }
            int moved = Math.min(left.getCount(), storage.getMaxCountInSlot(left));
            if (moved <= 0) {
                continue;
            }
            storage.setOverSizedStack(slot, new OverSizedItemStack(ItemHandlerHelper.copyStackWithSize(left, 1), moved));
            left.shrink(moved);
        }

        if (left.getCount() != stack.getCount()) {
            storage.setChanged();
        }
        return left;
    }

    private static boolean isEmptyEntry(OverSizedItemStack entry) {
        return entry == null || entry.amount() <= 0 || entry.stack().isEmpty();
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
