
package dev.visualhud;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

public final class Config {

    private static final Gson GSON = new GsonBuilder()
            .setPrettyPrinting()
            .create();

    private static final Path FILE = FabricLoader.getInstance()
            .getConfigDir()
            .resolve("visualhud.json");

    public static Config I = new Config();

    // General
    public float targetRange = 3.5f;

    // Health HUD
    public boolean healthEnabled = true;
    public boolean healthPlayersOnly = true;
    public boolean healthShowName = true;
    public boolean healthShowNumber = true;
    public boolean healthSmooth = true;
    public boolean healthAbsorption = true;
    public float healthScale = 1.0f;
    public int healthOffsetY = 18;
    public int healthColor = 0xFF3B4A;
    public int healthTrailColor = 0xFFC857;

    // Target HUD
    public boolean targetHudEnabled = true;
    public boolean targetHudShowName = true;
    public boolean targetHudShowHealth = true;
    public boolean targetHudShowDistance = false;
    public float targetHudScale = 1.0f;
    public int targetHudOffsetX = 0;
    public int targetHudOffsetY = 45;
    public int targetHudBackground = 0x15151D;
    public float targetHudAlpha = 0.85f;

    // Hitboxes
    public boolean hitboxEnabled = true;
    public int hitboxMode = 0;
    public boolean hitboxFill = true;
    public boolean hitboxHitFlash = true;
    public float hitboxAlpha = 0.9f;
    public float hitboxFillAlpha = 0.12f;
    public float hitboxExpand = 0f;
    public int hitboxFlashMs = 400;
    public float hitboxRange = 24f;
    public int hitboxColor = 0x00E5FF;
    public int hitboxHitColor = 0xFF1744;

    // Target ESP
    public boolean espEnabled = true;
    public int espStyle = 2;
    public boolean espRainbow = false;
    public float espAlpha = 0.95f;
    public float espSpeed = 1.0f;
    public float espSize = 1.0f;
    public int espColor = 0xB388FF;

    // Inventory HUD
    public boolean invEnabled = true;
    public int invAnchor = 0;
    public boolean invCounts = true;
    public boolean invSlotBg = true;
    public boolean invArmor = true;
    public float invScale = 1.0f;
    public float invBgAlpha = 0.65f;
    public int invMargin = 6;
    public int invOffsetX = 0;
    public int invOffsetY = 0;

    // Theme Manager
    public int theme = 0;
    public int accentColor = 0x7C5CFF;
    public int backgroundColor = 0x121218;
    public int panelColor = 0x1B1B24;
    public int textColor = 0xE6E6EE;
    public float menuAlpha = 0.95f;
    public int cornerRadius = 5;

    public static void load() {
        if (!Files.exists(FILE)) {
            I = new Config();
            save();
            return;
        }

        try (Reader reader = Files.newBufferedReader(FILE)) {
            Config loaded = GSON.fromJson(reader, Config.class);

            if (loaded != null) {
                I = loaded;
            } else {
                I = new Config();
            }

            I.sanitize();

        } catch (Exception e) {
            System.err.println("[VisualHUD] Failed to load config: " + e.getMessage());
            I = new Config();
            save();
        }
    }

    public static void save() {
        try {
            Files.createDirectories(FILE.getParent());

            I.sanitize();

            try (Writer writer = Files.newBufferedWriter(FILE)) {
                GSON.toJson(I, writer);
            }

        } catch (Exception e) {
            System.err.println("[VisualHUD] Failed to save config: " + e.getMessage());
        }
    }

    public static void reset() {
        I = new Config();
        save();
    }

    private static float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    private static int clampInt(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private void sanitize() {
        targetRange = clamp(targetRange, 1f, 6f);

        healthScale = clamp(healthScale, 0.5f, 2.5f);
        healthOffsetY = clampInt(healthOffsetY, 0, 150);

        targetHudScale = clamp(targetHudScale, 0.5f, 2.5f);
        targetHudOffsetX = clampInt(targetHudOffsetX, -1000, 1000);
        targetHudOffsetY = clampInt(targetHudOffsetY, -1000, 1000);
        targetHudAlpha = clamp(targetHudAlpha, 0f, 1f);

        hitboxMode = clampInt(hitboxMode, 0, 2);
        hitboxAlpha = clamp(hitboxAlpha, 0f, 1f);
        hitboxFillAlpha = clamp(hitboxFillAlpha, 0f, 1f);
        hitboxExpand = clamp(hitboxExpand, -0.5f, 1f);
        hitboxFlashMs = clampInt(hitboxFlashMs, 50, 2000);
        hitboxRange = clamp(hitboxRange, 1f, 64f);

        espStyle = clampInt(espStyle, 0, 2);
        espAlpha = clamp(espAlpha, 0f, 1f);
        espSpeed = clamp(espSpeed, 0.1f, 5f);
        espSize = clamp(espSize, 0.5f, 2f);

        invAnchor = clampInt(invAnchor, 0, 3);
        invScale = clamp(invScale, 0.4f, 3f);
        invBgAlpha = clamp(invBgAlpha, 0f, 1f);
        invMargin = clampInt(invMargin, 0, 100);
        invOffsetX = clampInt(invOffsetX, -1000, 1000);
        invOffsetY = clampInt(invOffsetY, -1000, 1000);

        theme = clampInt(theme, 0, 5);
        menuAlpha = clamp(menuAlpha, 0.2f, 1f);
        cornerRadius = clampInt(cornerRadius, 0, 16);

        accentColor &= 0xFFFFFF;
        backgroundColor &= 0xFFFFFF;
        panelColor &= 0xFFFFFF;
        textColor &= 0xFFFFFF;
        healthColor &= 0xFFFFFF;
        healthTrailColor &= 0xFFFFFF;
        hitboxColor &= 0xFFFFFF;
        hitboxHitColor &= 0xFFFFFF;
        espColor &= 0xFFFFFF;
        targetHudBackground &= 0xFFFFFF;
    }
}
