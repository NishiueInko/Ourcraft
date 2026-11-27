package com.voxelgame.world.entity.projectile;

import com.voxelgame.client.render.entity.MobAppearance;
import com.voxelgame.world.entity.DamageSource;
import com.voxelgame.world.entity.Entity;
import com.voxelgame.world.entity.LivingEntity;
import com.voxelgame.world.entity.mob.MobCategory;
import com.voxelgame.world.entity.mob.MobEntity;
import com.voxelgame.world.level.World;

import java.util.Objects;

public final class ArrowEntity extends ProjectileEntity {

    public static final float GRAVITY = 20f;

    private static final float RADIUS = 0.045f;
    private static final float LIFETIME = 8f;
    private static final float KNOCKBACK_SPEED = 1.4f;

    private final ArrowType type;
    private final float damage;

    public ArrowEntity(Entity owner, float x, float y, float z, float vx, float vy, float vz,
                       ArrowType type, float damage) {
        super(owner, x, y, z, vx, vy, vz, RADIUS, GRAVITY, LIFETIME, MobAppearance.ARROW);
        this.type = Objects.requireNonNull(type);
        if (!(damage > 0f) || !Float.isFinite(damage)) {
            throw new IllegalArgumentException("Sát thương tên phải dương và hữu hạn");
        }
        this.damage = damage;
    }

    @Override
    protected void onImpact(World world, LivingEntity target) {
        if (target == null || target.dodgeProjectile(world, owner())) {
            return;
        }
        float horizontalSpeed = (float) Math.sqrt(velocity.x * velocity.x + velocity.z * velocity.z);
        float scale = horizontalSpeed > 0f ? KNOCKBACK_SPEED / horizontalSpeed : 0f;
        if (!target.damage(world, damage, DamageSource.ARROW, owner(), velocity.x * scale, velocity.z * scale)) {
            return;
        }
        type.apply(target);
        if (target.isAlive() && owner() instanceof MobEntity shooter && shooter.isAlive()
                && target instanceof MobEntity victim && shooter.type().category() == MobCategory.MONSTER
                && victim.type().category() == MobCategory.MONSTER) {
            shooter.retaliateAgainst(victim);
            victim.retaliateAgainst(shooter);
        }
    }
}
