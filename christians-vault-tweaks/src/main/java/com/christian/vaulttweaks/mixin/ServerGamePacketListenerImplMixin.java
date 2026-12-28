package com.christian.vaulttweaks.mixin;

import com.christian.vaulttweaks.server.MenuPauseManager;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Guards ServerGamePacketListenerImpl while the player is inside a menu-paused vault:
 * <ul>
 *   <li>Resets floating kick counters in tick() (m_9933_) so pausing mid-air does not kick the player.</li>
 *   <li>Ignores movement, vehicle movement, item use, block use, attack/interact, block breaking / drop / swap,
 *       player commands, and arm swing packets AFTER PacketUtils.ensureRunningOnSameThread (m_131359_) has
 *       handed execution to the server thread.</li>
 *   <li>Leaves keep-alive, pong, teleport confirmations, custom payloads (including christiansvaulttweaks:main), chat,
 *       and container close untouched so connections stay alive and the vault can resume.</li>
 * </ul>
 */
@Mixin(value = ServerGamePacketListenerImpl.class, remap = false)
public abstract class ServerGamePacketListenerImplMixin {
    @Shadow(remap = false)
    private int f_9737_; // aboveGroundTickCount

    @Shadow(remap = false)
    private int f_9739_; // aboveGroundVehicleTickCount

    @Inject(method = "m_9933_()V", at = @At("HEAD"), remap = false)
    private void vaulttweaks$resetFloatingCounters(CallbackInfo ci) {
        ServerGamePacketListenerImpl self = (ServerGamePacketListenerImpl) (Object) this;
        if (MenuPauseManager.isPlayerInMenuPausedVault(self.player)) {
            this.f_9737_ = 0;
            this.f_9739_ = 0;
        }
    }

    @Inject(
            method = {
                    "m_7185_(Lnet/minecraft/network/protocol/game/ServerboundMovePlayerPacket;)V",   // handleMovePlayer
                    "m_5659_(Lnet/minecraft/network/protocol/game/ServerboundMoveVehiclePacket;)V",  // handleMoveVehicle
                    "m_5918_(Lnet/minecraft/network/protocol/game/ServerboundPlayerInputPacket;)V",  // handlePlayerInput
                    "m_5938_(Lnet/minecraft/network/protocol/game/ServerboundPaddleBoatPacket;)V",   // handlePaddleBoat
                    "m_6371_(Lnet/minecraft/network/protocol/game/ServerboundUseItemOnPacket;)V",    // handleUseItemOn
                    "m_5760_(Lnet/minecraft/network/protocol/game/ServerboundUseItemPacket;)V",      // handleUseItem
                    "m_6946_(Lnet/minecraft/network/protocol/game/ServerboundInteractPacket;)V",     // handleInteract
                    "m_7502_(Lnet/minecraft/network/protocol/game/ServerboundPlayerActionPacket;)V", // handlePlayerAction
                    "m_5681_(Lnet/minecraft/network/protocol/game/ServerboundPlayerCommandPacket;)V",// handlePlayerCommand
                    "m_7953_(Lnet/minecraft/network/protocol/game/ServerboundSwingPacket;)V"         // handleAnimate
            },
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/network/protocol/PacketUtils;m_131359_(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/server/level/ServerLevel;)V",
                    shift = At.Shift.AFTER
            ),
            cancellable = true,
            remap = false
    )
    private void vaulttweaks$ignoreGameplayPacket(CallbackInfo ci) {
        ServerGamePacketListenerImpl self = (ServerGamePacketListenerImpl) (Object) this;
        if (MenuPauseManager.isPlayerInMenuPausedVault(self.player)) {
            ci.cancel();
        }
    }
}
