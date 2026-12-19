
package dev.visualhud;

import net.minecraft.client.gui.DrawContext;

public final class Draw {
    public static int ACCENT = 0xFF7C5CFF;
    private static int ACTIVE_BACKGROUND = 0x121218;

    private Draw() {}

    public static void updateTheme() {
        Config c = Config.I;

        switch (c.theme) {
            case 0 -> {
                ACCENT = 0xFF7C5CFF;
                ACTIVE_BACKGROUND = 0x121218;
            }
            case 1 -> {
                ACCENT = 0xFF3478F6;
                ACTIVE_BACKGROUND = 0xEEEEF2;
            }
            case 2 -> {
                ACCENT = 0xFF00D9FF;
                ACTIVE_BACKGROUND = 0x080D18;
            }
            case 3 -> {
                ACCENT = 0xFFFF36B7;
                ACTIVE_BACKGROUND = 0x160B20;
            }
            case 4 -> {
                ACCENT = 0xFF70E1C1;
                ACTIVE_BACKGROUND = 0x14201E;
            }
            default -> {
                ACCENT = 0xFF000000 | (c.accentColor & 0xFFFFFF);
                ACTIVE_BACKGROUND = c.backgroundColor & 0xFFFFFF;
            }
        }
    }

    public static int accent() {
        updateTheme();
        return ACCENT;
    }

    public static int background() {
        updateTheme();
        return argb(ACTIVE_BACKGROUND, Config.I.menuAlpha);
    }

    public static int panel() {
        return argb(Config.I.panelColor, Config.I.menuAlpha);
    }

    public static int text() {
        return 0xFF000000 | (Config.I.textColor & 0xFFFFFF);
    }

    public static int argb(int rgb, float alpha) {
        int a = Math.max(0, Math.min(255, Math.round(alpha * 255f)));
        return (a << 24) | (rgb & 0xFFFFFF);
    }

    public static int mix(int a, int b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int r = Math.round(((a >> 16 & 255) * (1 - t)) + ((b >> 16 & 255) * t));
        int g = Math.round(((a >> 8 & 255) * (1 - t)) + ((b >> 8 & 255) * t));
        int bl = Math.round(((a & 255) * (1 - t)) + ((b & 255) * t));
        return r << 16 | g << 8 | bl;
    }

    public static int hsv(float h, float s, float v) {
        h -= (float) Math.floor(h);
        float f = h * 6f;
        int i = (int) f;
        float ff = f - i;
        float p = v * (1 - s);
        float q = v * (1 - s * ff);
        float t = v * (1 - s * (1 - ff));
        float r, g, b;

        switch (i % 6) {
            case 0 -> { r = v; g = t; b = p; }
            case 1 -> { r = q; g = v; b = p; }
            case 2 -> { r = p; g = v; b = t; }
            case 3 -> { r = p; g = q; b = v; }
            case 4 -> { r = t; g = p; b = v; }
            default -> { r = v; g = p; b = q; }
        }

        return Math.round(r * 255) << 16
                | Math.round(g * 255) << 8
                | Math.round(b * 255);
    }

    public static float hueOf(int rgb) {
        float r = (rgb >> 16 & 255) / 255f;
        float g = (rgb >> 8 & 255) / 255f;
        float b = (rgb & 255) / 255f;
        float max = Math.max(r, Math.max(g, b));
        float min = Math.min(r, Math.min(g, b));
        float d = max - min;

        if (d < 0.00001f) return 0f;

        float h;
        if (max == r) h = ((g - b) / d) % 6f;
        else if (max == g) h = (b - r) / d + 2f;
        else h = (r - g) / d + 4f;

        h /= 6f;
        return h < 0 ? h + 1f : h;
    }

    public static void round(DrawContext c, int x1, int y1, int x2, int y2, int col) {
        if (x2 <= x1 || y2 <= y1) return;
        c.fill(x1 + 1, y1, x2 - 1, y2, col);
        c.fill(x1, y1 + 1, x1 + 1, y2 - 1, col);
        c.fill(x2 - 1, y1 + 1, x2, y2 - 1, col);
    }

    public static void border(DrawContext c, int x1, int y1, int x2, int y2, int col) {
        if (x2 <= x1 || y2 <= y1) return;
        c.fill(x1, y1, x2, y1 + 1, col);
        c.fill(x1, y2 - 1, x2, y2, col);
        c.fill(x1, y1 + 1, x1 + 1, y2 - 1, col);
        c.fill(x2 - 1, y1 + 1, x2, y2 - 1, col);
    }
}
