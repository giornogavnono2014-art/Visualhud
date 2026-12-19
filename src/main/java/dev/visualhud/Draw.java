
package dev.visualhud;

import net.minecraft.client.gui.DrawContext;

/**
 * SHPAKVISUAL drawing and color utilities.
 * Lightweight helpers shared by HUD and menu rendering.
 */
public final class Draw {
    public static final int ACCENT = 0xFF7C5CFF;

    private Draw() {
    }

    /** Creates an ARGB color from RGB and normalized alpha. */
    public static int argb(int rgb, float alpha) {
        if (!Float.isFinite(alpha)) {
            alpha = 1f;
        }

        int a = Math.round(clamp(alpha, 0f, 1f) * 255f);
        return (a << 24) | (rgb & 0xFFFFFF);
    }

    /** Mixes two RGB colors. */
    public static int mix(int a, int b, float t) {
        if (!Float.isFinite(t)) {
            t = 0f;
        }

        t = clamp(t, 0f, 1f);

        int r = Math.round(channel(a, 16) * (1f - t) + channel(b, 16) * t);
        int g = Math.round(channel(a, 8) * (1f - t) + channel(b, 8) * t);
        int bl = Math.round(channel(a, 0) * (1f - t) + channel(b, 0) * t);

        return (r << 16) | (g << 8) | bl;
    }

    /** Converts HSV to RGB. Hue wraps around; saturation and value are clamped. */
    public static int hsv(float h, float s, float v) {
        if (!Float.isFinite(h)) h = 0f;
        if (!Float.isFinite(s)) s = 0f;
        if (!Float.isFinite(v)) v = 0f;

        h -= (float) Math.floor(h);
        s = clamp(s, 0f, 1f);
        v = clamp(v, 0f, 1f);

        float scaled = h * 6f;
        int sector = (int) scaled;
        float fraction = scaled - sector;

        float p = v * (1f - s);
        float q = v * (1f - s * fraction);
        float t = v * (1f - s * (1f - fraction));

        float r;
        float g;
        float b;

        switch (sector % 6) {
            case 0 -> {
                r = v;
                g = t;
                b = p;
            }
            case 1 -> {
                r = q;
                g = v;
                b = p;
            }
            case 2 -> {
                r = p;
                g = v;
                b = t;
            }
            case 3 -> {
                r = p;
                g = q;
                b = v;
            }
            case 4 -> {
                r = t;
                g = p;
                b = v;
            }
            default -> {
                r = v;
                g = p;
                b = q;
            }
        }

        int red = Math.round(r * 255f);
        int green = Math.round(g * 255f);
        int blue = Math.round(b * 255f);

        return (red << 16) | (green << 8) | blue;
    }

    /** Extracts hue from an RGB color. */
    public static float hueOf(int rgb) {
        float r = channel(rgb, 16) / 255f;
        float g = channel(rgb, 8) / 255f;
        float b = channel(rgb, 0) / 255f;

        float max = Math.max(r, Math.max(g, b));
        float min = Math.min(r, Math.min(g, b));
        float difference = max - min;

        if (difference < 0.00001f) {
            return 0f;
        }

        float hue;

        if (max == r) {
            hue = ((g - b) / difference) % 6f;
        } else if (max == g) {
            hue = (b - r) / difference + 2f;
        } else {
            hue = (r - g) / difference + 4f;
        }

        hue /= 6f;

        if (hue < 0f) {
            hue += 1f;
        }

        return hue;
    }

    /** Rectangle with cut corners. */
    public static void round(
            DrawContext context,
            int x1,
            int y1,
            int x2,
            int y2,
            int color
    ) {
        if (context == null || x2 <= x1 || y2 <= y1) {
            return;
        }

        if (x2 - x1 <= 2 || y2 - y1 <= 2) {
            context.fill(x1, y1, x2, y2, color);
            return;
        }

        context.fill(x1 + 1, y1, x2 - 1, y2, color);
        context.fill(x1, y1 + 1, x1 + 1, y2 - 1, color);
        context.fill(x2 - 1, y1 + 1, x2, y2 - 1, color);
    }

    /** Draws a one-pixel border. */
    public static void border(
            DrawContext context,
            int x1,
            int y1,
            int x2,
            int y2,
            int color
    ) {
        if (context == null || x2 <= x1 || y2 <= y1) {
            return;
        }

        int width = x2 - x1;
        int height = y2 - y1;

        if (width == 1 || height == 1) {
            context.fill(x1, y1, x2, y2, color);
            return;
        }

        context.fill(x1, y1, x2, y1 + 1, color);
        context.fill(x1, y2 - 1, x2, y2, color);
        context.fill(x1, y1 + 1, x1 + 1, y2 - 1, color);
        context.fill(x2 - 1, y1 + 1, x2, y2 - 1, color);
    }

    private static int channel(int color, int shift) {
        return (color >> shift) & 255;
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }
}
