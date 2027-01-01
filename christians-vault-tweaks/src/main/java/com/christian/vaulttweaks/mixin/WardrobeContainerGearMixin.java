package com.christian.vaulttweaks.mixin;

import com.christian.vaulttweaks.storage.StorageChestConfig;
import com.christian.vaulttweaks.wardrobe.WardrobeCurioPanelHandler;
import com.christian.vaulttweaks.wardrobe.WardrobeCurioTabSlot;
import com.christian.vaulttweaks.wardrobe.WardrobeCuriosLayout;
import com.christian.vaulttweaks.wardrobe.WardrobeEquipmentSlotContainer;
import com.christian.vaulttweaks.wardrobe.WardrobeExtraSlotsAccess;
import iskallia.vault.block.entity.WardrobeTileEntity;
import iskallia.vault.container.CurioContainerHandler;
import iskallia.vault.container.WardrobeContainer;
import iskallia.vault.container.slot.ArmorTabSlot;
import iskallia.vault.container.slot.OffhandTabSlot;
import iskallia.vault.container.spi.AbstractElementContainer;
import iskallia.vault.integration.curios.VaultCuriosSlots;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.NotNull;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;
import top.theillusivec4.curios.api.type.inventory.IDynamicStackHandler;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Expands {@link WardrobeContainer.Gear} so both the player side and the stored side expose every
 * active visible Curios slot (e.g. all 16 active Curios slots in Vault Hunters Remastered 4.0.4)
 * using a 2-column side panel that keeps slot indices stable across client and server.
 */
@Mixin(value = WardrobeContainer.Gear.class, remap = false)
public abstract class WardrobeContainerGearMixin extends WardrobeContainer implements WardrobeExtraSlotsAccess {
    @Shadow(remap = false)
    private CurioContainerHandler curioContainerHandler;
    @Shadow(remap = false)
    protected AbstractElementContainer.SlotIndexRange curioSlotIndexRange;
    @Shadow(remap = false)
    protected AbstractElementContainer.SlotIndexRange armorSlotIndexRange;
    @Shadow(remap = false)
    protected AbstractElementContainer.SlotIndexRange offhandSlotIndexRange;
    @Shadow(remap = false)
    private CurioContainerHandler storedCurioContainerHandler;
    @Shadow(remap = false)
    private AbstractElementContainer.SlotIndexRange storedCurioSlotIndexRange;
    @Shadow(remap = false)
    private AbstractElementContainer.SlotIndexRange storedArmorSlotIndexRange;
    @Shadow(remap = false)
    private AbstractElementContainer.SlotIndexRange storedOffhandSlotIndexRange;

    @Unique
    private boolean vaulttweaks$extraSlotsActive;
    @Unique
    private int vaulttweaks$curioColumnCount = 1;

    protected WardrobeContainerGearMixin(MenuType<?> menuType, int id, Inventory playerInventory, BlockPos pos) {
        super(menuType, id, playerInventory, pos);
    }

    @Override
    public boolean vaulttweaks$isExtraSlotsActive() {
        return this.vaulttweaks$extraSlotsActive;
    }

    @Override
    public int vaulttweaks$getCurioColumnCount() {
        return this.vaulttweaks$curioColumnCount;
    }

    private record CurioSlotSpec(String identifier, int slotIndex, ICurioStacksHandler stacksHandler) {
    }

