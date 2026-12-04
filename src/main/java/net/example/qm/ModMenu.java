package net.example.qm;

import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.SliderWidget;
import net.minecraft.text.Text;

import java.util.function.DoubleConsumer;

public class ModMenu extends Screen {
    public ModMenu() { super(Text.literal("Menu")); }

    @Override
    protected void init() {
        int x = this.width / 2 - 100;
        int y = this.height / 2 - 100;

        addDrawableChild(new Opt(x, y, 200, "Speed", 1, 5, State.speed, v -> State.speed = v));
        addDrawableChild(new Opt(x, y + 24, 200, "Hitbox", 0, 2, State.hitbox, v -> State.hitbox = v));
        addDrawableChild(new Opt(x, y + 48, 200, "Reach", 3, 6, State.reach, v -> State.reach = v));

        addDrawableChild(ButtonWidget.builder(label("Auto Crit", State.autoCrit), b -> {
            State.autoCrit = !State.autoCrit;
            b.setMessage(label("Auto Crit", State.autoCrit));
        }).dimensions(x, y + 72, 200, 20).build());

        addDrawableChild(ButtonWidget.builder(label("Escape", State.escape), b -> {
            State.escape = !State.escape;
            b.setMessage(label("Escape", State.escape));
        }).dimensions(x, y + 96, 200, 20).build());

        addDrawableChild(new Opt(x, y + 120, 200, "Escape radius", 2, 20, State.escapeRadius,
                v -> State.escapeRadius = v));

        addDrawableChild(new Opt(x, y + 144, 200, "Escape speed", 0.5, 3, State.escapeSpeed,
                v -> State.escapeSpeed = v));
        addDrawableChild(new Opt(x, y + 168, 200, "Escape lift", 0, 1, State.escapeLift,
                v -> State.escapeLift = v));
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
