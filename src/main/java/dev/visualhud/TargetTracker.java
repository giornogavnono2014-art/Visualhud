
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
    public static LivingEntity target;
    public static LivingEntity hudTarget;

    public static int hitId = -1;
    public static long hitTimeMs;

    private static long hudSeenMs;

    private TargetTracker() {}

    public static void tick(MinecraftClient mc) {
        target = null;

        ClientWorld world = mc.world;
        Entity camera = mc.getCameraEntity();

        if (world == null || mc.player == null || camera == null) {
            hudTarget = null;
            return;
        }

        Config c = Config.I;

        boolean needsTarget =
                c.healthEnabled ||
                c.targetHudEnabled ||
                c.hitboxEnabled ||
                c.espEnabled;

        if (!needsTarget) {
            hudTarget = null;
            return;
        }

        double range = Math.max(1.0, Math.min(6.0, c.targetRange));

        Vec3d eye = camera.getCameraPosVec(1.0f);
        Vec3d look = camera.getRotationVec(1.0f);
        Vec3d end = eye.add(look.multiply(range));

        Box searchBox = camera.getBoundingBox()
                .stretch(look.multiply(range))
                .expand(1.0);

        EntityHitResult entityHit = ProjectileUtil.raycast(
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

        if (entityHit != null
                && entityHit.getEntity() instanceof LivingEntity living
                && living.isAlive()
                && !(living instanceof ArmorStandEntity)
                && !living.isInvisibleTo(mc.player)) {

            BlockHitResult blockHit = world.raycast(
                    new RaycastContext(
                            eye,
                            entityHit.getPos(),
                            RaycastContext.ShapeType.COLLIDER,
                            RaycastContext.FluidHandling.NONE,
                            camera
                    )
            );

            if (blockHit.getType() == HitResult.Type.MISS) {
                found = living;
            }
        }

        long now = System.currentTimeMillis();

        if (found != null) {
            target = found;
            hudTarget = found;
            hudSeenMs = now;
            return;
        }

        if (hudTarget != null) {
            boolean expired = now - hudSeenMs > 400;
            boolean invalid = !hudTarget.isAlive()
                    || hudTarget.getWorld() != world;

            if (expired || invalid) {
                hudTarget = null;
            }
        }
    }
}
