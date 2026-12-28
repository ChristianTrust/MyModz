package com.christian.vaulttweaks.storage;

import com.christian.vaulttweaks.network.PauseNetwork;
import iskallia.vault.container.VaultStorageChestContainer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Client -> server request to sort or insert into an open general Vault Storage Chest.
 */
public final class ServerboundStorageChestActionPacket {
    public enum Action {
        SORT,
        INSERT,
        INSERT_FILTERED
    }

    private final Action action;

    public ServerboundStorageChestActionPacket(Action action) {
        this.action = action;
    }

    public static void send(Action action) {
        PauseNetwork.CHANNEL.sendToServer(new ServerboundStorageChestActionPacket(action));
    }

    public static void encode(ServerboundStorageChestActionPacket msg, FriendlyByteBuf buf) {
        buf.writeEnum(msg.action);
    }

    public static ServerboundStorageChestActionPacket decode(FriendlyByteBuf buf) {
        return new ServerboundStorageChestActionPacket(buf.readEnum(Action.class));
    }

    public static void handle(ServerboundStorageChestActionPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer sender = ctx.getSender();
            if (sender == null || sender.isSpectator()) {
                return;
            }
            if (!(sender.containerMenu instanceof VaultStorageChestContainer menu)) {
                return;
            }
            if (!StorageChestHelper.isGeneralStorageChest(menu.getKind())) {
                return;
            }
            if (!menu.stillValid(sender)) {
                return;
            }
            switch (msg.action) {
                case SORT -> {
                    if (StorageChestConfig.isGeneralChestSortEnabled()) {
                        GeneralStorageChestSorter.sort(sender, menu);
                    }
                }
                case INSERT -> {
                    if (StorageChestConfig.isGeneralChestInsertEnabled()) {
                        GeneralStorageChestInserter.insert(sender, menu, false);
                    }
                }
                case INSERT_FILTERED -> {
                    if (StorageChestConfig.isGeneralChestInsertEnabled()) {
                        GeneralStorageChestInserter.insert(sender, menu, true);
                    }
                }
            }
        });
        ctx.setPacketHandled(true);
    }
}
