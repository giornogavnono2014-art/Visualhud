package dev.visualhud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Hearts under the crosshair. Hearts are drawn from a tiny pixel pattern with plain
 * rectangles (no textures), so it is very cheap and the colours are fully configurable.
 */
public final class HealthHud {
    private static final String[] SHAPE = {
            ".XX.XX.",
            "XXXXXXX",
            "XXXXXXX",
            ".XXXXX.",
            "..XXX..",
            "...X..."
    };
    private static final int W = 7, H = 6;
    private static final int S = 2;                 // screen pixels per pattern cell
    private static final int PITCH = (W + 1) * S;   // distance between hearts
    private static final int ROW_PITCH = H * S + 4;

    private static final List<int[]> FILL = new ArrayList<>();     // {row, x0, x1}
    private static final List<int[]> OUTLINE = new ArrayList<>();

    static {
        boolean[][] g = new boolean[H][W];
        for (int y = 0; y < H; y++)
            for (int x = 0; x < W; x++)
                g[y][x] = SHAPE[y].charAt(x) == 'X';
        runs(g, 0, FILL);

        boolean[][] d = new boolean[H + 2][W + 2];
        for (int y = 0; y < H + 2; y++) {
            for (int x = 0; x < W + 2; x++) {
                boolean on = false;
                for (int dy = -1; dy <= 1 && !on; dy++) {
                    for (int dx = -1; dx <= 1 && !on; dx++) {
                        int oy = y - 1 + dy, ox = x - 1 + dx;
                        if (oy >= 0 && oy < H && ox >= 0 && ox < W && g[oy][ox]) on = true;
                    }
                }
                d[y][x] = on;
            }
        }
        runs(d, 1, OUTLINE);
    }

    private static void runs(boolean[][] g, int off, List<int[]> out) {
        for (int y = 0; y < g.length; y++) {
            int x = 0;
            while (x < g[y].length) {
                if (!g[y][x]) { x++; continue; }
                int start = x;
                while (x < g[y].length && g[y][x]) x++;
                out.add(new int[]{y - off, start - off, x - off});
            }
        }
    }

    // ---- live state for the smooth "damage trail"
    private static LivingEntity shownEntity;
    private static float shown;
    private static long lastNs;

    private HealthHud() {}

    public static void render(DrawContext ctx, MinecraftClient mc) {
        Config c = Config.I;
        if (!c.healthEnabled) return;
        LivingEntity t = TargetTracker.hudTarget;
        if (t == null || !t.isAlive()) {
            shownEntity = null;
            return;
        }
        if (c.healthPlayersOnly && !(t instanceof PlayerEntity)) return;

        float hp = Math.max(0f, t.getHealth());
        float max = Math.max(1f, t.getMaxHealth());

        long now = System.nanoTime();
        float dt = shownEntity == null ? 0f : Math.min(5f, (now - lastNs) / 50_000_000f);
        lastNs = now;
        if (t != shownEntity) {
            shownEntity = t;
            shown = hp;
        } else if (hp >= shown || !c.healthSmooth) {
            shown = hp;
        } else {
            shown += (hp - shown) * (1f - (float) Math.pow(0.8, dt));
        }

        int cx = ctx.getScaledWindowWidth() / 2;
        int y = ctx.getScaledWindowHeight() / 2 + c.healthOffsetY;
        Text name = c.healthShowName ? t.getDisplayName() : null;
        draw(ctx, mc.textRenderer, cx, y, c.healthScale, name, hp, shown, max,
                t.getAbsorptionAmount(), c.healthShowNumber);
    }

    /** Draws a whole health block centred on cx. Also used by the menu preview. Returns height in px. */
    public static int draw(DrawContext ctx, TextRenderer tr, int cx, int y, float scale, Text name,
                           float hp, float trail, float max, float absorb, boolean number) {
        Config c = Config.I;
        MatrixStack m = ctx.getMatrices();
        m.push();
        m.translate(cx, y, 0);
        m.scale(scale, scale, 1f);

        int cy = 0;
        if (name != null) {
            ctx.drawCenteredTextWithShadow(tr, name, 0, 0, 0xFFFFFFFF);
            cy = 11;
        }

        int total;
        float unit;
        if (max <= 20.01f) {
            total = Math.max(1, (int) Math.ceil(max / 2f));
            unit = 2f;
        } else {                       // big HP pools: always 10 hearts, each = max/10
            total = 10;
            unit = max / 10f;
        }
        cy += drawRows(ctx, total, unit, hp, trail, c.healthColor, c.healthTrailColor, cy);

        if (c.healthAbsorption && absorb > 0.01f) {
            int at = Math.min(10, (int) Math.ceil(absorb / 2f));
            cy += 2;
            cy += drawRows(ctx, at, 2f, absorb, absorb, 0xFFD54F, 0xFFD54F, cy);
        }

        if (number) {
            String s = fmt(hp) + " / " + fmt(max);
            ctx.drawCenteredTextWithShadow(tr, s, 0, cy + 3, 0xFFE6E6EE);
            cy += 13;
        }
        m.pop();
        return Math.round(cy * scale);
    }

    private static String fmt(float v) {
        return String.format(Locale.ROOT, "%.1f", v);
    }

    private static int drawRows(DrawContext ctx, int total, float unit, float value, float trail,
                                int color, int trailColor, int top) {
        int rows = (total + 9) / 10;
        int real = 0xFF000000 | color;
        int trl = 0xFF000000 | trailColor;
        for (int row = 0; row < rows; row++) {
            int n = Math.min(10, total - row * 10);
            int left = -(n * PITCH) / 2;
            int hy = top + row * ROW_PITCH + S;

            for (int i = 0; i < n; i++) {                       // outlines first
                int hx = left + i * PITCH + S;
                for (int[] r : OUTLINE)
                    ctx.fill(hx + r[1] * S, hy + r[0] * S, hx + r[2] * S, hy + (r[0] + 1) * S, 0xD00A0A10);
            }
            for (int i = 0; i < n; i++) {
                int idx = row * 10 + i;
                int hx = left + i * PITCH + S;
                float lvReal = level(value, unit, idx);
                float lvTrail = level(trail, unit, idx);

                fillShape(ctx, hx, hy, 0xFF2B2B35, 1f);                 // empty heart
                if (lvTrail > lvReal) fillShape(ctx, hx, hy, trl, lvTrail);
                if (lvReal > 0f) {
                    fillShape(ctx, hx, hy, real, lvReal);
                    ctx.fill(hx + S, hy + S, hx + 2 * S, hy + 2 * S, 0x66FFFFFF);   // shine
                }
            }
        }
        return (rows - 1) * ROW_PITCH + (H + 2) * S;
    }

    private static float level(float v, float unit, int idx) {
        float lv = (v - unit * idx) / unit;
        if (lv <= 0f) return 0f;
        if (lv >= 1f) return 1f;
        return Math.max(0.5f, Math.round(lv * 2f) / 2f);
    }

    private static void fillShape(DrawContext ctx, int hx, int hy, int argb, float fraction) {
        int clip = hx + Math.round(W * S * fraction);
        for (int[] r : FILL) {
            int x0 = hx + r[1] * S;
            if (x0 >= clip) continue;
            int x1 = Math.min(hx + r[2] * S, clip);
            ctx.fill(x0, hy + r[0] * S, x1, hy + (r[0] + 1) * S, argb);
        }
    }
}
