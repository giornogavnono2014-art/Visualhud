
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

        int slot = Math.max(16, Math.round(18 * scale));
        int gap = Math.max(2, Math.round(3 * scale));
        int padding = Math.max(5, Math.round(7 * scale));

        int headerHeight = Math.max(20, Math.round(23 * scale));

        int gridWidth = 9 * slot + 8 * gap;
        int gridHeight = 3 * slot + 2 * gap;

        int equipmentWidth = 2 * slot + gap;

        int contentWidth = gridWidth + gap + equipmentWidth;

        int panelWidth = contentWidth + padding * 2;
        int panelHeight = headerHeight + gridHeight + padding * 2;

        int screenWidth = mc.getWindow().getScaledWidth();
        int screenHeight = mc.getWindow().getScaledHeight();

        int x;
        int y;

        if (c.invOffsetX != 0 || c.invOffsetY != 0) {
            x = c.invOffsetX;
            y = c.invOffsetY;
        } else {
            x = switch (c.invAnchor) {
                case 1, 3 -> screenWidth - panelWidth - c.invMargin;
                case 2 -> c.invMargin;
                default -> (screenWidth - panelWidth) / 2;
            };

            y = switch (c.invAnchor) {
                case 2, 3 -> c.invMargin;
                default -> screenHeight - panelHeight - c.invMargin;
            };
        }

        x = MathHelper.clamp(
                x, 0, Math.max(0, screenWidth - panelWidth)
        );

        y = MathHelper.clamp(
                y, 0, Math.max(0, screenHeight - panelHeight)
        );

        int accent = Draw.accent();

        // Main panel
        Draw.round(
                ctx,
                x, y,
                x + panelWidth, y + panelHeight,
                Draw.argb(c.panelColor, c.invBgAlpha)
        );

        // Panel border
        Draw.border(
                ctx,
                x, y,
                x + panelWidth, y + panelHeight,
                Draw.argb(accent, 0.8f)
        );

        // Header accent
        ctx.fill(
                x + padding,
                y + headerHeight - 2,
                x + panelWidth - padding,
                y + headerHeight - 1,
                Draw.argb(accent, 0.75f)
        );

        // Header title
        ctx.drawText(
                mc.textRenderer,
                "INVENTORY",
                x + padding,
                y + 7,
                Draw.text(),
                false
        );

        // Item count
        int occupied = 0;

        for (int i = 0; i < 27; i++) {
            if (!player.getInventory().getStack(i).isEmpty()) {
                occupied++;
            }
        }

        String countText = occupied + "/27";

        ctx.drawText(
                mc.textRenderer,
                countText,
                x + panelWidth - padding
                        - mc.textRenderer.getWidth(countText),
                y + 7,
                Draw.accent(),
                false
        );

        int gridX = x + padding;
        int gridY = y + headerHeight;

        // Main inventory: 9 x 3
        for (int i = 0; i < 27; i++) {
            int row = i / 9;
            int column = i % 9;

            int sx = gridX + column * (slot + gap);
            int sy = gridY + row * (slot + gap);

            drawSlot(
                    ctx, mc,
                    player.getInventory().getStack(i),
                    sx, sy, slot,
                    c.invSlotBg,
                    c.invCounts
            );
        }

        if (c.invArmor) {
            int equipmentX = gridX + gridWidth + gap;

            // Equipment label
            String label = "GEAR";

            ctx.drawText(
                    mc.textRenderer,
                    label,
                    equipmentX,
                    gridY - 10,
                    Draw.accent(),
                    false
            );

            // Armor: 2 x 2
            for (int i = 0; i < ARMOR.length; i++) {
                int column = i % 2;
                int row = i / 2;

                int sx = equipmentX + column * (slot + gap);
                int sy = gridY + row * (slot + gap);

                drawSlot(
                        ctx, mc,
                        player.getEquippedStack(ARMOR[i]),
                        sx, sy, slot,
                        c.invSlotBg,
                        c.invCounts
                );
            }

            // Offhand
            int offhandY = gridY + 2 * (slot + gap);

            drawSlot(
                    ctx, mc,
                    player.getOffHandStack(),
                    equipmentX, offhandY,
                    slot,
                    c.invSlotBg,
                    c.invCounts
            );

            String offhandLabel = "OFF";

            ctx.drawText(
                    mc.textRenderer,
                    offhandLabel,
                    equipmentX + slot + gap + 2,
                    offhandY + slot / 2 - 3,
                    0xFFAAAAAA,
                    false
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
            boolean background,
            boolean counts
    ) {
        // Slot background
        if (background) {
            Draw.round(
                    ctx,
                    x, y,
                    x + size, y + size,
                    0xA020202B
            );

            Draw.border(
                    ctx,
                    x, y,
                    x + size, y + size,
                    0x554C4C5C
            );
        }

        // Empty slot
        if (stack.isEmpty()) return;

        // Center item
        int itemX = x + (size - 16) / 2;
        int itemY = y + (size - 16) / 2;

        ctx.drawItem(stack, itemX, itemY);

        if (counts) {
            ctx.drawStackOverlay(
                    mc.textRenderer,
                    stack,
                    itemX,
                    itemY
            );
        }
    }
}
