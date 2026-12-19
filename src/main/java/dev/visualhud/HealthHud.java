
package dev.visualhud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Identifier;

public final class HealthHud {

    private static final Identifier CONTAINER =
            Identifier.ofVanilla("textures/gui/sprites/hud/heart/container.png");

    private static final Identifier FULL =
            Identifier.ofVanilla("textures/gui/sprites/hud/heart/full.png");

    private static final Identifier HALF =
            Identifier.ofVanilla("textures/gui/sprites/hud/heart/half.png");

    private static final Identifier ABSORB_FULL =
            Identifier.ofVanilla("textures/gui/sprites/hud/heart/absorbing_full.png");

    private static final Identifier ABSORB_HALF =
            Identifier.ofVanilla("textures/gui/sprites/hud/heart/absorbing_half.png");

    private HealthHud() {}

    public static void render(DrawContext ctx, MinecraftClient mc) {
        Config c = Config.I;
        LivingEntity target = TargetTracker.hudTarget;

        if (!c.healthEnabled || target == null || mc.player == null) return;

        if (c.healthPlayersOnly && !(target instanceof PlayerEntity)) return;

        float health = Math.max(0, target.getHealth());
        float absorption = c.healthAbsorption
                ? Math.max(0, target.getAbsorptionAmount()) : 0;

        int normalCount = Math.min(20, (int) Math.ceil(health / 2f));
        int absorptionCount = Math.min(
                20 - normalCount,
                (int) Math.ceil(absorption / 2f)
        );

        int count = normalCount + absorptionCount;
        if (count <= 0) return;

        int scale = Math.max(6, Math.round(9 * c.healthScale));
        int gap = Math.max(1, Math.round(2 * c.healthScale));
        int step = scale + gap;

        int heartsWidth = count * step - gap;

        int centerX = mc.getWindow().getScaledWidth() / 2;
        int centerY = mc.getWindow().getScaledHeight() / 2;

        int x = centerX - heartsWidth / 2;
        int y = centerY - c.healthOffsetY;

        String name = c.healthShowName
                ? target.getName().getString() : "";

        String hp = c.healthShowNumber
                ? String.format("%.1f HP", health) : "";

        int textWidth = Math.max(
                mc.textRenderer.getWidth(name),
                mc.textRenderer.getWidth(hp)
        );

        int contentWidth = Math.max(heartsWidth, textWidth);
        int panelWidth = contentWidth + 16;
        int panelHeight = scale + 28;

        int panelX = centerX - panelWidth / 2;
        int panelY = y - 17;

        // Background
        ctx.fill(
                panelX, panelY,
                panelX + panelWidth, panelY + panelHeight,
                0xD912121B
        );

        // Accent line
        ctx.fill(
                panelX, panelY,
                panelX + panelWidth, panelY + 2,
                0xFF7C5CFF
        );

        // Target name
        if (!name.isEmpty()) {
            ctx.drawText(
                    mc.textRenderer,
                    name,
                    centerX - mc.textRenderer.getWidth(name) / 2,
                    panelY + 5,
                    0xFFFFFFFF,
                    true
            );
        }

        // Heart containers
        int heartY = panelY + 17;
        int heartX = centerX - heartsWidth / 2;

        for (int i = 0; i < count; i++) {
            int drawX = heartX + i * step;

            ctx.drawTexture(
                    RenderLayer::getGuiTextured,
                    CONTAINER,
                    drawX, heartY,
                    0f, 0f,
                    scale, scale,
                    9, 9
            );

            boolean absorptionHeart = i >= normalCount;
            int index = absorptionHeart ? i - normalCount : i;

            float value = absorptionHeart
                    ? absorption - index * 2f
                    : health - index * 2f;

            boolean half = value > 0 && value < 2f;

            Identifier texture;

            if (absorptionHeart) {
                texture = half ? ABSORB_HALF : ABSORB_FULL;
            } else {
                texture = half ? HALF : FULL;
            }

            if (value > 0) {
                ctx.drawTexture(
                        RenderLayer::getGuiTextured,
                        texture,
                        drawX, heartY,
                        0f, 0f,
                        scale, scale,
                        9, 9
                );
            }
        }

        // Health value
        if (!hp.isEmpty()) {
            ctx.drawText(
                    mc.textRenderer,
                    hp,
                    centerX - mc.textRenderer.getWidth(hp) / 2,
                    heartY + scale + 4,
                    0xFFE6E6EE,
                    true
            );
        }
    }
}
