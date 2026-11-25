package com.voxelgame.engine;

import com.voxelgame.entity.LivingEntity;

public abstract class MobModel {

    private static final float ANIMATION_MARGIN = 16f;
    private final ModelPart[] roots;
    private final float renderRadius;

    protected MobModel(ModelPart... roots) {
        this.roots = roots.clone();
        float maxReach = 0f;
        for (ModelPart root : this.roots) {
            maxReach = Math.max(maxReach, root.maxReach());
        }
        renderRadius = maxReach + ANIMATION_MARGIN;
    }

    final float renderRadius() {
        return renderRadius;
    }

    final boolean fitsLayer(ModelPart.Layer layer, int width, int height) {
        for (ModelPart root : roots) {
            if (!root.fitsLayer(layer, width, height)) {
                return false;
            }
        }
        return true;
    }

    final ModelPart[] roots() {
        return roots;
    }

    ModelPart heldBlockPart() {
        return null;
    }

    final void resetPose() {
        for (ModelPart root : roots) {
            root.resetPose();
        }
    }

    public abstract void setupAnimation(LivingEntity entity, float limbSwing, float limbSwingAmount,
                                        float ageInTicks, float headYaw, float headPitch);
}
