package com.christian.vaulttweaks.storage;

import com.christian.vaulttweaks.VaultTweaksMod;
import com.christian.vaulttweaks.mixin.VaultStorageChestContainerAccessor;
import iskallia.vault.block.storage.VaultStorageChestInventory;
import iskallia.vault.container.VaultStorageChestContainer;
import iskallia.vault.container.oversized.OverSizedItemStack;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/**
 * Server-side sorter for the 7 general Vault Storage Chest kinds.
 *
 * <ul>
 *   <li>Merges matching stacks (same item, NBT, and capabilities via ItemHandlerHelper.canItemStacksStack)
 *       up to the chest's oversized per-slot limit (getMaxCountInSlot), including identical unstackables (matching Vault's own insert and sort).</li>
 *   <li>Slots with an active slot filter stay in place and their filters are never moved or cleared.
 *       Filtered slots may be topped up with matching items pulled from unfiltered slots.</li>
 *   <li>Orders unfiltered items by registry id (namespace, path), then display name, then larger stack first,
 *       with deterministic NBT/damage tie-breakers.</li>
 *   <li>Computes the full target layout off to the side and verifies exact per-item total counts before
 *       writing any slot, so items can never be lost or duplicated.</li>
 * </ul>
 */
public final class GeneralStorageChestSorter {
    private static final class Pool {
        final ItemStack template; // normalized to count 1
        long amount;

        Pool(ItemStack template, long amount) {
            this.template = template;
            this.amount = amount;
        }
    }

    private static final Comparator<Pool> POOL_ORDER = (a, b) -> {
        int cmp = compareItemId(a.template, b.template);
        if (cmp != 0) return cmp;

        String nameA = a.template.getHoverName().getString().toLowerCase(Locale.ROOT);
        String nameB = b.template.getHoverName().getString().toLowerCase(Locale.ROOT);
        cmp = nameA.compareTo(nameB);
        if (cmp != 0) return cmp;

        // Larger stacks first
        cmp = Long.compare(b.amount, a.amount);
        if (cmp != 0) return cmp;

        // Deterministic tie-breakers for distinct NBT / damage
        CompoundTag tagA = a.template.getTag();
        CompoundTag tagB = b.template.getTag();
        String nbtA = tagA == null ? "" : tagA.toString();
        String nbtB = tagB == null ? "" : tagB.toString();
        cmp = nbtA.compareTo(nbtB);
        if (cmp != 0) return cmp;

        return Integer.compare(a.template.getDamageValue(), b.template.getDamageValue());
    };

    private GeneralStorageChestSorter() {
    }

    public static boolean sort(ServerPlayer player, VaultStorageChestContainer menu) {
        if (!StorageChestHelper.isGeneralStorageChest(menu.getKind()) || !menu.stillValid(player)) {
            return false;
        }
        VaultStorageChestInventory storage = ((VaultStorageChestContainerAccessor) menu).vaulttweaks$getStorage();
        int size = storage.getContainerSize();
        NonNullList<OverSizedItemStack> contents = storage.getOverSizedContents();

        // Snapshot current contents for planning and pre-commit invariant verification.
        OverSizedItemStack[] before = new OverSizedItemStack[size];
        OverSizedItemStack[] planned = new OverSizedItemStack[size];
        List<Integer> unfilteredIndices = new ArrayList<>();
        List<Integer> filteredFilledIndices = new ArrayList<>();
        List<Integer> filteredEmptyIndices = new ArrayList<>();
        List<Pool> unfilteredPools = new ArrayList<>();

        for (int slot = 0; slot < size; slot++) {
            OverSizedItemStack entry = contents.get(slot);
            if (isEmpty(entry)) {
                before[slot] = OverSizedItemStack.EMPTY;
            } else {
                before[slot] = new OverSizedItemStack(
                        ItemHandlerHelper.copyStackWithSize(entry.stack(), 1),
                        entry.amount());
            }

            Item filter = storage.getSlotFilter(slot);
            if (filter != null) {
                planned[slot] = before[slot];
                if (isEmpty(before[slot])) {
                    filteredEmptyIndices.add(slot);
                } else {
                    filteredFilledIndices.add(slot);
                }
            } else {
                planned[slot] = OverSizedItemStack.EMPTY;
                unfilteredIndices.add(slot);
                if (!isEmpty(before[slot])) {
                    addToPools(unfilteredPools, before[slot].stack(), before[slot].amount());
                }
            }
        }

        // Sort pools deterministically before topping up filtered slots, so empty filtered slots
        // prefer the primary/largest matching stack if multiple NBT variants share the same Item.
        unfilteredPools.sort(POOL_ORDER);

        // Pass 1: top up already-filled filtered slots from matching unfiltered pools.
        for (int slot : filteredFilledIndices) {
            OverSizedItemStack current = planned[slot];
            int perSlot = Math.max(1, storage.getMaxCountInSlot(current.stack()));
            int space = perSlot - current.amount();
            if (space <= 0) {
                continue;
            }
            for (Pool pool : unfilteredPools) {
                if (pool.amount <= 0) continue;
                if (!ItemHandlerHelper.canItemStacksStack(current.stack(), pool.template)) continue;
                int take = (int) Math.min(space, pool.amount);
                if (take > 0) {
                    current = current.addCopy(take);
                    pool.amount -= take;
                    space -= take;
                    planned[slot] = current;
                }
                if (space <= 0) break;
            }
        }

        // Pass 2: fill empty filtered slots from matching unfiltered pools.
        for (int slot : filteredEmptyIndices) {
            Item filter = storage.getSlotFilter(slot);
            if (filter == null) continue;
            for (Pool pool : unfilteredPools) {
                if (pool.amount <= 0) continue;
                if (!pool.template.is(filter)) continue;
                if (!storage.canPlaceItem(slot, pool.template)) continue;
                int perSlot = Math.max(1, storage.getMaxCountInSlot(pool.template));
                int take = (int) Math.min(perSlot, pool.amount);
                if (take > 0) {
                    planned[slot] = new OverSizedItemStack(pool.template.copy(), take);
                    pool.amount -= take;
                    break;
                }
            }
        }

        // Re-sort remaining non-empty unfiltered pools (amounts may have changed after topping up filtered slots).
        unfilteredPools.removeIf(p -> p.amount <= 0);
        unfilteredPools.sort(POOL_ORDER);

        // Split remaining pools into oversized slot chunks.
        List<OverSizedItemStack> sortedUnfiltered = new ArrayList<>();
        for (Pool pool : unfilteredPools) {
            int perSlot = Math.max(1, storage.getMaxCountInSlot(pool.template));
            long remaining = pool.amount;
            while (remaining > 0) {
                int inSlot = (int) Math.min(remaining, perSlot);
                sortedUnfiltered.add(new OverSizedItemStack(pool.template.copy(), inSlot));
                remaining -= inSlot;
            }
        }

        if (sortedUnfiltered.size() > unfilteredIndices.size()) {
            return false;
        }

        for (int i = 0; i < unfilteredIndices.size(); i++) {
            int slot = unfilteredIndices.get(i);
            planned[slot] = i < sortedUnfiltered.size() ? sortedUnfiltered.get(i) : OverSizedItemStack.EMPTY;
        }

        // Verify exact item conservation before committing anything to storage.
        if (!verifyConservation(before, planned)) {
            VaultTweaksMod.LOGGER.error("Aborting general storage chest sort: item conservation check failed!");
            return false;
        }

        // Commit only changed slots. setOverSizedStack has no Flesh-eating or filter-mutating side effects.
        boolean changed = false;
        for (int slot = 0; slot < size; slot++) {
            OverSizedItemStack current = before[slot];
            OverSizedItemStack wanted = planned[slot];
            if (sameEntry(current, wanted)) {
                continue;
            }
            storage.setOverSizedStack(slot, wanted);
            changed = true;
        }

        if (changed) {
            storage.setChanged();
            menu.broadcastChanges();
            ((VaultStorageChestContainerAccessor) menu).vaulttweaks$playOrganiseSound(SoundEvents.BUNDLE_INSERT);
        }
        return changed;
    }

