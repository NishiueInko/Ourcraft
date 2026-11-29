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

/**
 * Lớp cha trừu tượng của mọi màn hình container (lưới ô chứa vật phẩm) như túi đồ
 * Survival, Kho Creative, và các màn hình tương lai (rương, lò nung, bàn chế tạo...).
 *
 * <p>Lớp này gom toàn bộ phần "phần cứng" dùng chung mà trước đây mỗi màn hình phải
 * sao chép lại: cấu hình đỉnh OpenGL, bộ đệm Mesh tĩnh/động, cơ chế ghi đỉnh theo
 * từng lượt vẽ (pass) để giảm chuyển texture, vẽ biểu tượng khối/vật phẩm, vẽ số
 * lượng stack, vẽ tooltip và quản lý vật phẩm đang bám theo con trỏ chuột.</p>
 *
 * <p>THỂ HIỆN CÁC TÍNH CHẤT OOP:</p>
 * <ul>
 *     <li><b>Trừu tượng:</b> {@link #rebuildGridMesh}, {@link #panelWidth()},
 *     {@link #panelHeight()} và {@link #panelScale(int, int)} định nghĩa hợp đồng bố
 *     cục; lớp con chỉ cung cấp hình học đặc thù.</li>
 *     <li><b>Kế thừa:</b> mọi màn hình container dùng chung một đường vẽ và một đường
 *     xử lý con trỏ duy nhất.</li>
 *     <li><b>Đa hình:</b> {@link #renderGridPasses} gọi {@link #rebuildGridMesh} của
 *     lớp con mà không cần biết đó là túi đồ 36 ô hay lưới 5 tab.</li>
 *     <li><b>Đóng gói:</b> mảng đỉnh, Mesh và trạng thái pass đều {@code protected},
 *     chỉ lớp con và {@link SlotTransactions} cùng package được chạm vào.</li>
 * </ul>
 *
 * <p>Zero-GC: mọi mảng đỉnh được cấp phát một lần trong constructor; trong Game Loop
 * chỉ có thao tác ghi số vào mảng có sẵn và upload lại Mesh khi dữ liệu đổi.</p>
 */
public abstract class AbstractContainerScreen extends Screen {

    /** Số float của một đỉnh: vị trí 3 + texcoord 2 + hệ số sáng 1. */
    public static final int FLOATS_PER_VERTEX = 6;

    /** Số float của một hình chữ nhật (6 đỉnh × 6 float) do {@link BitmapFont#writeQuad} ghi. */
    protected static final int QUAD_FLOATS = 36;

    /** Cấu hình đỉnh đồng nhất với {@link HudRenderer} và mọi màn hình container. */
    protected static final VertexAttributes VERTEX_ATTRIBUTES = new VertexAttributes(
            new VertexAttribute(Usage.Position, 3, "aPos"),
            new VertexAttribute(Usage.TextureCoordinates, 2, "aTexCoord"),
            new VertexAttribute(Usage.Generic, 1, "aShade")
    );

    /** Định danh nguồn texture cho từng lượt vẽ trong Mesh. */
    protected static final byte TEXTURE_NONE = 0;
    protected static final byte TEXTURE_BLOCK_ATLAS = 1;
    protected static final byte TEXTURE_ITEM_ATLAS = 2;
    protected static final byte TEXTURE_GUI_INVENTORY = 3;
    protected static final byte TEXTURE_GUI_CREATIVE_FRAME = 4;
    protected static final byte TEXTURE_GUI_SLOT_GLYPHS = 5;
    protected static final byte TEXTURE_GUI_SCROLLER = 6;
    protected static final byte TEXTURE_GUI_PLAYER_SKIN = 7;

    /** Khoảng cách tâm hai ô kề nhau và kích thước phần trong của một ô (đơn vị pixel gốc). */
    protected static final float SLOT_PITCH = 18.0f;
    protected static final float SLOT_INNER = 16.0f;

    /** Chuỗi số lượng 0..64 tạo sẵn để không cấp phát {@link String} trong Game Loop. */
    protected static final String[] NUMBER_LABELS = new String[65];

