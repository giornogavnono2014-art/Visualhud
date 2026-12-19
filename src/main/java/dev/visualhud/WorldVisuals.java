
package dev.visualhud;

import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;

public final class WorldVisuals {
    private record Hb(Box box, int rgb) {}

    private static final List<Hb> BOXES = new ArrayList<>(16);

    private WorldVisuals() {}

    public static void render(WorldRenderContext wc) {
        MinecraftClient mc = MinecraftClient.getInstance();
        Config c = Config.I;

        ClientWorld world = wc.world();
        MatrixStack ms = wc.matrixStack();
        VertexConsumerProvider vcp = wc.consumers();

        if (world == null || ms == null || vcp == null || mc.player == null) {
            return;
        }

        LivingEntity esp = c.espEnabled ? TargetTracker.target : null;

        if (!c.hitboxEnabled && esp == null) {
            return;
        }

        Vec3d cam = wc.camera().getPos();
        float td = wc.tickCounter().getTickDelta(false);
        long now = System.currentTimeMillis();

        BOXES.clear();

        if (c.hitboxEnabled) {
            collect(mc, world, c, cam, td, now, BOXES);
        }

        if (BOXES.isEmpty() && esp == null) {
            return;
        }

        MatrixStack.Entry entry = ms.peek();

        if (c.hitboxFill && !BOXES.isEmpty()) {
            RenderLayer fillLayer = RenderLayer.getDebugQuads();
            VertexConsumer fill = vcp.getBuffer(fillLayer);

            for (Hb b : BOXES) {
                fillBox(
                        fill,
                        entry,
                        b.box(),
                        Draw.argb(b.rgb(), c.hitboxFillAlpha)
                );
            }

            flush(vcp, fillLayer);
        }

        RenderLayer lineLayer = RenderLayer.getLines();
        VertexConsumer lines = vcp.getBuffer(lineLayer);

        for (Hb b : BOXES) {
            wireBox(
                    lines,
                    entry,
                    b.box(),
                    Draw.argb(b.rgb(), c.hitboxAlpha)
            );
        }

        if (esp != null) {
            drawEsp(lines, entry, esp, c, cam, td, now);
        }

        flush(vcp, lineLayer);
    }

    private static void flush(VertexConsumerProvider vcp, RenderLayer layer) {
        if (vcp instanceof VertexConsumerProvider.Immediate immediate) {
            immediate.draw(layer);
        }
    }

    private static void collect(
            MinecraftClient mc,
            ClientWorld world,
            Config c,
            Vec3d cam,
            float td,
            long now,
            List<Hb> out
    ) {
        Entity camera = mc.getCameraEntity();
        LivingEntity target = TargetTracker.target;

        LivingEntity flash = null;
        float flashProgress = 1f;

        if (c.hitboxHitFlash && TargetTracker.hitId != -1) {
            long age = now - TargetTracker.hitTimeMs;

            if (age >= 0 && age < c.hitboxFlashMs) {
                Entity entity = world.getEntityById(TargetTracker.hitId);

                if (entity instanceof LivingEntity living && living.isAlive()) {
                    flash = living;
                    flashProgress = age / (float) Math.max(1, c.hitboxFlashMs);
                }
            }
        }

        if (c.hitboxMode == 0) {
            if (target != null) {
                out.add(make(
                        target,
                        td,
                        c,
                        cam,
                        target == flash ? flashProgress : 1f
                ));
            }

            if (flash != null && flash != target) {
                out.add(make(flash, td, c, cam, flashProgress));
            }

            return;
        }

        double rangeSquared = (double) c.hitboxRange * c.hitboxRange;

        for (Entity entity : world.getEntities()) {
            if (!(entity instanceof LivingEntity living)) continue;
            if (entity == camera) continue;
            if (living instanceof ArmorStandEntity) continue;

            if (c.hitboxMode == 1 && !(living instanceof PlayerEntity)) {
                continue;
            }

            if (!living.isAlive() || living.isInvisibleTo(mc.player)) {
                continue;
            }

            if (living.squaredDistanceTo(cam) > rangeSquared) {
                continue;
            }

            out.add(make(
                    living,
                    td,
                    c,
                    cam,
                    living == flash ? flashProgress : 1f
            ));
        }
    }

