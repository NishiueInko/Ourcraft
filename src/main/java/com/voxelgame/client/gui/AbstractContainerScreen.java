package com.voxelgame.client.gui;

import com.voxelgame.client.render.ItemTextureAtlas;
import com.voxelgame.client.render.ShaderProgram;
import com.voxelgame.client.render.Texture;
import com.voxelgame.world.item.Item;
import com.voxelgame.world.level.Chunk;
import com.voxelgame.world.level.block.Block;

import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Mesh;
import com.badlogic.gdx.graphics.VertexAttribute;
import com.badlogic.gdx.graphics.VertexAttributes;
import com.badlogic.gdx.graphics.VertexAttributes.Usage;

public abstract class AbstractContainerScreen extends Screen {

    public static final int FLOATS_PER_VERTEX = 6;

    protected static final int QUAD_FLOATS = 36;

    protected static final VertexAttributes VERTEX_ATTRIBUTES = new VertexAttributes(
            new VertexAttribute(Usage.Position, 3, "aPos"),
            new VertexAttribute(Usage.TextureCoordinates, 2, "aTexCoord"),
            new VertexAttribute(Usage.Generic, 1, "aShade")
    );

    protected static final byte TEXTURE_NONE = 0;
    protected static final byte TEXTURE_BLOCK_ATLAS = 1;
    protected static final byte TEXTURE_ITEM_ATLAS = 2;
    protected static final byte TEXTURE_GUI_INVENTORY = 3;
    protected static final byte TEXTURE_GUI_CREATIVE_FRAME = 4;
    protected static final byte TEXTURE_GUI_SLOT_GLYPHS = 5;
    protected static final byte TEXTURE_GUI_SCROLLER = 6;
    protected static final byte TEXTURE_GUI_PLAYER_SKIN = 7;

    protected static final float SLOT_PITCH = 18.0f;
    protected static final float SLOT_INNER = 16.0f;

    protected static final String[] NUMBER_LABELS = new String[65];

    static {
        for (int i = 0; i < NUMBER_LABELS.length; i++) {
            NUMBER_LABELS[i] = Integer.toString(i);
        }
    }

    private final int gridCapacity;
    private final int overlayCapacity;

    protected Mesh gridMesh;
    protected final float[] gridVertices;
    protected int gridFloatLength = 0;
    protected int gridPassCount = 0;
    protected final int[] gridPassStart;
    protected final int[] gridPassCountVerts;
    protected final byte[] gridPassTexSource;
    protected final float[] gridPassTints;

    protected Mesh overlayMesh;
    protected final float[] overlayVertices;
    protected int overlayFloatLength = 0;
    protected int overlayPassCount = 0;
    protected final int[] overlayPassStart;
    protected final int[] overlayPassCountVerts;
    protected final byte[] overlayPassTexSource;
    protected final float[] overlayPassTints;

    protected Item cursorItem = Item.NONE;
    protected int cursorCount = 0;

    protected boolean dirty = true;

    protected final float[] itemUvBuffer = new float[4];

    private Mesh tooltipMesh;
    private final float[] tooltipQuad = new float[QUAD_FLOATS];

    protected AbstractContainerScreen(int gridCapacity, int overlayCapacity, int maxPasses) {
        this.gridCapacity = gridCapacity;
        this.overlayCapacity = overlayCapacity;
        this.gridVertices = new float[gridCapacity * FLOATS_PER_VERTEX];
        this.overlayVertices = new float[overlayCapacity * FLOATS_PER_VERTEX];
        this.gridPassStart = new int[maxPasses];
        this.gridPassCountVerts = new int[maxPasses];
        this.gridPassTexSource = new byte[maxPasses];
        this.gridPassTints = new float[maxPasses * 4];
        this.overlayPassStart = new int[maxPasses];
        this.overlayPassCountVerts = new int[maxPasses];
        this.overlayPassTexSource = new byte[maxPasses];
        this.overlayPassTints = new float[maxPasses * 4];
    }

    // Hợp đồng bố cục mà lớp con phải cung cấp