    static {
        for (int i = 0; i < NUMBER_LABELS.length; i++) {
            NUMBER_LABELS[i] = Integer.toString(i);
        }
    }

    /** Dung lượng đỉnh cấu hình cho từng lớp con (khác nhau giữa túi đồ và Kho Creative). */
    private final int gridCapacity;
    private final int overlayCapacity;

    /** Bộ đệm Mesh tĩnh cho khung container (chỉ dựng lại khi dữ liệu hoặc cửa sổ đổi). */
    protected Mesh gridMesh;
    protected final float[] gridVertices;
    protected int gridFloatLength = 0;
    protected int gridPassCount = 0;
    protected final int[] gridPassStart;
    protected final int[] gridPassCountVerts;
    protected final byte[] gridPassTexSource;
    protected final float[] gridPassTints;

    /** Bộ đệm Mesh động cho ô đang hover, vật phẩm trên con trỏ và tooltip. */
    protected Mesh overlayMesh;
    protected final float[] overlayVertices;
    protected int overlayFloatLength = 0;
    protected int overlayPassCount = 0;
    protected final int[] overlayPassStart;
    protected final int[] overlayPassCountVerts;
    protected final byte[] overlayPassTexSource;
    protected final float[] overlayPassTints;

    /** Vật phẩm và số lượng hiện đang bám theo con trỏ chuột. */
    protected Item cursorItem = Item.NONE;
    protected int cursorCount = 0;

    /** Cờ báo cần dựng lại lưới tĩnh ở khung hình kế tiếp. */
    protected boolean dirty = true;

    /** Bộ đệm UV dùng lại khi vẽ vật phẩm độc lập (zero-GC). */
    protected final float[] itemUvBuffer = new float[4];

    /** Mesh riêng cho hình chữ nhật tooltip, tránh ghi đè bộ đệm lớp phủ đang hiển thị. */
    private Mesh tooltipMesh;
    private final float[] tooltipQuad = new float[QUAD_FLOATS];

    /**
     * Khởi tạo bộ đệm dùng chung.
     *
     * @param gridCapacity    số đỉnh tối đa cho lưới tĩnh
     * @param overlayCapacity số đỉnh tối đa cho lớp phủ động
     * @param maxPasses       số lượt vẽ tối đa của mỗi Mesh
     */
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

    // ------------------------------------------------------------------
    // Hợp đồng bố cục mà lớp con phải cung cấp
    // ------------------------------------------------------------------

    /** Chiều rộng khung container theo pixel gốc (trước khi nhân hệ số phóng). */
    protected abstract float panelWidth();

    /** Chiều cao khung container theo pixel gốc (trước khi nhân hệ số phóng). */
    protected abstract float panelHeight();

    /** Hệ số phóng nguyên pixel-perfect (1..4) theo kích thước cửa sổ của lớp con. */
    protected abstract float panelScale(int screenW, int screenH);

    // ------------------------------------------------------------------
    // Trạng thái con trỏ dùng chung
    // ------------------------------------------------------------------

    /** Trả về loại vật phẩm đang bám theo con trỏ chuột. */
    public Item getCursorItem() {
        return cursorItem;
    }

    /** Trả về số lượng vật phẩm đang bám theo con trỏ chuột. */
    public int getCursorCount() {
        return cursorCount;
    }

    /** Kiểm tra con trỏ có đang giữ vật phẩm hợp lệ hay không. */
    protected boolean hasCursor() {
        return cursorItem != null && !cursorItem.isNone() && cursorCount > 0;
    }

    /**
     * Gán vật phẩm và số lượng lên con trỏ; tự xoá khi số lượng không dương.
     *
     * @param item  vật phẩm mới trên con trỏ
     * @param count số lượng tương ứng
     */
    protected void setCursor(Item item, int count) {
        if (item == null || item.isNone() || count <= 0) {
            cursorItem = Item.NONE;
            cursorCount = 0;
            return;
        }
        cursorItem = item;
        cursorCount = count;
    }