    private static Hb make(
            LivingEntity entity,
            float td,
            Config c,
            Vec3d cam,
            float flashProgress
    ) {
        Vec3d pos = entity.getLerpedPos(td);

        Box box = entity.getBoundingBox()
                .offset(
                        pos.x - entity.getX() - cam.x,
                        pos.y - entity.getY() - cam.y,
                        pos.z - entity.getZ() - cam.z
                )
                .expand(c.hitboxExpand);

        int color = flashProgress < 1f
                ? Draw.mix(c.hitboxHitColor, c.hitboxColor, flashProgress)
                : c.hitboxColor;

        return new Hb(box, color);
    }

    private static void drawEsp(
            VertexConsumer lines,
            MatrixStack.Entry entry,
            LivingEntity target,
            Config c,
            Vec3d cam,
            float td,
            long now
    ) {
        Vec3d pos = target.getLerpedPos(td);

        double rx = pos.x - cam.x;
        double ry = pos.y - cam.y;
        double rz = pos.z - cam.z;

        int color = c.espRainbow
                ? Draw.hsv((now % 4000L) / 4000f, 0.65f, 1f)
                : c.espColor;

        if (c.espStyle == 0 || c.espStyle == 2) {
            double time = now / 1000.0 * c.espSpeed * 2.2;
            double height = target.getHeight();
            double radius = (target.getWidth() * 0.5 + 0.2) * c.espSize;

            for (int k = 0; k < 4; k++) {
                double y = ry + height * (
                        0.5 + 0.5 * Math.sin(time - k * 0.25)
                );

                float alpha = c.espAlpha * (1f - k * 0.24f);

                ring(
                        lines,
                        entry,
                        rx,
                        y,
                        rz,
                        radius,
                        40,
                        Draw.argb(color, alpha)
                );
            }
        }

        if (c.espStyle == 1 || c.espStyle == 2) {
            Box box = target.getBoundingBox()
                    .offset(
                            rx - target.getX(),
                            ry - target.getY(),
                            rz - target.getZ()
                    )
                    .expand(0.12 * c.espSize);

            corners(
                    lines,
                    entry,
                    box,
                    Draw.argb(color, c.espAlpha)
            );
        }
    }

    private static void ring(
            VertexConsumer lines,
            MatrixStack.Entry entry,
            double cx,
            double cy,
            double cz,
            double radius,
            int segments,
            int color
    ) {
        for (int i = 0; i < segments; i++) {
            double a1 = i * (Math.PI * 2) / segments;
            double a2 = (i + 1) * (Math.PI * 2) / segments;

            line(
                    lines,
                    entry,
                    (float) (cx + Math.cos(a1) * radius),
                    (float) cy,
                    (float) (cz + Math.sin(a1) * radius),
                    (float) (cx + Math.cos(a2) * radius),
                    (float) cy,
                    (float) (cz + Math.sin(a2) * radius),
                    color
            );
        }
    }

    private static void corners(
            VertexConsumer lines,
            MatrixStack.Entry entry,
            Box box,
            int color
    ) {
        float x1 = (float) box.minX;
        float y1 = (float) box.minY;
        float z1 = (float) box.minZ;

        float x2 = (float) box.maxX;
        float y2 = (float) box.maxY;
        float z2 = (float) box.maxZ;

        float lx = (x2 - x1) * 0.28f;
        float ly = (y2 - y1) * 0.22f;
        float lz = (z2 - z1) * 0.28f;

        for (int i = 0; i < 8; i++) {
            boolean hx = (i & 1) != 0;
            boolean hy = (i & 2) != 0;
            boolean hz = (i & 4) != 0;

            float cx = hx ? x2 : x1;
            float cy = hy ? y2 : y1;
            float cz = hz ? z2 : z1;

            line(lines, entry, cx, cy, cz,
                    hx ? cx - lx : cx + lx, cy, cz, color);

            line(lines, entry, cx, cy, cz,
                    cx, hy ? cy - ly : cy + ly, cz, color);

            line(lines, entry, cx, cy, cz,
                    cx, cy, hz ? cz - lz : cz + lz, color);
        }
    }

