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

/**
 * Finds the entity under the crosshair once per tick (not per frame, so it is cheap).
 * Targets behind blocks are ignored: nothing is shown through walls.
 */
public final class TargetTracker {
    /** Entity directly under the crosshair right now (used by hitbox + target highlight). */
    public static LivingEntity target;
    /** Same, but kept ~0.4s after the aim leaves (so the health bar does not flicker). */
    public static LivingEntity hudTarget;

    public static int hitId = -1;
    public static long hitTimeMs;

    private static long hudSeenMs;

    private TargetTracker() {}

    public static void tick(MinecraftClient mc) {
        target = null;
        ClientWorld world = mc.world;
        Entity cam = mc.getCameraEntity();
        if (world == null || mc.player == null || cam == null) {
            hudTarget = null;
            return;
        }
        Config c = Config.I;
        if (!(c.healthEnabled || c.hitboxEnabled || c.espEnabled)) {
            hudTarget = null;
            return;
        }

        double range = c.targetRange;
        Vec3d eye = cam.getCameraPosVec(1.0f);
        Vec3d look = cam.getRotationVec(1.0f);
        Vec3d end = eye.add(look.multiply(range));
        Box box = cam.getBoundingBox().stretch(look.multiply(range)).expand(1.0);
        EntityHitResult hit = ProjectileUtil.raycast(cam, eye, end, box,
                e -> !e.isSpectator() && e.canHit(), range * range);

        LivingEntity found = null;
        if (hit != null && hit.getEntity() instanceof LivingEntity le && le.isAlive()
                && !(le instanceof ArmorStandEntity) && !le.isInvisibleTo(mc.player)) {
            BlockHitResult block = world.raycast(new RaycastContext(eye, hit.getPos(),
                    RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, cam));
            if (block.getType() == HitResult.Type.MISS) found = le;
        }

        long now = System.currentTimeMillis();
        if (found != null) {
            target = found;
            hudTarget = found;
            hudSeenMs = now;
        } else if (hudTarget != null && (now - hudSeenMs > 400 || !hudTarget.isAlive())) {
            hudTarget = null;
        }
    }
}
