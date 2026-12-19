package dev.visualhud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;

/** Compact inventory panel (27 storage slots, optional armor + offhand row). */
public final class InventoryHud {
    private static final EquipmentSlot[] ARMOR = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    private InventoryHud() {}

    public static void render(DrawContext ctx, MinecraftClient mc) {
        Config c = Config.I;
        if (!c.invEnabled || mc.player == null) return;
        PlayerEntity p = mc.player;
        TextRenderer tr = mc.textRenderer;

        final int SLOT = 18, PAD = 5, HEADER = 14, COLS = 9, ROWS = 3;
        int armorH = c.invArmor ? SLOT + 4 : 0;
        int w = COLS * SLOT + PAD * 2;
        int h = HEADER + armorH + ROWS * SLOT + PAD;

        float s = c.invScale;
        int winW = ctx.getScaledWindowWidth(), winH = ctx.getScaledWindowHeight();
        int x = (c.invAnchor == 1 || c.invAnchor == 3) ? Math.round(winW - w * s - c.invMargin) : c.invMargin;
        int y = (c.invAnchor >= 2) ? Math.round(winH - h * s - c.invMargin) : c.invMargin;

        MatrixStack m = ctx.getMatrices();
        m.push();
        m.translate(x, y, 0);
        m.scale(s, s, 1f);

        Draw.round(ctx, 0, 0, w, h, Draw.argb(0x0E0E14, c.invBgAlpha));
        ctx.fill(2, 0, w - 2, 1, Draw.ACCENT);
        ctx.drawTextWithShadow(tr, "Inventory", PAD, 4, 0xFFE6E6EE);

        if (c.invArmor) {
            for (int i = 0; i < ARMOR.length; i++)
                slot(ctx, tr, p.getEquippedStack(ARMOR[i]), PAD + i * SLOT, HEADER, c);
            slot(ctx, tr, p.getOffHandStack(), PAD + (COLS - 1) * SLOT, HEADER, c);
        }

        int gridY = HEADER + armorH;
        for (int i = 0; i < COLS * ROWS; i++) {
            int sx = PAD + (i % COLS) * SLOT;
            int sy = gridY + (i / COLS) * SLOT;
            slot(ctx, tr, p.getInventory().getStack(9 + i), sx, sy, c);
        }
        m.pop();
    }

    private static void slot(DrawContext ctx, TextRenderer tr, ItemStack st, int x, int y, Config c) {
        if (c.invSlotBg) ctx.fill(x, y, x + 16, y + 16, 0x24FFFFFF);
        if (st.isEmpty()) return;
        ctx.drawItem(st, x, y);
        if (c.invCounts) ctx.drawStackOverlay(tr, st, x, y);
        else ctx.drawStackOverlay(tr, st, x, y, "");
    }
}