    /**
     * Cập nhật riêng số lượng trên con trỏ; về 0 thì xoá vật phẩm đang cầm.
     *
     * @param count số lượng mới
     */
    protected void setCursorCount(int count) {
        if (count <= 0) {
            cursorItem = Item.NONE;
            cursorCount = 0;
            return;
        }
        cursorCount = count;
    }

    /** Xoá vật phẩm đang bám theo con trỏ (dùng khi đóng màn hình). */
    protected void clearCursor() {
        cursorItem = Item.NONE;
        cursorCount = 0;
    }

    /** Đánh dấu lưới tĩnh cần dựng lại ở khung hình kế tiếp. */
    protected void markDirty() {
        dirty = true;
    }

    /** Kiểm tra cờ cần dựng lại lưới tĩnh. */
    protected boolean isDirty() {
        return dirty;
    }

    /** Xoá cờ cần dựng lại sau khi đã dựng xong. */
    protected void clearDirty() {
        dirty = false;
    }

    /** Kiểm tra một ô có trống hay không (chấp nhận cả tham chiếu {@code null}). */
    protected static boolean isEmpty(Item item, int count) {
        return item == null || item.isNone() || count <= 0;
    }

    // ------------------------------------------------------------------
    // Vòng đời màn hình
    // ------------------------------------------------------------------

    /** Mọi màn hình container đều không tạm dừng mô phỏng thế giới (chuẩn Minecraft). */
    @Override
    public boolean pausesWorld() {
        return false;
    }

    /** Đánh dấu dựng lại lưới ngay khi màn hình vừa mở. */
    @Override
    protected void onOpen() {
        dirty = true;
    }

    /** Xoá vật phẩm tạm trên con trỏ khi đóng màn hình. */
    @Override
    protected void onClose() {
        clearCursor();
        dirty = true;
    }

    // ------------------------------------------------------------------
    // Bố cục chung
    // ------------------------------------------------------------------

    /** Toạ độ X của góc trên-trái khung container sau khi căn giữa màn hình. */
    protected float getPanelX(int screenW, float scale) {
        return Math.round((screenW - panelWidth() * scale) * 0.5f);
    }

    /** Toạ độ Y của góc trên-trái khung container sau khi căn giữa màn hình. */
    protected float getPanelY(int screenH, float scale) {
        return Math.round((screenH - panelHeight() * scale) * 0.5f);
    }

    /** Kích thước cạnh của một ô sau khi nhân hệ số phóng. */
    protected float slotSize(float scale) {
        return SLOT_INNER * scale;
    }

    // ------------------------------------------------------------------
    // Ghi đỉnh theo lượt vẽ (pass)
    // ------------------------------------------------------------------

    /**
     * Mở một lượt vẽ mới: ghi vị trí bắt đầu, nguồn texture và màu phủ.
     *
     * @param starts        mảng vị trí bắt đầu của các lượt
     * @param sources       mảng nguồn texture của các lượt
     * @param tints         mảng màu phủ RGBA của các lượt
     * @param index         chỉ số lượt hiện tại
     * @param currentFloatLen độ dài bộ đệm đỉnh hiện tại (float)
     * @param texSource     nguồn texture của lượt
     * @param r             thành phần đỏ của màu phủ
     * @param g             thành phần xanh lá của màu phủ
     * @param b             thành phần xanh dương của màu phủ
     * @param a             độ đục của màu phủ
     * @return chỉ số lượt vừa mở
     */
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

    /**
     * Đóng một lượt vẽ và tính số đỉnh đã ghi.
     *
     * @param starts       mảng vị trí bắt đầu của các lượt
     * @param counts       mảng số đỉnh của các lượt
     * @param index        chỉ số lượt cần đóng
     * @param newFloatLen  độ dài bộ đệm đỉnh sau khi ghi xong (float)
     */
    protected void endPass(int[] starts, int[] counts, int index, int newFloatLen) {
        counts[index] = (newFloatLen / FLOATS_PER_VERTEX) - starts[index];
    }

    // ------------------------------------------------------------------
    // Ghi hình chữ nhật và biểu tượng vật phẩm
    // ------------------------------------------------------------------

