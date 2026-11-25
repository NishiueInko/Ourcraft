package com.voxelgame.entity;

import com.badlogic.gdx.math.Vector3;
import com.voxelgame.engine.ShaderProgram;
import com.voxelgame.engine.World;

public abstract class Entity {

    protected static final float CONTACT_EPSILON = 0.0001f;

    protected float obstacleTop;

    // Tọa độ điểm chính giữa dưới đáy (Bottom-Center) của hộp va chạm AABB (sử dụng
    protected final Vector3 position;
    // Vector vận tốc chuyển động theo 3 trục (X, Y, Z)
    protected final Vector3 velocity;

    // Một nửa chiều rộng (bán kính ngang) và toàn bộ chiều cao của hộp va chạm AABB
    protected final float halfWidth;
    protected final float height;

    // Cờ trạng thái báo hiệu thực thể đang đứng chạm mặt đất rắn
    protected boolean onGround = false;

    protected Entity(float x, float y, float z, float halfWidth, float height) {
        this.position = new Vector3(x, y, z);
        this.velocity = new Vector3(0.0f, 0.0f, 0.0f);
        this.halfWidth = halfWidth;
        this.height = height;
    }

    protected Entity(float halfWidth, float height) {
        this(0.0f, 0.0f, 0.0f, halfWidth, height);
    }

    public boolean intersectsBlock(int blockX, int blockY, int blockZ) {
        return intersectsBlock(blockX, blockY, blockZ, Block.FULL_BOUNDS);
    }

    public boolean intersectsBlock(int blockX, int blockY, int blockZ, Block.Bounds bounds) {
        return bounds != null && bounds.intersects(blockX, blockY, blockZ,
                position.x - halfWidth, position.y, position.z - halfWidth,
                position.x + halfWidth, position.y + height, position.z + halfWidth);
    }

    protected Block moveAxis(World world, int axis, float distance) {
        if (distance == 0) {
            return null;
        }
        float left = position.x - halfWidth;
        float right = position.x + halfWidth;
        float base = position.y;
        float top = position.y + height;
        float back = position.z - halfWidth;
        float front = position.z + halfWidth;
        float low = Math.min(0, distance);
        float high = Math.max(0, distance);
        int minX = (int) Math.floor(left + (axis == 0 ? low : 0));
        int maxX = (int) Math.floor(right + (axis == 0 ? high : 0));
        int minY = (int) Math.floor(base + (axis == 1 ? low : 0));
        int maxY = (int) Math.floor(top + (axis == 1 ? high : 0));
        int minZ = (int) Math.floor(back + (axis == 2 ? low : 0));
        int maxZ = (int) Math.floor(front + (axis == 2 ? high : 0));
        boolean positive = distance > 0;
        float entityEdge = axis == 0 ? (positive ? right : left)
                : axis == 1 ? (positive ? top : base) : (positive ? front : back);
        float limit = distance;
        Block hit = null;
        for (int x = minX; x <= maxX; x++) {
            for (int y = minY; y <= maxY; y++) {
                for (int z = minZ; z <= maxZ; z++) {
                    Block.Bounds b = world.getCollisionBounds(x, y, z);
                    if (b == null || (axis != 0 && (right <= x + b.minX() || left >= x + b.maxX()))
                            || (axis != 1 && (top <= y + b.minY() || base >= y + b.maxY()))
                            || (axis != 2 && (front <= z + b.minZ() || back >= z + b.maxZ()))) {
                        continue;
                    }
                    float edge = axis == 0 ? x + (positive ? b.minX() : b.maxX())
                            : axis == 1 ? y + (positive ? b.minY() : b.maxY())
                            : z + (positive ? b.minZ() : b.maxZ());
                    float gap = edge - entityEdge;
                    if (positive ? gap >= -CONTACT_EPSILON && gap <= limit
                            : gap <= CONTACT_EPSILON && gap >= limit) {
                        limit = gap;
                        hit = Block.fromId(world.getBlock(x, y, z));
                        obstacleTop = y + b.maxY();
                    }
                }
            }
        }
        if (hit != null) {
            limit = positive ? Math.max(0, limit - CONTACT_EPSILON)
                    : Math.min(0, limit + (axis == 1 ? 0 : CONTACT_EPSILON));
        }
        if (axis == 0) {
            position.x += limit;
        } else if (axis == 1) {
            position.y += limit;
        } else {
            position.z += limit;
        }
        return hit;
    }

    protected boolean overlapsTerrain(World world) {
        for (int x = (int) Math.floor(position.x - halfWidth); x <= (int) Math.floor(position.x + halfWidth); x++) {
            for (int y = (int) Math.floor(position.y); y <= (int) Math.floor(position.y + height); y++) {
                for (int z = (int) Math.floor(position.z - halfWidth); z <= (int) Math.floor(position.z + halfWidth); z++) {
                    if (intersectsBlock(x, y, z, world.getCollisionBounds(x, y, z))) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    public Vector3 getPosition() {
        return new Vector3(position);
    }

    public Vector3 copyPosition(Vector3 target) {
        return target.set(position);
    }

    public Vector3 copyCenterPosition(Vector3 target) {
        return target.set(position.x, position.y + height * 0.5f, position.z);
    }

    public void setPosition(float x, float y, float z) {
        this.position.set(x, y, z);
    }

    public Vector3 getCenterPosition() {
        return new Vector3(position.x, position.y + height * 0.5f, position.z);
    }

    public Vector3 getVelocity() {
        return new Vector3(velocity);
    }

    public Vector3 copyVelocity(Vector3 target) {
        return target.set(velocity);
    }

    public float getHalfWidth() {
        return halfWidth;
    }

    public float getHeight() {
        return height;
    }

    public boolean isOnGround() {
        return onGround;
    }

    public abstract void update(World world, float deltaTime);

    public abstract void render(ShaderProgram shader);
}
