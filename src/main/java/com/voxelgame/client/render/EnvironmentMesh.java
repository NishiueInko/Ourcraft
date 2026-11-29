package com.voxelgame.client.render;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Mesh;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.VertexAttribute;
import com.badlogic.gdx.graphics.VertexAttributes;
import com.badlogic.gdx.utils.Disposable;

final class EnvironmentMesh implements Disposable {

    private static final int STRIDE = 7;

    private static final float WHITE_COLOR = Color.toFloatBits(1f, 1f, 1f, 1f);
    private final Mesh mesh;
    private final float[] data;
    private int size;

    EnvironmentMesh(int maxQuads) {
        int maxVertices = maxQuads * 6;
        mesh = new Mesh(Mesh.VertexDataType.VertexBufferObjectWithVAO, false, maxVertices, 0,
                new VertexAttribute(VertexAttributes.Usage.Position, 3, "aPos"),
                new VertexAttribute(VertexAttributes.Usage.TextureCoordinates, 2, "aTexCoord"),
                new VertexAttribute(VertexAttributes.Usage.Generic, 1, "aShade"),
                new VertexAttribute(VertexAttributes.Usage.ColorPacked, 4, "aColor"));
        data = new float[maxVertices * STRIDE];
    }

    void clear() {
        size = 0;
    }

    void quad(float ax, float ay, float az, float bx, float by, float bz,
              float cx, float cy, float cz, float dx, float dy, float dz,
              float u0, float v0, float u1, float v1, float shade) {
        vertex(ax, ay, az, u0, v0, shade);
        vertex(bx, by, bz, u0, v1, shade);
        vertex(cx, cy, cz, u1, v1, shade);
        vertex(ax, ay, az, u0, v0, shade);
        vertex(cx, cy, cz, u1, v1, shade);
        vertex(dx, dy, dz, u1, v0, shade);
    }

    private void vertex(float x, float y, float z, float u, float v, float shade) {
        data[size++] = x;
        data[size++] = y;
        data[size++] = z;
        data[size++] = u;
        data[size++] = v;
        data[size++] = shade;
        data[size++] = WHITE_COLOR;
    }

    void upload() {
        if (size > 0) {
            mesh.setVertices(data, 0, size);
        }
    }

    void draw(ShaderProgram shader) {
        if (size > 0) {
            mesh.render(shader.getGdxShader(), GL20.GL_TRIANGLES, 0, size / STRIDE);
        }
    }

    static Texture loadTexture(String name, Texture.TextureWrap wrapU, Texture.TextureWrap wrapV) {
        com.badlogic.gdx.graphics.Pixmap pixmap =
                com.voxelgame.client.render.Texture.loadPixmapFlexible("textures/environment/" + name);
        Texture texture = null;
        if (pixmap != null) {
            com.badlogic.gdx.graphics.Pixmap rgba =
                    com.voxelgame.client.render.Texture.toRgba8888(pixmap);
            try {
                texture = new Texture(rgba);
            } finally {
                rgba.dispose();
                pixmap.dispose();
            }
        }
        if (texture == null) {
            texture = new Texture(Gdx.files.classpath("textures/environment/" + name));
        }
        texture.setFilter(Texture.TextureFilter.Nearest, Texture.TextureFilter.Nearest);
        texture.setWrap(wrapU, wrapV);
        return texture;
    }

    @Override
    public void dispose() {
        mesh.dispose();
    }
}
