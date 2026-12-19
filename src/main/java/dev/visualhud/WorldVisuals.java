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

/**
 * Hitbox boxes + target highlight. Everything is drawn with the vanilla line/quad layers,
 * depth-tested (so nothing shows through walls), a few dozen vertices per frame at most.
 */
public final class WorldVisuals {
    private record Hb(Box box, int rgb) {}

    private WorldVisuals() {}

    public static void render(WorldRenderContext wc) {
        MinecraftClient mc = MinecraftClient.getInstance();
        Config c = Config.I;
        ClientWorld world = wc.world();
        MatrixStack ms = wc.matrixStack();
        VertexConsumerProvider vcp = wc.consumers();
        if (world == null || ms == null || vcp == null || mc.player == null) return;

        LivingEntity esp = c.espEnabled ? TargetTracker.target : null;
        if (!c.hitboxEnabled && esp == null) return;

        Vec3d cam = wc.camera().getPos();
        float td = wc.tickCounter().getTickDelta(false);
        long now = System.currentTimeMillis();

        List<Hb> boxes = new ArrayList<>(4);
        if (c.hitboxEnabled) collect(mc, world, c, cam, td, now, boxes);
        if (boxes.isEmpty() && esp == null) return;

        MatrixStack.Entry en = ms.peek();

        // phase 1: translucent fill
        if (c.hitboxFill && !boxes.isEmpty()) {
            RenderLayer layer = RenderLayer.getDebugQuads();
            VertexConsumer q = vcp.getBuffer(layer);
            for (Hb b : boxes) fillBox(q, en, b.box(), Draw.argb(b.rgb(), c.hitboxFillAlpha));
            flush(vcp, layer);
        }

        // phase 2: lines
        RenderLayer lineLayer = RenderLayer.getLines();
        VertexConsumer l = vcp.getBuffer(lineLayer);
        for (Hb b : boxes) wireBox(l, en, b.box(), Draw.argb(b.rgb(), c.hitboxAlpha));
        if (esp != null) drawEsp(l, en, esp, c, cam, td, now);
        flush(vcp, lineLayer);
    }

    private static void flush(VertexConsumerProvider vcp, RenderLayer layer) {
        if (vcp instanceof VertexConsumerProvider.Immediate imm) imm.draw(layer);
    }

    // ------------------------------------------------------------------ hitboxes

    private static void collect(MinecraftClient mc, ClientWorld world, Config c, Vec3d cam,
                                float td, long now, List<Hb> out) {
        Entity camEnt = mc.getCameraEntity();
        LivingEntity tgt = TargetTracker.target;

        LivingEntity flash = null;
        float flashT = 1f;
        if (c.hitboxHitFlash && TargetTracker.hitId != -1) {
            long age = now - TargetTracker.hitTimeMs;
            if (age < c.hitboxFlashMs
                    && world.getEntityById(TargetTracker.hitId) instanceof LivingEntity le && le.isAlive()) {
                flash = le;
                flashT = age / (float) c.hitboxFlashMs;
            }
        }

        if (c.hitboxMode == 0) {
            if (tgt != null) out.add(make(tgt, td, c, cam, tgt == flash ? flashT : 1f));
            if (flash != null && flash != tgt) out.add(make(flash, td, c, cam, flashT));
            return;
        }

        double r2 = (double) c.hitboxRange * c.hitboxRange;
        for (Entity en : world.getEntities()) {
            if (!(en instanceof LivingEntity le) || en == camEnt || le instanceof ArmorStandEntity) continue;
            if (c.hitboxMode == 1 && !(le instanceof PlayerEntity)) continue;
            if (!le.isAlive() || le.isInvisibleTo(mc.player) || le.squaredDistanceTo(cam) > r2) continue;
            out.add(make(le, td, c, cam, le == flash ? flashT : 1f));
        }
    }

    private static Hb make(LivingEntity e, float td, Config c, Vec3d cam, float flashT) {
        Vec3d p = e.getLerpedPos(td);
        Box b = e.getBoundingBox()
                .offset(p.x - e.getX() - cam.x, p.y - e.getY() - cam.y, p.z - e.getZ() - cam.z)
                .expand(c.hitboxExpand);
        int rgb = flashT < 1f ? Draw.mix(c.hitboxHitColor, c.hitboxColor, flashT) : c.hitboxColor;
        return new Hb(b, rgb);
    }

    // ------------------------------------------------------------------ target highlight

    private static void drawEsp(VertexConsumer l, MatrixStack.Entry en, LivingEntity t, Config c,
                                Vec3d cam, float td, long now) {
        Vec3d p = t.getLerpedPos(td);
        double rx = p.x - cam.x, ry = p.y - cam.y, rz = p.z - cam.z;
        int rgb = c.espRainbow ? Draw.hsv((now % 4000L) / 4000f, 0.65f, 1f) : c.espColor;

        if (c.espStyle == 0 || c.espStyle == 2) {
            double time = now / 1000.0 * c.espSpeed * 2.2;
            double h = t.getHeight();
            double radius = (t.getWidth() * 0.5 + 0.2) * c.espSize;
            for (int k = 0; k < 4; k++) {                      // ring + 3 fading trail rings
                double y = ry + h * (0.5 + 0.5 * Math.sin(time - k * 0.25));
                float a = c.espAlpha * (1f - k * 0.24f);
                ring(l, en, rx, y, rz, radius, 40, Draw.argb(rgb, a));
            }
        }
        if (c.espStyle == 1 || c.espStyle == 2) {
            Box b = t.getBoundingBox()
                    .offset(rx - t.getX(), ry - t.getY(), rz - t.getZ())
                    .expand(0.12 * c.espSize);
            corners(l, en, b, Draw.argb(rgb, c.espAlpha));
        }
    }

