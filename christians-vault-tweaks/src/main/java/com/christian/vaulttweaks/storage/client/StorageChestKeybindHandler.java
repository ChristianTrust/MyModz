package com.christian.vaulttweaks.storage.client;

import com.christian.vaulttweaks.VaultTweaksMod;
import com.christian.vaulttweaks.storage.ServerboundStorageChestActionPacket;
import com.christian.vaulttweaks.storage.StorageChestConfig;
import com.christian.vaulttweaks.storage.StorageChestHelper;
import iskallia.vault.client.gui.framework.element.NineSliceTextInputElement;
import iskallia.vault.client.gui.screen.block.VaultStorageChestScreen;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.client.settings.KeyModifier;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;

/**
 * Optionally hooks Quark 3.2-358's registered keybinds ("quark.keybind.sort_container" and
 * "quark.keybind.transfer_insert") while one of the 7 general VaultStorageChestScreen kinds is open.
 *
 * <ul>
 *   <li>Reads Quark's registered KeyMappings directly from Minecraft's Options#keyMappings array,
 *       so there is zero compile-time or runtime dependency on Quark.</li>
 *   <li>Mirrors Quark's InventoryButtonHandler modifier matching: checks key/mouse match plus
 *       (keyModifier == NONE || keyModifier.isActive(GUI)), so holding Shift with transfer_insert
 *       still matches even when transfer_insert has KeyModifier.NONE.</li>
 *   <li>Runs at EventPriority.HIGH and cancels the event when handled so Quark's own NORMAL-priority
 *       handler never also runs on these screens even if a user whitelisted the screen in Quark.</li>
 * </ul>
 */
@Mod.EventBusSubscriber(modid = VaultTweaksMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class StorageChestKeybindHandler {
    private static final String QUARK_SORT_CONTAINER = "quark.keybind.sort_container";
    private static final String QUARK_TRANSFER_INSERT = "quark.keybind.transfer_insert";

    private StorageChestKeybindHandler() {
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onKeyPressedPost(ScreenEvent.KeyboardKeyPressedEvent.Post event) {
        if (!(event.getScreen() instanceof VaultStorageChestScreen screen)) {
            return;
        }
        if (!StorageChestHelper.isGeneralStorageChest(screen.getMenu().getKind())) {
            return;
        }
        if (isTypingInTextField(screen)) {
            return;
        }

        int keyCode = event.getKeyCode();
        int scanCode = event.getScanCode();

        if (StorageChestConfig.isGeneralChestSortEnabled()) {
            KeyMapping sortKey = findKeyMapping(QUARK_SORT_CONTAINER);
            if (matchesKey(sortKey, keyCode, scanCode)) {
                ServerboundStorageChestActionPacket.send(ServerboundStorageChestActionPacket.Action.SORT);
                event.setCanceled(true);
                return;
            }
        }

        if (StorageChestConfig.isGeneralChestInsertEnabled()) {
            KeyMapping insertKey = findKeyMapping(QUARK_TRANSFER_INSERT);
            if (matchesKey(insertKey, keyCode, scanCode)) {
                ServerboundStorageChestActionPacket.Action action = Screen.hasShiftDown()
                        ? ServerboundStorageChestActionPacket.Action.INSERT_FILTERED
                        : ServerboundStorageChestActionPacket.Action.INSERT;
                ServerboundStorageChestActionPacket.send(action);
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onMouseClickedPre(ScreenEvent.MouseClickedEvent.Pre event) {
        if (!(event.getScreen() instanceof VaultStorageChestScreen screen)) {
            return;
        }
        if (!StorageChestHelper.isGeneralStorageChest(screen.getMenu().getKind())) {
            return;
        }
        if (isTypingInTextField(screen)) {
            return;
        }

        int button = event.getButton();

        if (StorageChestConfig.isGeneralChestSortEnabled()) {
            KeyMapping sortKey = findKeyMapping(QUARK_SORT_CONTAINER);
            if (matchesMouse(sortKey, button)) {
                ServerboundStorageChestActionPacket.send(ServerboundStorageChestActionPacket.Action.SORT);
                event.setCanceled(true);
                return;
            }
        }

        if (StorageChestConfig.isGeneralChestInsertEnabled()) {
            KeyMapping insertKey = findKeyMapping(QUARK_TRANSFER_INSERT);
            if (matchesMouse(insertKey, button)) {
                ServerboundStorageChestActionPacket.Action action = Screen.hasShiftDown()
                        ? ServerboundStorageChestActionPacket.Action.INSERT_FILTERED
                        : ServerboundStorageChestActionPacket.Action.INSERT;
                ServerboundStorageChestActionPacket.send(action);
                event.setCanceled(true);
            }
        }
    }

    @Nullable
    private static KeyMapping findKeyMapping(String name) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.options == null || mc.options.keyMappings == null) {
            return null;
        }
        for (KeyMapping mapping : mc.options.keyMappings) {
            if (mapping != null && name.equals(mapping.getName())) {
                return mapping;
            }
        }
        return null;
    }

    private static boolean matchesKey(@Nullable KeyMapping keybind, int keyCode, int scanCode) {
        if (keybind == null || keybind.isUnbound()) {
            return false;
        }
        if (!keybind.matches(keyCode, scanCode)) {
            return false;
        }
        return keybind.getKeyModifier() == KeyModifier.NONE
                || keybind.getKeyModifier().isActive(KeyConflictContext.GUI);
    }

    private static boolean matchesMouse(@Nullable KeyMapping keybind, int button) {
        if (keybind == null || keybind.isUnbound()) {
            return false;
        }
        if (!keybind.matchesMouse(button)) {
            return false;
        }
        return keybind.getKeyModifier() == KeyModifier.NONE
                || keybind.getKeyModifier().isActive(KeyConflictContext.GUI);
    }

    private static boolean isTypingInTextField(Screen screen) {
        GuiEventListener focused = screen.getFocused();
        if (focused instanceof EditBox editBox && editBox.canConsumeInput()) {
            return true;
        }
        if (focused instanceof NineSliceTextInputElement<?> textInput && textInput.isFocused()) {
            return true;
        }
        for (GuiEventListener child : screen.children()) {
            if (child instanceof EditBox editBox && editBox.canConsumeInput()) {
                return true;
            }
            if (child instanceof NineSliceTextInputElement<?> textInput && textInput.isFocused()) {
                return true;
            }
        }
        return false;
    }
}