    protected abstract float panelWidth();

    protected abstract float panelHeight();

    protected abstract float panelScale(int screenW, int screenH);

    // Trạng thái con trỏ dùng chung

    public Item getCursorItem() {
        return cursorItem;
    }

    public int getCursorCount() {
        return cursorCount;
    }

    protected boolean hasCursor() {
        return cursorItem != null && !cursorItem.isNone() && cursorCount > 0;
    }

    protected void setCursor(Item item, int count) {
        if (item == null || item.isNone() || count <= 0) {
            cursorItem = Item.NONE;
            cursorCount = 0;
            return;
        }
        cursorItem = item;
        cursorCount = count;
    }

    protected void setCursorCount(int count) {
        if (count <= 0) {
            cursorItem = Item.NONE;
            cursorCount = 0;
            return;
        }
        cursorCount = count;
    }

    protected void clearCursor() {
        cursorItem = Item.NONE;
        cursorCount = 0;
    }

    protected void markDirty() {
        dirty = true;
    }

    protected boolean isDirty() {
        return dirty;
    }

    protected void clearDirty() {
        dirty = false;
    }

    protected static boolean isEmpty(Item item, int count) {
        return item == null || item.isNone() || count <= 0;
    }

    // Vòng đời màn hình

    @Override
    public boolean pausesWorld() {
        return false;
    }

    @Override
    protected void onOpen() {
        dirty = true;
    }

    @Override
    protected void onClose() {
        clearCursor();
        dirty = true;
    }

    // Bố cục chung

    protected float getPanelX(int screenW, float scale) {
        return Math.round((screenW - panelWidth() * scale) * 0.5f);
    }

    protected float getPanelY(int screenH, float scale) {
        return Math.round((screenH - panelHeight() * scale) * 0.5f);
    }

    protected float slotSize(float scale) {
        return SLOT_INNER * scale;
    }

    // Ghi đỉnh theo lượt vẽ (pass)

    protected int beginPass(int[] starts, byte[] sources, float[] tints, int index,
                            int currentFloatLen, byte texSource, float r, float g, float b, float a) {
        starts[index] = currentFloatLen / FLOATS_PER_VERTEX;
        sources[index] = texSource;
        int t = index * 4;
        tints[t] = r;
        tints[t + 1] = g;
        tints[t + 2] = b;
        tints[t + 3] = a;
        return index;
    }

    protected void endPass(int[] starts, int[] counts, int index, int newFloatLen) {
        counts[index] = (newFloatLen / FLOATS_PER_VERTEX) - starts[index];
    }

    // Ghi hình chữ nhật và biểu tượng vật phẩm

    protected int appendRect(float[] buffer, int offset, float x, float y, float w, float h) {
        return appendTexturedRect(buffer, offset, x, y, w, h, 0f, 0f, 1f, 1f);
    }

    protected int appendTexturedRect(float[] buffer, int offset, float x, float y, float w, float h,
                                     float u0, float v0, float u1, float v1) {
        if (offset + QUAD_FLOATS > buffer.length) {
            return offset;
        }
        BitmapFont.writeQuad(buffer, offset, x, y + h, 0f, x + w, y + h, 0f,
                x + w, y, 0f, x, y, 0f, u0, v0, u1, v1);
        return offset + QUAD_FLOATS;
    }

    protected int appendItemIcon(float[] buffer, int offset, Item item, float slotX, float slotY, float slotSize) {
        float iconW = slotSize;
        float iconH = slotSize;
        float u0;
        float v0;
        float u1;
        float v1;

        if (item.isBlock()) {
            Block itemBlock = item.getBlock();
            if (itemBlock.getGeometryType() == Block.GeometryType.CACTUS) {
                Block.Bounds shape = itemBlock.getSelectionBounds(0);
                iconW *= shape.maxX() - shape.minX();
            } else if (itemBlock.getGeometryType() == Block.GeometryType.SNOW_LAYER) {
                iconH *= itemBlock.getSelectionBounds(0).maxY();
            }
            float[] uv = Chunk.tileUv(itemBlock.getTileIndex(Block.Face.SOUTH));
            u0 = uv[0];
            v0 = uv[1];
            u1 = uv[2];
            v1 = uv[3];
        } else {
            computeStandaloneUv(item.getAtlasTileIndex(), itemUvBuffer);
            u0 = itemUvBuffer[0];
            v0 = itemUvBuffer[1];
            u1 = itemUvBuffer[2];
            v1 = itemUvBuffer[3];
        }

        float iconX = slotX + (slotSize - iconW) * 0.5f;
        float iconY = slotY + (slotSize - iconH) * 0.5f;
        return appendTexturedRect(buffer, offset, iconX, iconY, iconW, iconH, u0, v0, u1, v1);
    }

