package com.christian.vaulttweaks.wardrobe;

/**
 * Exposes Wardrobe extra-slot layout metadata from {@code WardrobeContainer.Gear} to
 * {@code WardrobeScreen.Gear} without coupling the screen mixin to container internals.
 */
public interface WardrobeExtraSlotsAccess {
    boolean vaulttweaks$isExtraSlotsActive();

    int vaulttweaks$getCurioColumnCount();
}
