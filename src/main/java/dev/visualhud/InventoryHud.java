
package dev.visualhud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.math.MathHelper;

public final class InventoryHud {
    private static final EquipmentSlot[] ARMOR = {
            EquipmentSlot.HEAD,
            EquipmentSlot.CHEST,
            EquipmentSlot.LEGS,
            EquipmentSlot.FEET
    };

    private InventoryHud() {}

    public static void render(DrawContext ctx, MinecraftClient mc) {
        Config c = Config.I;
        PlayerEntity player = mc.player;

        if (!c.invEnabled || player == null) return;

        float scale = c.invScale;
        int slot = Math.max(12, Math.round(18 * scale));
        int gap = Math.max(1, Math.round(2 * scale));
        int padding = Math.max(3, Math.round(5 * scale));

        boolean armor = c.invArmor;
        int rows = 3;
        int columns = 9;

        int gridWidth = columns * slot + (columns - 1) * gap;
        int gridHeight = rows * slot + (rows - 1) * gap;

        int armorWidth = armor ? slot + gap + slot : 0;
        int panelWidth = padding * 2 + gridWidth + armorWidth;
        int panelHeight = padding * 2 + gridHeight + 13;

        int screenWidth = mc.getWindow().getScaledWidth();
        int screenHeight = mc.getWindow().getScaledHeight();

        int x;
        int y;

        if (c.invOffsetX != 0 || c.invOffsetY != 0) {
            x = c.invOffsetX;
            y = c.invOffsetY;
        } else {
            x = switch (c.invAnchor) {
                case 1 -> screenWidth - panelWidth - c.invMargin;
                case 2 -> c.invMargin;
                case 3 -> screenWidth - panelWidth - c.invMargin;
                default -> (screenWidth - panelWidth) / 2;
            };

            y = switch (c.invAnchor) {
                case 0, 1 -> screenHeight - panelHeight - c.invMargin;
                case 2, 3 -> c.invMargin;
                default -> screenHeight - panelHeight - c.invMargin;
            };
        }

        x = MathHelper.clamp(x, 0, Math.max(0, screenWidth - panelWidth));
        y = MathHelper.clamp(y, 0, Math.max(0, screenHeight - panelHeight));

        Draw.round(
                ctx,
                x,
                y,
                x + panelWidth,
                y + panelHeight,
                Draw.argb(0x121218, c.invBgAlpha)
        );

        Draw.border(
                ctx,
                x,
                y,
                x + panelWidth,
                y + panelHeight,
                Draw.argb(Draw.accent(), 0.75f)
        );

        ctx.drawText(
                mc.textRenderer,
                "INVENTORY",
                x + padding,
                y + padding,
                Draw.text(),
                false
        );

        int gridX = x + padding;
        int gridY = y + padding + 13;

        for (int i = 0; i < 27; i++) {
            int row = i / 9;
            int column = i % 9;

            int sx = gridX + column * (slot + gap);
            int sy = gridY + row * (slot + gap);

            drawSlot(ctx, mc, player.getInventory().getStack(i), sx, sy, slot, c.invSlotBg);
        }

        if (armor) {
            int armorX = gridX + gridWidth + gap + slot;

            for (int i = 0; i < ARMOR.length; i++) {
                int sy = gridY + i * (slot + gap);
                drawSlot(
                        ctx,
                        mc,
                        player.getEquippedStack(ARMOR[i]),
                        armorX,
                        sy,
                        slot,
                        c.invSlotBg
                );
            }

            drawSlot(
                    ctx,
                    mc,
                    player.getOffHandStack(),
                    gridX + gridWidth + gap,
                    gridY + 2 * (slot + gap),
                    slot,
                    c.invSlotBg
            );
        }
    }

    private static void drawSlot(
            DrawContext ctx,
            MinecraftClient mc,
            ItemStack stack,
            int x,
            int y,
            int size,
            boolean background
    ) {
        if (background) {
            Draw.round(
                    ctx,
                    x,
                    y,
                    x + size,
                    y + size,
                    0x8030303A
            );
        }

        if (stack.isEmpty()) return;

        ctx.drawItem(stack, x + (size - 16) / 2, y + (size - 16) / 2);
        ctx.drawItemInSlot(mc.textRenderer, stack, x + (size - 16) / 2, y + (size - 16) / 2);
    }
}
