package com.christian.vaulttweaks.wardrobe;

/**
 * Pure-Java layout and slot-selection math for the Wardrobe's player and stored Curios panels.
 * Kept free of Minecraft/Curios types so it can be verified standalone.
 */
public final class WardrobeCuriosLayout {
    public static final int MAX_VISIBLE_ROWS = 9;
    public static final int SLOT_STEP = 18;
    public static final int FIRST_ROW_Y = 18;
    public static final int LEFT_INNER_X = -20;
    public static final int RIGHT_INNER_X = 180;
    public static final int SINGLE_COLUMN_PANEL_WIDTH = 32;
    public static final int PANEL_VERTICAL_PADDING = 16;
    public static final int OFF_SCREEN_Y = -1000;

    private WardrobeCuriosLayout() {
    }

    public record SlotPos(int x, int y, boolean visible) {
    }

    /**
     * Retired Curios slot types (such as Vault's retired compass slot) are hidden unless they
     * still hold an existing item on either the player or the wardrobe, so no item is ever trapped.
     */
    public static boolean shouldIncludeSlot(boolean visible, boolean retired, boolean hasAnyItem) {
        return visible && (!retired || hasAnyItem);
    }

    public static int columnCount(int slotCount) {
        return slotCount > MAX_VISIBLE_ROWS ? 2 : 1;
    }

    public static int rowCount(int slotCount) {
        if (slotCount <= 0) {
            return 0;
        }
        int cols = columnCount(slotCount);
        return (slotCount + cols - 1) / cols;
    }

    public static int visibleRows(int slotCount) {
        return Math.min(MAX_VISIBLE_ROWS, rowCount(slotCount));
    }

    public static boolean canScroll(int slotCount) {
        return rowCount(slotCount) > MAX_VISIBLE_ROWS;
    }

    public static int lastFirstRow(int slotCount) {
        return Math.max(0, rowCount(slotCount) - MAX_VISIBLE_ROWS);
    }

    public static int clampFirstRow(int slotCount, int requestedRow) {
        return Math.max(0, Math.min(requestedRow, lastFirstRow(slotCount)));
    }

    public static int scrollFractionToRow(int slotCount, float scrollFraction) {
        float clamped = Math.max(0.0f, Math.min(1.0f, scrollFraction));
        return Math.round(clamped * lastFirstRow(slotCount));
    }

    public static int panelWidth(int columnCount) {
        int cols = Math.max(1, columnCount);
        return SINGLE_COLUMN_PANEL_WIDTH + (cols - 1) * SLOT_STEP;
    }

    public static int panelHeight(int visibleRows) {
        return Math.max(0, visibleRows) * SLOT_STEP + PANEL_VERTICAL_PADDING;
    }

    /**
     * Computes a slot's container-relative position for either the left (player) or right (stored)
     * Curios panel. Left panels mirror VaultCuriosPanel (outer column at -38, inner column at -20);
     * right panels expand outward (inner column at 180, outer column at 198).
     */
    public static SlotPos slotPosition(boolean rightSide, int entryIndex, int columnCount, int firstVisibleRow) {
        int cols = Math.max(1, columnCount);
        int row = entryIndex / cols;
        int col = entryIndex % cols;
        int x = rightSide
                ? RIGHT_INNER_X + col * SLOT_STEP
                : LEFT_INNER_X - (cols - 1 - col) * SLOT_STEP;
        boolean visible = row >= firstVisibleRow && row < firstVisibleRow + MAX_VISIBLE_ROWS;
        int y = visible ? FIRST_ROW_Y + (row - firstVisibleRow) * SLOT_STEP : OFF_SCREEN_Y;
        return new SlotPos(x, y, visible);
    }
}
