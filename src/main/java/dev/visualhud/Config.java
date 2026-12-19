
package dev.visualhud;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * Central configuration for SHPAKVISUAL.
 */
public final class Config {
    private static final Gson GSON =
            new GsonBuilder().setPrettyPrinting().create();

    private static final Path FILE =
            FabricLoader.getInstance().getConfigDir()
                    .resolve("visualhud.json");

    private static final Path TEMP_FILE =
            FILE.resolveSibling("visualhud.json.tmp");

    public static volatile Config I = new Config();

    // General
    public float targetRange = 12f;

    // Health HUD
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

    // Target HUD
    public boolean targetHudEnabled = true;
    public boolean targetHudShowName = true;
    public boolean targetHudShowHealth = true;
    public boolean targetHudShowDistance = true;
    public boolean targetHudShowHead = true;
    public boolean targetHudSmooth = true;

    public float targetHudScale = 1.0f;
    public int targetHudOffsetX = 0;
    public int targetHudOffsetY = 30;

    public float targetHudAlpha = 0.8f;
    public int targetHudBackground = 0x101018;

    private Config() {
    }

    // Load configuration
    public static synchronized void load() {
        Config loaded = new Config();

        if (Files.isRegularFile(FILE)) {
            try (Reader reader = Files.newBufferedReader(FILE)) {
                Config parsed = GSON.fromJson(reader, Config.class);

                if (parsed != null) {
                    loaded = parsed;
                }
            } catch (Exception e) {
                VisualHudClient.LOGGER.warn(
                        "Could not read configuration. Using defaults.", e
                );
            }
        }

        loaded.sanitize();
        I = loaded;
        save();
    }

    // Save configuration
    public static synchronized void save() {
        Config config = I;

        if (config == null) {
            config = new Config();
            config.sanitize();
            I = config;
        }

        config.sanitize();

        try {
            Path parent = FILE.getParent();

            if (parent != null) {
                Files.createDirectories(parent);
            }

            try (Writer writer = Files.newBufferedWriter(TEMP_FILE)) {
                GSON.toJson(config, writer);
            }

            try {
                Files.move(
                        TEMP_FILE,
                        FILE,
                        StandardCopyOption.REPLACE_EXISTING,
                        StandardCopyOption.ATOMIC_MOVE
                );
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(
                        TEMP_FILE,
                        FILE,
                        StandardCopyOption.REPLACE_EXISTING
                );
            }

        } catch (IOException e) {
            VisualHudClient.LOGGER.warn(
                    "Could not save configuration.", e
            );

            try {
                Files.deleteIfExists(TEMP_FILE);
            } catch (IOException cleanupError) {
                VisualHudClient.LOGGER.debug(
                        "Could not remove temporary config file.",
                        cleanupError
                );
            }
        }
    }

    // Reset configuration
    public static synchronized void reset() {
        I = new Config();
        I.sanitize();
        save();
    }

    private static float cl(
            float value,
            float min,
            float max,
            float fallback
    ) {
        if (!Float.isFinite(value)) {
            return fallback;
        }

        return Math.max(min, Math.min(max, value));
    }

    private static int cli(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    // Validate configuration values
    private void sanitize() {
        // General
        targetRange = cl(targetRange, 4f, 48f, 12f);

        // Health HUD
        healthScale = cl(healthScale, 0.5f, 2.5f, 1f);
        healthOffsetY = cli(healthOffsetY, -40, 120);

        // Hitboxes
        hitboxMode = cli(hitboxMode, 0, 2);
        hitboxAlpha = cl(hitboxAlpha, 0.05f, 1f, 0.9f);
        hitboxFillAlpha = cl(hitboxFillAlpha, 0f, 0.8f, 0.12f);
        hitboxExpand = cl(hitboxExpand, -0.2f, 0.5f, 0f);
        hitboxFlashMs = cli(hitboxFlashMs, 50, 2000);
        hitboxRange = cl(hitboxRange, 4f, 96f, 24f);

        // Target ESP
        espStyle = cli(espStyle, 0, 2);
        espAlpha = cl(espAlpha, 0.05f, 1f, 0.95f);
        espSpeed = cl(espSpeed, 0.1f, 5f, 1f);
        espSize = cl(espSize, 0.5f, 2f, 1f);

        // Inventory HUD
        invAnchor = cli(invAnchor, 0, 3);
        invScale = cl(invScale, 0.4f, 3f, 1f);
        invBgAlpha = cl(invBgAlpha, 0f, 1f, 0.65f);
        invMargin = cli(invMargin, 0, 200);

        // Target HUD
        targetHudScale = cl(targetHudScale, 0.5f, 2.5f, 1f);
        targetHudOffsetX = cli(targetHudOffsetX, -1000, 1000);
        targetHudOffsetY = cli(targetHudOffsetY, -1000, 1000);
        targetHudAlpha = cl(targetHudAlpha, 0f, 1f, 0.8f);
    }
}
