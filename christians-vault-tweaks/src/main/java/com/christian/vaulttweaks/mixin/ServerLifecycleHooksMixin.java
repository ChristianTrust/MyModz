package com.christian.vaulttweaks.mixin;

import com.christian.vaulttweaks.LegacySettingsMigration;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.LevelResource;
import net.minecraftforge.server.ServerLifecycleHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Forge loads SERVER configs at the start of handleServerAboutToStart and only then posts
 * ServerAboutToStartEvent, so the migration has to run before that method loads them.
 */
@Mixin(value = ServerLifecycleHooks.class, remap = false)
public abstract class ServerLifecycleHooksMixin {
    @Inject(
            method = "handleServerAboutToStart(Lnet/minecraft/server/MinecraftServer;)Z",
            at = @At("HEAD"),
            remap = false
    )
    private static void vaulttweaks$migrateServerConfig(MinecraftServer server, CallbackInfoReturnable<Boolean> cir) {
        LegacySettingsMigration.migrateServerConfig(server.getWorldPath(new LevelResource("serverconfig")));
    }
}