    protected static void computeStandaloneUv(int tileIndex, float[] out) {
        if (tileIndex < 0) {
            out[0] = 0f;
            out[1] = 0f;
            out[2] = 1f;
            out[3] = 1f;
            return;
        }
        int col = tileIndex % ItemTextureAtlas.ATLAS_COLS;
        int row = tileIndex / ItemTextureAtlas.ATLAS_COLS;
        float tileW = 1.0f / ItemTextureAtlas.ATLAS_COLS;
        float tileH = 1.0f / ItemTextureAtlas.ATLAS_ROWS;
        float eps = 0.0008f;
        out[0] = col * tileW + eps;
        out[1] = row * tileH + eps;
        out[2] = (col + 1) * tileW - eps;
        out[3] = (row + 1) * tileH - eps;
    }

    protected int appendSlotCountText(float[] buffer, int offset, int count,
                                      float slotX, float slotY, float slotSize,
                                      float textScale, float shadowOffset, int capacity) {
        int clamped = Math.max(0, Math.min(NUMBER_LABELS.length - 1, count));
        String countStr = NUMBER_LABELS[clamped];
        float textW = BitmapFont.measureWidth(countStr, textScale);
        float tx = slotX + slotSize - textW - 1.0f + shadowOffset;
        float ty = slotY + slotSize - BitmapFont.measureHeight(textScale) - 1.0f + shadowOffset;
        return BitmapFont.appendTextVertices(buffer, offset, countStr, tx, ty, textScale, capacity);
    }

    protected int appendCursorItemOverlay(float[] buffer, int offset, Item cursor, int count,
                                          float mouseX, float mouseY, float slotSize, float scale,
                                          boolean bakeLegacyText) {
        byte texSource = cursor.isBlock() ? TEXTURE_BLOCK_ATLAS : TEXTURE_ITEM_ATLAS;
        int pass = beginPass(overlayPassStart, overlayPassTexSource, overlayPassTints, overlayPassCount++,
                offset, texSource, 1f, 1f, 1f, 1f);
        float boxX = mouseX - slotSize * 0.5f;
        float boxY = mouseY - slotSize * 0.5f;
        offset = appendItemIcon(buffer, offset, cursor, boxX, boxY, slotSize);
        endPass(overlayPassStart, overlayPassCountVerts, pass, offset);

        if (bakeLegacyText && count > 1) {
            float countScale = Math.max(1.2f, scale * 0.55f);
            pass = beginPass(overlayPassStart, overlayPassTexSource, overlayPassTints, overlayPassCount++,
                    offset, TEXTURE_NONE, 0.05f, 0.05f, 0.05f, 0.95f);
            offset = appendSlotCountText(buffer, offset, count,
                    boxX, boxY, slotSize, countScale, 1.5f, buffer.length);
            endPass(overlayPassStart, overlayPassCountVerts, pass, offset);

            pass = beginPass(overlayPassStart, overlayPassTexSource, overlayPassTints, overlayPassCount++,
                    offset, TEXTURE_NONE, 1f, 1f, 1f, 1f);
            offset = appendSlotCountText(buffer, offset, count,
                    boxX, boxY, slotSize, countScale, 0f, buffer.length);
            endPass(overlayPassStart, overlayPassCountVerts, pass, offset);
        }
        return offset;
    }

