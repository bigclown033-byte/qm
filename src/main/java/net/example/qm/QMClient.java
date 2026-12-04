package net.example.qm;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

public class QMClient implements ClientModInitializer {
    private static final Identifier SPEED_ID = Identifier.of("qm", "speed");
    private static final Identifier REACH_ID = Identifier.of("qm", "reach");
    private boolean wasDown;

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    private void tick(MinecraftClient mc) {
        // Raw key poll: nothing is registered in the Controls menu.
        boolean down = GLFW.glfwGetKey(mc.getWindow().getHandle(), GLFW.GLFW_KEY_4) == GLFW.GLFW_PRESS;
        if (down && !wasDown && mc.currentScreen == null && mc.player != null) {
            mc.setScreen(new ModMenu());
        }
        wasDown = down;

        ClientPlayerEntity p = mc.player;
        if (p == null || mc.world == null) return;

        setMod(p, EntityAttributes.MOVEMENT_SPEED, SPEED_ID, State.speed - 1.0,
                EntityAttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        setMod(p, EntityAttributes.ENTITY_INTERACTION_RANGE, REACH_ID, State.reach - 3.0,
                EntityAttributeModifier.Operation.ADD_VALUE);

        if (State.escape) {
            PlayerEntity nearest = null;
            double best = State.escapeRadius;
            for (PlayerEntity other : mc.world.getPlayers()) {
                if (other == p) continue;
                double d = other.distanceTo(p);
                if (d < best) { best = d; nearest = other; }
            }
            if (nearest != null) {
                // Rapid fly directly away from the closest player.
                Vec3d away = new Vec3d(p.getX() - nearest.getX(), 0, p.getZ() - nearest.getZ());
                Vec3d flat = new Vec3d(away.x, 0, away.z);
                if (flat.lengthSquared() < 1.0E-4) flat = new Vec3d(1, 0, 0);
                flat = flat.normalize().multiply(State.escapeSpeed);
                p.setVelocity(flat.x, State.escapeLift, flat.z);
            }
        }
    }

    private void setMod(PlayerEntity p, RegistryEntry<EntityAttribute> attr, Identifier id,
                        double amount, EntityAttributeModifier.Operation op) {
        EntityAttributeInstance inst = p.getAttributeInstance(attr);
        if (inst == null) return;
        inst.removeModifier(id);
        if (Math.abs(amount) > 0.001) {
            inst.addTemporaryModifier(new EntityAttributeModifier(id, amount, op));
        }
    }
}
