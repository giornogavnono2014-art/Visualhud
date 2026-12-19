
package dev.visualhud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;

public final class InventoryHud {
    private static final int SLOT = 18;
    private static final int PAD = 5;
    private static final int HEADER = 14;
    private static final int COLS = 9;
    private static final int ROWS = 3;

    private static final EquipmentSlot[] ARMOR = {
            EquipmentSlot.HEAD,
            EquipmentSlot.CHEST,
            EquipmentSlot.LEGS,
            EquipmentSlot.FEET
    };

    private InventoryHud() {}

    public static void render(DrawContext ctx, MinecraftClient mc) {
        Config c = Config.I;

        if (!c.invEnabled || mc.player == null || mc.options.hudHidden) {
            return;
        }

        PlayerEntity player = mc.player;
        TextRenderer renderer = mc.textRenderer;

        int armorHeight = c.invArmor ? SLOT + 4 : 0;
        int width = COLS * SLOT + PAD * 2;
        int height = HEADER + armorHeight + ROWS * SLOT + PAD;

        int screenWidth = ctx.getScaledWindowWidth();
        int screenHeight = ctx.getScaledWindowHeight();

        if (screenWidth <= 0 || screenHeight <= 0) {
            return;
        }

        float scale = c.invScale;
        if (!Float.isFinite(scale)) {
            scale = 1.0f;
        }

        scale = Math.max(0.4f, Math.min(3.0f, scale));

        // Keep the entire panel inside the screen.
        float fitX = (float) screenWidth / width;
        float fitY = (float) screenHeight / height;
        scale = Math.min(scale, Math.min(fitX, fitY));

        if (scale <= 0.0f || !Float.isFinite(scale)) {
            return;
        }

        int margin = Math.max(0, Math.min(100, c.invMargin));

        int scaledWidth = Math.round(width * scale);
        int scaledHeight = Math.round(height * scale);

        int anchor = Math.max(0, Math.min(3, c.invAnchor));

        boolean right = anchor == 1 || anchor == 3;
        boolean bottom = anchor >= 2;

        int x = right
                ? screenWidth - scaledWidth - margin
                : margin;

        int y = bottom
                ? screenHeight - scaledHeight - margin
                : margin;

        x = Math.max(0, Math.min(screenWidth - scaledWidth, x));
        y = Math.max(0, Math.min(screenHeight - scaledHeight, y));

        MatrixStack matrices = ctx.getMatrices();
        matrices.push();

        try {
            matrices.translate(x, y, 0);
            matrices.scale(scale, scale, 1.0f);

            drawPanel(ctx, renderer, player, c, width, height, armorHeight);
        } finally {
            matrices.pop();
        }
    }

    private static void drawPanel(
            DrawContext ctx,
            TextRenderer renderer,
            PlayerEntity player,
            Config c,
            int width,
            int height,
            int armorHeight
    ) {
        Draw.round(
                ctx,
                0,
                0,
                width,
                height,
                Draw.argb(0x0E0E14, c.invBgAlpha)
        );

        ctx.fill(2, 0, width - 2, 1, Draw.ACCENT);
        ctx.drawTextWithShadow(
                renderer,
                "Inventory",
                PAD,
                4,
                0xFFE6E6EE
        );

        if (c.invArmor) {
            for (int i = 0; i < ARMOR.length; i++) {
                slot(
                        ctx,
                        renderer,
                        player.getEquippedStack(ARMOR[i]),
                        PAD + i * SLOT,
                        HEADER,
                        c
                );
            }

            slot(
                    ctx,
                    renderer,
                    player.getOffHandStack(),
                    PAD + (COLS - 1) * SLOT,
                    HEADER,
                    c
            );
        }

        int gridY = HEADER + armorHeight;

        for (int i = 0; i < COLS * ROWS; i++) {
            int slotX = PAD + (i % COLS) * SLOT;
            int slotY = gridY + (i / COLS) * SLOT;

            ItemStack stack = player.getInventory().getStack(9 + i);

            slot(ctx, renderer, stack, slotX, slotY, c);
        }
    }

    private static void slot(
            DrawContext ctx,
            TextRenderer renderer,
            ItemStack stack,
            int x,
            int y,
            Config c
    ) {
        if (c.invSlotBg) {
            ctx.fill(
                    x,
                    y,
                    x + 16,
                    y + 16,
                    0x24FFFFFF
            );
        }

        if (stack == null || stack.isEmpty()) {
            return;
        }

        ctx.drawItem(stack, x, y);

        if (c.invCounts) {
            ctx.drawStackOverlay(renderer, stack, x, y);
        } else {
            ctx.drawStackOverlay(renderer, stack, x, y, "");
        }
    }
}
