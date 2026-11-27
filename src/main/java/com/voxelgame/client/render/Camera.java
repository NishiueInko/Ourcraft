package com.voxelgame.client.render;

import com.voxelgame.world.level.block.Block;
import com.voxelgame.world.level.World;

import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.math.Vector3;

public class Camera {

    public enum LiquidView {
        AIR(0f, 0f, 0f, 0f, 0f, 0f),
        WATER(0.035f, 0.18f, 0.27f, 1f, 22f, 0.23f),
        LAVA(0.64f, 0.12f, 0.015f, 0.25f, 1.6f, 0.68f);

        public final float red;
        public final float green;
        public final float blue;
        public final float fogStart;
        public final float fogEnd;
        public final float tintAlpha;

        LiquidView(float red, float green, float blue, float fogStart, float fogEnd, float tintAlpha) {
            this.red = red;
            this.green = green;
            this.blue = blue;
            this.fogStart = fogStart;
            this.fogEnd = fogEnd;
            this.tintAlpha = tintAlpha;
        }
    }

    public LiquidView liquidView(World world) {
        Block liquid = world.liquidAt(position.x, position.y, position.z);
        if (liquid == Block.WATER) {
            return LiquidView.WATER;
        }
        return liquid == Block.LAVA ? LiquidView.LAVA : LiquidView.AIR;
    }

    // Tọa độ vị trí mắt của Camera trong không gian thế giới (World Space)
    private final Vector3 position;

    private final Vector3 front; // Hướng đang nhìn thẳng tới trước
    private final Vector3 up; // Hướng đỉnh đầu của Camera
    private final Vector3 right; // Hướng bên tay phải của Camera
    private final Vector3 worldUp; // Hướng thẳng đứng cố định của thế giới (0, 1, 0)

    // Vector đích nhìn tạm thời được tái sử dụng để tránh cấp phát rác GC trong Game Loop
    private final Vector3 lookTarget = new Vector3();

    // Góc quay Euler (đơn vị: độ - Degrees)
    private float yaw = -90.0f;
    private float pitch = 0.0f;

    // Các thông số ống kính 3D (Frustum)
    private static final float BASE_FOV_DEG = 70.0f;
    private float currentFovDeg = BASE_FOV_DEG;

    private float bowZoomOffsetDeg = 0.0f;
    private float targetBowZoomOffsetDeg = 0.0f;
    private static final float BOW_ZOOM_LERP_SPEED = 16.0f;
    private static final float NEAR_PLANE = 0.08f;
    // Giới hạn chiều sâu kết xuất để giữ ngân sách vẽ khi thế giới mở rộng
    private static final float FAR_PLANE = 1024.0f;

    private final Matrix4 viewMatrix = new Matrix4();
    private final Matrix4 projectionMatrix = new Matrix4();
    private final Matrix4 orthoMatrix = new Matrix4();

    public Camera() {
        this.position = new Vector3(0.0f, 0.0f, 0.0f);
        this.front = new Vector3(0.0f, 0.0f, -1.0f);
        this.up = new Vector3(0.0f, 1.0f, 0.0f);
        this.right = new Vector3(1.0f, 0.0f, 0.0f);
        this.worldUp = new Vector3(0.0f, 1.0f, 0.0f);

        updateCameraVectors();
    }

    public void rotate(float yawOffset, float pitchOffset) {
        yaw += yawOffset;
        pitch += pitchOffset;

        // Giới hạn góc nhìn dọc trong khoảng [-89.0, 89.0] độ để chống hiện tượng Gimbal Lock
        if (pitch > 89.0f) {
            pitch = 89.0f;
        }
        if (pitch < -89.0f) {
            pitch = -89.0f;
        }

        updateCameraVectors();
    }

    private void updateCameraVectors() {
        double yawRad = Math.toRadians(yaw);
        double pitchRad = Math.toRadians(pitch);

        front.x = (float) (Math.cos(yawRad) * Math.cos(pitchRad));
        front.y = (float) Math.sin(pitchRad);
        front.z = (float) (Math.sin(yawRad) * Math.cos(pitchRad));
        front.nor();

        right.set(front).crs(worldUp).nor();
        up.set(right).crs(front).nor();
    }

    public void updateDynamicFov(boolean isSprinting, boolean isFlying, float deltaTime) {
        float targetFovDeg = BASE_FOV_DEG;
        if (isSprinting) {
            targetFovDeg += 8.0f;
        }
        if (isFlying) {
            targetFovDeg += 5.0f;
        }
        float lerpSpeed = Math.min(1.0f, deltaTime * 10.0f);
        currentFovDeg += (targetFovDeg - currentFovDeg) * lerpSpeed;
    }

    public void updateBowZoom(float targetOffsetDeg, float deltaTime) {
        targetBowZoomOffsetDeg = Float.isFinite(targetOffsetDeg) ? targetOffsetDeg : 0.0f;
        if (deltaTime > 0.0f && Float.isFinite(deltaTime)) {
            float lerpSpeed = Math.min(1.0f, deltaTime * BOW_ZOOM_LERP_SPEED);
            bowZoomOffsetDeg += (targetBowZoomOffsetDeg - bowZoomOffsetDeg) * lerpSpeed;
        }
    }

    public void setBowZoomOffset(float offsetDeg) {
        float safe = Float.isFinite(offsetDeg) ? offsetDeg : 0.0f;
        targetBowZoomOffsetDeg = safe;
        bowZoomOffsetDeg = safe;
    }

    public float getBowZoomOffset() {
        return bowZoomOffsetDeg;
    }

    public float getCurrentFovDeg() {
        return Math.max(30.0f, Math.min(110.0f, currentFovDeg + bowZoomOffsetDeg));
    }

    public Matrix4 getViewMatrix() {
        lookTarget.set(position).add(front);
        return viewMatrix.setToLookAt(position, lookTarget, up);
    }

    public Matrix4 getProjectionMatrix(int windowWidth, int windowHeight) {
        float aspectRatio = (float) Math.max(1, windowWidth) / Math.max(1, windowHeight);
        return projectionMatrix.setToProjection(NEAR_PLANE, FAR_PLANE, getCurrentFovDeg(), aspectRatio);
    }

    public Matrix4 getOrthoMatrix(int windowWidth, int windowHeight) {
        return orthoMatrix.setToOrtho(0.0f, windowWidth, windowHeight, 0.0f, -1.0f, 1.0f);
    }

    public Vector3 getPosition() {
        return new Vector3(position);
    }

    public Vector3 copyPosition(Vector3 target) {
        return target.set(position);
    }

    public void setPosition(float x, float y, float z) {
        this.position.set(x, y, z);
    }

    public Vector3 getFront() {
        return new Vector3(front);
    }

    public Vector3 copyFront(Vector3 target) {
        return target.set(front);
    }

    public Vector3 getRight() {
        return new Vector3(right);
    }

    public Vector3 getUp() {
        return new Vector3(up);
    }

    public float getYaw() {
        return yaw;
    }

    public float getPitch() {
        return pitch;
    }
}
