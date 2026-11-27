package com.voxelgame.world.entity.projectile;

import com.voxelgame.client.render.entity.MobAppearance;
import com.voxelgame.world.entity.DamageSource;
import com.voxelgame.world.entity.Entity;
import com.voxelgame.world.entity.LivingEntity;
import com.voxelgame.world.level.block.Block;
import com.voxelgame.world.level.World;

import com.badlogic.gdx.math.Vector3;

public final class ThrownEnderPearlEntity extends ProjectileEntity {

    public static final float GRAVITY = 14f;

    public static final float TELEPORT_DAMAGE = 5.0f;

    private static final float RADIUS = 0.125f;
    private static final float LIFETIME = 10f;

    private static final float[] BACKOFF_DISTANCES = {0.35f, 0.6f, 0.9f};

    private static final int[] SEARCH_XZ = {0, -1, 1};
    private static final int[] SEARCH_Y = {0, 1, -1, 2};

    private static final float CLEARANCE_EPSILON = 0.001f;

    private final Vector3 safeLanding = new Vector3();

    public ThrownEnderPearlEntity(World world, LivingEntity owner, float x, float y, float z,
                                  float vx, float vy, float vz) {
        this((Entity) owner, x, y, z, vx, vy, vz);
    }

    public ThrownEnderPearlEntity(Entity owner, float x, float y, float z, float vx, float vy, float vz) {
        super(owner, x, y, z, vx, vy, vz, RADIUS, GRAVITY, LIFETIME, MobAppearance.ENDER_PEARL);
    }

    @Override
    protected void onImpact(World world, LivingEntity target) {
        if (world == null || !(owner() instanceof LivingEntity livingOwner) || !livingOwner.isAlive()) {
            return;
        }
        // Tách khỏi thú cưỡi nếu chủ sở hữu đang cưỡi trước khi dịch chuyển tới điểm mới
        livingOwner.leaveMount();
        findSafeTeleportPosition(world, livingOwner, safeLanding);
        livingOwner.setPosition(safeLanding.x, safeLanding.y, safeLanding.z);
        livingOwner.stopMotion();
        livingOwner.damage(world, TELEPORT_DAMAGE, DamageSource.FALL, null, 0f, 0f);
    }

    private void findSafeTeleportPosition(World world, LivingEntity owner, Vector3 out) {
        float halfWidth = owner.getHalfWidth();
        float height = owner.getHeight();
        float impactX = position.x;
        float impactY = position.y;
        float impactZ = position.z;

        if (canStandAt(world, impactX, impactY, impactZ, halfWidth, height)) {
            out.set(impactX, impactY, impactZ);
            return;
        }

        float speed = velocity.len();
        if (speed > CLEARANCE_EPSILON) {
            float dirX = velocity.x / speed;
            float dirY = velocity.y / speed;
            float dirZ = velocity.z / speed;
            for (float backoff : BACKOFF_DISTANCES) {
                float cx = impactX - dirX * backoff;
                float cy = impactY - dirY * backoff;
                float cz = impactZ - dirZ * backoff;
                if (canStandAt(world, cx, cy, cz, halfWidth, height)) {
                    out.set(cx, cy, cz);
                    return;
                }
            }
        }

        float horizSpeed = (float) Math.sqrt(velocity.x * velocity.x + velocity.z * velocity.z);
        if (horizSpeed > CLEARANCE_EPSILON) {
            float hDirX = velocity.x / horizSpeed;
            float hDirZ = velocity.z / horizSpeed;
            for (float backoff : BACKOFF_DISTANCES) {
                float cx = impactX - hDirX * backoff;
                float cz = impactZ - hDirZ * backoff;
                if (canStandAt(world, cx, impactY, cz, halfWidth, height)) {
                    out.set(cx, impactY, cz);
                    return;
                }
                float snappedY = (float) Math.floor(impactY);
                if (canStandAt(world, cx, snappedY, cz, halfWidth, height)) {
                    out.set(cx, snappedY, cz);
                    return;
                }
                if (canStandAt(world, cx, snappedY + 1.0f, cz, halfWidth, height)) {
                    out.set(cx, snappedY + 1.0f, cz);
                    return;
                }
            }
        }

        int baseX = (int) Math.floor(impactX);
        int baseY = (int) Math.floor(impactY);
        int baseZ = (int) Math.floor(impactZ);
        for (int dy : SEARCH_Y) {
            for (int dx : SEARCH_XZ) {
                for (int dz : SEARCH_XZ) {
                    float cx = baseX + dx + 0.5f;
                    float cy = baseY + dy;
                    float cz = baseZ + dz + 0.5f;
                    if (canStandAt(world, cx, cy, cz, halfWidth, height)) {
                        out.set(cx, cy, cz);
                        return;
                    }
                }
            }
        }

        out.set(impactX, impactY, impactZ);
    }

    private static boolean canStandAt(World world, float x, float y, float z, float halfWidth, float height) {
        if (!world.isInsideWorld((int) Math.floor(x), (int) Math.floor(y), (int) Math.floor(z))) {
            return false;
        }
        float minX = x - halfWidth + CLEARANCE_EPSILON;
        float maxX = x + halfWidth - CLEARANCE_EPSILON;
        float minY = y + CLEARANCE_EPSILON;
        float maxY = y + height - CLEARANCE_EPSILON;
        float minZ = z - halfWidth + CLEARANCE_EPSILON;
        float maxZ = z + halfWidth - CLEARANCE_EPSILON;

        int bx0 = (int) Math.floor(minX);
        int bx1 = (int) Math.floor(maxX);
        int by0 = (int) Math.floor(minY);
        int by1 = (int) Math.floor(maxY);
        int bz0 = (int) Math.floor(minZ);
        int bz1 = (int) Math.floor(maxZ);

        for (int bx = bx0; bx <= bx1; bx++) {
            for (int by = by0; by <= by1; by++) {
                for (int bz = bz0; bz <= bz1; bz++) {
                    if (!world.isInsideWorld(bx, by, bz)) {
                        return false;
                    }
                    Block.Bounds bounds = world.getCollisionBounds(bx, by, bz);
                    if (bounds != null && bounds.intersects(bx, by, bz,
                            minX, minY, minZ, maxX, maxY, maxZ)) {
                        return false;
                    }
                }
            }
        }
        return true;
    }
}