    protected void drawSlotCountVt323(ShaderProgram shader, Vt323FontRenderer font, int count,
                                      float slotX, float slotY, float slotSize, float countPxH) {
        int clamped = Math.max(0, Math.min(NUMBER_LABELS.length - 1, count));
        String countStr = NUMBER_LABELS[clamped];
        float textW = font.measureWidth(countStr, countPxH);
        font.drawTextWithShadow(shader, countStr,
                slotX + slotSize - textW - 1.5f, slotY + slotSize - countPxH - 1.0f,
                countPxH, 1.0f, 1.0f, 1.0f, 1.0f);
    }

    protected void drawCursorCountVt323(ShaderProgram shader, Vt323FontRenderer font, int count,
                                        float mouseX, float mouseY, float slotSize, float countPxH) {
        float boxX = mouseX - slotSize * 0.5f;
        float boxY = mouseY - slotSize * 0.5f;
        drawSlotCountVt323(shader, font, count, boxX, boxY, slotSize, countPxH);
    }

    protected void drawSolidQuad(ShaderProgram shader, float x, float y, float w, float h,
                                 float r, float g, float b, float a) {        ensureTooltipMesh();
        BitmapFont.writeQuad(tooltipQuad, 0, x, y + h, 0f, x + w, y + h, 0f,
                x + w, y, 0f, x, y, 0f, 0f, 0f, 1f, 1f);
        tooltipMesh.setVertices(tooltipQuad, 0, QUAD_FLOATS);
        shader.setUniform1i("uUseTexture", 0);
        shader.setUniformVec4("uTintColor", r, g, b, a);
        tooltipMesh.render(shader.getGdxShader(), GL20.GL_TRIANGLES, 0, 6);
    }

    // Cấp phát Mesh lười (tương thích kiểm thử CPU không có OpenGL)

    protected void ensureGridMesh() {
        if (gridMesh == null) {
            gridMesh = new Mesh(Mesh.VertexDataType.VertexBufferObjectWithVAO, false,
                    gridCapacity, 0, VERTEX_ATTRIBUTES);
        }
    }

    protected void ensureOverlayMesh() {
        if (overlayMesh == null) {
            overlayMesh = new Mesh(Mesh.VertexDataType.VertexBufferObjectWithVAO, false,
                    overlayCapacity, 0, VERTEX_ATTRIBUTES);
        }
    }

    private void ensureTooltipMesh() {
        if (tooltipMesh == null) {
            tooltipMesh = new Mesh(Mesh.VertexDataType.VertexBufferObjectWithVAO, false,
                    6, 0, VERTEX_ATTRIBUTES);
        }
    }

    // Kết xuất theo lượt vẽ

    protected void renderGridPasses(ShaderProgram shader, Texture blockAtlas,
                                    ItemTextureAtlas itemAtlas, GuiTextureAtlas guiAtlas) {
        renderPasses(shader, gridMesh, gridPassCount, gridPassStart, gridPassCountVerts,
                gridPassTexSource, gridPassTints, blockAtlas, itemAtlas, guiAtlas);
    }

    protected void renderOverlayPasses(ShaderProgram shader, Texture blockAtlas,
                                       ItemTextureAtlas itemAtlas, GuiTextureAtlas guiAtlas) {
        renderPasses(shader, overlayMesh, overlayPassCount, overlayPassStart, overlayPassCountVerts,
                overlayPassTexSource, overlayPassTints, blockAtlas, itemAtlas, guiAtlas);
    }

