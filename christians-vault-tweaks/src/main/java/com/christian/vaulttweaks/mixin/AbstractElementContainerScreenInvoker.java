package com.christian.vaulttweaks.mixin;

import iskallia.vault.client.gui.framework.element.spi.IElement;
import iskallia.vault.client.gui.framework.screen.AbstractElementContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(value = AbstractElementContainerScreen.class, remap = false)
public interface AbstractElementContainerScreenInvoker {
    @Invoker(value = "addElement", remap = false)
    <E extends IElement> E vaulttweaks$addElement(E element);
}
