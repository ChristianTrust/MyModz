package com.christian.vaulttweaks.wardrobe;

import iskallia.vault.block.entity.WardrobeTileEntity;
import net.minecraft.core.NonNullList;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.Event;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.event.CurioEquipEvent;
import top.theillusivec4.curios.api.event.CurioUnequipEvent;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;
import top.theillusivec4.curios.api.type.inventory.IDynamicStackHandler;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Transactional, server-authoritative Curios swap for {@link WardrobeTileEntity}.
 *
 * <p>Validates every slot before mutating either the player or the wardrobe:
 * <ul>
 *   <li>Respects each player's actual Curios slot counts (extra stored indices beyond a player's
 *       slot count stay untouched in the wardrobe).</li>
 *   <li>Checks Curios unequip rules (CurioUnequipEvent, Curse of Binding in survival, ICurio.canUnequip)
 *       and equip rules (CurioEquipEvent, isStackValid including VaultCuriosSlots, ICurio.canEquip,
 *       IDynamicStackHandler.isItemValid).</li>
 *   <li>Copies stacks before writing so no shared mutable ItemStack can duplicate or vanish.</li>
 * </ul>
 */
public final class WardrobeSwapHelper {
    private WardrobeSwapHelper() {
    }

    private record PlannedSwap(
            String slotKey,
            int slotIndex,
            IDynamicStackHandler playerStacks,
            ItemStack playerStackCopy,
            ItemStack storedStackCopy
    ) {
    }

    public static void swapCuriosTransactional(WardrobeTileEntity wardrobe, Player player, boolean swapEverything) {
        CuriosApi.getCuriosHelper().getCuriosHandler(player).ifPresent(curiosHandler -> {
            List<PlannedSwap> plan = new ArrayList<>();
            Map<String, Map<Integer, ItemStack>> storedCurios = wardrobe.getCuriosItems();

            for (Map.Entry<String, ICurioStacksHandler> entry : curiosHandler.getCurios().entrySet()) {
                String slotKey = entry.getKey();
                ICurioStacksHandler stacksHandler = entry.getValue();
                IDynamicStackHandler playerStacks = stacksHandler.getStacks();
                NonNullList<Boolean> renders = stacksHandler.getRenders();
                int playerSlotCount = playerStacks.getSlots();

                for (int slotIndex = 0; slotIndex < playerSlotCount; slotIndex++) {
                    ItemStack storedStack = wardrobe.getCurio(slotKey, slotIndex);
                    if (!swapEverything && storedStack.isEmpty()) {
                        continue;
                    }
                    ItemStack playerStack = playerStacks.getStackInSlot(slotIndex);
                    if (playerStack.isEmpty() && storedStack.isEmpty()) {
                        continue;
                    }

                    boolean renderVisible = slotIndex < renders.size() && Boolean.TRUE.equals(renders.get(slotIndex));
                    SlotContext slotContext = new SlotContext(slotKey, player, slotIndex, false, renderVisible);

                    if (!playerStack.isEmpty() && !canUnequipFromPlayer(player, slotContext, playerStack)) {
                        continue;
                    }
                    if (!storedStack.isEmpty() && !canEquipOnPlayer(slotContext, playerStacks, slotIndex, storedStack)) {
                        continue;
                    }

                    plan.add(new PlannedSwap(
                            slotKey,
                            slotIndex,
                            playerStacks,
                            playerStack.copy(),
                            storedStack.copy()
                    ));
                }
            }

            if (plan.isEmpty()) {
                return;
            }

            // Apply all validated swaps atomically using pre-copied stacks.
            for (PlannedSwap swap : plan) {
                storedCurios.computeIfAbsent(swap.slotKey(), k -> new HashMap<>())
                        .put(swap.slotIndex(), swap.playerStackCopy());
                swap.playerStacks().setStackInSlot(swap.slotIndex(), swap.storedStackCopy());
            }

            wardrobe.setChanged();
            Level level = wardrobe.getLevel();
            if (level != null) {
                level.sendBlockUpdated(wardrobe.getBlockPos(), wardrobe.getBlockState(), wardrobe.getBlockState(), 3);
            }
        });
    }

    private static boolean canUnequipFromPlayer(Player player, SlotContext slotContext, ItemStack stack) {
        CurioUnequipEvent unequipEvent = new CurioUnequipEvent(stack, slotContext);
        MinecraftForge.EVENT_BUS.post(unequipEvent);
        Event.Result result = unequipEvent.getResult();
        if (result == Event.Result.DENY) {
            return false;
        }
        if (result == Event.Result.ALLOW) {
            return true;
        }
        if (!player.isCreative() && EnchantmentHelper.hasBindingCurse(stack)) {
            return false;
        }
        return CuriosApi.getCuriosHelper().getCurio(stack)
                .map(curio -> curio.canUnequip(slotContext))
                .orElse(true);
    }

    private static boolean canEquipOnPlayer(
            SlotContext slotContext,
            IDynamicStackHandler playerStacks,
            int slotIndex,
            ItemStack stack
    ) {
        CurioEquipEvent equipEvent = new CurioEquipEvent(stack, slotContext);
        MinecraftForge.EVENT_BUS.post(equipEvent);
        Event.Result result = equipEvent.getResult();
        if (result == Event.Result.DENY) {
            return false;
        }
        if (result == Event.Result.ALLOW) {
            return true;
        }
        if (!CuriosApi.getCuriosHelper().isStackValid(slotContext, stack)) {
            return false;
        }
        if (!playerStacks.isItemValid(slotIndex, stack)) {
            return false;
        }
        return CuriosApi.getCuriosHelper().getCurio(stack)
                .map(curio -> curio.canEquip(slotContext))
                .orElse(true);
    }
}
