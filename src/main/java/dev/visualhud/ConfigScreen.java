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

/** One menu for everything. Right Shift (or Esc) closes it, changes apply instantly. */
public class ConfigScreen extends Screen {
    private static final String[] TABS = {"Health", "Hitbox", "Target ESP", "Inventory", "General"};
    private static final int SIDE_W = 104, CTRL_W = 150;
    private static int lastTab = 0;

    private final Screen parent;
    private int px, py, pw, ph;
    private int tab = lastTab;
    private int rowX, rowW;

    public ConfigScreen(Screen parent) {
        super(Text.literal("Visual HUD"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        pw = Math.min(470, width - 16);
        ph = Math.min(300, height - 16);
        px = (width - pw) / 2;
        py = (height - ph) / 2;

        for (int i = 0; i < TABS.length; i++) {
            final int idx = i;
            addDrawableChild(new FlatButton(px + 8, py + 46 + i * 22, SIDE_W - 16, 18,
                    () -> TABS[idx], () -> { tab = idx; lastTab = idx; clearAndInit(); }, () -> tab == idx));
        }

        rowX = px + SIDE_W + 14;
        rowW = pw - SIDE_W - 28;
        int y = py + 42;
        Config c = Config.I;

        switch (tab) {
            case 0 -> {
                y = toggle(y, "Enabled", () -> c.healthEnabled, v -> c.healthEnabled = v);
                y = toggle(y, "Players only", () -> c.healthPlayersOnly, v -> c.healthPlayersOnly = v);
                y = toggle(y, "Show name", () -> c.healthShowName, v -> c.healthShowName = v);
                y = toggle(y, "Show numbers", () -> c.healthShowNumber, v -> c.healthShowNumber = v);
                y = toggle(y, "Damage trail animation", () -> c.healthSmooth, v -> c.healthSmooth = v);
                y = toggle(y, "Absorption hearts", () -> c.healthAbsorption, v -> c.healthAbsorption = v);
                y = slider(y, "Scale", 0.6f, 2f, 0.05f, "%.2fx", () -> c.healthScale, v -> c.healthScale = v);
                y = slider(y, "Offset below crosshair", 0f, 80f, 1f, "%.0f px",
                        () -> (float) c.healthOffsetY, v -> c.healthOffsetY = Math.round(v));
                y = color(y, "Heart color", () -> c.healthColor, v -> c.healthColor = v);
                y = color(y, "Damage trail color", () -> c.healthTrailColor, v -> c.healthTrailColor = v);
            }
            case 1 -> {
                y = toggle(y, "Enabled", () -> c.hitboxEnabled, v -> c.hitboxEnabled = v);
                y = cycle(y, "Show for", new String[]{"Target only", "Players", "All living"},
                        () -> c.hitboxMode, v -> c.hitboxMode = v);
                y = toggle(y, "Translucent fill", () -> c.hitboxFill, v -> c.hitboxFill = v);
                y = toggle(y, "Flash when you hit", () -> c.hitboxHitFlash, v -> c.hitboxHitFlash = v);
                y = slider(y, "Line opacity", 0.1f, 1f, 0.05f, "%.2f", () -> c.hitboxAlpha, v -> c.hitboxAlpha = v);
                y = slider(y, "Fill opacity", 0.02f, 0.6f, 0.02f, "%.2f", () -> c.hitboxFillAlpha, v -> c.hitboxFillAlpha = v);
                y = slider(y, "Size offset", -0.1f, 0.3f, 0.01f, "%.2f", () -> c.hitboxExpand, v -> c.hitboxExpand = v);
                y = slider(y, "Flash duration", 100f, 1000f, 50f, "%.0f ms",
                        () -> (float) c.hitboxFlashMs, v -> c.hitboxFlashMs = Math.round(v));
                y = slider(y, "Range (players / all)", 4f, 64f, 1f, "%.0f m", () -> c.hitboxRange, v -> c.hitboxRange = v);
                y = color(y, "Hitbox color", () -> c.hitboxColor, v -> c.hitboxColor = v);
                y = color(y, "Hit flash color", () -> c.hitboxHitColor, v -> c.hitboxHitColor = v);
            }
            case 2 -> {
                y = toggle(y, "Enabled", () -> c.espEnabled, v -> c.espEnabled = v);
                y = cycle(y, "Style", new String[]{"Ring", "Brackets", "Ring + brackets"},
                        () -> c.espStyle, v -> c.espStyle = v);
                y = toggle(y, "Rainbow", () -> c.espRainbow, v -> c.espRainbow = v);
                y = slider(y, "Opacity", 0.1f, 1f, 0.05f, "%.2f", () -> c.espAlpha, v -> c.espAlpha = v);
                y = slider(y, "Ring speed", 0.3f, 3f, 0.1f, "%.1fx", () -> c.espSpeed, v -> c.espSpeed = v);
                y = slider(y, "Size", 0.7f, 1.6f, 0.05f, "%.2fx", () -> c.espSize, v -> c.espSize = v);
                y = color(y, "Color", () -> c.espColor, v -> c.espColor = v);
            }
            case 3 -> {
                y = toggle(y, "Enabled", () -> c.invEnabled, v -> c.invEnabled = v);
                y = cycle(y, "Position", new String[]{"Top left", "Top right", "Bottom left", "Bottom right"},
                        () -> c.invAnchor, v -> c.invAnchor = v);
                y = toggle(y, "Item counts", () -> c.invCounts, v -> c.invCounts = v);
                y = toggle(y, "Slot backgrounds", () -> c.invSlotBg, v -> c.invSlotBg = v);
                y = toggle(y, "Armor + offhand row", () -> c.invArmor, v -> c.invArmor = v);
                y = slider(y, "Scale", 0.6f, 2f, 0.05f, "%.2fx", () -> c.invScale, v -> c.invScale = v);
                y = slider(y, "Background opacity", 0f, 1f, 0.05f, "%.2f", () -> c.invBgAlpha, v -> c.invBgAlpha = v);
                y = slider(y, "Margin", 0f, 60f, 1f, "%.0f px",
                        () -> (float) c.invMargin, v -> c.invMargin = Math.round(v));
            }
            default -> {
                y = slider(y, "Target range (blocks)", 4f, 48f, 1f, "%.0f", () -> c.targetRange, v -> c.targetRange = v);
                addDrawableChild(new FlatButton(rowX, y + 10, CTRL_W, 18, () -> "Reset all settings",
                        () -> { Config.reset(); clearAndInit(); }, () -> false));
            }
        }
    }

    private int toggle(int y, String label, BooleanSupplier g, Consumer<Boolean> s) {
        addDrawableChild(new Toggle(rowX, y, rowW, label, g, s));
        return y + 19;
    }

    private int slider(int y, String label, float min, float max, float step, String fmt,
                       Supplier<Float> g, Consumer<Float> s) {
        addDrawableChild(new Slider(rowX, y, rowW, label, min, max, step, fmt, g, s));
        return y + 19;
    }

    private int cycle(int y, String label, String[] opts, IntSupplier g, IntConsumer s) {
        addDrawableChild(new Cycle(rowX, y, rowW, label, opts, g, s));
        return y + 19;
    }

    private int color(int y, String label, IntSupplier g, IntConsumer s) {
        addDrawableChild(new ColorPick(rowX, y, rowW, label, g, s));
        return y + 30;
    }

    // ------------------------------------------------------------------ screen plumbing

    @Override
    public void renderBackground(DrawContext ctx, int mx, int my, float delta) {
        ctx.fill(0, 0, width, height, 0x99000000);                       // plain dim, no blur (cheaper)
        Draw.round(ctx, px - 1, py - 1, px + pw + 1, py + ph + 1, 0x557C5CFF);
        Draw.round(ctx, px, py, px + pw, py + ph, 0xF0121218);
        ctx.fill(px + 1, py + 1, px + SIDE_W, py + ph - 1, 0xF00D0D12);   // sidebar
        ctx.fill(px + SIDE_W, py + 34, px + pw - 1, py + 35, 0x337C5CFF);  // header line
    }

    @Override
    public void render(DrawContext ctx, int mx, int my, float delta) {
        super.render(ctx, mx, my, delta);
        ctx.drawTextWithShadow(textRenderer, "VISUAL HUD", px + 14, py + 14, Draw.ACCENT);
        ctx.drawTextWithShadow(textRenderer, "Right Shift - close", px + 10, py + ph - 14, 0xFF6E6E80);
        ctx.drawTextWithShadow(textRenderer, TABS[tab], rowX, py + 14, 0xFFFFFFFF);
        if (tab == 0) {   // live heart preview
            HealthHud.draw(ctx, textRenderer, px + pw - 80, py + 9, 0.7f, null, 13.5f, 17f, 20f, 0f, false);
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_RIGHT_SHIFT) {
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
        if (client != null) client.setScreen(parent);
    }

    @Override
    public void removed() {
        Config.save();
    }

    // ------------------------------------------------------------------ widgets

    /** Label on the left (drawn by the widget), control on the right. */
    private abstract static class Row extends ClickableWidget {
        protected final int rowX;
        protected final String label;

        Row(int rowX, int y, int rowW, int h, String label) {
            super(rowX + rowW - CTRL_W, y, CTRL_W, h, Text.empty());
            this.rowX = rowX;
            this.label = label;
        }

        @Override
        public void renderWidget(DrawContext ctx, int mx, int my, float delta) {
            MinecraftClient mc = MinecraftClient.getInstance();
            ctx.drawTextWithShadow(mc.textRenderer, label, rowX, getY() + (getHeight() - 8) / 2 + 1, 0xFFD0D0DC);
            control(ctx, mc, mx, my);
        }

        protected abstract void control(DrawContext ctx, MinecraftClient mc, int mx, int my);

        @Override
        public void appendClickableNarrations(NarrationMessageBuilder builder) {}
    }

    private static final class Toggle extends Row {
        private final BooleanSupplier get;
        private final Consumer<Boolean> set;

        Toggle(int rowX, int y, int rowW, String label, BooleanSupplier get, Consumer<Boolean> set) {
            super(rowX, y, rowW, 16, label);
            this.get = get;
            this.set = set;
        }

        @Override
        protected void control(DrawContext ctx, MinecraftClient mc, int mx, int my) {
            boolean on = get.getAsBoolean();
            int x = getX() + getWidth() - 30, y = getY() + 2;
            Draw.round(ctx, x, y, x + 28, y + 12, on ? Draw.ACCENT : 0xFF34343F);
            if (isHovered()) Draw.border(ctx, x - 1, y - 1, x + 29, y + 13, 0x55FFFFFF);
            int kx = on ? x + 28 - 12 : x + 2;
            ctx.fill(kx, y + 2, kx + 10, y + 10, 0xFFFFFFFF);
        }

        @Override
        public void onClick(double mouseX, double mouseY) {
            set.accept(!get.getAsBoolean());
        }
    }

    private static final class Slider extends Row {
        private final float min, max, step;
        private final String fmt;
        private final Supplier<Float> get;
        private final Consumer<Float> set;

        Slider(int rowX, int y, int rowW, String label, float min, float max, float step, String fmt,
               Supplier<Float> get, Consumer<Float> set) {
            super(rowX, y, rowW, 16, label);
            this.min = min;
            this.max = max;
            this.step = step;
            this.fmt = fmt;
            this.get = get;
            this.set = set;
        }

        @Override
        protected void control(DrawContext ctx, MinecraftClient mc, int mx, int my) {
            float v = get.get();
            float t = Math.max(0f, Math.min(1f, (v - min) / (max - min)));
            int x = getX(), w = getWidth(), cy = getY() + 8;
            ctx.fill(x, cy - 2, x + w, cy + 2, 0xFF2A2A36);
            ctx.fill(x, cy - 2, x + Math.round(w * t), cy + 2, Draw.ACCENT);
            int kx = x + Math.round((w - 6) * t);
            ctx.fill(kx, cy - 6, kx + 6, cy + 6, isHovered() ? 0xFFFFFFFF : 0xFFE0E0EA);
            String s = String.format(Locale.ROOT, fmt, v);
            ctx.drawTextWithShadow(mc.textRenderer, s, x - 8 - mc.textRenderer.getWidth(s), getY() + 4, 0xFF9A9AAE);
        }

        private void setFrom(double mouseX) {
            double t = Math.max(0, Math.min(1, (mouseX - getX()) / (double) getWidth()));
            float v = min + (float) t * (max - min);
            if (step > 0) v = Math.round(v / step) * step;
            v = Math.max(min, Math.min(max, v));
            if (Math.abs(v) < 1e-4f) v = 0f;
            set.accept(v);
        }

        @Override
        public void onClick(double mouseX, double mouseY) {
            setFrom(mouseX);
        }

        @Override
        public void onDrag(double mouseX, double mouseY, double deltaX, double deltaY) {
            setFrom(mouseX);
        }
    }

    private static final class Cycle extends Row {
        private final String[] opts;
        private final IntSupplier get;
        private final IntConsumer set;

        Cycle(int rowX, int y, int rowW, String label, String[] opts, IntSupplier get, IntConsumer set) {
            super(rowX, y, rowW, 16, label);
            this.opts = opts;
            this.get = get;
            this.set = set;
        }

        @Override
        protected void control(DrawContext ctx, MinecraftClient mc, int mx, int my) {
            int x = getX(), y = getY(), w = getWidth(), h = getHeight();
            Draw.round(ctx, x, y, x + w, y + h, isHovered() ? 0xFF2C2C3A : 0xFF22222C);
            Draw.border(ctx, x, y, x + w, y + h, 0x337C5CFF);
            String s = opts[Math.floorMod(get.getAsInt(), opts.length)];
            ctx.drawCenteredTextWithShadow(mc.textRenderer, s, x + w / 2, y + (h - 8) / 2 + 1, 0xFFFFFFFF);
        }

        @Override
        public void onClick(double mouseX, double mouseY) {
            set.accept((get.getAsInt() + 1) % opts.length);
        }
    }

    private static final class ColorPick extends Row {
        private static final int[] PRESETS = {
                0xFF1744, 0xFF9100, 0xFFEA00, 0x00E676, 0x00E5FF, 0x2979FF, 0xD500F9, 0xFFFFFF
        };
        private final IntSupplier get;
        private final IntConsumer set;
        private boolean dragHue;

        ColorPick(int rowX, int y, int rowW, String label, IntSupplier get, IntConsumer set) {
            super(rowX, y, rowW, 26, label);
            this.get = get;
            this.set = set;
        }

        @Override
        protected void control(DrawContext ctx, MinecraftClient mc, int mx, int my) {
            int x = getX(), y = getY(), w = getWidth();
            int cur = get.getAsInt() & 0xFFFFFF;

            // current colour chip next to the control
            ctx.fill(x - 22, y + 4, x - 8, y + 18, 0xFF000000 | cur);
            Draw.border(ctx, x - 22, y + 4, x - 8, y + 18, 0x88FFFFFF);

            int sw = w / PRESETS.length;
            for (int i = 0; i < PRESETS.length; i++) {
                int sx = x + i * sw;
                ctx.fill(sx, y, sx + sw - 2, y + 10, 0xFF000000 | PRESETS[i]);
                if (PRESETS[i] == cur) Draw.border(ctx, sx - 1, y - 1, sx + sw - 1, y + 11, 0xFFFFFFFF);
            }
            for (int i = 0; i < w; i++)                                   // hue bar
                ctx.fill(x + i, y + 14, x + i + 1, y + 24, 0xFF000000 | Draw.hsv(i / (float) w, 1f, 1f));
            int hx = x + Math.round(Draw.hueOf(cur) * (w - 1));
            ctx.fill(hx - 1, y + 12, hx + 1, y + 26, 0xFFFFFFFF);
        }

        private void setHue(double mouseX) {
            double t = Math.max(0, Math.min(1, (mouseX - getX()) / (double) getWidth()));
            set.accept(Draw.hsv((float) t * 0.999f, 1f, 1f));
        }

        @Override
        public void onClick(double mouseX, double mouseY) {
            if (mouseY < getY() + 12) {
                dragHue = false;
                int sw = getWidth() / PRESETS.length;
                int i = (int) Math.max(0, Math.min(PRESETS.length - 1, (mouseX - getX()) / sw));
                set.accept(PRESETS[i]);
            } else {
                dragHue = true;
                setHue(mouseX);
            }
        }

        @Override
        public void onDrag(double mouseX, double mouseY, double deltaX, double deltaY) {
            if (dragHue) setHue(mouseX);
        }
    }

    /** Flat button used for the tabs and "reset". */
    private static final class FlatButton extends ClickableWidget {
        private final Supplier<String> label;
        private final Runnable action;
        private final BooleanSupplier selected;

        FlatButton(int x, int y, int w, int h, Supplier<String> label, Runnable action, BooleanSupplier selected) {
            super(x, y, w, h, Text.empty());
            this.label = label;
            this.action = action;
            this.selected = selected;
        }

        @Override
        public void renderWidget(DrawContext ctx, int mx, int my, float delta) {
            MinecraftClient mc = MinecraftClient.getInstance();
            boolean sel = selected.getAsBoolean();
            int bg = sel ? 0xFF2B2650 : isHovered() ? 0xFF24242E : 0xFF1B1B24;
            Draw.round(ctx, getX(), getY(), getX() + getWidth(), getY() + getHeight(), bg);
            if (sel) ctx.fill(getX(), getY() + 2, getX() + 2, getY() + getHeight() - 2, Draw.ACCENT);
            ctx.drawCenteredTextWithShadow(mc.textRenderer, label.get(), getX() + getWidth() / 2,
                    getY() + (getHeight() - 8) / 2 + 1, sel ? 0xFFFFFFFF : 0xFFB8B8C8);
        }

        @Override
        public void onClick(double mouseX, double mouseY) {
            action.run();
        }

        @Override
        public void appendClickableNarrations(NarrationMessageBuilder builder) {}
    }
}
