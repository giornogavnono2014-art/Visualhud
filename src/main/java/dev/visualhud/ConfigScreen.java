
package dev.visualhud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.narration.NarrationMessageBuilder;
import net.minecraft.client.gui.widget.ClickableWidget;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

public class ConfigScreen extends Screen {
    private static final String[] TABS = {
            "Health", "Hitbox", "Target ESP", "Inventory", "General"
    };

    private static final int SIDE_W = 104;
    private static final int CTRL_W = 150;

    private static int lastTab = 0;

    private final Screen parent;

    private final List<ClickableWidget> scrollWidgets = new ArrayList<>();
    private final Map<ClickableWidget, Integer> originalY = new IdentityHashMap<>();

    private int px, py, pw, ph;
    private int tab = lastTab;
    private int rowX, rowW;

    private int scroll;
    private int maxScroll;

    public ConfigScreen(Screen parent) {
        super(Text.literal("SHPAKVISUAL"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        scrollWidgets.clear();
        originalY.clear();
        scroll = 0;
        maxScroll = 0;

        pw = Math.min(500, width - 16);
        ph = Math.min(330, height - 16);

        px = (width - pw) / 2;
        py = (height - ph) / 2;

        for (int i = 0; i < TABS.length; i++) {
            final int idx = i;

            addDrawableChild(new FlatButton(
                    px + 8,
                    py + 46 + i * 24,
                    SIDE_W - 16,
                    20,
                    () -> TABS[idx],
                    () -> {
                        tab = idx;
                        lastTab = idx;
                        clearAndInit();
                    },
                    () -> tab == idx
            ));
        }

        rowX = px + SIDE_W + 14;
        rowW = pw - SIDE_W - 28;

        int y = py + 44;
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

                y = slider(y, "Scale", 0.6f, 2f, 0.05f, "%.2fx",
                        () -> c.healthScale, v -> c.healthScale = v);

                y = slider(y, "Vertical offset", 0f, 80f, 1f, "%.0f px",
                        () -> (float) c.healthOffsetY,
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

                y = toggle(y, "Translucent fill", () -> c.hitboxFill,
                        v -> c.hitboxFill = v);

                y = toggle(y, "Hit flash", () -> c.hitboxHitFlash,
                        v -> c.hitboxHitFlash = v);

                y = slider(y, "Line opacity", 0.1f, 1f, 0.05f, "%.2f",
                        () -> c.hitboxAlpha, v -> c.hitboxAlpha = v);

                y = slider(y, "Fill opacity", 0.02f, 0.6f, 0.02f, "%.2f",
                        () -> c.hitboxFillAlpha, v -> c.hitboxFillAlpha = v);

                y = slider(y, "Size offset", -0.1f, 0.3f, 0.01f, "%.2f",
                        () -> c.hitboxExpand, v -> c.hitboxExpand = v);

                y = slider(y, "Flash duration", 100f, 1000f, 50f, "%.0f ms",
                        () -> (float) c.hitboxFlashMs,
                        v -> c.hitboxFlashMs = Math.round(v));

                y = slider(y, "Range", 4f, 64f, 1f, "%.0f m",
                        () -> c.hitboxRange, v -> c.hitboxRange = v);

                y = color(y, "Hitbox color",
                        () -> c.hitboxColor, v -> c.hitboxColor = v);

                y = color(y, "Hit flash color",
                        () -> c.hitboxHitColor, v -> c.hitboxHitColor = v);
            }

            case 2 -> {
                y = toggle(y, "Enabled", () -> c.espEnabled,
                        v -> c.espEnabled = v);

                y = cycle(y, "Style",
                        new String[]{"Ring", "Brackets", "Ring + brackets"},
                        () -> c.espStyle, v -> c.espStyle = v);

                y = toggle(y, "Rainbow", () -> c.espRainbow,
                        v -> c.espRainbow = v);

                y = slider(y, "Opacity", 0.1f, 1f, 0.05f, "%.2f",
                        () -> c.espAlpha, v -> c.espAlpha = v);

                y = slider(y, "Ring speed", 0.3f, 3f, 0.1f, "%.1fx",
                        () -> c.espSpeed, v -> c.espSpeed = v);

                y = slider(y, "Size", 0.7f, 1.6f, 0.05f, "%.2fx",
                        () -> c.espSize, v -> c.espSize = v);

                y = color(y, "Color",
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

                y = slider(y, "Scale", 0.6f, 2f, 0.05f, "%.2fx",
                        () -> c.invScale, v -> c.invScale = v);

                y = slider(y, "Background opacity", 0f, 1f, 0.05f, "%.2f",
                        () -> c.invBgAlpha, v -> c.invBgAlpha = v);

                y = slider(y, "Margin", 0f, 60f, 1f, "%.0f px",
                        () -> (float) c.invMargin,
                        v -> c.invMargin = Math.round(v));
            }

            default -> {
                y = slider(y, "Target range", 4f, 48f, 1f, "%.0f blocks",
                        () -> c.targetRange, v -> c.targetRange = v);

                addScrollable(new FlatButton(
                        rowX,
                        y + 10,
                        CTRL_W,
                        20,
                        () -> "Reset all settings",
                        () -> {
                            Config.reset();
                            clearAndInit();
                        },
                        () -> false
                ));
                y += 34;
            }
        }

        int visibleHeight = ph - 54;
        int contentHeight = y - (py + 44);

        maxScroll = Math.max(0, contentHeight - visibleHeight);
    }

    private void addScrollable(ClickableWidget widget) {
        addDrawableChild(widget);
        scrollWidgets.add(widget);
        originalY.put(widget, widget.getY());
    }

    private int toggle(int y, String label,
                       BooleanSupplier get, Consumer<Boolean> set) {
        addScrollable(new Toggle(rowX, y, rowW, label, get, set));
        return y + 20;
    }

    private int slider(int y, String label,
                       float min, float max, float step, String format,
                       Supplier<Float> get, Consumer<Float> set) {
        addScrollable(new Slider(
                rowX, y, rowW, label, min, max, step, format, get, set
        ));
        return y + 20;
    }

    private int cycle(int y, String label, String[] options,
                      IntSupplier get, IntConsumer set) {
        addScrollable(new Cycle(rowX, y, rowW, label, options, get, set));
        return y + 20;
    }

    private int color(int y, String label,
                      IntSupplier get, IntConsumer set) {
        addScrollable(new ColorPick(rowX, y, rowW, label, get, set));
        return y + 31;
    }

    private void updateScrollPositions() {
        for (ClickableWidget widget : scrollWidgets) {
            Integer base = originalY.get(widget);
            if (base != null) {
                widget.setY(base - scroll);
            }
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY,
                                 double horizontalAmount, double verticalAmount) {
        if (mouseX >= px + SIDE_W && mouseX <= px + pw
                && mouseY >= py + 36 && mouseY <= py + ph) {

            if (maxScroll > 0) {
                int amount = verticalAmount > 0 ? -24 : 24;
                scroll = Math.max(0, Math.min(maxScroll, scroll + amount));
                updateScrollPositions();
                return true;
            }
        }

        return super.mouseScrolled(
                mouseX, mouseY, horizontalAmount, verticalAmount
        );
    }

    @Override
    public void renderBackground(DrawContext ctx, int mx, int my, float delta) {
        ctx.fill(0, 0, width, height, 0x99000000);

        Draw.round(ctx, px - 1, py - 1,
                px + pw + 1, py + ph + 1, 0x557C5CFF);

        Draw.round(ctx, px, py, px + pw, py + ph, 0xF0121218);

        ctx.fill(px + 1, py + 1,
                px + SIDE_W, py + ph - 1, 0xF00D0D12);

        ctx.fill(px + SIDE_W, py + 34,
                px + pw - 1, py + 35, 0x337C5CFF);
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        ctx.enableScissor(px + 1, py + 36, px + pw - 1, py + ph - 1);
        super.render(ctx, mx, my, delta);
        ctx.disableScissor();

        ctx.drawTextWithShadow(
                textRenderer, "SHPAKVISUAL",
                px + 14, py + 14, Draw.ACCENT
        );

        ctx.drawTextWithShadow(
                textRenderer, "Right Shift - close",
                px + 10, py + ph - 14, 0xFF6E6E80
        );

        ctx.drawTextWithShadow(
                textRenderer, TABS[tab],
                rowX, py + 14, 0xFFFFFFFF
        );

        if (tab == 0) {
            HealthHud.draw(
                    ctx, textRenderer,
                    px + pw - 80, py + 9,
                    0.7f, null, 13.5f, 17f, 20f, 0f, false
            );
        }

        if (maxScroll > 0) {
            int trackX = px + pw - 7;
            int trackY = py + 42;
            int trackH = ph - 58;

            ctx.fill(trackX, trackY,
                    trackX + 2, trackY + trackH, 0x553A3A48);

            int thumbH = Math.max(
                    16,
                    (int) (trackH * (trackH / (float) (trackH + maxScroll)))
            );

            int thumbY = trackY + (int) (
                    (trackH - thumbH) * (scroll / (float) maxScroll)
            );

            Draw.round(
                    ctx,
                    trackX - 1, thumbY,
                    trackX + 3, thumbY + thumbH,
                    Draw.ACCENT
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

        Row(int rowX, int y, int rowW, int h, String label) {
            super(
                    rowX + rowW - CTRL_W,
                    y,
                    CTRL_W,
                    h,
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
                    0xFFD0D0DC
            );

            control(ctx, mc, mx, my);
        }

        protected abstract void control(
                DrawContext ctx, MinecraftClient mc, int mx, int my
        );

        @Override
        public void appendClickableNarrations(NarrationMessageBuilder builder) {
        }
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
        protected void control(DrawContext ctx, MinecraftClient mc,
                               int mx, int my) {
            boolean on = get.getAsBoolean();

            int x = getX() + getWidth() - 30;
            int y = getY() + 2;

            Draw.round(
                    ctx, x, y, x + 28, y + 12,
                    on ? Draw.ACCENT : 0xFF34343F
            );

            if (isHovered()) {
                Draw.border(ctx, x - 1, y - 1,
                        x + 29, y + 13, 0x55FFFFFF);
            }

            int kx = on ? x + 16 : x + 2;

            ctx.fill(
                    kx, y + 2, kx + 10, y + 10,
                    0xFFFFFFFF
            );
        }

        @Override
        public void onClick(double mouseX, double mouseY) {
            set.accept(!get.getAsBoolean());
        }
    }

    private static final class Slider extends Row {
        private final float min;
        private final float max;
        private final float step;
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
        protected void control(DrawContext ctx, MinecraftClient mc,
                               int mx, int my) {
            float value = get.get();

            float t = Math.max(
                    0f,
                    Math.min(1f, (value - min) / (max - min))
            );

            int x = getX();
            int w = getWidth();
            int cy = getY() + 8;

            ctx.fill(x, cy - 2, x + w, cy + 2, 0xFF2A2A36);

            ctx.fill(
                    x, cy - 2,
                    x + Math.round(w * t), cy + 2,
                    Draw.ACCENT
            );

            int kx = x + Math.round((w - 6) * t);

            ctx.fill(
                    kx, cy - 6, kx + 6, cy + 6,
                    isHovered() ? 0xFFFFFFFF : 0xFFE0E0EA
            );

            String valueText = String.format(Locale.ROOT, format, value);

            ctx.drawTextWithShadow(
                    mc.textRenderer,
                    valueText,
                    x - 8 - mc.textRenderer.getWidth(valueText),
                    getY() + 4,
                    0xFF9A9AAE
            );
        }

        private void setFrom(double mouseX) {
            double t = Math.max(
                    0,
                    Math.min(1, (mouseX - getX()) / getWidth())
            );

            float value = min + (float) t * (max - min);

            if (step > 0) {
                value = Math.round(value / step) * step;
            }

            value = Math.max(min, Math.min(max, value));

            if (Math.abs(value) < 1.0E-4f) {
                value = 0f;
            }

            set.accept(value);
        }

        @Override
        public void onClick(double mouseX, double mouseY) {
            setFrom(mouseX);
        }

        @Override
        public void onDrag(double mouseX, double mouseY,
                           double deltaX, double deltaY) {
            setFrom(mouseX);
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
        protected void control(DrawContext ctx, MinecraftClient mc,
                               int mx, int my) {
            int x = getX();
            int y = getY();
            int w = getWidth();
            int h = getHeight();

            Draw.round(
                    ctx, x, y, x + w, y + h,
                    isHovered() ? 0xFF2C2C3A : 0xFF22222C
            );

            Draw.border(
                    ctx, x, y, x + w, y + h,
                    0x337C5CFF
            );

            String value = options[
                    Math.floorMod(get.getAsInt(), options.length)
            ];

            ctx.drawCenteredTextWithShadow(
                    mc.textRenderer,
                    value,
                    x + w / 2,
                    y + (h - 8) / 2 + 1,
                    0xFFFFFFFF
            );
        }

        @Override
        public void onClick(double mouseX, double mouseY) {
            set.accept(
                    (get.getAsInt() + 1) % options.length
            );
        }
    }

    private static final class ColorPick extends Row {
        private static final int[] PRESETS = {
                0xFFFF1744,
                0xFFFF9100,
                0xFFFFEA00,
                0xFF00E676,
                0xFF00E5FF,
                0xFF2979FF,
                0xFFD500F9,
                0xFFFFFFFF
        };

        private final IntSupplier get;
        private final IntConsumer set;

        ColorPick(int x, int y, int w, String label,
                  IntSupplier get, IntConsumer set) {
            super(x, y, w, 26, label);
            this.get =
