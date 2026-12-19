
package dev.visualhud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;

public final class TargetHud {

    private static float animatedHealth = 0f;
    private static float animatedAlpha = 0f;
    private static LivingEntity previousTarget;

    private static final int BASE_WIDTH = 174;
    private static final int BASE_HEIGHT = 58;

    private TargetHud() {
    }

    public static void render(DrawContext ctx, MinecraftClient mc) {
        Config c = Config.I;
        LivingEntity target = TargetTracker.hudTarget;

        boolean enabled = c.targetHudEnabled
                && target != null
                && mc.player != null
                && mc.world != null;

        float delta = 0.05f;

        if (enabled) {
            if (target != previousTarget) {
                previousTarget = target;
                animatedHealth = Math.max(0f, target.getHealth());
            }

            float health = MathHelper.clamp(
                    target.getHealth(),
                    0f,
                    Math.max(1f, target.getMaxHealth())
            );

            if (c.targetHudSmooth) {
                animatedHealth += (health - animatedHealth)
                        * (1f - (float) Math.exp(-12f * delta));
            } else {
                animatedHealth = health;
            }

            animatedAlpha = Math.min(1f, animatedAlpha + 0.12f);
        } else {
            animatedAlpha = Math.max(0f, animatedAlpha - 0.12f);

            if (animatedAlpha <= 0f) {
                previousTarget = null;
                animatedHealth = 0f;
                return;
            }

            if (previousTarget == null) {
                return;
            }
        }

        float scale = c.targetHudScale;

        if (!Float.isFinite(scale)) {
            scale = 1f;
        }

        scale = MathHelper.clamp(scale, 0.5f, 2.5f);

        int screenWidth = ctx.getScaledWindowWidth();
        int screenHeight = ctx.getScaledWindowHeight();

        int panelWidth = Math.round(BASE_WIDTH * scale);
        int panelHeight = Math.round(BASE_HEIGHT * scale);

        int x = screenWidth / 2 - panelWidth / 2 + c.targetHudOffsetX;
        int y = screenHeight / 2 + c.targetHudOffsetY;

        x = MathHelper.clamp(x, 0, Math.max(0, screenWidth - panelWidth));
        y = MathHelper.clamp(y, 0, Math.max(0, screenHeight - panelHeight));

        LivingEntity displayTarget = enabled ? target : previousTarget;

        if (displayTarget == null) {
            return;
        }

        float health = Math.max(0f, displayTarget.getHealth());
        float maxHealth = Math.max(1f, displayTarget.getMaxHealth());

        float progress = MathHelper.clamp(
                animatedHealth / maxHealth,
                0f,
                1f
        );

        int alpha = MathHelper.clamp(
                Math.round(c.targetHudAlpha * animatedAlpha * 255f),
                0,
                255
        );

        int background = (alpha << 24)
                | (c.targetHudBackground & 0x00FFFFFF);

        int textColor = (Math.round(animatedAlpha * 255f) << 24)
                | 0x00FFFFFF;

        int accent = Draw.ACCENT;

        Draw.round(
                ctx,
                x,
                y,
                x + panelWidth,
                y + panelHeight,
                background
        );

        Draw.border(
                ctx,
                x,
                y,
                x + panelWidth,
                y + panelHeight,
                Draw.argb(accent, animatedAlpha * 0.8f)
        );

        int padding = Math.round(7 * scale);
        int headSize = Math.round(40 * scale);

        int contentX = x + padding;

        if (c.targetHudShowHead) {
            drawHead(
                    ctx,
                    displayTarget,
                    contentX,
                    y + Math.round(9 * scale),
                    headSize
            );

            contentX += headSize + Math.round(8 * scale);
        }

        String name = displayTarget instanceof PlayerEntity player
                ? player.getGameProfile().getName()
                : displayTarget.getName().getString();

        if (c.targetHudShowName) {
            ctx.drawText(
                    mc.textRenderer,
                    name,
                    contentX,
                    y + Math.round(7 * scale),
                    textColor,
                    false
            );
        }

        int barWidth = x + panelWidth - padding - contentX;
        int barY = y + Math.round(28 * scale);
        int barHeight = Math.max(3, Math.round(6 * scale));

        if (c.targetHudShowHealth && barWidth > 0) {
            Draw.round(
                    ctx,
                    contentX,
                    barY,
                    contentX + barWidth,
                    barY + barHeight,
                    Draw.argb(0x44444F, animatedAlpha)
            );

            int filledWidth = Math.round(barWidth * progress);

            if (filledWidth > 0) {
                Draw.round(
                        ctx,
                        contentX,
                        barY,
                        contentX + filledWidth,
                        barY + barHeight,
                        Draw.argb(0x55DD88, animatedAlpha)
                );
            }
        }

        StringBuilder info = new StringBuilder();

        if (c.targetHudShowHealth) {
            info.append(formatHealth(health))
                    .append(" HP");
        }

        if (c.targetHudShowDistance && enabled) {
            double distance = mc.player.distanceTo(displayTarget);

            if (info.length() > 0) {
                info.append("  |  ");
            }

            info.append(String.format(
                    java.util.Locale.ROOT,
                    "%.1f m",
                    distance
            ));
        }

        if (info.length() > 0) {
            ctx.drawText(
                    mc.textRenderer,
                    info.toString(),
                    contentX,
                    y + Math.round(40 * scale),
                    0xFFD0D0D8,
                    false
            );
        }
    }

    private static void drawHead(
            DrawContext ctx,
            LivingEntity target,
            int x,
            int y,
            int size
    ) {
        if (target instanceof AbstractClientPlayerEntity player) {
            Identifier skin = player.getSkinTextures().texture();

            ctx.drawTexture(
                    RenderLayer::getGuiTextured,
                    skin,
                    x,
                    y,
                    0f,
                    0f,
                    size,
                    size,
                    64,
                    64
            );

            ctx.drawTexture(
                    RenderLayer::getGuiTextured,
                    skin,
                    x,
                    y,
                    0f,
                    0f,
                    size,
                    size,
                    64,
                    64
            );
        } else {
            ctx.fill(
                    x,
                    y,
                    x + size,
                    y + size,
                    0xFF555566
            );

            String symbol = target.getType().getName().getString();

            if (!symbol.isEmpty()) {
                symbol = symbol.substring(0, 1).toUpperCase();
            }

            MinecraftClient mc = MinecraftClient.getInstance();

            int textX = x + (size - mc.textRenderer.getWidth(symbol)) / 2;
            int textY = y + (size - mc.textRenderer.fontHeight) / 2;

            ctx.drawText(
                    mc.textRenderer,
                    symbol,
                    textX,
                    textY,
                    0xFFFFFFFF,
                    false
            );
        }
    }

    private static String formatHealth(float health) {
        return String.format(
                java.util.Locale.ROOT,
                "%.1f",
                health
        );
    }
}
