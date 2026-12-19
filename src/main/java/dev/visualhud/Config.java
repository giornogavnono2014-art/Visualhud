package dev.visualhud;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.Files;
import java.nio.file.Path;

/** All settings. Stored in config/visualhud.json, edited from the in-game menu. */
public final class Config {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("visualhud.json");

    public static Config I = new Config();

    // ---- general
    public float targetRange = 12f;

    // ---- health hearts under the crosshair
    public boolean healthEnabled = true;
    public boolean healthPlayersOnly = false;
    public boolean healthShowName = true;
    public boolean healthShowNumber = true;
    public boolean healthSmooth = true;
    public boolean healthAbsorption = true;
    public float healthScale = 1.0f;
    public int healthOffsetY = 18;
    public int healthColor = 0xFF3B4A;
    public int healthTrailColor = 0xFFC857;

    // ---- hitboxes
    public boolean hitboxEnabled = true;
    public int hitboxMode = 0;              // 0 = target only, 1 = players, 2 = all living
    public boolean hitboxFill = true;
    public boolean hitboxHitFlash = true;
    public float hitboxAlpha = 0.9f;
    public float hitboxFillAlpha = 0.12f;
    public float hitboxExpand = 0f;
    public int hitboxFlashMs = 400;
    public float hitboxRange = 24f;
    public int hitboxColor = 0x00E5FF;
    public int hitboxHitColor = 0xFF1744;

    // ---- target highlight (ESP on the crosshair target)
    public boolean espEnabled = true;
    public int espStyle = 2;                // 0 = ring, 1 = brackets, 2 = both
    public boolean espRainbow = false;
    public float espAlpha = 0.95f;
    public float espSpeed = 1.0f;
    public float espSize = 1.0f;
    public int espColor = 0xB388FF;

    // ---- inventory HUD
    public boolean invEnabled = true;
    public int invAnchor = 0;               // 0 TL, 1 TR, 2 BL, 3 BR
    public boolean invCounts = true;
    public boolean invSlotBg = true;
    public boolean invArmor = true;
    public float invScale = 1.0f;
    public float invBgAlpha = 0.65f;
    public int invMargin = 6;

    public static void load() {
        if (Files.exists(FILE)) {
            try (Reader r = Files.newBufferedReader(FILE)) {
                Config loaded = GSON.fromJson(r, Config.class);
                if (loaded != null) I = loaded;
            } catch (Exception e) {
                VisualHudClient.LOGGER.warn("Could not read config, using defaults", e);
            }
        }
        I.sanitize();
        save();
    }

    public static void save() {
        try (Writer w = Files.newBufferedWriter(FILE)) {
            GSON.toJson(I, w);
        } catch (IOException e) {
            VisualHudClient.LOGGER.warn("Could not save config", e);
        }
    }

    public static void reset() {
        I = new Config();
        save();
    }

    private static float cl(float v, float lo, float hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    private static int cli(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    private void sanitize() {
        targetRange = cl(targetRange, 4f, 48f);
        healthScale = cl(healthScale, 0.5f, 2.5f);
        healthOffsetY = cli(healthOffsetY, -40, 120);
        hitboxMode = cli(hitboxMode, 0, 2);
        hitboxAlpha = cl(hitboxAlpha, 0.05f, 1f);
        hitboxFillAlpha = cl(hitboxFillAlpha, 0f, 0.8f);
        hitboxExpand = cl(hitboxExpand, -0.2f, 0.5f);
        hitboxFlashMs = cli(hitboxFlashMs, 50, 2000);
        hitboxRange = cl(hitboxRange, 4f, 96f);
        espStyle = cli(espStyle, 0, 2);
        espAlpha = cl(espAlpha, 0.05f, 1f);
        espSpeed = cl(espSpeed, 0.1f, 5f);
        espSize = cl(espSize, 0.5f, 2f);
        invAnchor = cli(invAnchor, 0, 3);
        invScale = cl(invScale, 0.4f, 3f);
        invBgAlpha = cl(invBgAlpha, 0f, 1f);
        invMargin = cli(invMargin, 0, 200);
    }
}
