package net.example.qm.mixin;

import net.example.qm.State;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayerInteractionManager.class)
public class InteractionMixin {
    @Inject(method = "attackEntity", at = @At("HEAD"))
    private void qm$crit(PlayerEntity player, Entity target, CallbackInfo ci) {
        if (!State.autoCrit) return;
        if (!player.isOnGround() || player.isTouchingWater() || player.isClimbing() || player.hasVehicle()) return;
        ClientPlayNetworkHandler nh = MinecraftClient.getInstance().getNetworkHandler();
        if (nh == null) return;
        double x = player.getX(), y = player.getY(), z = player.getZ();
        nh.sendPacket(new PlayerMoveC2SPacket.PositionAndOnGround(x, y + 0.0625, z, false, player.horizontalCollision));
        nh.sendPacket(new PlayerMoveC2SPacket.PositionAndOnGround(x, y, z, false, player.horizontalCollision));
    }
}
