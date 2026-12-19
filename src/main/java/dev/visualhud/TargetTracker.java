
package dev.visualhud;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.entity.projectile.ProjectileUtil;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;

public final class TargetTracker {
    /** Entity currently under the crosshair. */
    public static LivingEntity target;

    /** Last valid target, retained briefly to prevent HUD flickering. */
    public static LivingEntity hudTarget;

    public static int hitId = -1;
    public static long hitTimeMs;

    private static long hudSeenNanos;

    private static final long HUD_RETENTION_NANOS = 400_000_000L;
    private static final double MIN_RANGE = 1.0;
    private static final double MAX_RANGE = 64.0;

    private TargetTracker() {}

    public static void tick(MinecraftClient mc) {
        target = null;

        ClientWorld world = mc.world;
        Entity camera = mc.getCameraEntity();

        if (world == null || mc.player == null || camera == null) {
            clear();
            return;
        }

        Config c = Config.I;

        // Target HUD must be able to track targets independently.
        if (!(c.healthEnabled
                || c.hitboxEnabled
                || c.espEnabled
                || c.targetHudEnabled)) {
            clear();
            return;
        }

        double range = c.targetRange;

        if (!Double.isFinite(range)) {
            range = 4.5;
        }

        range = Math.max(MIN_RANGE, Math.min(MAX_RANGE, range));

        Vec3d eye = camera.getCameraPosVec(1.0f);
        Vec3d look = camera.getRotationVec(1.0f);
        Vec3d end = eye.add(look.multiply(range));

        Box searchBox = camera.getBoundingBox()
                .stretch(look.multiply(range))
                .expand(1.0);

        EntityHitResult hit = ProjectileUtil.raycast(
                camera,
                eye,
                end,
                searchBox,
                entity -> entity != camera
                        && !entity.isSpectator()
                        && entity.canHit(),
                range * range
        );

        LivingEntity found = null;

        if (hit != null
                && hit.getEntity() instanceof LivingEntity living
                && living.isAlive()
                && !(living instanceof ArmorStandEntity)
                && !living.isInvisibleTo(mc.player)) {

            BlockHitResult blockHit = world.raycast(
                    new RaycastContext(
                            eye,
                            hit.getPos(),
                            RaycastContext.ShapeType.COLLIDER,
                            RaycastContext.FluidHandling.NONE,
                            camera
                    )
            );

            if (blockHit.getType() == HitResult.Type.MISS) {
                found = living;
            }
        }

        long now = System.nanoTime();

        if (found != null) {
            target = found;
            hudTarget = found;
            hudSeenNanos = now;
            return;
        }

        if (hudTarget != null) {
            boolean expired = now - hudSeenNanos > HUD_RETENTION_NANOS;
            boolean invalid = !hudTarget.isAlive()
                    || hudTarget.getWorld() != world;

            if (expired || invalid) {
                hudTarget = null;
                hudSeenNanos = 0L;
            }
        }
    }

    private static void clear() {
        target = null;
        hudTarget = null;
        hudSeenNanos = 0L;
    }
}