    /** Ghi một hình chữ nhật đặc (dùng toàn bộ dải UV) vào bộ đệm đỉnh. */
    protected int appendRect(float[] buffer, int offset, float x, float y, float w, float h) {
        return appendTexturedRect(buffer, offset, x, y, w, h, 0f, 0f, 1f, 1f);
    }

    /**
     * Ghi một hình chữ nhật có toạ độ UV xác định vào bộ đệm đỉnh.
     *
     * @return vị trí ghi kế tiếp (không đổi nếu bộ đệm đã đầy)
     */
    protected int appendTexturedRect(float[] buffer, int offset, float x, float y, float w, float h,
                                     float u0, float v0, float u1, float v1) {
        if (offset + QUAD_FLOATS > buffer.length) {
            return offset;
        }
        BitmapFont.writeQuad(buffer, offset, x, y + h, 0f, x + w, y + h, 0f,
                x + w, y, 0f, x, y, 0f, u0, v0, u1, v1);
        return offset + QUAD_FLOATS;
    }

    /** Ghi biểu tượng khối hoặc vật phẩm độc lập vào bộ đệm, canh giữa trong ô. */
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

    /** Tính toạ độ UV của vật phẩm độc lập trên ItemTextureAtlas trực tiếp vào bộ đệm tái sử dụng. */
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

    /** Ghi chuỗi số lượng ở góc phải-dưới ô bằng mảng chuỗi tạo sẵn. */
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

    /**
     * Ghi biểu tượng vật phẩm đang bám theo con trỏ cùng số lượng của nó vào lớp phủ động.
     * Dùng chung cho mọi màn hình container để thứ tự lượt vẽ và vị trí luôn khớp nhau.
     *
     * @param buffer          bộ đệm đỉnh lớp phủ
     * @param offset          vị trí ghi hiện tại
     * @param cursor          vật phẩm trên con trỏ
     * @param count           số lượng trên con trỏ
     * @param mouseX          toạ độ chuột X
     * @param mouseY          toạ độ chuột Y
     * @param slotSize        kích thước ô sau khi phóng
     * @param scale           hệ số phóng của panel
     * @param bakeLegacyText  {@code true} để vẽ số lượng bằng font 5×7 dự phòng
     * @return vị trí ghi kế tiếp
     */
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

    /** Vẽ số lượng stack ở góc phải-dưới một ô bằng font VT323 (dùng chung cho mọi lưới ô). */
    protected void drawSlotCountVt323(ShaderProgram shader, Vt323FontRenderer font, int count,
                                      float slotX, float slotY, float slotSize, float countPxH) {
        int clamped = Math.max(0, Math.min(NUMBER_LABELS.length - 1, count));
        String countStr = NUMBER_LABELS[clamped];
        float textW = font.measureWidth(countStr, countPxH);
        font.drawTextWithShadow(shader, countStr,
                slotX + slotSize - textW - 1.5f, slotY + slotSize - countPxH - 1.0f,
                countPxH, 1.0f, 1.0f, 1.0f, 1.0f);
    }

    /** Vẽ số lượng stack trên vật phẩm đang bám theo con trỏ bằng font VT323. */
    protected void drawCursorCountVt323(ShaderProgram shader, Vt323FontRenderer font, int count,
                                        float mouseX, float mouseY, float slotSize, float countPxH) {
        float boxX = mouseX - slotSize * 0.5f;
        float boxY = mouseY - slotSize * 0.5f;
        drawSlotCountVt323(shader, font, count, boxX, boxY, slotSize, countPxH);
    }

    /** Vẽ ngay một hình chữ nhật đặc bằng Mesh riêng (dùng cho khung tooltip VT323). */
    protected void drawSolidQuad(ShaderProgram shader, float x, float y, float w, float h,
                                 float r, float g, float b, float a) {        ensureTooltipMesh();
        BitmapFont.writeQuad(tooltipQuad, 0, x, y + h, 0f, x + w, y + h, 0f,
                x + w, y, 0f, x, y, 0f, 0f, 0f, 1f, 1f);
        tooltipMesh.setVertices(tooltipQuad, 0, QUAD_FLOATS);
        shader.setUniform1i("uUseTexture", 0);
        shader.setUniformVec4("uTintColor", r, g, b, a);
        tooltipMesh.render(shader.getGdxShader(), GL20.GL_TRIANGLES, 0, 6);
    }

