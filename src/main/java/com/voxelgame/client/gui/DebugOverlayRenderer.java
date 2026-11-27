package com.voxelgame.client.gui;

import com.voxelgame.client.render.Camera;
import com.voxelgame.client.render.ShaderProgram;
import com.voxelgame.world.entity.player.Player;
import com.voxelgame.world.level.Chunk;
import com.voxelgame.world.level.World;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.math.Vector3;
import com.badlogic.gdx.utils.Disposable;

public class DebugOverlayRenderer implements Disposable {

    public static final int LINE_COUNT = 8;

    private static final float ORIGIN_X = 10.0f;
    private static final float ORIGIN_Y = 44.0f;
    private static final float TEXT_SCALE = 1.5f;
    private static final float LINE_STEP = 16.0f;
    private static final float CHAR_ADVANCE = 6.0f * TEXT_SCALE;
    private static final float TEXT_HEIGHT = 7.0f * TEXT_SCALE;
    private static final float BACKDROP_PAD_X = 3.0f;
    private static final float BACKDROP_PAD_Y = 2.0f;

    private final StringBuilder[] lineBuffers = new StringBuilder[LINE_COUNT];

    private final Vector3 posBuffer = new Vector3();
    private final Vector3 frontBuffer = new Vector3();

    private boolean visible = false;

    public DebugOverlayRenderer() {
        for (int i = 0; i < LINE_COUNT; i++) {
            lineBuffers[i] = new StringBuilder(64);
        }
    }

    public boolean isVisible() {
        return visible;
    }

    public void toggle() {
        visible = !visible;
    }

    public void setVisible(boolean visible) {
        this.visible = visible;
    }

    public int getLineCount() {
        return LINE_COUNT;
    }

    public StringBuilder getLineBuffer(int index) {
        return lineBuffers[index];
    }

    public void render(ShaderProgram shader, UIRenderer ui, World world, Player player, Camera camera,
                       int screenW, int screenH) {
        if (!visible || shader == null || ui == null) {
            return;
        }
        int fps = Gdx.graphics != null ? Gdx.graphics.getFramesPerSecond() : 0;
        formatLines(world, player, camera, fps);

        for (int i = 0; i < LINE_COUNT; i++) {
            StringBuilder line = lineBuffers[i];
            if (line.isEmpty()) {
                continue;
            }
            float y = ORIGIN_Y + i * LINE_STEP;
            float width = line.length() * CHAR_ADVANCE;
            ui.drawOverlayRect(shader, ORIGIN_X - BACKDROP_PAD_X, y - BACKDROP_PAD_Y,
                    width + BACKDROP_PAD_X * 2.0f, TEXT_HEIGHT + BACKDROP_PAD_Y * 2.0f,
                    0.06f, 0.08f, 0.12f, 0.52f);
            ui.drawOverlayText(shader, line, ORIGIN_X, y, TEXT_SCALE);
        }
    }

