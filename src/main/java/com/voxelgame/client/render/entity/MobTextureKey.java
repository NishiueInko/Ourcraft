package com.voxelgame.client.render.entity;

public record MobTextureKey(String group, String name, int fallbackRgb) {

    public String path() {
        return "textures/entity/" + group + "/" + name + ".png";
    }
}
