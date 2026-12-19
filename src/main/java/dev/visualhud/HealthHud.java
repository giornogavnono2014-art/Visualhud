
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

/**
 * SHPAKVISUAL Health HUD.
 * Pixel hearts with configurable colors and smooth damage trail.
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

    private static final int W = 7;
    private static final int H = 6;
    private static final int S = 2;
    private static final int PITCH = (W + 1) * S;
    private static final int ROW_PITCH = H * S + 4;

    private static final List<int[]> FILL = new ArrayList<>();
    private static final List<int[]> OUTLINE = new ArrayList<>();

    private static final float SMOOTH_RATE = -0.22314355f;

    private static LivingEntity shownEntity;
    private static float shown;
    private static long lastNs;

    static {
        boolean[][] shape = new boolean[H][W];

        for (int y = 0; y < H; y++) {
            for (int x = 0; x < W; x++) {
                shape[y][x] = SHAPE[y].charAt(x) == 'X';
            }
        }

        runs(shape, 0, FILL);

        boolean[][] expanded = new boolean[H + 2][W + 2];

        for (int y = 0; y < H + 2; y++) {
            for (int x = 0; x < W + 2; x++) {
                boolean found = false;

                for (int dy = -1; dy <= 1 && !found; dy++) {
                    for (int dx = -1; dx <= 1 && !found; dx++) {
                        int oy = y - 1 + dy;
                        int ox = x - 1 + dx;

                        if (oy >= 0 && oy < H && ox >= 0 && ox < W
                                && shape[oy][ox]) {
                            found = true;
                        }
                    }
                }

                expanded[y][x] = found;
            }
        }

        runs(expanded, 1, OUTLINE);
    }

    private HealthHud() {
    }

    private static void runs(boolean[][] shape, int offset, List<int[]> output) {
        for (int y = 0; y < shape.length; y++) {
            int x = 0;

            while (x < shape[y].length) {
                if (!shape[y][x]) {
                    x++;
                    continue;
                }

                int start = x;

                while (x < shape[y].length && shape[y][x]) {
                    x++;
                }

                output.add(new int[]{
                        y - offset,
                        start - offset,
                        x - offset
                });
            }
        }
    }

    public static void render(DrawContext ctx, MinecraftClient mc) {
        Config c = Config.I;

        if (!c.healthEnabled || mc.player == null) {
            resetTracking();
            return;
        }

        LivingEntity target = TargetTracker.hudTarget;

        if (target == null || !target.isAlive()) {
            resetTracking();
            return;
        }

        if (c.healthPlayersOnly && !(target instanceof PlayerEntity)) {
            resetTracking();
            return;
        }

        float hp = safeNonNegative(target.getHealth());
        float max = Math.max(1f, safeNonNegative(target.getMaxHealth()));

        long now = System.nanoTime();

        float dt = lastNs == 0L
                ? 0f
                : Math.max(0f, Math.min(5f,
                (now - lastNs) / 50_000_000f));

        lastNs = now;

        if (target != shownEntity) {
            shownEntity = target;
            shown = hp;
        } else if (hp >= shown || !c.healthSmooth) {
            shown = hp;
        } else if (dt > 0f) {
            float factor = 1f - (float) Math.exp(SMOOTH_RATE * dt);
            shown += (hp - shown) * factor;
        }

        int centerX = ctx.getScaledWindowWidth() / 2;
        int centerY = ctx.getScaledWindowHeight() / 2;

        int y = centerY + c.healthOffsetY;

        Text name = c.healthShowName
                ? target.getDisplayName()
                : null;

        draw(
                ctx,
                mc.textRenderer,
                centerX,
                y,
                c.healthScale,
                name,
                hp,
                shown,
                max,
                target.getAbsorptionAmount(),
                c.healthShowNumber
        );
    }

    private static void resetTracking() {
        shownEntity = null;
        shown = 0f;
        lastNs = 0L;
    }

    private static float safeNonNegative(float value) {
        if (!Float.isFinite(value)) {
            return 0f;
        }

        return Math.max(0f, value);
    }

    /**
     * Draws a centered health block.
     * Returns the rendered height in screen pixels.
     */
    public static int draw(
            DrawContext ctx,
            TextRenderer tr,
            int cx,
            int y,
            float scale,
            Text name,
            float hp,
            float trail,
            float max,
            float absorb,
            boolean number
    ) {
        Config c = Config.I;

        if (!Float.isFinite(scale)) {
            scale = 1f;
        }

        scale = Math.max(0.1f, Math.min(4f, scale));

        hp = safeNonNegative(hp);
        trail = Math.max(hp, safeNonNegative(trail));
        max = Math.max(1f, safeNonNegative(max));
        absorb = safeNonNegative(absorb);

        MatrixStack matrices = ctx.getMatrices();

        matrices.push();

        try {
            matrices.translate(cx, y, 0);
            matrices.scale(scale, scale, 1f);

            int currentY = 0;

            if (name != null) {
                ctx.drawCenteredTextWithShadow(
                        tr,
                        name,
                        0,
                        currentY,
                        0xFFFFFFFF
                );

                currentY += 11;
            }

            int total;
            float unit;

            if (max <= 20.01f) {
                total = Math.max(1, (int) Math.ceil(max / 2f));
                unit = 2f;
            } else {
                total = 10;
                unit = max / 10f;
            }

            currentY += drawRows(
                    ctx,
                    total,
                    unit,
                    hp,
                    trail,
                    c.healthColor,
                    c.healthTrailColor,
                    currentY
            );

            if (c.healthAbsorption && absorb > 0.01f) {
                int absorptionHearts = Math.min(
                        10,
                        (int) Math.ceil(absorb / 2f)
                );

                currentY += 2;

                currentY += drawRows(
                        ctx,
                        absorptionHearts,
                        2f,
                        absorb,
                        absorb,
                        0xFFD54F,
                        0xFFD54F,
                        currentY
                );
            }

            if (number) {
                String value = formatHealth(hp)
                        + " / "
                        + formatHealth(max);

                ctx.drawCenteredTextWithShadow(
                        tr,
                        value,
                        0,
                        currentY + 3,
                        0xFFE6E6EE
                );

                currentY += 13;
            }

            return Math.round(currentY * scale);
        } finally {
            matrices.pop();
        }
    }

    private static String formatHealth(float value) {
        int tenths = Math.round(value * 10f);

        return (tenths / 10)
                + "."
                + Math.abs(tenths % 10);
    }

    private static int drawRows(
            DrawContext ctx,
            int total,
            float unit,
            float value,
            float trail,
            int color,
            int trailColor,
            int top
    ) {
        if (total <= 0 || unit <= 0f) {
            return 0;
        }

        int rows = (total + 9) / 10;

        int realColor = 0xFF000000 | (color & 0xFFFFFF);
        int trailColorArgb = 0xFF000000 | (trailColor & 0xFFFFFF);

        for (int row = 0; row < rows; row++) {
            int count = Math.min(10, total - row * 10);

            int left = -(count * PITCH) / 2;
            int heartY = top + row * ROW_PITCH + S;

            // Draw outlines first.
            for (int i = 0; i < count; i++) {
                int heartX = left + i * PITCH + S;

                for (int[] rect : OUTLINE) {
                    ctx.fill(
                            heartX + rect[1] * S,
                            heartY + rect[0] * S,
                            heartX + rect[2] * S,
                            heartY + (rect[0] + 1) * S,
                            0xD00A0A10
                    );
                }
            }

            // Draw empty, trail and real health.
            for (int i = 0; i < count; i++) {
                int index = row * 10 + i;
                int heartX = left + i * PITCH + S;

                float realLevel = level(value, unit, index);
                float trailLevel = level(trail, unit, index);

                fillShape(
                        ctx,
                        heartX,
                        heartY,
                        0xFF2B2B35,
                        1f
                );

                if (trailLevel > realLevel) {
                    fillShape(
                            ctx,
                            heartX,
                            heartY,
                            trailColorArgb,
                            trailLevel
                    );
                }

                if (realLevel > 0f) {
                    fillShape(
                            ctx,
                            heartX,
                            heartY,
                            realColor,
                            realLevel
                    );

                    ctx.fill(
                            heartX + S,
                            heartY + S,
                            heartX + 2 * S,
                            heartY + 2 * S,
                            0x66FFFFFF
                    );
                }
            }
        }

        return (rows - 1) * ROW_PITCH + (H + 2) * S;
    }

    private static float level(float value, float unit, int index) {
        float result = (value - unit * index) / unit;

        if (result <= 0f) {
            return 0f;
        }

        if (result >= 1f) {
            return 1f;
        }

        return Math.max(
                0.5f,
                Math.round(result * 2f) / 2f
        );
    }

    private static void fillShape(
            DrawContext ctx,
            int heartX,
            int heartY,
            int color,
            float fraction
    ) {
        if (fraction <= 0f) {
            return;
        }

        fraction = Math.min(1f, fraction);

        int clip = heartX + Math.round(W * S * fraction);

        for (int[] rect : FILL) {
            int x0 = heartX + rect[1] * S;

            if (x0 >= clip) {
                continue;
            }

            int x1 = Math.min(
                    heartX + rect[2] * S,
                    clip
            );

            ctx.fill(
                    x0,
                    heartY + rect[0] * S,
                    x1,
                    heartY + (rect[0] + 1) * S,
                    color
            );
        }
    }
}
