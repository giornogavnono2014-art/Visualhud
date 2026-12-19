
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

    private static final List<Hb> BOXES = new ArrayList<>(32);

    private WorldVisuals() {}

    public static void render(WorldRenderContext wc) {
        MinecraftClient mc = MinecraftClient.getInstance();
        Config c = Config.I;

        ClientWorld world = wc.world();
        MatrixStack matrices = wc.matrixStack();
        VertexConsumerProvider consumers = wc.consumers();

        if (world == null || matrices == null
                || consumers == null || mc.player == null) {
            return;
        }

        LivingEntity target = c.espEnabled
                ? TargetTracker.target : null;

        if (!c.hitboxEnabled && target == null) return;

        Vec3d camera = wc.camera().getPos();
        float tickDelta = wc.tickCounter().getTickDelta(false);
        long now = System.currentTimeMillis();

        BOXES.clear();

        if (c.hitboxEnabled) {
            collectHitboxes(
                    mc, world, c, camera,
                    tickDelta, now, BOXES
            );
        }

        if (BOXES.isEmpty() && target == null) return;

        MatrixStack.Entry entry = matrices.peek();

        // HITBOX FILL
        if (c.hitboxEnabled && c.hitboxFill && !BOXES.isEmpty()) {
            RenderLayer layer = RenderLayer.getDebugQuads();
            VertexConsumer quads = consumers.getBuffer(layer);

            for (Hb hb : BOXES) {
                fillBox(
                        quads,
                        entry,
                        hb.box(),
                        Draw.argb(hb.rgb(), c.hitboxFillAlpha)
                );
            }

            flush(consumers, layer);
        }

        // HITBOX OUTLINES
        if (c.hitboxEnabled && !BOXES.isEmpty()) {
            RenderLayer layer = RenderLayer.getLines();
            VertexConsumer lines = consumers.getBuffer(layer);

            for (Hb hb : BOXES) {
                wireBox(
                        lines,
                        entry,
                        hb.box(),
                        Draw.argb(hb.rgb(), c.hitboxAlpha)
                );
            }

            flush(consumers, layer);
        }

        // TARGET ESP
        if (target != null && target.isAlive()) {
            RenderLayer layer = RenderLayer.getLines();
            VertexConsumer lines = consumers.getBuffer(layer);

            drawEsp(
                    lines,
                    entry,
                    target,
                    c,
                    camera,
                    tickDelta,
                    now
            );

            flush(consumers, layer);
        }
    }

    private static void flush(
            VertexConsumerProvider consumers,
            RenderLayer layer
    ) {
        if (consumers instanceof VertexConsumerProvider.Immediate immediate) {
            immediate.draw(layer);
        }
    }

    private static void collectHitboxes(
            MinecraftClient mc,
            ClientWorld world,
            Config c,
            Vec3d camera,
            float tickDelta,
            long now,
            List<Hb> output
    ) {
        Entity cameraEntity = mc.getCameraEntity();
        LivingEntity target = TargetTracker.target;

        LivingEntity flashed = null;
        float flashProgress = 1f;

        if (c.hitboxHitFlash && TargetTracker.hitId != -1) {
            long age = now - TargetTracker.hitTimeMs;

            if (age >= 0 && age < c.hitboxFlashMs) {
                Entity entity = world.getEntityById(TargetTracker.hitId);

                if (entity instanceof LivingEntity living && living.isAlive()) {
                    flashed = living;
                    flashProgress = age / (float) Math.max(1, c.hitboxFlashMs);
                }
            }
        }

        // Target only
        if (c.hitboxMode == 0) {
            if (target != null && target.isAlive()) {
                output.add(make(
                        target,
                        tickDelta,
                        c,
                        camera,
                        target == flashed ? flashProgress : 1f
                ));
            }

            if (flashed != null && flashed != target) {
                output.add(make(
                        flashed,
                        tickDelta,
                        c,
                        camera,
                        flashProgress
                ));
            }

            return;
        }

        double rangeSquared = (double) c.hitboxRange * c.hitboxRange;

        for (Entity entity : world.getEntities()) {
            if (!(entity instanceof LivingEntity living)) continue;
            if (entity == cameraEntity) continue;
            if (living instanceof ArmorStandEntity) continue;
            if (!living.isAlive()) continue;
            if (living.isInvisibleTo(mc.player)) continue;

            if (c.hitboxMode == 1 && !(living instanceof PlayerEntity)) {
                continue;
            }

            if (living.squaredDistanceTo(camera) > rangeSquared) {
                continue;
            }

            output.add(make(
                    living,
                    tickDelta,
                    c,
                    camera,
                    living == flashed ? flashProgress : 1f
            ));
        }
    }

    private static Hb make(
            LivingEntity entity,
            float tickDelta,
            Config c,
            Vec3d camera,
            float flashProgress
    ) {
        Vec3d position = entity.getLerpedPos(tickDelta);

        Box box = entity.getBoundingBox()
                .offset(
                        position.x - entity.getX() - camera.x,
                        position.y - entity.getY() - camera.y,
                        position.z - entity.getZ() - camera.z
                )
                .expand(c.hitboxExpand);

        int color = flashProgress < 1f
                ? Draw.mix(
                        c.hitboxHitColor,
                        c.hitboxColor,
                        flashProgress
                )
                : c.hitboxColor;

        return new Hb(box, color);
    }

    private static void drawEsp(
            VertexConsumer lines,
            MatrixStack.Entry entry,
            LivingEntity target,
            Config c,
            Vec3d camera,
            float tickDelta,
            long now
    ) {
        Vec3d position = target.getLerpedPos(tickDelta);

        double x = position.x - camera.x;
        double y = position.y - camera.y;
        double z = position.z - camera.z;

        int color = c.espRainbow
                ? Draw.hsv((now % 5000L) / 5000f, 0.7f, 1f)
                : c.espColor;

        float alpha = c.espAlpha;

        // Animated ground ring
        if (c.espStyle == 0 || c.espStyle == 2) {
            double radius = (target.getWidth() * 0.5 + 0.18)
                    * c.espSize;

            double rotation = now / 1000.0 * c.espSpeed;

            double pulse = 1.0
                    + Math.sin(rotation * 1.5) * 0.06;

            ring(
                    lines,
                    entry,
                    x, y + 0.04, z,
                    radius * pulse,
                    rotation,
                    48,
                    Draw.argb(color, alpha)
            );
        }

        // Clean corner frame
        if (c.espStyle == 1 || c.espStyle == 2) {
            Box box = target.getBoundingBox()
                    .offset(
                            x - target.getX(),
                            y - target.getY(),
                            z - target.getZ()
                    )
                    .expand(0.06 * c.espSize);

            corners(
                    lines,
                    entry,
                    box,
                    Draw.argb(color, alpha)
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
            double rotation,
            int segments,
            int color
    ) {
        for (int i = 0; i < segments; i++) {
            double a1 = rotation + i * Math.PI * 2 / segments;
            double a2 = rotation + (i + 1) * Math.PI * 2 / segments;

            line(
                    lines, entry,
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

        float lx = (x2 - x1) * 0.27f;
        float ly = (y2 - y1) * 0.20f;
        float lz = (z2 - z1) * 0.27f;

        for (int i = 0; i < 8; i++) {
            boolean right = (i & 1) != 0;
            boolean top = (i & 2) != 0;
            boolean back = (i & 4) != 0;

            float x = right ? x2 : x1;
            float y = top ? y2 : y1;
            float z = back ? z2 : z1;

            line(lines, entry, x, y, z,
                    right ? x - lx : x + lx, y, z, color);

            line(lines, entry, x, y, z,
                    x, top ? y - ly : y + ly, z, color);

            line(lines, entry, x, y, z,
                    x, y, back ? z - lz : z + lz, color);
        }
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
            VertexConsumer quads,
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

        quad(quads, entry, color,
                x1, y1, z1, x2, y1, z1,
                x2, y1, z2, x1, y1, z2);

        quad(quads, entry, color,
                x1, y2, z1, x1, y2, z2,
                x2, y2, z2, x2, y2, z1);

        quad(quads, entry, color,
                x1, y1, z1, x1, y2, z1,
                x2, y2, z1, x2, y1, z1);

        quad(quads, entry, color,
                x1, y1, z2, x2, y1, z2,
                x2, y2, z2, x1, y2, z2);

        quad(quads, entry, color,
                x1, y1, z1, x1, y1, z2,
                x1, y2, z2, x1, y2, z1);

        quad(quads, entry, color,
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

    private static void line(
            VertexConsumer vc,
            MatrixStack.Entry entry,
            float x1, float y1, float z1,
            float x2, float y2, float z2,
            int color
    ) {
        float dx = x2 - x1;
        float dy = y2 - y1;
        float dz = z2 - z1;

        float length = MathHelper.sqrt(
                dx * dx + dy * dy + dz * dz
        );

        if (length < 1.0e-6f) return;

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
}
