package net.example.qm;

import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.function.BooleanSupplier;
import java.util.function.DoubleConsumer;

public class ModMenu extends Screen {
    private ButtonWidget keyBtn;

    public ModMenu() { super(Text.literal("Menu")); }

    @Override
    protected void init() {
        int lx = this.width / 2 - 205;
        int rx = this.width / 2 + 5;
        int y = this.height / 2 - 96;

        // Left column
        addDrawableChild(new Opt(lx, y, 200, "Speed", 1, 5, State.speed, v -> State.speed = v));
        addDrawableChild(new Opt(lx, y + 24, 200, "Hitbox (sword/axe)", 0, 2, State.hitbox, v -> State.hitbox = v));
        addDrawableChild(new Opt(lx, y + 48, 200, "Reach", 3, 6, State.reach, v -> State.reach = v));
        addDrawableChild(toggle(lx, y + 72, "Auto Crit", () -> State.autoCrit, () -> State.autoCrit = !State.autoCrit));
        addDrawableChild(toggle(lx, y + 96, "Escape", () -> State.escape, () -> State.escape = !State.escape));
        addDrawableChild(new Opt(lx, y + 120, 200, "Escape radius", 2, 20, State.escapeRadius, v -> State.escapeRadius = v));
        addDrawableChild(new Opt(lx, y + 144, 200, "Escape speed", 0.5, 3, State.escapeSpeed, v -> State.escapeSpeed = v));
        addDrawableChild(new Opt(lx, y + 168, 200, "Escape lift", 0, 1, State.escapeLift, v -> State.escapeLift = v));

        // Right column
        addDrawableChild(toggle(rx, y, "ESP", () -> State.esp, () -> State.esp = !State.esp));
        addDrawableChild(new Opt(rx, y + 24, 200, "ESP range", 16, 128, State.espRange, v -> State.espRange = v));
        addDrawableChild(toggle(rx, y + 48, "Jesus", () -> State.jesus, () -> State.jesus = !State.jesus));
        keyBtn = ButtonWidget.builder(keyLabel(), b -> {
            State.listening = true;
            b.setMessage(keyLabel());
        }).dimensions(rx, y + 72, 200, 20).build();
        addDrawableChild(keyBtn);
        addDrawableChild(toggle(rx, y + 96, "Spider (no webs)", () -> State.noWeb, () -> State.noWeb = !State.noWeb));
    }

    @Override
    public void tick() {
        super.tick();
        if (keyBtn != null) keyBtn.setMessage(keyLabel());
    }

    private static Text keyLabel() {
        if (State.listening) return Text.literal("Jesus key: press a key...");
        if (State.jesusKey <= 0) return Text.literal("Jesus key: not set");
        String n = GLFW.glfwGetKeyName(State.jesusKey, GLFW.glfwGetKeyScancode(State.jesusKey));
        return Text.literal("Jesus key: " + (n != null ? n.toUpperCase() : "code " + State.jesusKey));
    }

    private static ButtonWidget toggle(int x, int y, String name, BooleanSupplier get, Runnable flip) {
        return ButtonWidget.builder(label(name, get.getAsBoolean()), b -> {
            flip.run();
            b.setMessage(label(name, get.getAsBoolean()));
        }).dimensions(x, y, 200, 20).build();
    }

    private static Text label(String n, boolean on) {
        return Text.literal(n + ": " + (on ? "ON" : "OFF"));
    }

    private static class Opt extends SliderWidget {
        private final String label;
        private final double min, max;
        private final DoubleConsumer set;

        Opt(int x, int y, int w, String label, double min, double max, double cur, DoubleConsumer set) {
            super(x, y, w, 20, Text.empty(), (cur - min) / (max - min));
            this.label = label; this.min = min; this.max = max; this.set = set;
            updateMessage();
        }

        private double val() { return min + (max - min) * this.value; }

        @Override protected void updateMessage() {
            setMessage(Text.literal(label + ": " + String.format("%.1f", val())));
        }

        @Override protected void applyValue() { set.accept(val()); }
    }
}
