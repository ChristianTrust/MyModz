import com.christian.vaulttweaks.wardrobe.WardrobeCuriosLayout;

import java.util.HashSet;
import java.util.Set;

/**
 * Standalone plain-Java check of the Wardrobe Curios layout geometry and slot-selection rules.
 * Not part of the mod sources, so it is never packaged into the jar.
 *
 * Run from the christians-vault-tweaks folder:
 *   javac -d /tmp/wardrobe-check src/main/java/com/christian/vaulttweaks/wardrobe/WardrobeCuriosLayout.java tools/WardrobeLayoutCheck.java
 *   java -cp /tmp/wardrobe-check WardrobeLayoutCheck
 */
public final class WardrobeLayoutCheck {
    private static int checks = 0;
    private static int failed = 0;

    private static void check(String label, boolean condition) {
        checks++;
        if (!condition) {
            failed++;
            System.out.println("FAIL: " + label);
        }
    }

    private static void checkEq(String label, int actual, int expected) {
        checks++;
        if (actual != expected) {
            failed++;
            System.out.println("FAIL: " + label + " -> " + actual + " (expected " + expected + ")");
        }
    }

    public static void main(String[] args) {
        // Visibility & retired-slot selection
        check("visible non-retired empty included", WardrobeCuriosLayout.shouldIncludeSlot(true, false, false));
        check("visible non-retired non-empty included", WardrobeCuriosLayout.shouldIncludeSlot(true, false, true));
        check("hidden non-retired excluded", !WardrobeCuriosLayout.shouldIncludeSlot(false, false, true));
        check("retired compass empty excluded", !WardrobeCuriosLayout.shouldIncludeSlot(true, true, false));
        check("retired compass with legacy item included", WardrobeCuriosLayout.shouldIncludeSlot(true, true, true));

        // 0..9 slots stay 1 column, no scroll
        for (int n = 0; n <= 9; n++) {
            checkEq("cols(" + n + ")", WardrobeCuriosLayout.columnCount(n), 1);
            checkEq("rows(" + n + ")", WardrobeCuriosLayout.rowCount(n), n);
            checkEq("visRows(" + n + ")", WardrobeCuriosLayout.visibleRows(n), n);
            check("noScroll(" + n + ")", !WardrobeCuriosLayout.canScroll(n));
            checkEq("panelWidth 1 col", WardrobeCuriosLayout.panelWidth(1), 32);
        }

        // 16 active Curios slots (VH Remastered 4.0.4): 2 cols x 8 rows, no scroll
        checkEq("cols(16)", WardrobeCuriosLayout.columnCount(16), 2);
        checkEq("rows(16)", WardrobeCuriosLayout.rowCount(16), 8);
        checkEq("visRows(16)", WardrobeCuriosLayout.visibleRows(16), 8);
        check("noScroll(16)", !WardrobeCuriosLayout.canScroll(16));
        checkEq("panelWidth 2 cols", WardrobeCuriosLayout.panelWidth(2), 50);
        checkEq("panelHeight 8 rows", WardrobeCuriosLayout.panelHeight(8), 160);

        // Verify all 16 left & right positions are distinct, visible, and inside panel bounds
        Set<String> leftCoords = new HashSet<>();
        Set<String> rightCoords = new HashSet<>();
        for (int i = 0; i < 16; i++) {
            WardrobeCuriosLayout.SlotPos l = WardrobeCuriosLayout.slotPosition(false, i, 2, 0);
            WardrobeCuriosLayout.SlotPos r = WardrobeCuriosLayout.slotPosition(true, i, 2, 0);
            check("left visible " + i, l.visible() && l.y() >= 18 && l.y() <= 144);
            check("right visible " + i, r.visible() && r.y() >= 18 && r.y() <= 144);
            check("left x " + i, l.x() == -38 || l.x() == -20);
            check("right x " + i, r.x() == 180 || r.x() == 198);
            check("left unique " + i, leftCoords.add(l.x() + "," + l.y()));
            check("right unique " + i, rightCoords.add(r.x() + "," + r.y()));
        }

        // 17 and 18 slots: 2 cols x 9 rows, no scroll
        for (int n : new int[] {17, 18}) {
            checkEq("cols(" + n + ")", WardrobeCuriosLayout.columnCount(n), 2);
            checkEq("rows(" + n + ")", WardrobeCuriosLayout.rowCount(n), 9);
            checkEq("visRows(" + n + ")", WardrobeCuriosLayout.visibleRows(n), 9);
            check("noScroll(" + n + ")", !WardrobeCuriosLayout.canScroll(n));
        }

        // 20 slots (custom config overflow): 2 cols x 10 rows, 9 visible, scroll 0..1
        checkEq("cols(20)", WardrobeCuriosLayout.columnCount(20), 2);
        checkEq("rows(20)", WardrobeCuriosLayout.rowCount(20), 10);
        checkEq("visRows(20)", WardrobeCuriosLayout.visibleRows(20), 9);
        check("canScroll(20)", WardrobeCuriosLayout.canScroll(20));
        checkEq("lastFirstRow(20)", WardrobeCuriosLayout.lastFirstRow(20), 1);
        checkEq("clamp(-5)", WardrobeCuriosLayout.clampFirstRow(20, -5), 0);
        checkEq("clamp(99)", WardrobeCuriosLayout.clampFirstRow(20, 99), 1);
        checkEq("scroll 0.0", WardrobeCuriosLayout.scrollFractionToRow(20, 0.0f), 0);
        checkEq("scroll 1.0", WardrobeCuriosLayout.scrollFractionToRow(20, 1.0f), 1);

        WardrobeCuriosLayout.SlotPos row0AtScroll1 = WardrobeCuriosLayout.slotPosition(true, 0, 2, 1);
        check("row 0 hidden at scroll 1", !row0AtScroll1.visible() && row0AtScroll1.y() == WardrobeCuriosLayout.OFF_SCREEN_Y);
        WardrobeCuriosLayout.SlotPos row9AtScroll1 = WardrobeCuriosLayout.slotPosition(true, 18, 2, 1);
        check("row 9 visible at scroll 1", row9AtScroll1.visible() && row9AtScroll1.y() == 18 + 8 * 18);

        System.out.println((failed == 0 ? "ALL PASSED" : "FAILED") + ": " + (checks - failed) + "/" + checks + " checks passed");
        if (failed > 0) {
            System.exit(1);
        }
    }
}
