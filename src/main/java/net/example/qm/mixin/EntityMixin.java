package net.example.qm.mixin;

import net.example.qm.State;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public class EntityMixin {
    @Inject(method = "getTargetingMargin", at = @At("HEAD"), cancellable = true)
    private void qm$margin(CallbackInfoReturnable<Float> cir) {
        if (State.hitbox > 0 && (Object) this instanceof LivingEntity le
                && le != MinecraftClient.getInstance().player) {
            cir.setReturnValue((float) State.hitbox);
        }
    }
}
