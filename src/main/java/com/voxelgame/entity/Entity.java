package com.voxelgame.entity;

import com.badlogic.gdx.math.Vector3;
import com.voxelgame.engine.ShaderProgram;
import com.voxelgame.engine.World;

public abstract class Entity {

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
        float entityMinX = position.x - halfWidth;
        float entityMaxX = position.x + halfWidth;
        float entityMinY = position.y;
        float entityMaxY = position.y + height;
        float entityMinZ = position.z - halfWidth;
        float entityMaxZ = position.z + halfWidth;

        float bMinX = blockX;
        float bMaxX = blockX + 1.0f;
        float bMinY = blockY;
        float bMaxY = blockY + 1.0f;
        float bMinZ = blockZ;
        float bMaxZ = blockZ + 1.0f;

        return (entityMinX < bMaxX && entityMaxX > bMinX) &&
                (entityMinY < bMaxY && entityMaxY > bMinY) &&
                (entityMinZ < bMaxZ && entityMaxZ > bMinZ);
    }

    public Vector3 getPosition() {
        return new Vector3(position);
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