    // ------------------------------------------------------------------
    // Cấp phát Mesh lười (tương thích kiểm thử CPU không có OpenGL)
    // ------------------------------------------------------------------

    /** Cấp phát Mesh lưới tĩnh nếu chưa có. */
    protected void ensureGridMesh() {
        if (gridMesh == null) {
            gridMesh = new Mesh(Mesh.VertexDataType.VertexBufferObjectWithVAO, false,
                    gridCapacity, 0, VERTEX_ATTRIBUTES);
        }
    }

    /** Cấp phát Mesh lớp phủ động nếu chưa có. */
    protected void ensureOverlayMesh() {
        if (overlayMesh == null) {
            overlayMesh = new Mesh(Mesh.VertexDataType.VertexBufferObjectWithVAO, false,
                    overlayCapacity, 0, VERTEX_ATTRIBUTES);
        }
    }

    /** Cấp phát Mesh một hình chữ nhật cho tooltip nếu chưa có. */
    private void ensureTooltipMesh() {
        if (tooltipMesh == null) {
            tooltipMesh = new Mesh(Mesh.VertexDataType.VertexBufferObjectWithVAO, false,
                    6, 0, VERTEX_ATTRIBUTES);
        }
    }

    // ------------------------------------------------------------------
    // Kết xuất theo lượt vẽ
    // ------------------------------------------------------------------

    /** Vẽ toàn bộ lưới tĩnh đã dựng (kèm atlas GUI nếu lớp con dùng). */
    protected void renderGridPasses(ShaderProgram shader, Texture blockAtlas,
                                    ItemTextureAtlas itemAtlas, GuiTextureAtlas guiAtlas) {
        renderPasses(shader, gridMesh, gridPassCount, gridPassStart, gridPassCountVerts,
                gridPassTexSource, gridPassTints, blockAtlas, itemAtlas, guiAtlas);
    }

    /** Vẽ toàn bộ lớp phủ động đã dựng (kèm atlas GUI nếu lớp con dùng). */
    protected void renderOverlayPasses(ShaderProgram shader, Texture blockAtlas,
                                       ItemTextureAtlas itemAtlas, GuiTextureAtlas guiAtlas) {
        renderPasses(shader, overlayMesh, overlayPassCount, overlayPassStart, overlayPassCountVerts,
                overlayPassTexSource, overlayPassTints, blockAtlas, itemAtlas, guiAtlas);
    }

    /**
     * Thực thi kết xuất tuần tự từng dải đỉnh và chỉ đổi atlas khi nguồn texture thay đổi.
     *
     * @param guiAtlas atlas GUI (có thể {@code null} nếu màn hình không dùng ảnh nền)
     */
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

    /**
     * Ghi khung tooltip 4 lượt vẽ (viền, nền, bóng chữ, chữ) vào lớp phủ động bằng font
     * 5×7 dự phòng. Vị trí được kẹp trong màn hình giống hệt bản gốc.
     *
     * @param buffer   bộ đệm đỉnh của lớp phủ
     * @param offset   vị trí ghi hiện tại
     * @param label    nội dung tooltip
     * @param mouseX   toạ độ chuột X
     * @param mouseY   toạ độ chuột Y
     * @param screenW  chiều rộng cửa sổ
     * @param screenH  chiều cao cửa sổ
     * @return vị trí ghi kế tiếp
     */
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

    /**
     * Vẽ tooltip bằng font TrueType VT323 (2 lớp khung + chữ có bóng).
     *
     * @param shader  chương trình shader UI đang hoạt động
     * @param font    bộ vẽ font VT323 đã sẵn sàng
     * @param label   nội dung tooltip
     * @param mouseX  toạ độ chuột X
     * @param mouseY  toạ độ chuột Y
     * @param screenW chiều rộng cửa sổ
     * @param screenH chiều cao cửa sổ
     */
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

    /** Giải phóng mọi tài nguyên GPU đang giữ và đóng màn hình. */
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
