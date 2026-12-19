
package dev.visualhud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.narration.NarrationMessageBuilder;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

public class ConfigScreen extends Screen {
    private static final String[] TABS = {
            "Health", "Hitbox", "Target ESP",
            "Inventory", "Target HUD", "Themes"
    };

    private static final int SIDE_W = 104;
    private static final int CTRL_W = 150;
    private static int lastTab = 0;

    private final Screen parent;

    private int px, py, pw, ph;
    private int tab = lastTab;
    private int rowX, rowW;

    public ConfigScreen(Screen parent) {
        super(Text.literal("Visual HUD"));
        this.parent = parent;
        this.tab = Math.max(0, Math.min(TABS.length - 1, lastTab));
    }

    @Override
    protected void init() {
        pw = Math.min(500, width - 16);
        ph = Math.min(340, height - 16);

        px = (width - pw) / 2;
        py = (height - ph) / 2;

        for (int i = 0; i < TABS.length; i++) {
            final int index = i;

            addDrawableChild(new FlatButton(
                    px + 7,
                    py + 43 + i * 24,
                    SIDE_W - 14,
                    20,
                    () -> TABS[index],
                    () -> {
                        tab = index;
                        lastTab = index;
                        clearAndInit();
                    },
                    () -> tab == index
            ));
        }

        rowX = px + SIDE_W + 15;
        rowW = pw - SIDE_W - 28;

        int y = py + 43;
        Config c = Config.I;

        switch (tab) {
            case 0 -> {
                y = toggle(y, "Enabled", () -> c.healthEnabled,
                        v -> c.healthEnabled = v);
                y = toggle(y, "Players only", () -> c.healthPlayersOnly,
                        v -> c.healthPlayersOnly = v);
                y = toggle(y, "Show name", () -> c.healthShowName,
                        v -> c.healthShowName = v);
                y = toggle(y, "Show numbers", () -> c.healthShowNumber,
                        v -> c.healthShowNumber = v);
                y = toggle(y, "Damage trail", () -> c.healthSmooth,
                        v -> c.healthSmooth = v);
                y = toggle(y, "Absorption hearts", () -> c.healthAbsorption,
                        v -> c.healthAbsorption = v);
                y = slider(y, "Scale", 0.5f, 2.5f, 0.05f,
                        "%.2fx", () -> c.healthScale,
                        v -> c.healthScale = v);
                y = slider(y, "Vertical offset", 0f, 150f, 1f,
                        "%.0f px", () -> (float) c.healthOffsetY,
                        v -> c.healthOffsetY = Math.round(v));
                y = color(y, "Heart color",
                        () -> c.healthColor, v -> c.healthColor = v);
                y = color(y, "Trail color",
                        () -> c.healthTrailColor, v -> c.healthTrailColor = v);
            }

            case 1 -> {
                y = toggle(y, "Enabled", () -> c.hitboxEnabled,
                        v -> c.hitboxEnabled = v);
                y = cycle(y, "Show for",
                        new String[]{"Target only", "Players", "All living"},
                        () -> c.hitboxMode, v -> c.hitboxMode = v);
                y = toggle(y, "Fill", () -> c.hitboxFill,
                        v -> c.hitboxFill = v);
                y = toggle(y, "Hit flash", () -> c.hitboxHitFlash,
                        v -> c.hitboxHitFlash = v);
                y = slider(y, "Line opacity", 0.1f, 1f, 0.05f,
                        "%.2f", () -> c.hitboxAlpha,
                        v -> c.hitboxAlpha = v);
                y = slider(y, "Fill opacity", 0f, 0.6f, 0.02f,
                        "%.2f", () -> c.hitboxFillAlpha,
                        v -> c.hitboxFillAlpha = v);
                y = slider(y, "Size offset", -0.5f, 1f, 0.01f,
                        "%.2f", () -> c.hitboxExpand,
                        v -> c.hitboxExpand = v);
                y = slider(y, "Flash duration", 50f, 2000f, 50f,
                        "%.0f ms", () -> (float) c.hitboxFlashMs,
                        v -> c.hitboxFlashMs = Math.round(v));
                y = slider(y, "Range", 1f, 64f, 1f,
                        "%.0f m", () -> c.hitboxRange,
                        v -> c.hitboxRange = v);
                y = color(y, "Hitbox color",
                        () -> c.hitboxColor, v -> c.hitboxColor = v);
                y = color(y, "Flash color",
                        () -> c.hitboxHitColor, v -> c.hitboxHitColor = v);
            }

            case 2 -> {
                y = toggle(y, "Enabled", () -> c.espEnabled,
                        v -> c.espEnabled = v);
                y = cycle(y, "Style",
                        new String[]{"Ring", "Brackets", "Both"},
                        () -> c.espStyle, v -> c.espStyle = v);
                y = toggle(y, "Rainbow", () -> c.espRainbow,
                        v -> c.espRainbow = v);
                y = slider(y, "Opacity", 0.1f, 1f, 0.05f,
                        "%.2f", () -> c.espAlpha,
                        v -> c.espAlpha = v);
                y = slider(y, "Ring speed", 0.1f, 5f, 0.1f,
                        "%.1fx", () -> c.espSpeed,
                        v -> c.espSpeed = v);
                y = slider(y, "Size", 0.5f, 2f, 0.05f,
                        "%.2fx", () -> c.espSize,
                        v -> c.espSize = v);
                y = color(y, "ESP color",
                        () -> c.espColor, v -> c.espColor = v);
            }

            case 3 -> {
                y = toggle(y, "Enabled", () -> c.invEnabled,
                        v -> c.invEnabled = v);
                y = cycle(y, "Position",
                        new String[]{"Top left", "Top right",
                                "Bottom left", "Bottom right"},
                        () -> c.invAnchor, v -> c.invAnchor = v);
                y = toggle(y, "Item counts", () -> c.invCounts,
                        v -> c.invCounts = v);
                y = toggle(y, "Slot backgrounds", () -> c.invSlotBg,
                        v -> c.invSlotBg = v);
                y = toggle(y, "Armor + offhand", () -> c.invArmor,
                        v -> c.invArmor = v);
                y = slider(y, "Scale", 0.4f, 3f, 0.05f,
                        "%.2fx", () -> c.invScale,
                        v -> c.invScale = v);
                y = slider(y, "Background opacity", 0f, 1f, 0.05f,
                        "%.2f", () -> c.invBgAlpha,
                        v -> c.invBgAlpha = v);
                y = slider(y, "Margin", 0f, 100f, 1f,
                        "%.0f px", () -> (float) c.invMargin,
                        v -> c.invMargin = Math.round(v));
            }

            case 4 -> {
                y = toggle(y, "Enabled", () -> c.targetHudEnabled,
                        v -> c.targetHudEnabled = v);
                y = toggle(y, "Show name", () -> c.targetHudShowName,
                        v -> c.targetHudShowName = v);
                y = toggle(y, "Show health", () -> c.targetHudShowHealth,
                        v -> c.targetHudShowHealth = v);
                y = toggle(y, "Show distance", () -> c.targetHudShowDistance,
                        v -> c.targetHudShowDistance = v);
                y = slider(y, "Detection range", 1f, 6f, 0.25f,
                        "%.2f blocks", () -> c.targetRange,
                        v -> c.targetRange = v);
                y = slider(y, "Scale", 0.5f, 2.5f, 0.05f,
                        "%.2fx", () -> c.targetHudScale,
                        v -> c.targetHudScale = v);
                y = slider(y, "Horizontal position", -1000f, 1000f, 1f,
                        "%.0f px", () -> (float) c.targetHudOffsetX,
                        v -> c.targetHudOffsetX = Math.round(v));
                y = slider(y, "Vertical position", -1000f, 1000f, 1f,
                        "%.0f px", () -> (float) c.targetHudOffsetY,
                        v -> c.targetHudOffsetY = Math.round(v));
                y = slider(y, "Background opacity", 0f, 1f, 0.05f,
                        "%.2f", () -> c.targetHudAlpha,
                        v -> c.targetHudAlpha = v);
                y = color(y, "HUD background",
                        () -> c.targetHudBackground,
                        v -> c.targetHudBackground = v);
            }

            case 5 -> {
                y = cycle(y, "Theme",
                        new String[]{"Dark", "Light", "Midnight",
                                "Neon", "Glass", "Custom"},
                        () -> c.theme,
                        v -> {
                            c.theme = v;
                            Draw.updateTheme();
                        });

                y = color(y, "Accent color",
                        () -> c.accentColor,
                        v -> c.accentColor = v);

                y = color(y, "Background",
                        () -> c.backgroundColor,
                        v -> c.backgroundColor = v);

                y = color(y, "Panel color",
                        () -> c.panelColor,
                        v -> c.panelColor = v);

                y = color(y, "Text color",
                        () -> c.textColor,
                        v -> c.textColor = v);

                y = slider(y, "Menu opacity", 0.2f, 1f, 0.05f,
                        "%.2f", () -> c.menuAlpha,
                        v -> c.menuAlpha = v);

                y = slider(y, "Corner radius", 0f, 16f, 1f,
                        "%.0f px", () -> (float) c.cornerRadius,
                        v -> c.cornerRadius = Math.round(v));

                addDrawableChild(new FlatButton(
                        rowX, y + 5, CTRL_W, 20,
                        () -> "Reset all settings",
                        () -> {
                            Config.reset();
                            Draw.updateTheme();
                            clearAndInit();
                        },
                        () -> false
                ));
            }
        }
    }