    private static void addToPools(List<Pool> pools, ItemStack template, int amount) {
        for (Pool existing : pools) {
            if (ItemHandlerHelper.canItemStacksStack(existing.template, template)) {
                existing.amount += amount;
                return;
            }
        }
        pools.add(new Pool(template.copy(), amount));
    }

    private static boolean verifyConservation(OverSizedItemStack[] before, OverSizedItemStack[] after) {
        List<Pool> beforeCounts = tallyExact(before);
        List<Pool> afterCounts = tallyExact(after);

        long beforeTotal = 0;
        for (Pool p : beforeCounts) beforeTotal += p.amount;
        long afterTotal = 0;
        for (Pool p : afterCounts) afterTotal += p.amount;
        if (beforeTotal != afterTotal || beforeCounts.size() != afterCounts.size()) {
            return false;
        }

        for (Pool bp : beforeCounts) {
            boolean matched = false;
            for (Pool ap : afterCounts) {
                if (exactSameStack(bp.template, ap.template)) {
                    if (bp.amount != ap.amount) {
                        return false;
                    }
                    matched = true;
                    break;
                }
            }
            if (!matched) {
                return false;
            }
        }
        return true;
    }

    private static List<Pool> tallyExact(OverSizedItemStack[] entries) {
        List<Pool> list = new ArrayList<>();
        for (OverSizedItemStack entry : entries) {
            if (isEmpty(entry)) continue;
            ItemStack single = ItemHandlerHelper.copyStackWithSize(entry.stack(), 1);
            boolean found = false;
            for (Pool existing : list) {
                if (exactSameStack(existing.template, single)) {
                    existing.amount += entry.amount();
                    found = true;
                    break;
                }
            }
            if (!found) {
                list.add(new Pool(single, entry.amount()));
            }
        }
        return list;
    }

    private static boolean exactSameStack(ItemStack a, ItemStack b) {
        return ItemStack.matches(a, b) && a.areCapsCompatible(b);
    }

    private static boolean sameEntry(OverSizedItemStack a, OverSizedItemStack b) {
        boolean aEmpty = isEmpty(a);
        boolean bEmpty = isEmpty(b);
        if (aEmpty && bEmpty) return true;
        if (aEmpty != bEmpty) return false;
        return a.amount() == b.amount() && exactSameStack(a.stack(), b.stack());
    }

    private static boolean isEmpty(OverSizedItemStack entry) {
        return entry == null || entry.amount() <= 0 || entry.stack().isEmpty();
    }

    private static int compareItemId(ItemStack a, ItemStack b) {
        ResourceLocation idA = ForgeRegistries.ITEMS.getKey(a.getItem());
        ResourceLocation idB = ForgeRegistries.ITEMS.getKey(b.getItem());
        if (idA == null && idB == null) return 0;
        if (idA == null) return 1;
        if (idB == null) return -1;
        int ns = idA.getNamespace().compareTo(idB.getNamespace());
        if (ns != 0) return ns;
        return idA.getPath().compareTo(idB.getPath());
    }
}
