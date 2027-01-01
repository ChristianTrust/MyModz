package com.christian.vaulttweaks.wardrobe;

import iskallia.vault.container.CurioContainerHandler;

import java.util.List;

/**
 * Replaces Vault's single-column, slot-clearing {@link CurioContainerHandler} inside
 * {@code WardrobeContainer.Gear}. All player and stored Curios slots remain permanently registered
 * in the menu (preserving slot indices on both client and server), and any overflow beyond 18 slots
 * scrolls both panels synchronously by repositioning slots instead of mutating {@code menu.slots}.
 */
public final class WardrobeCurioPanelHandler extends CurioContainerHandler {
    private final List<WardrobeCurioTabSlot> playerSlots;
    private final List<WardrobeCurioTabSlot> storedSlots;
    private final int slotCount;
    private final int columnCount;
    private final int visibleRows;
    private int firstVisibleRow;

    public WardrobeCurioPanelHandler(
            IContainerAccess containerAccess,
            int slotStartIndex,
            List<WardrobeCurioTabSlot> playerSlots,
            List<WardrobeCurioTabSlot> storedSlots
    ) {
        super(containerAccess, slotStartIndex, WardrobeCuriosLayout.LEFT_INNER_X, WardrobeCuriosLayout.FIRST_ROW_Y, WardrobeCuriosLayout.MAX_VISIBLE_ROWS);
        this.playerSlots = List.copyOf(playerSlots);
        this.storedSlots = List.copyOf(storedSlots);
        this.slotCount = this.playerSlots.size();
        this.columnCount = WardrobeCuriosLayout.columnCount(this.slotCount);
        this.visibleRows = WardrobeCuriosLayout.visibleRows(this.slotCount);
        this.applyRowLayout(0);
    }

    public int getColumnCount() {
        return this.columnCount;
    }

    @Override
    public int getVisibleSlotCount() {
        return this.visibleRows;
    }

    @Override
    public boolean canScroll() {
        return WardrobeCuriosLayout.canScroll(this.slotCount);
    }

    @Override
    public void scrollTo(float pos) {
        int targetRow = WardrobeCuriosLayout.scrollFractionToRow(this.slotCount, pos);
        if (targetRow != this.firstVisibleRow) {
            this.applyRowLayout(targetRow);
        }
    }

    @Override
    public void scrollToIndex(int targetIndex) {
        // Never clear containerAccess.getSlots(); simply reposition existing slots.
        this.applyRowLayout(targetIndex);
    }

    private void applyRowLayout(int targetRow) {
        this.firstVisibleRow = WardrobeCuriosLayout.clampFirstRow(this.slotCount, targetRow);
        for (int i = 0; i < this.playerSlots.size(); i++) {
            WardrobeCuriosLayout.SlotPos left = WardrobeCuriosLayout.slotPosition(false, i, this.columnCount, this.firstVisibleRow);
            this.playerSlots.get(i).moveOrigin(left.x(), left.y());
        }
        for (int i = 0; i < this.storedSlots.size(); i++) {
            WardrobeCuriosLayout.SlotPos right = WardrobeCuriosLayout.slotPosition(true, i, this.columnCount, this.firstVisibleRow);
            this.storedSlots.get(i).moveOrigin(right.x(), right.y());
        }
    }
}