    protected void renderPasses(ShaderProgram shader, Mesh mesh, int passCount,
                                int[] passStart, int[] passVertCount, byte[] passTexSource,
                                float[] passTints, Texture blockAtlas, ItemTextureAtlas itemAtlas,
                                GuiTextureAtlas guiAtlas) {
        if (mesh == null || passCount == 0 || shader == null) {
            return;
        }
        com.badlogic.gdx.graphics.glutils.ShaderProgram program = shader.getGdxShader();
        byte boundSource = TEXTURE_NONE;
        mesh.bind(program);
        for (int i = 0; i < passCount; i++) {
            int vertCount = passVertCount[i];
            if (vertCount <= 0) {
                continue;
            }
            byte source = passTexSource[i];
            if (source == TEXTURE_BLOCK_ATLAS && blockAtlas != null && boundSource != TEXTURE_BLOCK_ATLAS) {
                blockAtlas.bind();
                boundSource = TEXTURE_BLOCK_ATLAS;
            } else if (source == TEXTURE_ITEM_ATLAS && itemAtlas != null && boundSource != TEXTURE_ITEM_ATLAS) {
                itemAtlas.bind();
                boundSource = TEXTURE_ITEM_ATLAS;
            } else if (source == TEXTURE_GUI_INVENTORY && guiAtlas != null && boundSource != TEXTURE_GUI_INVENTORY) {
                guiAtlas.bindInventoryTexture();
                boundSource = TEXTURE_GUI_INVENTORY;
            } else if (source == TEXTURE_GUI_CREATIVE_FRAME && guiAtlas != null
                    && boundSource != TEXTURE_GUI_CREATIVE_FRAME) {
                guiAtlas.bindCreativeFrame();
                boundSource = TEXTURE_GUI_CREATIVE_FRAME;
            } else if (source == TEXTURE_GUI_SLOT_GLYPHS && guiAtlas != null
                    && boundSource != TEXTURE_GUI_SLOT_GLYPHS) {
                guiAtlas.bindSlotGlyphs();
                boundSource = TEXTURE_GUI_SLOT_GLYPHS;
            } else if (source == TEXTURE_GUI_SCROLLER && guiAtlas != null
                    && boundSource != TEXTURE_GUI_SCROLLER) {
                guiAtlas.bindScroller();
                boundSource = TEXTURE_GUI_SCROLLER;
            } else if (source == TEXTURE_GUI_PLAYER_SKIN && guiAtlas != null
                    && boundSource != TEXTURE_GUI_PLAYER_SKIN) {
                guiAtlas.bindPlayerSkin();
                boundSource = TEXTURE_GUI_PLAYER_SKIN;
            }
            int tint = i * 4;
            boolean useTexture = (source == TEXTURE_BLOCK_ATLAS && blockAtlas != null)
                    || (source == TEXTURE_ITEM_ATLAS && itemAtlas != null)
                    || (source == TEXTURE_GUI_INVENTORY && guiAtlas != null)
                    || (source == TEXTURE_GUI_CREATIVE_FRAME && guiAtlas != null
                        && guiAtlas.hasCreativeFrame())
                    || (source == TEXTURE_GUI_SLOT_GLYPHS && guiAtlas != null
                        && guiAtlas.hasSlotGlyphs())
                    || (source == TEXTURE_GUI_SCROLLER && guiAtlas != null && guiAtlas.hasScroller())
                    || (source == TEXTURE_GUI_PLAYER_SKIN && guiAtlas != null && guiAtlas.hasPlayerSkin());
            shader.setUniform1i("uUseTexture", useTexture ? 1 : 0);
            shader.setUniformVec4("uTintColor", passTints[tint], passTints[tint + 1],
                    passTints[tint + 2], passTints[tint + 3]);
            mesh.render(program, GL20.GL_TRIANGLES, passStart[i], vertCount, false);
        }
        mesh.unbind(program);
        if ((boundSource == TEXTURE_GUI_INVENTORY || boundSource == TEXTURE_GUI_CREATIVE_FRAME
                || boundSource == TEXTURE_GUI_SLOT_GLYPHS || boundSource == TEXTURE_GUI_SCROLLER
                || boundSource == TEXTURE_GUI_PLAYER_SKIN) && guiAtlas != null) {
            guiAtlas.unbind();
        } else if (boundSource == TEXTURE_ITEM_ATLAS && itemAtlas != null) {
            itemAtlas.unbind();
        } else if (boundSource == TEXTURE_BLOCK_ATLAS && blockAtlas != null) {
            blockAtlas.unbind();
        }
    }