    private int toggle(int y, String label,
                       BooleanSupplier get, Consumer<Boolean> set) {
        addDrawableChild(new Toggle(rowX, y, rowW, label, get, set));
        return y + 22;
    }

    private int slider(int y, String label,
                       float min, float max, float step, String format,
                       Supplier<Float> get, Consumer<Float> set) {
        addDrawableChild(new Slider(
                rowX, y, rowW, label,
                min, max, step, format, get, set
        ));
        return y + 22;
    }

    private int cycle(int y, String label, String[] options,
                      IntSupplier get, IntConsumer set) {
        addDrawableChild(new Cycle(
                rowX, y, rowW, label, options, get, set
        ));
        return y + 22;
    }

    private int color(int y, String label,
                      IntSupplier get, IntConsumer set) {
        addDrawableChild(new ColorPick(
                rowX, y, rowW, label, get, set
        ));
        return y + 31;
    }

    @Override
    public void renderBackground(DrawContext ctx, int mx, int my, float delta) {
        ctx.fill(0, 0, width, height, 0x99000000);

        Draw.round(
                ctx, px - 1, py - 1,
                px + pw + 1, py + ph + 1,
                Draw.argb(Draw.accent(), 0.45f)
        );

        Draw.round(
                ctx, px, py, px + pw, py + ph,
                Draw.background()
        );

        ctx.fill(
                px + 1, py + 1,
                px + SIDE_W, py + ph - 1,
                0xAA0D0D12
        );

        ctx.fill(
                px + SIDE_W, py + 34,
                px + pw - 1, py + 35,
                Draw.argb(Draw.accent(), 0.45f)
        );
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        super.render(ctx, mx, my, delta);

        ctx.drawTextWithShadow(
                textRenderer, "VISUAL HUD",
                px + 12, py + 13, Draw.accent()
        );

        ctx.drawTextWithShadow(
                textRenderer, "Right Shift - close",
                px + 9, py + ph - 13, 0xFF777788
        );

        ctx.drawTextWithShadow(
                textRenderer, TABS[tab],
                rowX, py + 14, Draw.text()
        );

        if (tab == 5) {
            int previewX = px + pw - 78;
            Draw.round(
                    ctx, previewX, py + 10,
                    previewX + 58, py + 25,
                    Draw.panel()
            );
            Draw.border(
                    ctx, previewX, py + 10,
                    previewX + 58, py + 25,
                    Draw.accent()
            );
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_RIGHT_SHIFT
                || keyCode == GLFW.GLFW_KEY_ESCAPE) {
            close();
            return true;
        }

        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }

    @Override
    public void close() {
        if (client != null) {
            client.setScreen(parent);
        }
    }

    @Override
    public void removed() {
        Config.save();
    }

    private abstract static class Row extends ClickableWidget {
        protected final int rowX;
        protected final String label;

        Row(int rowX, int y, int rowW, int height, String label) {
            super(
                    rowX + rowW - CTRL_W,
                    y,
                    CTRL_W,
                    height,
                    Text.empty()
            );
            this.rowX = rowX;
            this.label = label;
        }

        @Override
        public void renderWidget(DrawContext ctx, int mx, int my, float delta) {
            MinecraftClient mc = MinecraftClient.getInstance();

            ctx.drawTextWithShadow(
                    mc.textRenderer,
                    label,
                    rowX,
                    getY() + (getHeight() - 8) / 2 + 1,
                    Draw.text()
            );

            control(ctx, mc, mx, my);
        }

        protected abstract void control(
                DrawContext ctx,
                MinecraftClient mc,
                int mx,
                int my
        );

        @Override
        public void appendClickableNarrations(NarrationMessageBuilder builder) {}
    }

    private static final class Toggle extends Row {
        private final BooleanSupplier get;
        private final Consumer<Boolean> set;

        Toggle(int x, int y, int w, String label,
               BooleanSupplier get, Consumer<Boolean> set) {
            super(x, y, w, 16, label);
            this.get = get;
            this.set = set;
        }

