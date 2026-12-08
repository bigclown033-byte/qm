package net.example.qm;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.MathHelper;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** ESP tracers: a line from the bottom of the screen to each nearby player, with name and distance. */
public class Tracers {
    public static void render(DrawContext ctx, RenderTickCounter tc) {
        if (!State.esp) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        ClientPlayerEntity p = mc.player;
        if (p == null || mc.world == null || mc.currentScreen != null) return;

        List<PlayerEntity> near = new ArrayList<>();
        for (PlayerEntity o : mc.world.getPlayers()) {
            if (o != p && !o.isSpectator() && o.distanceTo(p) <= State.espRange) near.add(o);
        }
        if (near.isEmpty()) return;
        near.sort(Comparator.comparingDouble(o -> o.distanceTo(p)));

        int w = ctx.getScaledWindowWidth();
        int h = ctx.getScaledWindowHeight();
        double fov = Math.toRadians(mc.options.getFov().getValue());
        double tanHalf = Math.tan(fov / 2.0);
        double aspect = (double) w / (double) h;

        double yaw = Math.toRadians(p.getYaw());
        double pitch = Math.toRadians(p.getPitch());
        // Camera basis vectors
        double fx = -Math.sin(yaw) * Math.cos(pitch), fy = -Math.sin(pitch), fz = Math.cos(yaw) * Math.cos(pitch);
        double rx = -Math.cos(yaw), ry = 0, rz = -Math.sin(yaw);
        double ux = ry * fz - rz * fy, uy = rz * fx - rx * fz, uz = rx * fy - ry * fx;

        double ex = p.getX(), ey = p.getEyeY(), ez = p.getZ();

        for (int i = 0; i < Math.min(8, near.size()); i++) {
            PlayerEntity o = near.get(i);
            double dx = o.getX() - ex;
            double dy = o.getY() + o.getHeight() * 0.5 - ey;
            double dz = o.getZ() - ez;
            double cx = dx * rx + dy * ry + dz * rz;
            double cy = dx * ux + dy * uy + dz * uz;
            double cz = dx * fx + dy * fy + dz * fz;

            double nx, ny;
            if (cz > 0.05) {
                nx = cx / (cz * tanHalf * aspect);
                ny = cy / (cz * tanHalf);
            } else {
                // Behind you: push the point out toward the screen edge in that direction.
                double len = Math.hypot(cx, cy);
                if (len < 1.0E-6) { cx = 0; cy = -1; len = 1; }
                nx = cx / len * 10.0;
                ny = cy / len * 10.0;
            }
            nx = MathHelper.clamp(nx, -0.97, 0.97);
            ny = MathHelper.clamp(ny, -0.95, 0.95);

            int sx = (int) ((w / 2.0) * (1.0 + nx));
            int sy = (int) ((h / 2.0) * (1.0 - ny));

            int color = 0xFFFF3030;
            line(ctx, w / 2, h - 1, sx, sy, color);

            String label = o.getName().getString() + " " + Math.round(o.distanceTo(p)) + "m";
            int tw = mc.textRenderer.getWidth(label);
            int tx = MathHelper.clamp(sx - tw / 2, 2, Math.max(2, w - tw - 2));
            int ty = MathHelper.clamp(sy - 12, 2, h - 12);
            ctx.drawTextWithShadow(mc.textRenderer, label, tx, ty, 0xFFFFFFFF);
        }
    }

    private static void line(DrawContext ctx, int x1, int y1, int x2, int y2, int color) {
        int dx = x2 - x1, dy = y2 - y1;
        int steps = Math.max(Math.abs(dx), Math.abs(dy));
        if (steps == 0) return;
        for (int i = 0; i <= steps; i += 2) {
            int x = x1 + dx * i / steps;
            int y = y1 + dy * i / steps;
            ctx.fill(x, y, x + 2, y + 2, color);
        }
    }
}
