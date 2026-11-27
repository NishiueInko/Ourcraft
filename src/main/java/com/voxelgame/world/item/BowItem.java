package com.voxelgame.world.item;

import com.voxelgame.client.audio.AudioManager;
import com.voxelgame.client.render.Camera;
import com.voxelgame.world.entity.player.Hotbar;
import com.voxelgame.world.entity.player.Player;
import com.voxelgame.world.entity.projectile.ArrowEntity;
import com.voxelgame.world.entity.projectile.ArrowType;
import com.voxelgame.world.level.World;
import com.voxelgame.world.level.block.Block;

import com.badlogic.gdx.math.Vector3;

public final class BowItem extends Item {

    private static final float MIN_SPEED = 12.0f;
    private static final float MAX_SPEED = 42.0f;
    private static final float MIN_DAMAGE = 2.0f;
    private static final float MAX_DAMAGE = 9.0f;

    BowItem(int id, String displayName, int maxStackSize, String textureName,
            int atlasTileIndex, int fallbackRgb) {
        super(id, displayName, maxStackSize, Block.AIR, textureName, atlasTileIndex, false, fallbackRgb);
    }

    @Override
    public UseAction getUseAction() {
        return UseAction.BOW;
    }

    @Override
    public float getUseDurationSeconds() {
        return ItemUseHandler.BOW_FULL_DRAW_SECONDS;
    }

    @Override
    public boolean canStartContinuousUse(World world, Player player) {
        return player != null && (!player.getGameMode().consumesItems() || findFirstArrowSlot(player.getHotbar()) >= 0);
    }

    @Override
    public void onReleaseUse(World world, Player player, Camera camera, float useElapsed, ItemUseHandler handler) {
        if (world == null || player == null || !player.isAlive() || useElapsed < ItemUseHandler.BOW_MIN_DRAW_SECONDS) {
            return;
        }
        Hotbar hotbar = player.getHotbar();
        if (hotbar == null || hotbar.getSelectedItem() != this || hotbar.getSelectedCount() <= 0) {
            return;
        }
        boolean consumes = player.getGameMode().consumesItems();
        int arrowSlot = findFirstArrowSlot(hotbar);
        ArrowType arrowType;
        if (arrowSlot >= 0) {
            Item arrowItem = hotbar.getSlotItem(arrowSlot);
            arrowType = toArrowType(arrowItem);
            if (arrowType == null) {
                return;
            }
            if (consumes) {
                hotbar.setSlot(arrowSlot, arrowItem, hotbar.getSlotCount(arrowSlot) - 1);
            }
        } else if (!consumes) {
            arrowType = ArrowType.NORMAL;
        } else {
            return;
        }
        float pull = Math.min(1.0f, useElapsed / ItemUseHandler.BOW_FULL_DRAW_SECONDS);
        float speed = MIN_SPEED + (MAX_SPEED - MIN_SPEED) * pull;
        float damage = MIN_DAMAGE + (MAX_DAMAGE - MIN_DAMAGE) * pull;

        Vector3 eye = handler.aimEye(player, camera);
        Vector3 dir = handler.aimDirection();
        ArrowEntity arrow = new ArrowEntity(
                player,
                eye.x,
                eye.y - ItemUseHandler.EYE_SPAWN_DROP,
                eye.z,
                dir.x * speed,
                dir.y * speed,
                dir.z * speed,
                arrowType,
                damage
        );
        world.addEntity(arrow);
        handler.playEffect(world, AudioManager.Effect.BOW_SHOOT, 0.60f);
    }

    static int findFirstArrowSlot(Hotbar hotbar) {
        if (hotbar == null) {
            return -1;
        }
        for (int i = 0; i < Hotbar.SLOT_COUNT; i++) {
            if (hotbar.getSlotCount(i) > 0 && toArrowType(hotbar.getSlotItem(i)) != null) {
                return i;
            }
        }
        return -1;
    }

    private static ArrowType toArrowType(Item item) {
        if (item == Item.ARROW) {
            return ArrowType.NORMAL;
        }
        if (item == Item.TIPPED_ARROW_SLOWNESS) {
            return ArrowType.SLOWNESS;
        }
        if (item == Item.TIPPED_ARROW_WEAKNESS) {
            return ArrowType.WEAKNESS;
        }
        return null;
    }
}