        @Override
        protected void control(DrawContext ctx, MinecraftClient mc, int mx, int my) {
            boolean on = get.getAsBoolean();

            int x = getX() + getWidth() - 30;
            int y = getY() + 2;

            Draw.round(
                    ctx, x, y, x + 28, y + 12,
                    on ? Draw.accent() : 0xFF34343F
            );

            int knobX = on ? x + 16 : x + 2;

            ctx.fill(
                    knobX, y + 2,
                    knobX + 10, y + 10,
                    0xFFFFFFFF
            );
        }

        @Override
        public void onClick(double mouseX, double mouseY) {
            set.accept(!get.getAsBoolean());
        }
    }

    private static final class Slider extends Row {
        private final float min, max, step;
        private final String format;
        private final Supplier<Float> get;
        private final Consumer<Float> set;

        Slider(int x, int y, int w, String label,
               float min, float max, float step, String format,
               Supplier<Float> get, Consumer<Float> set) {
            super(x, y, w, 16, label);
            this.min = min;
            this.max = max;
            this.step = step;
            this.format = format;
            this.get = get;
            this.set = set;
        }

        @Override
        protected void control(DrawContext ctx, MinecraftClient mc, int mx, int my) {
            float value = get.get();
            float t = Math.max(0f, Math.min(1f, (value - min) / (max - min)));

            int x = getX();
            int w = getWidth();
            int cy = getY() + 8;

            ctx.fill(x, cy - 2, x + w, cy + 2, 0xFF292934);
            ctx.fill(x, cy - 2, x + Math.round(w * t), cy + 2, Draw.accent());

            int knobX = x + Math.round((w - 6) * t);

            ctx.fill(
                    knobX, cy - 5,
                    knobX + 6, cy + 5,
                    0xFFFFFFFF
            );

            String valueText = String.format(Locale.ROOT, format, value);

            ctx.drawTextWithShadow(
                    mc.textRenderer,
                    valueText,
                    x - 8 - mc.textRenderer.getWidth(valueText),
                    getY() + 4,
                    0xFFAAAAAA
            );
        }

        private void update(double mouseX) {
            double t = Math.max(
                    0,
                    Math.min(1, (mouseX - getX()) / getWidth())
            );

            float value = min + (float) t * (max - min);

            if (step > 0) {
                value = Math.round(value / step) * step;
            }

            value = Math.max(min, Math.min(max, value));
            set.accept(value);
        }

        @Override
        public void onClick(double mouseX, double mouseY) {
            update(mouseX);
        }

        @Override
        public void onDrag(double mouseX, double mouseY,
                           double deltaX, double deltaY) {
            update(mouseX);
        }
    }

    private static final class Cycle extends Row {
        private final String[] options;
        private final IntSupplier get;
        private final IntConsumer set;

        Cycle(int x, int y, int w, String label,
              String[] options, IntSupplier get, IntConsumer set) {
            super(x, y, w, 16, label);
            this.options = options;
            this.get = get;
            this.set = set;
        }

        @Override
        protected void control(DrawContext ctx, MinecraftClient mc, int mx, int my) {
            int x = getX();
            int y = getY();
            int w = getWidth();

            Draw.round(
                    ctx, x, y, x + w, y + getHeight(),
                    isHovered() ? 0xFF30303D : 0xFF22222C
            );

            int index = Math.floorMod(get.getAsInt(), options.length);

            ctx.drawCenteredTextWithShadow(
                    mc.textRenderer,
                    options[index],
                    x + w / 2,
                    y + 4,
                    Draw.text()
            );
        }

        @Override
        public void onClick(double mouseX, double mouseY) {
            set.accept((get.getAsInt() + 1) % options.length);
        }
    }

    private static final class ColorPick extends Row {
        private static final int[] PRESETS = {
                0xFF1744, 0xFF9100, 0xFFEA00, 0x00E676,
                0x00E5FF, 0x2979FF, 0xD500F9, 0xFFFFFF
        };

        private final 
