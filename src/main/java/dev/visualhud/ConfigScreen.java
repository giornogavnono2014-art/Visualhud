
package dev.visualhud;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

public final class ConfigScreen extends Screen {

    private static final String[] TABS = {
            "Health", "Hitbox", "Target ESP",
            "Inventory", "Target HUD", "Themes"
    };

    private int tab = 0;
    private final Screen parent;

    private final List<Option> options = new ArrayList<>();

    private static final class Option {
        final String name;
        final Supplier<String> value;
        final Consumer<Integer> change;

        Option(String name, Supplier<String> value, Consumer<Integer> change) {
            this.name = name;
            this.value = value;
            this.change = change;
        }
    }

    public ConfigScreen(Screen parent) {
        super(Text.literal("VisualHUD"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        buildOptions();

        int tabWidth = Math.min(88, Math.max(48, (width - 24) / 6));
        int totalWidth = tabWidth * 6;
        int startX = (width - totalWidth) / 2;

        for (int i = 0; i < TABS.length; i++) {
            final int selected = i;

            addDrawableChild(ButtonWidget.builder(
                    Text.literal(TABS[i]),
                    button -> {
                        tab = selected;
                        clearAndInit();
                    }
            ).dimensions(startX + i * tabWidth, 32, tabWidth - 2, 20).build());
        }

        int panelWidth = Math.min(420, width - 30);
        int start = (width - panelWidth) / 2;
        int rowY = 65;
        int rowHeight = 27;

        for (int i = 0; i < options.size(); i++) {
            Option option = options.get(i);
            int y = rowY + i * rowHeight;

            addDrawableChild(ButtonWidget.builder(
                    Text.literal("-"),
                    button -> {
                        option.change.accept(-1);
                        Config.save();
                        clearAndInit();
                    }
            ).dimensions(start, y, 28, 20).build());

            addDrawableChild(ButtonWidget.builder(
                    Text.literal(option.name + ": " + option.value.get()),
                    button -> {
                        option.change.accept(1);
                        Config.save();
                        clearAndInit();
                    }
            ).dimensions(start + 32, y, panelWidth - 92, 20).build());

            addDrawableChild(ButtonWidget.builder(
                    Text.literal("+"),
                    button -> {
                        option.change.accept(1);
                        Config.save();
                        clearAndInit();
                    }
            ).dimensions(start + panelWidth - 56, y, 28, 20).build());
        }

        addDrawableChild(ButtonWidget.builder(
                Text.literal("Reset"),
                button -> {
                    Config.reset();
                    clearAndInit();
                }
        ).dimensions(width / 2 - 100, height - 32, 90, 20).build());

        addDrawableChild(ButtonWidget.builder(
                Text.literal("Done"),
                button -> close()
        ).dimensions(width / 2 + 10, height - 32, 90, 20).build());
    }

    private void buildOptions() {
        options.clear();
        Config c = Config.I;

        switch (tab) {
            case 0 -> {
                bool("Enabled", () -> c.healthEnabled,
                        v -> c.healthEnabled = v);
                bool("Players only", () -> c.healthPlayersOnly,
                        v -> c.healthPlayersOnly = v);
                bool("Show name", () -> c.healthShowName,
                        v -> c.healthShowName = v);
                bool("Show number", () -> c.healthShowNumber,
                        v -> c.healthShowNumber = v);
                bool("Smooth animation", () -> c.healthSmooth,
                        v -> c.healthSmooth = v);
                bool("Absorption", () -> c.healthAbsorption,
                        v -> c.healthAbsorption = v);
                decimal("Scale", () -> c.healthScale,
                        v -> c.healthScale = v, 0.1f, 0.5f, 2.5f);
                integer("Offset Y", () -> c.healthOffsetY,
                        v -> c.healthOffsetY = v, 2, 0, 150);
                color("Health color", () -> c.healthColor,
                        v -> c.healthColor = v);
                color("Trail color", () -> c.healthTrailColor,
                        v -> c.healthTrailColor = v);
                decimal("Target range", () -> c.targetRange,
                        v -> c.targetRange = v, 0.5f, 1f, 6f);
            }

            case 1 -> {
                bool("Enabled", () -> c.hitboxEnabled,
                        v -> c.hitboxEnabled = v);
                cycle("Mode", () -> c.hitboxMode,
                        v -> c.hitboxMode = v, 3);
                bool("Fill", () -> c.hitboxFill,
                        v -> c.hitboxFill = v);
                bool("Hit flash", () -> c.hitboxHitFlash,
                        v -> c.hitboxHitFlash = v);
                decimal("Line alpha", () -> c.hitboxAlpha,
                        v -> c.hitboxAlpha = v, 0.05f, 0f, 1f);
                decimal("Fill alpha", () -> c.hitboxFillAlpha,
                        v -> c.hitboxFillAlpha = v, 0.05f, 0f, 1f);
                decimal("Expand", () -> c.hitboxExpand,
                        v -> c.hitboxExpand = v, 0.05f, -0.5f, 1f);
                integer("Flash ms", () -> c.hitboxFlashMs,
                        v -> c.hitboxFlashMs = v, 50, 50, 2000);
                decimal("Range", () -> c.hitboxRange,
                        v -> c.hitboxRange = v, 1f, 1f, 64f);
                color("Hitbox color", () -> c.hitboxColor,
                        v -> c.hitboxColor = v);
                color("Hit color", () -> c.hitboxHitColor,
                        v -> c.hitboxHitColor = v);
            }

            case 2 -> {
                bool("Enabled", () -> c.espEnabled,
                        v -> c.espEnabled = v);
                cycle("Style", () -> c.espStyle,
                        v -> c.espStyle = v, 3);
                bool("Rainbow", () -> c.espRainbow,
                        v -> c.espRainbow = v);
                decimal("Alpha", () -> c.espAlpha,
                        v -> c.espAlpha = v, 0.05f, 0f, 1f);
                decimal("Speed", () -> c.espSpeed,
                        v -> c.espSpeed = v, 0.1f, 0.1f, 5f);
                decimal("Size", () -> c.espSize,
                        v -> c.espSize = v, 0.1f, 0.5f, 2f);
                color("ESP color", () -> c.espColor,
                        v -> c.espColor = v);
            }

            case 3 -> {
                bool("Enabled", () -> c.invEnabled,
                        v -> c.invEnabled = v);
                cycle("Anchor", () -> c.invAnchor,
                        v -> c.invAnchor = v, 4);
                bool("Item counts", () -> c.invCounts,
                        v -> c.invCounts = v);
                bool("Slot background", () -> c.invSlotBg,
                        v -> c.invSlotBg = v);
                bool("Armor", () -> c.invArmor,
                        v -> c.invArmor = v);
                decimal("Scale", () -> c.invScale,
                        v -> c.invScale = v, 0.1f, 0.4f, 3f);
                decimal("Background alpha", () -> c.invBgAlpha,
                        v -> c.invBgAlpha = v, 0.05f, 0f, 1f);
                integer("Margin", () -> c.invMargin,
                        v -> c.invMargin = v, 2, 0, 100);
                integer("Offset X", () -> c.invOffsetX,
                        v -> c.invOffsetX = v, 5, -1000, 1000);
                integer("Offset Y", () -> c.invOffsetY,
                        v -> c.invOffsetY = v, 5, -1000, 1000);
            }

            case 4 -> {
                bool("Enabled", () -> c.targetHudEnabled,
                        v -> c.targetHudEnabled = v);
                bool("Show name", () -> c.targetHudShowName,
                        v -> c.targetHudShowName = v);
                bool("Show health", () -> c.targetHudShowHealth,
                        v -> c.targetHudShowHealth = v);
                bool("Show distance", () -> c.targetHudShowDistance,
                        v -> c.targetHudShowDistance = v);
                decimal("Scale", () -> c.targetHudScale,
                        v -> c.targetHudScale = v, 0.1f, 0.5f, 2.5f);
                integer("Offset X", () -> c.targetHudOffsetX,
                        v -> c.targetHudOffsetX = v, 5, -1000, 1000);
                integer("Offset Y", () -> c.targetHudOffsetY,
                        v -> c.targetHudOffsetY = v, 5, -1000, 1000);
                decimal("Background alpha", () -> c.targetHudAlpha,
                        v -> c.targetHudAlpha = v, 0.05f, 0f, 1f);
                color("Background color", () -> c.targetHudBackground,
                        v -> c.targetHudBackground = v);
            }

            case 5 -> {
                cycle("Theme", () -> c.theme,
                        v -> c.theme = v, 6);
                color("Accent color", () -> c.accentColor,
                        v -> c.accentColor = v);
                color("Background color", () -> c.backgroundColor,
                        v -> c.backgroundColor = v);
                color("Panel color", () -> c.panelColor,
                        v -> c.panelColor = v);
                color("Text color", () -> c.textColor,
                        v -> c.textColor = v);
                decimal("Menu alpha", () -> c.menuAlpha,
                        v -> c.menuAlpha = v, 0.05f, 0.2f, 1f);
                integer("Corner radius", () -> c.cornerRadius,
                        v -> c.cornerRadius = v, 1, 0, 16);
            }
        }
    }

    private void bool(String name, Supplier<Boolean> get,
                      Consumer<Boolean> set) {
        options.add(new Option(name,
                () -> get.get() ? "ON" : "OFF",
                direction -> set.accept(!get.get())));
    }

    private void cycle(String name, Supplier<Integer> get,
                       Consumer<Integer> set, int count) {
        options.add(new Option(name,
                () -> String.valueOf(get.get()),
                direction -> set.accept(
                        Math.floorMod(get.get() + direction, count))));
    }

    private void integer(String name, Supplier<Integer> get,
                         Consumer<Integer> set, int step,
                         int min, int max) {
        options.add(new Option(name,
                () -> String.valueOf(get.get()),
                direction -> set.accept(
                        Math.max(min, Math.min(max,
                                get.get() + direction * step)))));
    }

    private void decimal(String name, Supplier<Float> get,
                         Consumer<Float> set, float step,
                         float min, float max) {
        options.add(new Option(name,
                () -> String.format("%.2f", get.get()),
                direction -> set.accept(
                        Math.max(min, Math.min(max,
                                get.get() + direction * step)))));
    }

    private void color(String name, Supplier<Integer> get,
                       Consumer<Integer> set) {
        int[] colors = {
                0xFFFFFF, 0xFF1744, 0xFF9100, 0xFFEA00,
                0x00E676, 0x00E5FF, 0x2979FF, 0xB388FF,
                0xD500F9, 0x000000
        };

        options.add(new Option(name,
                () -> String.format("#%06X", get.get() & 0xFFFFFF),
                direction -> {
                    int current = get.get() & 0xFFFFFF;
                    int index = 0;

                    for (int i = 0; i < colors.length; i++) {
                        if (colors[i] == current) {
                            index = i;
                            break;
                        }
                    }

                    set.accept(colors[Math.floorMod(
                            index + direction, colors.length)]);
                }));
    }

    @Override
    public void render(DrawContext context, int mouseX,
                       int mouseY, float delta) {
        renderBackground(context, mouseX, mouseY, delta);

        int panelWidth = Math.min(440, width - 20);
        int left = (width - panelWidth) / 2;

        context.fill(left - 8, 20, left + panelWidth + 8,
                height - 20, 0xE6121218);

        context.drawCenteredTextWithShadow(
                textRenderer, "VisualHUD",
                width / 2, 8, 0xFFFFFFFF);

        context.drawCenteredTextWithShadow(
                textRenderer, TABS[tab],
                width / 2, 55, 0xFF7C5CFF);

        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public void close() {
        Config.save();
        if (client != null) {
            client.setScreen(parent);
        }
    }
}
