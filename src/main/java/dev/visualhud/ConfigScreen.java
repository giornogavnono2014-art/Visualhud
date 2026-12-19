
package dev.visualhud;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

import java.util.Locale;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;

public final class ConfigScreen extends Screen {

    private static final String[] TABS = {
            "Health", "Hitbox", "Target ESP", "Inventory", "General"
    };

    private static final int[] COLORS = {
            0xFF1744, 0xFF9100, 0xFFEA00, 0x00E676,
            0x00E5FF, 0x2979FF, 0xD500F9, 0xFFFFFF
    };

    private final Screen parent;
    private int tab;

    public ConfigScreen(Screen parent) {
        super(Text.literal("SHPAKVISUAL"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int tabWidth = Math.max(55, (width - 24) / TABS.length);
        int startX = (width - tabWidth * TABS.length) / 2;

        for (int i = 0; i < TABS.length; i++) {
            final int selected = i;

            addDrawableChild(ButtonWidget.builder(
                    Text.literal((tab == i ? "> " : "") + TABS[i]),
                    button -> {
                        tab = selected;
                        clearAndInit();
                    }
            ).dimensions(startX + i * tabWidth, 34,
                    tabWidth - 3, 20).build());
        }

        switch (tab) {
            case 0 -> buildHealth();
            case 1 -> buildHitbox();
            case 2 -> buildEsp();
            case 3 -> buildInventory();
            default -> buildGeneral();
        }

        addDrawableChild(ButtonWidget.builder(
                Text.literal("Reset settings"),
                button -> {
                    Config.reset();
                    Config.save();
                    clearAndInit();
                }
        ).dimensions(width / 2 - 105, height - 29, 100, 20).build());

        addDrawableChild(ButtonWidget.builder(
                Text.literal("Done"),
                button -> close()
        ).dimensions(width / 2 + 5, height - 29, 100, 20).build());
    }

    private int optionX(int column) {
        int totalWidth = Math.min(width - 24, 340);
        int left = (width - totalWidth) / 2;
        int columnWidth = totalWidth / 2;

        return left + column * columnWidth;
    }

    private int optionY(int row) {
        return 68 + row * 27;
    }

    private void addBool(String label, boolean value,
                         java.util.function.BooleanSupplier getter,
                         java.util.function.Consumer<Boolean> setter,
                         int column, int row) {

        ButtonWidget[] ref = new ButtonWidget[1];

        ref[0] = ButtonWidget.builder(
                Text.literal(label + ": " + (value ? "ON" : "OFF")),
                button -> {
                    boolean next = !getter.getAsBoolean();
                    setter.accept(next);
                    Config.save();

                    button.setMessage(Text.literal(
                            label + ": " + (next ? "ON" : "OFF")
                    ));
                }
        ).dimensions(optionX(column), optionY(row), 164, 22).build();

        addDrawableChild(ref[0]);
    }

    private void addFloat(String label, float value,
                          java.util.function.DoubleSupplier getter,
                          java.util.function.DoubleConsumer setter,
                          float min, float max, float step,
                          int column, int row) {

        ButtonWidget button = ButtonWidget.builder(
                Text.literal(floatText(label, value)),
                b -> {
                    float next = (float) (getter.getAsDouble() + step);

                    if (next > max + 0.0001f) {
                        next = min;
                    }

                    setter.accept(next);
                    Config.save();
                    b.setMessage(Text.literal(
                            floatText(label, next)
                    ));
                }
        ).dimensions(optionX(column), optionY(row), 164, 22).build();

        addDrawableChild(button);
    }

    private String floatText(String label, float value) {
        return label + ": " +
                String.format(Locale.ROOT, "%.2f", value);
    }

    private void addInt(String label, int value,
                        IntSupplier getter, IntConsumer setter,
                        int min, int max, int step,
                        int column, int row) {

        ButtonWidget button = ButtonWidget.builder(
                Text.literal(label + ": " + value),
                b -> {
                    int next = getter.getAsInt() + step;

                    if (next > max) {
                        next = min;
                    }

                    setter.accept(next);
                    Config.save();
                    b.setMessage(Text.literal(label + ": " + next));
                }
        ).dimensions(optionX(column), optionY(row), 164, 22).build();

        addDrawableChild(button);
    }

    private void addMode(String label, int value,
                         IntSupplier getter, IntConsumer setter,
                         String[] modes, int column, int row) {

        ButtonWidget button = ButtonWidget.builder(
                Text.literal(label + ": " + modeName(modes, value)),
                b -> {
                    int next = (getter.getAsInt() + 1) % modes.length;

                    setter.accept(next);
                    Config.save();

                    b.setMessage(Text.literal(
                            label + ": " + modeName(modes, next)
                    ));
                }
        ).dimensions(optionX(column), optionY(row), 164, 22).build();

        addDrawableChild(button);
    }

    private String modeName(String[] modes, int index) {
        if (index < 0 || index >= modes.length) {
            return "Unknown";
        }

        return modes[index];
    }

    private void addColor(String label, int value,
                          IntSupplier getter, IntConsumer setter,
                          int column, int row) {

        ButtonWidget button = ButtonWidget.builder(
                Text.literal(colorText(label, value)),
                b -> {
                    int current = getter.getAsInt();
                    int nextIndex = 0;

                    for (int i = 0; i < COLORS.length; i++) {
                        if (COLORS[i] == current) {
                            nextIndex = (i + 1) % COLORS.length;
                            break;
                        }
                    }

                    int next = COLORS[nextIndex];
                    setter.accept(next);
                    Config.save();

                    b.setMessage(Text.literal(
                            colorText(label, next)
                    ));
                }
        ).dimensions(optionX(column), optionY(row), 164, 22).build();

        addDrawableChild(button);
    }

    private String colorText(String label, int color) {
        return label + ": #" +
                String.format(Locale.ROOT, "%06X", color & 0xFFFFFF);
    }

    private void buildHealth() {
        Config c = Config.I;

        addBool("Enabled", c.healthEnabled,
                () -> Config.I.healthEnabled,
                v -> Config.I.healthEnabled = v, 0, 0);

        addBool("Players only", c.healthPlayersOnly,
                () -> Config.I.healthPlayersOnly,
                v -> Config.I.healthPlayersOnly = v, 1, 0);

        addBool("Show name", c.healthShowName,
                () -> Config.I.healthShowName,
                v -> Config.I.healthShowName = v, 0, 1);

        addBool("Show numbers", c.healthShowNumber,
                () -> Config.I.healthShowNumber,
                v -> Config.I.healthShowNumber = v, 1, 1);

        addBool("Smooth animation", c.healthSmooth,
                () -> Config.I.healthSmooth,
                v -> Config.I.healthSmooth = v, 0, 2);

        addBool("Absorption hearts", c.healthAbsorption,
                () -> Config.I.healthAbsorption,
                v -> Config.I.healthAbsorption = v, 1, 2);

        addFloat("Scale", c.healthScale,
                () -> Config.I.healthScale,
                v -> Config.I.healthScale = (float) v,
                0.5f, 2.0f, 0.1f, 0, 3);

        addInt("Vertical offset", c.healthOffsetY,
                () -> Config.I.healthOffsetY,
                v -> Config.I.healthOffsetY = v,
                -100, 100, 5, 1, 3);

        addColor("Health color", c.healthColor,
                () -> Config.I.healthColor,
                v -> Config.I.healthColor = v, 0, 4);

        addColor("Trail color", c.healthTrailColor,
                () -> Config.I.healthTrailColor,
                v -> Config.I.healthTrailColor = v, 1, 4);
    }

    private void buildHitbox() {
        Config c = Config.I;

        addBool("Enabled", c.hitboxEnabled,
                () -> Config.I.hitboxEnabled,
                v -> Config.I.hitboxEnabled = v, 0, 0);

        addBool("Fill", c.hitboxFill,
                () -> Config.I.hitboxFill,
                v -> Config.I.hitboxFill = v, 1, 0);

        addBool("Hit flash", c.hitboxHitFlash,
                () -> Config.I.hitboxHitFlash,
                v -> Config.I.hitboxHitFlash = v, 0, 1);

        addMode("Mode", c.hitboxMode,
                () -> Config.I.hitboxMode,
                v -> Config.I.hitboxMode = v,
                new String[]{"Target", "Players", "All"}, 1, 1);

        addFloat("Line opacity", c.hitboxAlpha,
                () -> Config.I.hitboxAlpha,
                v -> Config.I.hitboxAlpha = (float) v,
                0.0f, 1.0f, 0.05f, 0, 2);

        addFloat("Fill opacity", c.hitboxFillAlpha,
                () -> Config.I.hitboxFillAlpha,
                v -> Config.I.hitboxFillAlpha = (float) v,
                0.0f, 1.0f, 0.05f, 1, 2);

        addFloat("Hitbox size", c.hitboxExpand,
                () -> Config.I.hitboxExpand,
                v -> Config.I.hitboxExpand = (float) v,
                0.0f, 1.0f, 0.05f, 0, 3);

        addInt("Flash duration", c.hitboxFlashMs,
                () -> Config.I.hitboxFlashMs,
                v -> Config.I.hitboxFlashMs = v,
                50, 1000, 50, 1, 3);

        addFloat("Range", c.hitboxRange,
                () -> Config.I.hitboxRange,
                v -> Config.I.hitboxRange = (float) v,
                2.0f, 128.0f, 2.0f, 0, 4);

        addColor("Hitbox color", c.hitboxColor,
                () -> Config.I.hitboxColor,
                v -> Config.I.hitboxColor = v, 1, 4);

        addColor("Hit color", c.hitboxHitColor,
                () -> Config.I.hitboxHitColor,
                v -> Config.I.hitboxHitColor = v, 0, 5);
    }

    private void buildEsp() {
        Config c = Config.I;

        addBool("Enabled", c.espEnabled,
                () -> Config.I.espEnabled,
                v -> Config.I.espEnabled = v, 0, 0);

        addBool("Rainbow", c.espRainbow,
                () -> Config.I.espRainbow,
                v -> Config.I.espRainbow = v, 1, 0);

        addMode("Style", c.espStyle,
                () -> Config.I.espStyle,
                v -> Config.I.espStyle = v,
                new String[]{"Ring", "Brackets", "Both"}, 0, 1);

        addFloat("Opacity", c.espAlpha,
                () -> Config.I.espAlpha,
                v -> Config.I.espAlpha = (float) v,
                0.0f, 1.0f, 0.05f, 1, 1);

        addFloat("Speed", c.espSpeed,
                () -> Config.I.espSpeed,
                v -> Config.I.espSpeed = (float) v,
                0.1f, 5.0f, 0.1f, 0, 2);

        addFloat("Size", c.espSize,
                () -> Config.I.espSize,
                v -> Config.I.espSize = (float) v,
                0.5f, 3.0f, 0.1f, 1, 2);

        addColor("ESP color", c.espColor,
                () -> Config.I.espColor,
                v -> Config.I.espColor = v, 0, 3);
    }

    private void buildInventory() {
        Config c = Config.I;

        addBool("Enabled", c.invEnabled,
                () -> Config.I.invEnabled,
                v -> Config.I.invEnabled = v, 0, 0);

        addBool("Item counts", c.invCounts,
                () -> Config.I.invCounts,
                v -> Config.I.invCounts = v, 1, 0);

        addBool("Slot backgrounds", c.invSlotBg,
                () -> Config.I.invSlotBg,
                v -> Config.I.invSlotBg = v, 0, 1);

        addBool("Armor and offhand", c.invArmor,
                () -> Config.I.invArmor,
                v -> Config.I.invArmor = v, 1, 1);

        addMode("Position", c.invAnchor,
                () -> Config.I.invAnchor,
                v -> Config.I.invAnchor = v,
                new String[]{"Bottom", "Top", "Left", "Right"}, 0, 2);

        addInt("Margin", c.invMargin,
                () -> Config.I.invMargin,
                v -> Config.I.invMargin = v,
                0, 40, 1, 1, 2);

        addFloat("Scale", c.invScale,
                () -> Config.I.invScale,
                v -> Config.I.invScale = (float) v,
                0.5f, 2.0f, 0.1f, 0, 3);

        addFloat("Background opacity", c.invBgAlpha,
                () -> Config.I.invBgAlpha,
                v -> Config.I.invBgAlpha = (float) v,
                0.0f, 1.0f, 0.05f, 1, 3);
    }

    private void buildGeneral() {
        Config c = Config.I;

        addFloat("Target range", c.targetRange,
                () -> Config.I.targetRange,
                v -> Config.I.targetRange = (float) v,
                2.0f, 128.0f, 2.0f, 0, 0);
    }

    @Override
    public void render(DrawContext context, int mouseX,
                       int mouseY, float delta) {
        renderBackground(context, mouseX, mouseY, delta);
        super.render(context, mouseX, mouseY, delta);

        String title = "SHPAKVISUAL";
        context.drawText(
                textRenderer,
                title,
                width / 2 - textRenderer.getWidth(title) / 2,
                12,
                0xFFFFFFFF,
                true
        );

        String subtitle = TABS[tab];
        context.drawText(
                textRenderer,
                subtitle,
                width / 2 - textRenderer.getWidth(subtitle) / 2,
                58,
                0xFF55CCFF,
                false
        );
    }

    @Override
    public void close() {
        Config.save();
        if (client != null) {
            client.setScreen(parent);
        }
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