    private static void ring(VertexConsumer l, MatrixStack.Entry en, double cx, double cy, double cz,
                             double r, int segs, int argb) {
        for (int i = 0; i < segs; i++) {
            double a1 = i * (Math.PI * 2) / segs, a2 = (i + 1) * (Math.PI * 2) / segs;
            line(l, en,
                    (float) (cx + Math.cos(a1) * r), (float) cy, (float) (cz + Math.sin(a1) * r),
                    (float) (cx + Math.cos(a2) * r), (float) cy, (float) (cz + Math.sin(a2) * r), argb);
        }
    }

    private static void corners(VertexConsumer l, MatrixStack.Entry en, Box b, int argb) {
        float x1 = (float) b.minX, y1 = (float) b.minY, z1 = (float) b.minZ;
        float x2 = (float) b.maxX, y2 = (float) b.maxY, z2 = (float) b.maxZ;
        float lx = (x2 - x1) * 0.28f, ly = (y2 - y1) * 0.22f, lz = (z2 - z1) * 0.28f;
        for (int i = 0; i < 8; i++) {
            boolean hx = (i & 1) != 0, hy = (i & 2) != 0, hz = (i & 4) != 0;
            float cx = hx ? x2 : x1, cy = hy ? y2 : y1, cz = hz ? z2 : z1;
            line(l, en, cx, cy, cz, hx ? cx - lx : cx + lx, cy, cz, argb);
            line(l, en, cx, cy, cz, cx, hy ? cy - ly : cy + ly, cz, argb);
            line(l, en, cx, cy, cz, cx, cy, hz ? cz - lz : cz + lz, argb);
        }
    }

    // ------------------------------------------------------------------ primitives

    private static void line(VertexConsumer vc, MatrixStack.Entry e,
                             float x1, float y1, float z1, float x2, float y2, float z2, int argb) {
        float dx = x2 - x1, dy = y2 - y1, dz = z2 - z1;
        float len = MathHelper.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1e-6f) return;
        dx /= len;
        dy /= len;
        dz /= len;
        vc.vertex(e, x1, y1, z1).color(argb).normal(e, dx, dy, dz);
        vc.vertex(e, x2, y2, z2).color(argb).normal(e, dx, dy, dz);
    }

    private static void wireBox(VertexConsumer l, MatrixStack.Entry e, Box b, int argb) {
        float x1 = (float) b.minX, y1 = (float) b.minY, z1 = (float) b.minZ;
        float x2 = (float) b.maxX, y2 = (float) b.maxY, z2 = (float) b.maxZ;
        line(l, e, x1, y1, z1, x2, y1, z1, argb);
        line(l, e, x2, y1, z1, x2, y1, z2, argb);
        line(l, e, x2, y1, z2, x1, y1, z2, argb);
        line(l, e, x1, y1, z2, x1, y1, z1, argb);
        line(l, e, x1, y2, z1, x2, y2, z1, argb);
        line(l, e, x2, y2, z1, x2, y2, z2, argb);
        line(l, e, x2, y2, z2, x1, y2, z2, argb);
        line(l, e, x1, y2, z2, x1, y2, z1, argb);
        line(l, e, x1, y1, z1, x1, y2, z1, argb);
        line(l, e, x2, y1, z1, x2, y2, z1, argb);
        line(l, e, x2, y1, z2, x2, y2, z2, argb);
        line(l, e, x1, y1, z2, x1, y2, z2, argb);
    }

    private static void fillBox(VertexConsumer q, MatrixStack.Entry e, Box b, int argb) {
        float x1 = (float) b.minX, y1 = (float) b.minY, z1 = (float) b.minZ;
        float x2 = (float) b.maxX, y2 = (float) b.maxY, z2 = (float) b.maxZ;
        quad(q, e, argb, x1, y1, z1, x2, y1, z1, x2, y1, z2, x1, y1, z2);   // bottom
        quad(q, e, argb, x1, y2, z1, x1, y2, z2, x2, y2, z2, x2, y2, z1);   // top
        quad(q, e, argb, x1, y1, z1, x1, y2, z1, x2, y2, z1, x2, y1, z1);   // north
        quad(q, e, argb, x1, y1, z2, x2, y1, z2, x2, y2, z2, x1, y2, z2);   // south
        quad(q, e, argb, x1, y1, z1, x1, y1, z2, x1, y2, z2, x1, y2, z1);   // west
        quad(q, e, argb, x2, y1, z1, x2, y2, z1, x2, y2, z2, x2, y1, z2);   // east
    }

    private static void quad(VertexConsumer q, MatrixStack.Entry e, int argb,
                             float ax, float ay, float az, float bx, float by, float bz,
                             float cx, float cy, float cz, float dx, float dy, float dz) {
        q.vertex(e, ax, ay, az).color(argb);
        q.vertex(e, bx, by, bz).color(argb);
        q.vertex(e, cx, cy, cz).color(argb);
        q.vertex(e, dx, dy, dz).color(argb);
    }
}