    protected int appendLegacyTooltip(float[] buffer, int offset, CharSequence label,
                                      float mouseX, float mouseY, int screenW, int screenH) {
        float tipScale = 1.6f;
        float textW = BitmapFont.measureWidth(label, tipScale);
        float textH = BitmapFont.measureHeight(tipScale);
        float padX = 8.0f;
        float padY = 6.0f;
        float tipW = textW + padX * 2.0f;
        float tipH = textH + padY * 2.0f;
        float tipX = Math.max(4.0f, Math.min(screenW - tipW - 4.0f, mouseX + 14.0f));
        float tipY = Math.max(4.0f, Math.min(screenH - tipH - 4.0f, mouseY - tipH - 8.0f));

        if (overlayPassCount + 4 > overlayPassStart.length) {
            return offset;
        }

        int pass = beginPass(overlayPassStart, overlayPassTexSource, overlayPassTints, overlayPassCount++,
                offset, TEXTURE_NONE, 0.45f, 0.48f, 0.78f, 0.96f);
        offset = appendRect(buffer, offset, tipX - 2f, tipY - 2f, tipW + 4f, tipH + 4f);
        endPass(overlayPassStart, overlayPassCountVerts, pass, offset);

        pass = beginPass(overlayPassStart, overlayPassTexSource, overlayPassTints, overlayPassCount++,
                offset, TEXTURE_NONE, 0.08f, 0.09f, 0.14f, 0.96f);
        offset = appendRect(buffer, offset, tipX, tipY, tipW, tipH);
        endPass(overlayPassStart, overlayPassCountVerts, pass, offset);

        pass = beginPass(overlayPassStart, overlayPassTexSource, overlayPassTints, overlayPassCount++,
                offset, TEXTURE_NONE, 0.05f, 0.05f, 0.05f, 0.95f);
        offset = BitmapFont.appendTextVertices(buffer, offset, label,
                tipX + padX + 1.2f, tipY + padY + 1.2f, tipScale, buffer.length);
        endPass(overlayPassStart, overlayPassCountVerts, pass, offset);

        pass = beginPass(overlayPassStart, overlayPassTexSource, overlayPassTints, overlayPassCount++,
                offset, TEXTURE_NONE, 1.0f, 1.0f, 1.0f, 1.0f);
        offset = BitmapFont.appendTextVertices(buffer, offset, label,
                tipX + padX, tipY + padY, tipScale, buffer.length);
        endPass(overlayPassStart, overlayPassCountVerts, pass, offset);

        return offset;
    }

    protected void drawTooltipVt323(ShaderProgram shader, Vt323FontRenderer font, CharSequence label,
                                    float mouseX, float mouseY, int screenW, int screenH) {
        float tipPxH = 19.0f;
        float textW = font.measureWidth(label, tipPxH);
        float padX = 10.0f;
        float padY = 6.0f;
        float tipW = textW + padX * 2.0f;
        float tipH = tipPxH + padY * 2.0f;
        float tipX = Math.max(4.0f, Math.min(screenW - tipW - 4.0f, mouseX + 14.0f));
        float tipY = Math.max(4.0f, Math.min(screenH - tipH - 4.0f, mouseY - tipH - 8.0f));

        drawSolidQuad(shader, tipX - 2f, tipY - 2f, tipW + 4f, tipH + 4f, 0.45f, 0.48f, 0.78f, 0.96f);
        drawSolidQuad(shader, tipX, tipY, tipW, tipH, 0.08f, 0.09f, 0.14f, 0.96f);
        font.drawTextWithShadow(shader, label, tipX + padX, tipY + padY, tipPxH, 1.0f, 1.0f, 1.0f, 1.0f);
    }

    @Override
    public void dispose() {
        super.dispose();
        if (gridMesh != null) {
            gridMesh.dispose();
            gridMesh = null;
        }
        if (overlayMesh != null) {
            overlayMesh.dispose();
            overlayMesh = null;
        }
        if (tooltipMesh != null) {
            tooltipMesh.dispose();
            tooltipMesh = null;
        }
    }
}