    private static void line(
            VertexConsumer vc,
            MatrixStack.Entry entry,
            float x1,
            float y1,
            float z1,
            float x2,
            float y2,
            float z2,
            int color
    ) {
        float dx = x2 - x1;
        float dy = y2 - y1;
        float dz = z2 - z1;

        float length = MathHelper.sqrt(dx * dx + dy * dy + dz * dz);

        if (length < 1e-6f) return;

        dx /= length;
        dy /= length;
        dz /= length;

        vc.vertex(entry, x1, y1, z1)
                .color(color)
                .normal(entry, dx, dy, dz);

        vc.vertex(entry, x2, y2, z2)
                .color(color)
                .normal(entry, dx, dy, dz);
    }

    private static void wireBox(
            VertexConsumer lines,
            MatrixStack.Entry entry,
            Box box,
            int color
    ) {
        float x1 = (float) box.minX;
        float y1 = (float) box.minY;
        float z1 = (float) box.minZ;

        float x2 = (float) box.maxX;
        float y2 = (float) box.maxY;
        float z2 = (float) box.maxZ;

        line(lines, entry, x1, y1, z1, x2, y1, z1, color);
        line(lines, entry, x2, y1, z1, x2, y1, z2, color);
        line(lines, entry, x2, y1, z2, x1, y1, z2, color);
        line(lines, entry, x1, y1, z2, x1, y1, z1, color);

        line(lines, entry, x1, y2, z1, x2, y2, z1, color);
        line(lines, entry, x2, y2, z1, x2, y2, z2, color);
        line(lines, entry, x2, y2, z2, x1, y2, z2, color);
        line(lines, entry, x1, y2, z2, x1, y2, z1, color);

        line(lines, entry, x1, y1, z1, x1, y2, z1, color);
        line(lines, entry, x2, y1, z1, x2, y2, z1, color);
        line(lines, entry, x2, y1, z2, x2, y2, z2, color);
        line(lines, entry, x1, y1, z2, x1, y2, z2, color);
    }

    private static void fillBox(
            VertexConsumer q,
            MatrixStack.Entry entry,
            Box box,
            int color
    ) {
        float x1 = (float) box.minX;
        float y1 = (float) box.minY;
        float z1 = (float) box.minZ;

        float x2 = (float) box.maxX;
        float y2 = (float) box.maxY;
        float z2 = (float) box.maxZ;

        quad(q, entry, color,
                x1, y1, z1, x2, y1, z1,
                x2, y1, z2, x1, y1, z2);

        quad(q, entry, color,
                x1, y2, z1, x1, y2, z2,
                x2, y2, z2, x2, y2, z1);

        quad(q, entry, color,
                x1, y1, z1, x1, y2, z1,
                x2, y2, z1, x2, y1, z1);

        quad(q, entry, color,
                x1, y1, z2, x2, y1, z2,
                x2, y2, z2, x1, y2, z2);

        quad(q, entry, color,
                x1, y1, z1, x1, y1, z2,
                x1, y2, z2, x1, y2, z1);

        quad(q, entry, color,
                x2, y1, z1, x2, y2, z1,
                x2, y2, z2, x2, y1, z2);
    }

    private static void quad(
            VertexConsumer q,
            MatrixStack.Entry entry,
            int color,
            float ax, float ay, float az,
            float bx, float by, float bz,
            float cx, float cy, float cz,
            float dx, float dy, float dz
    ) {
        q.vertex(entry, ax, ay, az).color(color);
        q.vertex(entry, bx, by, bz).color(color);
        q.vertex(entry, cx, cy, cz).color(color);
        q.vertex(entry, dx, dy, dz).color(color);
    }
}