    @Inject(method = "initSlots(Lnet/minecraft/world/entity/player/Inventory;)I", at = @At("HEAD"), cancellable = true, remap = false)
    private void vaulttweaks$initAllWardrobeSlots(Inventory playerInventory, CallbackInfoReturnable<Integer> cir) {
        if (!StorageChestConfig.isWardrobeExtraSlotsEnabled()) {
            this.vaulttweaks$extraSlotsActive = false;
            this.vaulttweaks$curioColumnCount = 1;
            return;
        }

        int nextSlotIndex = super.initSlots(playerInventory);

        // Player armor (4) + offhand (1)
        int slotIdx = 36;
        for (EquipmentSlot equipmentSlot : EquipmentSlot.values()) {
            if (equipmentSlot.getType() != EquipmentSlot.Type.ARMOR) {
                continue;
            }
            this.addSlot(new ArmorTabSlot(playerInventory, slotIdx++, 8, 72 - equipmentSlot.getIndex() * 18, equipmentSlot, this.player));
            nextSlotIndex++;
        }
        this.armorSlotIndexRange = new AbstractElementContainer.SlotIndexRange(this.hotbarSlotIndexRange.end(), nextSlotIndex);

        this.addSlot(new OffhandTabSlot(playerInventory, 40, 8, 90));
        this.offhandSlotIndexRange = new AbstractElementContainer.SlotIndexRange(this.armorSlotIndexRange.end(), ++nextSlotIndex);

        // Collect all active visible Curios slots on the player (in Curios map order).
        List<CurioSlotSpec> curioSpecs = new ArrayList<>();
        Map<String, ICurioStacksHandler> curioMap = CuriosApi.getCuriosHelper()
                .getCuriosHandler(this.player)
                .resolve()
                .map(ICuriosItemHandler::getCurios)
                .orElse(Map.of());

        for (Map.Entry<String, ICurioStacksHandler> entry : curioMap.entrySet()) {
            String identifier = entry.getKey();
            ICurioStacksHandler stacksHandler = entry.getValue();
            boolean visible = stacksHandler.isVisible();
            boolean retired = VaultCuriosSlots.isRetiredSlotType(identifier);
            IDynamicStackHandler stacks = stacksHandler.getStacks();
            for (int i = 0; i < stacks.getSlots(); i++) {
                boolean hasAnyItem = !stacks.getStackInSlot(i).isEmpty()
                        || !this.tileEntity.getCurio(identifier, i).isEmpty();
                if (WardrobeCuriosLayout.shouldIncludeSlot(visible, retired, hasAnyItem)) {
                    curioSpecs.add(new CurioSlotSpec(identifier, i, stacksHandler));
                }
            }
        }

        // Player Curios slots
        int playerCurioStart = nextSlotIndex;
        List<WardrobeCurioTabSlot> playerCurioSlots = new ArrayList<>(curioSpecs.size());
        for (CurioSlotSpec spec : curioSpecs) {
            WardrobeCurioTabSlot slot = new WardrobeCurioTabSlot(
                    this.player,
                    spec.stacksHandler().getStacks(),
                    spec.slotIndex(),
                    spec.identifier(),
                    WardrobeCuriosLayout.LEFT_INNER_X,
                    WardrobeCuriosLayout.FIRST_ROW_Y,
                    spec.stacksHandler().getRenders(),
                    null
            );
            this.addSlot(slot);
            playerCurioSlots.add(slot);
            nextSlotIndex++;
        }
        this.curioSlotIndexRange = new AbstractElementContainer.SlotIndexRange(this.offhandSlotIndexRange.end(), nextSlotIndex);

        // Stored armor (4) + stored offhand (1)
        slotIdx = 0;
        for (EquipmentSlot equipmentSlot : EquipmentSlot.values()) {
            if (equipmentSlot.getType() != EquipmentSlot.Type.ARMOR) {
                continue;
            }
            this.addSlot(new ArmorTabSlot(
                    new WardrobeEquipmentSlotContainer(this.tileEntity, equipmentSlot),
                    slotIdx++,
                    152,
                    72 - equipmentSlot.getIndex() * 18,
                    equipmentSlot,
                    this.player
            ) {
                @Override
                public boolean mayPlace(ItemStack itemStack) {
                    return WardrobeContainerGearMixin.this.isOwner() && super.mayPlace(itemStack);
                }

                @Override
                public boolean mayPickup(@NotNull Player pPlayer) {
                    return WardrobeContainerGearMixin.this.isOwner() && super.mayPickup(pPlayer);
                }
            });
            nextSlotIndex++;
        }
        this.storedArmorSlotIndexRange = new AbstractElementContainer.SlotIndexRange(this.curioSlotIndexRange.end(), nextSlotIndex);

        this.addSlot(new OffhandTabSlot(new WardrobeEquipmentSlotContainer(this.tileEntity, EquipmentSlot.OFFHAND), 40, 152, 90) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return WardrobeContainerGearMixin.this.isOwner() && super.mayPlace(stack);
            }

            @Override
            public boolean mayPickup(Player pPlayer) {
                return WardrobeContainerGearMixin.this.isOwner() && super.mayPickup(pPlayer);
            }
        });
        this.storedOffhandSlotIndexRange = new AbstractElementContainer.SlotIndexRange(this.storedArmorSlotIndexRange.end(), ++nextSlotIndex);

        // Stored Curios slots (exact 1:1 mirror of player Curios slots)
        List<WardrobeCurioTabSlot> storedCurioSlots = new ArrayList<>(curioSpecs.size());
        for (CurioSlotSpec spec : curioSpecs) {
            int slotCount = spec.stacksHandler().getStacks().getSlots();
            WardrobeTileEntity.CuriosDynamicStackHandler storedHandler =
                    new WardrobeTileEntity.CuriosDynamicStackHandler(this.tileEntity, spec.identifier(), slotCount);
            WardrobeCurioTabSlot slot = new WardrobeCurioTabSlot(
                    this.player,
                    storedHandler,
                    spec.slotIndex(),
                    spec.identifier(),
                    WardrobeCuriosLayout.RIGHT_INNER_X,
                    WardrobeCuriosLayout.FIRST_ROW_Y,
                    spec.stacksHandler().getRenders(),
                    this.tileEntity
            );
            this.addSlot(slot);
            storedCurioSlots.add(slot);
            nextSlotIndex++;
        }
        this.storedCurioSlotIndexRange = new AbstractElementContainer.SlotIndexRange(this.storedOffhandSlotIndexRange.end(), nextSlotIndex);

        WardrobeCurioPanelHandler panelHandler = new WardrobeCurioPanelHandler(
                CurioContainerHandler.TabContainerAccessDecorator.of(this),
                playerCurioStart,
                playerCurioSlots,
                storedCurioSlots
        );
        this.curioContainerHandler = panelHandler;
        this.storedCurioContainerHandler = panelHandler;
        this.vaulttweaks$extraSlotsActive = true;
        this.vaulttweaks$curioColumnCount = panelHandler.getColumnCount();

        cir.setReturnValue(nextSlotIndex);
    }
}
