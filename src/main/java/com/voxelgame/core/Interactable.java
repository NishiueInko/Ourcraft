package com.voxelgame.core;

import com.voxelgame.world.entity.player.Player;
import com.voxelgame.world.item.Item;
import com.voxelgame.world.level.World;

public interface Interactable {

    boolean onInteract(World world, Player player, Item heldItem);
}
