package net.example.qm;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

public class QMClient implements ClientModInitializer {
    private static final Identifier SPEED_ID = Identifier.of("qm", "speed");
    private static final Identifier REACH_ID = Identifier.of("qm", "reach");
    private boolean wasDown;
    private boolean wasJesusKey;

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
        HudRenderCallback.EVENT.register(Tracers::render);
    }

    private void tick(MinecraftClient mc) {
        long w = mc.getWindow().getHandle();

        // Menu key: raw poll, nothing is registered in the Controls menu.
        boolean down = GLFW.glfwGetKey(w, GLFW.GLFW_KEY_4) == GLFW.GLFW_PRESS;
        if (down && !wasDown && mc.currentScreen == null && mc.player != null) {
            mc.setScreen(new ModMenu());
        }
        wasDown = down;

        // Keybind capture for the Jesus toggle (started from the menu).
        if (State.listening) {
            for (int k = GLFW.GLFW_KEY_SPACE; k <= GLFW.GLFW_KEY_LAST; k++) {
                if (GLFW.glfwGetKey(w, k) == GLFW.GLFW_PRESS) {
                    if (k != GLFW.GLFW_KEY_ESCAPE) State.jesusKey = k;
                    State.listening = false;
                    wasJesusKey = true;
                    break;
                }
            }
        } else if (State.jesusKey > 0) {
            boolean d = GLFW.glfwGetKey(w, State.jesusKey) == GLFW.GLFW_PRESS;
            if (d && !wasJesusKey && mc.currentScreen == null) State.jesus = !State.jesus;
            wasJesusKey = d;
        }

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
                Vec3d flat = new Vec3d(p.getX() - nearest.getX(), 0, p.getZ() - nearest.getZ());
                if (flat.lengthSquared() < 1.0E-4) flat = new Vec3d(1, 0, 0);
                flat = flat.normalize().multiply(State.escapeSpeed);
                p.setVelocity(flat.x, State.escapeLift, flat.z);
            }
        }

        if (State.jesus) jesus(mc, p);
    }

    // Walk on water. Jesus controls your movement on the surface itself, so the Speed slider applies there too.
    private void jesus(MinecraftClient mc, ClientPlayerEntity p) {
        BlockPos feet = p.getBlockPos();
        boolean inWater = mc.world.getFluidState(feet).isIn(FluidTags.WATER);
        boolean aboveWater = mc.world.getFluidState(feet.up()).isIn(FluidTags.WATER);
        boolean belowWater = mc.world.getFluidState(feet.down()).isIn(FluidTags.WATER);
        double frac = p.getY() - feet.getY();
        Vec3d v = p.getVelocity();

        if (inWater && aboveWater) {                 // submerged: rise to the surface
            p.setVelocity(v.x, 0.2, v.z);
            return;
        }
        boolean hold = inWater || (belowWater && frac < 0.2);
        if (!hold) return;
        if (v.y > 0.25) return;                       // you jumped: let the jump happen

        double vy = inWater ? (frac < 0.8 ? 0.12 : 0.0) : 0.0;
        double[] h = walk(mc, p);
        p.setVelocity(h[0], vy, h[1]);
    }

    // Horizontal velocity from the movement keys, at walking speed times the Speed slider.
    private double[] walk(MinecraftClient mc, ClientPlayerEntity p) {
        double fwd = (mc.options.forwardKey.isPressed() ? 1 : 0) - (mc.options.backKey.isPressed() ? 1 : 0);
        double side = (mc.options.rightKey.isPressed() ? 1 : 0) - (mc.options.leftKey.isPressed() ? 1 : 0);
        if (fwd == 0 && side == 0) return new double[]{0, 0};
        double yaw = Math.toRadians(p.getYaw());
        double x = -Math.sin(yaw) * fwd + -Math.cos(yaw) * side;
        double z = Math.cos(yaw) * fwd + -Math.sin(yaw) * side;
        double len = Math.hypot(x, z);
        if (len < 1.0E-6) return new double[]{0, 0};
        double speed = 0.2158 * State.speed;
        if (p.isSprinting()) speed *= 1.3;
        if (p.isSneaking()) speed *= 0.3;
        return new double[]{x / len * speed, z / len * speed};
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
