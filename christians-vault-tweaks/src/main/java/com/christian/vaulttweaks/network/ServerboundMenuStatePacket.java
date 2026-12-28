package com.christian.vaulttweaks.network;

import com.christian.vaulttweaks.server.MenuPauseManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Sent by a client only when its "is a pause screen/overlay open" state changes. */
public class ServerboundMenuStatePacket {
    private final boolean menuOpen;

    public ServerboundMenuStatePacket(boolean menuOpen) {
        this.menuOpen = menuOpen;
    }

    public static void encode(ServerboundMenuStatePacket packet, FriendlyByteBuf buf) {
        buf.writeBoolean(packet.menuOpen);
    }

    public static ServerboundMenuStatePacket decode(FriendlyByteBuf buf) {
        return new ServerboundMenuStatePacket(buf.readBoolean());
    }

    public static void handle(ServerboundMenuStatePacket packet, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer sender = ctx.getSender();
            if (sender != null) {
                MenuPauseManager.setPlayerMenuOpen(sender.getUUID(), packet.menuOpen);
            }
        });
        ctx.setPacketHandled(true);
    }
}
