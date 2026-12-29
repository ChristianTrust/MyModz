package com.christian.vaulttweaks.storage.client;

import com.christian.vaulttweaks.mixin.AbstractElementContainerScreenInvoker;
import com.christian.vaulttweaks.storage.ServerboundStorageChestActionPacket;
import com.christian.vaulttweaks.storage.StorageChestConfig;
import com.christian.vaulttweaks.storage.StorageChestHelper;
import iskallia.vault.block.storage.VaultStorageChestKind;
import iskallia.vault.client.gui.framework.element.GlyphButtonElement;
import iskallia.vault.client.gui.framework.render.Tooltips;
import iskallia.vault.client.gui.helper.PixelGlyph;
import iskallia.vault.client.gui.screen.block.VaultStorageChestScreen;
import iskallia.vault.container.VaultStorageChestContainer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextComponent;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

import java.util.List;

/**
 * Adds Sort and Insert buttons to VaultStorageChestScreen for the 7 general storage chest kinds.
 * Client-only; only called from VaultStorageChestScreenMixin (registered in the client mixin list).
 */
@OnlyIn(Dist.CLIENT)
public final class StorageChestScreenButtons {
    private static final int SLOT_FILTER_BUTTON_X = 157;
    private static final int SORT_BUTTON_Y = 4;
    private static final int PIPES_SWITCH_X = 150;
    private static final int PIPES_SWITCH_NEXT_TO_SLOT_FILTER_X = 137;
    private static final int BUTTON_STRIDE = 14; // 12px button + 2px gap
    private static final int INSERT_BUTTON_X = 156;
    private static final int INSERT_BUTTON_ABOVE_INVENTORY = 14;

    private StorageChestScreenButtons() {
    }

    public static void addButtons(VaultStorageChestScreen screen, VaultStorageChestContainer menu) {
        VaultStorageChestKind kind = menu.getKind();
        if (!StorageChestHelper.isGeneralStorageChest(kind)) {
            return;
        }
        AbstractElementContainerScreenInvoker invoker = (AbstractElementContainerScreenInvoker) (Object) screen;

        if (StorageChestConfig.isGeneralChestSortEnabled()) {
            int sortX = computeSortButtonX(kind, menu);
            GlyphButtonElement sortButton = new GlyphButtonElement(
                    sortX,
                    SORT_BUTTON_Y,
                    PixelGlyph.SORT_CATEGORY,
                    () -> {
                        if (StorageChestConfig.isGeneralChestSortEnabled()) {
                            ServerboundStorageChestActionPacket.send(ServerboundStorageChestActionPacket.Action.SORT);
                        }
                    }
            );
            sortButton.tooltip(Tooltips.multi(() -> List.of(
                    new TextComponent("Sort"),
                    new TextComponent(menu.hasSlotFilters()
                            ? "Merge stacks and sort unfiltered slots"
                            : "Merge stacks and sort by item").withStyle(ChatFormatting.GRAY)
            )));
            sortButton.layout((s, gui, parent, world) -> world.translateXY(gui));
            invoker.vaulttweaks$addElement(sortButton);
        }

        if (StorageChestConfig.isGeneralChestInsertEnabled()) {
            int inventoryTop = VaultStorageChestContainer.getPlayerInventoryTop(kind);
            GlyphButtonElement insertButton = new GlyphButtonElement(
                    INSERT_BUTTON_X,
                    inventoryTop - INSERT_BUTTON_ABOVE_INVENTORY,
                    PixelGlyph.DEPOSIT_ALL,
                    () -> {
                        if (StorageChestConfig.isGeneralChestInsertEnabled()) {
                            ServerboundStorageChestActionPacket.Action action = Screen.hasShiftDown()
                                    ? ServerboundStorageChestActionPacket.Action.INSERT_FILTERED
                                    : ServerboundStorageChestActionPacket.Action.INSERT;
                            ServerboundStorageChestActionPacket.send(action);
                        }
                    }
            ).idleGlyphRgb(() -> 0x55FF55);
            insertButton.tooltip(Tooltips.multi(StorageChestScreenButtons::insertTooltip));
            insertButton.layout((s, gui, parent, world) -> world.translateXY(gui));
            invoker.vaulttweaks$addElement(insertButton);
        }
    }

    private static int computeSortButtonX(VaultStorageChestKind kind, VaultStorageChestContainer menu) {
        boolean hasSlotFilter = kind.has(VaultStorageChestKind.Trait.SLOT_FILTER);
        boolean hasPipesSwitch = kind.has(VaultStorageChestKind.Trait.LINKED_TO_PLAYER) && menu.doesViewerOwnChest();
        if (hasPipesSwitch) {
            int pipesSwitchX = hasSlotFilter ? PIPES_SWITCH_NEXT_TO_SLOT_FILTER_X : PIPES_SWITCH_X;
            return pipesSwitchX - BUTTON_STRIDE - 1; // 122 on Enigma (owned), 135 if no slot filter
        }
        if (hasSlotFilter) {
            return SLOT_FILTER_BUTTON_X - BUTTON_STRIDE - 1; // 142 on Living, Treasure, Greed, unowned Enigma
        }
        return SLOT_FILTER_BUTTON_X - 1; // 156 on Hardened, Wooden, Flesh
    }

    private static List<Component> insertTooltip() {
        if (Screen.hasShiftDown()) {
            return List.of(
                    new TextComponent("Insert (Matching)"),
                    new TextComponent("Move matching inventory items into chest").withStyle(ChatFormatting.GRAY)
            );
        }
        return List.of(
                new TextComponent("Insert"),
                new TextComponent("Move inventory items into chest").withStyle(ChatFormatting.GRAY),
                new TextComponent("Hold Shift for matching items only").withStyle(ChatFormatting.DARK_GRAY)
        );
    }
}
