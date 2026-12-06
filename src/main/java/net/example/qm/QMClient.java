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
import net.minecraft.registry.tag.FluidTags;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class QMClient implements ClientModInitializer {
    private static final Identifier SPEED_ID = Identifier.of("qm", "speed");
    private static final Identifier REACH_ID = Identifier.of("qm", "reach");
    private static final String[] ARROWS = {"\u2191", "\u2197", "\u2192", "\u2198", "\u2193", "\u2199", "\u2190", "\u2196"};
    private boolean wasDown;
    private boolean wasJesusKey;

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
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
        if (State.esp) espHud(mc, p);
    }

    // Walk on water: hold the player at the surface unless sneaking or jumping.
    private void jesus(MinecraftClient mc, ClientPlayerEntity p) {
        if (p.isSneaking() || mc.options.jumpKey.isPressed()) return;
        BlockPos feet = p.getBlockPos();
        boolean inWater = mc.world.getFluidState(feet).isIn(FluidTags.WATER);
        boolean aboveWater = mc.world.getFluidState(feet.up()).isIn(FluidTags.WATER);
        boolean belowWater = mc.world.getFluidState(feet.down()).isIn(FluidTags.WATER);
        double frac = p.getY() - feet.getY();
        Vec3d v = p.getVelocity();
        if (inWater && aboveWater) {
            p.setVelocity(v.x, 0.2, v.z);           // submerged: rise
        } else if (inWater) {
            p.setVelocity(v.x, frac < 0.8 ? 0.12 : 0.0, v.z); // at the surface: hold
        } else if (belowWater && frac < 0.2) {
            p.setVelocity(v.x, 0.0, v.z);
        }
    }

    // ESP: players glow through walls (see EntityMixin) and the nearest ones are
    // listed above your hotbar with a direction arrow and distance.
    private void espHud(MinecraftClient mc, ClientPlayerEntity p) {
        List<PlayerEntity> near = new ArrayList<>();
        for (PlayerEntity o : mc.world.getPlayers()) {
            if (o != p && o.distanceTo(p) <= State.espRange) near.add(o);
        }
        if (near.isEmpty()) return;
        near.sort(Comparator.comparingDouble(o -> o.distanceTo(p)));
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < Math.min(3, near.size()); i++) {
            PlayerEntity o = near.get(i);
            double dx = o.getX() - p.getX();
            double dz = o.getZ() - p.getZ();
            float yawTo = (float) Math.toDegrees(Math.atan2(-dx, dz));
            float diff = MathHelper.wrapDegrees(yawTo - p.getYaw());
            int idx = Math.floorMod(Math.round(diff / 45f), 8);
            if (i > 0) sb.append("   ");
            sb.append(o.getName().getString()).append(' ').append(ARROWS[idx])
              .append(' ').append(Math.round(o.distanceTo(p))).append('m');
        }
        mc.inGameHud.setOverlayMessage(Text.literal(sb.toString()), false);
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