    public void formatLines(World world, Player player, Camera camera, int fps) {
        readPosition(player, camera, posBuffer);
        int bx = (int) Math.floor(posBuffer.x);
        int by = (int) Math.floor(posBuffer.y);
        int bz = (int) Math.floor(posBuffer.z);

        StringBuilder fpsLine = resetLine(0);
        fpsLine.append("FPS: ").append(fps);

        StringBuilder xyzLine = resetLine(1);
        xyzLine.append("XYZ: ");
        appendFixed2(xyzLine, posBuffer.x);
        xyzLine.append(" / ");
        appendFixed2(xyzLine, posBuffer.y);
        xyzLine.append(" / ");
        appendFixed2(xyzLine, posBuffer.z);

        int cx = Math.floorDiv(bx, Chunk.SIZE);
        int cy = Math.floorDiv(by, Chunk.SIZE);
        int cz = Math.floorDiv(bz, Chunk.SIZE);
        int lx = Math.floorMod(bx, Chunk.SIZE);
        int ly = Math.floorMod(by, Chunk.SIZE);
        int lz = Math.floorMod(bz, Chunk.SIZE);
        StringBuilder chunkLine = resetLine(2);
        chunkLine.append("CHUNK: ").append(cx).append(' ').append(cy).append(' ').append(cz)
                .append(" (").append(lx).append(' ').append(ly).append(' ').append(lz).append(')');

        StringBuilder facingLine = resetLine(3);
        facingLine.append("FACING: ").append(resolveFacingLabel(camera, frontBuffer));
        if (camera != null) {
            facingLine.append(" / YAW ");
            appendFixed1(facingLine, wrapDegrees(camera.getYaw()));
            facingLine.append(" / PITCH ");
            appendFixed1(facingLine, camera.getPitch());
        }

        StringBuilder biomeLine = resetLine(4);
        biomeLine.append("BIOME: ").append(resolveBiomeLabel(world, bx, bz));

        StringBuilder lightLine = resetLine(5);
        lightLine.append("LIGHT: ").append(readSkyLight(world, bx, by, bz))
                .append(" / ").append(readBlockLight(world, bx, by, bz));

        StringBuilder entitiesLine = resetLine(6);
        entitiesLine.append("ENTITIES: ").append(world != null ? world.entityCount() : 0);

        StringBuilder modeLine = resetLine(7);
        modeLine.append("MODE: ").append(player != null ? player.getGameMode().getDisplayName() : "SURVIVAL");
    }

    private StringBuilder resetLine(int index) {
        StringBuilder sb = lineBuffers[index];
        sb.setLength(0);
        return sb;
    }

    private static void readPosition(Player player, Camera camera, Vector3 out) {
        if (player != null) {
            player.copyPosition(out);
        } else if (camera != null) {
            camera.copyPosition(out);
        } else {
            out.setZero();
        }
    }

    private static String resolveFacingLabel(Camera camera, Vector3 front) {
        if (camera == null) {
            return "NORTH (-Z)";
        }
        camera.copyFront(front);
        if (Math.abs(front.x) >= Math.abs(front.z)) {
            return front.x >= 0.0f ? "EAST (+X)" : "WEST (-X)";
        }
        return front.z >= 0.0f ? "SOUTH (+Z)" : "NORTH (-Z)";
    }

    private static String resolveBiomeLabel(World world, int bx, int bz) {
        if (world == null) {
            return "UNKNOWN";
        }
        return switch (world.getBiome(bx, bz)) {
            case SNOWY_PLAINS -> "SNOWY PLAINS";
            case FOREST -> "FOREST";
            case PLAINS -> "PLAINS";
            case FLOWER_FOREST -> "FLOWER FOREST";
            case DESERT -> "DESERT";
        };
    }

    private static int readSkyLight(World world, int x, int y, int z) {
        return world != null ? world.getSkyLight(x, y, z) : 15;
    }

    private static int readBlockLight(World world, int x, int y, int z) {
        return world != null ? world.getBlockLight(x, y, z) : 0;
    }

    private static float wrapDegrees(float degrees) {
        float wrapped = degrees % 360.0f;
        if (wrapped > 180.0f) {
            wrapped -= 360.0f;
        } else if (wrapped < -180.0f) {
            wrapped += 360.0f;
        }
        return wrapped;
    }

    private static void appendFixed2(StringBuilder sb, float value) {
        if (!Float.isFinite(value)) {
            sb.append("0.00");
            return;
        }
        long scaled = Math.round(value * 100.0);
        if (scaled < 0L) {
            sb.append('-');
            scaled = -scaled;
        }
        long whole = scaled / 100L;
        long frac = scaled % 100L;
        sb.append(whole).append('.');
        if (frac < 10L) {
            sb.append('0');
        }
        sb.append(frac);
    }

    private static void appendFixed1(StringBuilder sb, float value) {
        if (!Float.isFinite(value)) {
            sb.append("0.0");
            return;
        }
        long scaled = Math.round(value * 10.0);
        if (scaled < 0L) {
            sb.append('-');
            scaled = -scaled;
        }
        long whole = scaled / 10L;
        long frac = scaled % 10L;
        sb.append(whole).append('.').append(frac);
    }

    @Override
    public void dispose() {
        visible = false;
    }
}
