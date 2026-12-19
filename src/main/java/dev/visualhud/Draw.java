package dev.visualhud;

import net.minecraft.client.gui.DrawContext;

/** Small drawing / colour helpers. */
public final class Draw {
    public static final int ACCENT = 0xFF7C5CFF;

    private Draw() {}

    public static int argb(int rgb, float alpha) {
        int a = Math.max(0, Math.min(255, Math.round(alpha * 255f)));
        return (a << 24) | (rgb & 0xFFFFFF);
    }

    public static int mix(int a, int b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int r = Math.round(((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
        int g = Math.round(((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
        int bl = Math.round((a & 255) * (1 - t) + (b & 255) * t);
        return (r << 16) | (g << 8) | bl;
    }

    public static int hsv(float h, float s, float v) {
        h = h - (float) Math.floor(h);
        float f = h * 6f;
        int i = (int) f;
        float ff = f - i;
        float p = v * (1 - s), q = v * (1 - s * ff), t = v * (1 - s * (1 - ff));
        float r, g, b;
        switch (i % 6) {
            case 0 -> { r = v; g = t; b = p; }
            case 1 -> { r = q; g = v; b = p; }
            case 2 -> { r = p; g = v; b = t; }
            case 3 -> { r = p; g = q; b = v; }
            case 4 -> { r = t; g = p; b = v; }
            default -> { r = v; g = p; b = q; }
        }
        return (Math.round(r * 255) << 16) | (Math.round(g * 255) << 8) | Math.round(b * 255);
    }

    public static float hueOf(int rgb) {
        float r = ((rgb >> 16) & 255) / 255f, g = ((rgb >> 8) & 255) / 255f, b = (rgb & 255) / 255f;
        float max = Math.max(r, Math.max(g, b)), min = Math.min(r, Math.min(g, b)), d = max - min;
        if (d < 1e-5f) return 0f;
        float h;
        if (max == r) h = ((g - b) / d) % 6f;
        else if (max == g) h = (b - r) / d + 2f;
        else h = (r - g) / d + 4f;
        h /= 6f;
        if (h < 0) h += 1f;
        return h;
    }

    /** Rectangle with cut corners (3 fills, no overdraw). */
    public static void round(DrawContext c, int x1, int y1, int x2, int y2, int col) {
        c.fill(x1 + 1, y1, x2 - 1, y2, col);
        c.fill(x1, y1 + 1, x1 + 1, y2 - 1, col);
        c.fill(x2 - 1, y1 + 1, x2, y2 - 1, col);
    }

    public static void border(DrawContext c, int x1, int y1, int x2, int y2, int col) {
        c.fill(x1, y1, x2, y1 + 1, col);
        c.fill(x1, y2 - 1, x2, y2, col);
        c.fill(x1, y1 + 1, x1 + 1, y2 - 1, col);
        c.fill(x2 - 1, y1 + 1, x2, y2 - 1, col);
    }
}
