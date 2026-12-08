package net.example.qm.mixin;

import net.example.qm.State;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.tag.ItemTags;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public class EntityMixin {
    // Bigger hitboxes, only while holding a sword or axe so mining/placing is unaffected.
    @Inject(method = "getTargetingMargin", at = @At("HEAD"), cancellable = true)
    private void qm$margin(CallbackInfoReturnable<Float> cir) {
        if (State.hitbox <= 0 || !((Object) this instanceof LivingEntity le)) return;
        ClientPlayerEntity me = MinecraftClient.getInstance().player;
        if (me == null || le == me) return;
        ItemStack held = me.getMainHandStack();
        if (held.isIn(ItemTags.SWORDS) || held.isIn(ItemTags.AXES)) {
            cir.setReturnValue((float) State.hitbox);
        }
    }

    // ESP: outline other players through walls.
    @Inject(method = "isGlowing", at = @At("HEAD"), cancellable = true)
    private void qm$glow(CallbackInfoReturnable<Boolean> cir) {
        if (!State.esp || !((Object) this instanceof PlayerEntity other)) return;
        ClientPlayerEntity me = MinecraftClient.getInstance().player;
        if (me != null && other != me && other.distanceTo(me) <= State.espRange) {
            cir.setReturnValue(true);
        }
    }

    // Spider: cobwebs (and other "stuck" blocks) don't slow you down.
    @Inject(method = "slowMovement", at = @At("HEAD"), cancellable = true, require = 0)
    private void qm$web(CallbackInfo ci) {
        if (State.noWeb && (Object) this == MinecraftClient.getInstance().player) {
            ci.cancel();
        }
    }
}
