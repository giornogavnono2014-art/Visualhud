
package dev.visualhud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.MathHelper;

public final class TargetHud {
    private TargetHud() {}

    public static void render(DrawContext ctx, MinecraftClient mc) {
        Config c = Config.I;
        LivingEntity target = TargetTracker.hudTarget;

        if (!c.targetHudEnabled || target == null || mc.player == null) {
            return;
        }

        int width = mc.getWindow().getScaledWidth();
        int height = mc.getWindow().getScaledHeight();

        float scale = c.targetHudScale;
        int panelWidth = Math.round(150 * scale);
        int panelHeight = Math.round(48 * scale);

        int x = width / 2 - panelWidth / 2 + c.targetHudOffsetX;
        int y = height / 2 + c.targetHudOffsetY;

        float health = Math.max(0, target.getHealth());
        float maxHealth = Math.max(1, target.getMaxHealth());
        float progress = MathHelper.clamp(health / maxHealth, 0, 1);

        int background = Draw.argb(
                c.targetHudBackground,
                c.targetHudAlpha
        );

        int accent = Draw.accent();
        int textColor = Draw.text();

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
                Draw.argb(accent, 0.8f)
        );

        int padding = Math.round(8 * scale);
        int textX = x + padding;
        int textY = y + padding;

        String name = target instanceof PlayerEntity player
                ? player.getGameProfile().getName()
                : target.getName().getString();

        if (c.targetHudShowName) {
            ctx.drawText(
                    mc.textRenderer,
                    name,
                    textX,
                    textY,
                    textColor,
                    false
            );
        }

        int barY = y + Math.round(25 * scale);
        int barHeight = Math.max(3, Math.round(5 * scale));
        int barWidth = panelWidth - padding * 2;

        if (c.targetHudShowHealth) {
            Draw.round(
                    ctx,
                    textX,
                    barY,
                    textX + barWidth,
                    barY + barHeight,
                    Draw.argb(0x555555, 0.8f)
            );

            if (progress > 0) {
                Draw.round(
                        ctx,
                        textX,
                        barY,
                        textX + Math.max(1, Math.round(barWidth * progress)),
                        barY + barHeight,
                        Draw.argb(0xFF3B4A, 1f)
                );
            }
        }

        String info = "";

        if (c.targetHudShowHealth) {
            info = String.format("%.1f HP", health);
        }

        if (c.targetHudShowDistance) {
            double distance = mc.player.distanceTo(target);
            String distanceText = String.format("%.1f m", distance);

            info = info.isEmpty()
                    ? distanceText
                    : info + "  |  " + distanceText;
        }

        if (!info.isEmpty()) {
            ctx.drawText(
                    mc.textRenderer,
                    info,
                    textX,
                    y + Math.round(35 * scale),
                    0xFFD0D0D8,
                    false
            );
        }
    }
}
