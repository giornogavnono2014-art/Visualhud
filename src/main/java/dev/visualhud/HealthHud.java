
package dev.visualhud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;

public final class HealthHud {
    private static final Identifier HEARTS =
            Identifier.ofVanilla("textures/gui/sprites/hud/heart/full.png");

    private static final Identifier HALF_HEART =
            Identifier.ofVanilla("textures/gui/sprites/hud/heart/half.png");

    private HealthHud() {}

    public static void render(DrawContext ctx, MinecraftClient mc) {
        Config c = Config.I;
        LivingEntity target = TargetTracker.hudTarget;

        if (!c.healthEnabled || target == null || mc.player == null) {
            return;
        }

        if (c.healthPlayersOnly && !(target instanceof PlayerEntity)) {
            return;
        }

        float health = Math.max(0, target.getHealth());
        float absorption = Math.max(0, target.getAbsorptionAmount());

        int total = (int) Math.ceil(health / 2f);
        int golden = c.healthAbsorption
                ? (int) Math.ceil(absorption / 2f)
                : 0;

        int count = Math.min(20, total + golden);

        if (count <= 0) return;

        int width = mc.getWindow().getScaledWidth();
        int centerX = width / 2;

        int scale = Math.max(1, Math.round(9 * c.healthScale));
        int gap = Math.max(1, Math.round(2 * c.healthScale));

        int totalWidth = count * scale + (count - 1) * gap;
        int startX = centerX - totalWidth / 2;
        int y = mc.getWindow().getScaledHeight() / 2 - c.healthOffsetY;

        for (int i = 0; i < count; i++) {
            boolean isAbsorption = i >= total;
            int heartIndex = isAbsorption ? i - total : i;

            float value = isAbsorption
                    ? absorption - heartIndex * 2f
                    : health - heartIndex * 2f;

            boolean half = value > 0 && value < 2f;

            int x = startX + i * (scale + gap);

            Identifier texture = half ? HALF_HEART : HEARTS;

            ctx.drawTexture(
                    texture,
                    x,
                    y,
                    0,
                    0,
                    scale,
                    scale,
                    9,
                    9
            );

            if (isAbsorption) {
                ctx.fill(
                        x,
                        y,
                        x + scale,
                        y + scale,
                        Draw.argb(0xFFD54A, 0.18f)
                );
            }
        }

        if (c.healthShowNumber) {
            String value = String.format("%.1f", health);
            ctx.drawText(
                    mc.textRenderer,
                    value,
                    centerX - mc.textRenderer.getWidth(value) / 2,
                    y + scale + 3,
                    0xFFFFFFFF,
                    true
            );
        }

        if (c.healthShowName) {
            String name = target.getName().getString();
            ctx.drawText(
                    mc.textRenderer,
                    name,
                    centerX - mc.textRenderer.getWidth(name) / 2,
                    y - 11,
                    0xFFFFFFFF,
                    true
            );
        }
    }
}
