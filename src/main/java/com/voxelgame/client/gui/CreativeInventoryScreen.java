package com.voxelgame.client.gui;

import com.voxelgame.client.render.ItemTextureAtlas;
import com.voxelgame.client.render.ShaderProgram;
import com.voxelgame.client.render.Texture;
import com.voxelgame.world.entity.player.PlayerInventory;
import com.voxelgame.world.item.CreativeCatalog;
import com.voxelgame.world.item.Item;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;

public class CreativeInventoryScreen extends AbstractContainerScreen {

    public static final int LEFT_CLICK = Input.Buttons.LEFT;
    public static final int RIGHT_CLICK = Input.Buttons.RIGHT;

    public static final int COLS = 9;
    public static final int ROWS = 5;
    public static final int VISIBLE_CATALOG_SLOTS = COLS * ROWS;

    private static final float PANEL_W = 195.0f;
    private static final float PANEL_H = 136.0f;
    private static final float TAB_BAR_H = 16.0f;
    private static final float TAB_GAP = 2.0f;
    private static final float GRID_X = 9.0f;
    private static final float GRID_Y = 18.0f;
    private static final float HOTBAR_X = 9.0f;
    private static final float HOTBAR_Y = 112.0f;
    private static final float SCROLL_X = 175.0f;
    private static final float SCROLL_Y = 18.0f;
    private static final float SCROLL_W = 12.0f;
    private static final float SCROLL_H = 15.0f;
    private static final float SCROLL_TRACK_H = ROWS * 18.0f;
    private static final float TRASH_X = 175.0f;
    private static final float TRASH_Y = 112.0f;

    private static final float SLOT_FULL = 18.0f;

    private static final int GRID_VERTEX_CAPACITY = 24576;
    private static final int OVERLAY_VERTEX_CAPACITY = 8192;
    private static final int MAX_PASSES = 16;

    private static final CreativeCatalog.Tab[] TABS = CreativeCatalog.Tab.values();

    private GuiTextureAtlas sharedGuiAtlas;

    private CreativeCatalog.Tab activeTab = CreativeCatalog.Tab.ALL;
    private int scrollRow = 0;

    private final Item[] cachedHotbarItems = new Item[PlayerInventory.HOTBAR_SLOTS];
    private final int[] cachedHotbarCounts = new int[PlayerInventory.HOTBAR_SLOTS];
    private CreativeCatalog.Tab cachedTab = null;
    private int cachedScrollRow = -1;
    private int cachedScreenW = -1;
    private int cachedScreenH = -1;

    public CreativeInventoryScreen() {
        super(GRID_VERTEX_CAPACITY, OVERLAY_VERTEX_CAPACITY, MAX_PASSES);
        for (int i = 0; i < PlayerInventory.HOTBAR_SLOTS; i++) {
            cachedHotbarItems[i] = Item.NONE;
            cachedHotbarCounts[i] = 0;
        }
    }

    public void setGuiAtlas(GuiTextureAtlas guiAtlas) {
        this.sharedGuiAtlas = guiAtlas;
        markDirty();
    }

    public CreativeCatalog.Tab getActiveTab() {
        return activeTab;
    }

    public void setActiveTab(CreativeCatalog.Tab tab) {
        if (tab == null) {
            return;
        }
        if (this.activeTab != tab) {
            this.activeTab = tab;
            this.scrollRow = 0;
            markDirty();
        }
    }

    public int getScrollRow() {
        return scrollRow;
    }

    public int getMaxScrollRow() {
        int count = CreativeCatalog.getItemCount(activeTab);
        int totalRows = (count + COLS - 1) / COLS;
        return Math.max(0, totalRows - ROWS);
    }

    public void scroll(float deltaRows) {
        int step = deltaRows > 0f ? 1 : (deltaRows < 0f ? -1 : 0);
        if (step == 0) {
            return;
        }
        int next = Math.max(0, Math.min(getMaxScrollRow(), scrollRow + step));
        if (next != scrollRow) {
            scrollRow = next;
            markDirty();
        }
    }

    public int getTabAt(float mouseX, float mouseY, int screenW, int screenH) {
        float scale = panelScale(screenW, screenH);
        float panelX = getPanelX(screenW, scale);
        float panelY = getPanelY(screenH, scale);
        float tabW = ((PANEL_W - (TABS.length - 1) * TAB_GAP) / TABS.length) * scale;
        float tabH = TAB_BAR_H * scale;
        float tabY = panelY - (TAB_BAR_H + 2.0f) * scale;
        if (mouseY < tabY || mouseY > tabY + tabH) {
            return -1;
        }
        for (int i = 0; i < TABS.length; i++) {
            float tx = panelX + i * (tabW + TAB_GAP * scale);
            if (mouseX >= tx && mouseX <= tx + tabW) {
                return i;
            }
        }
        return -1;
    }

    public int getCatalogSlotAt(float mouseX, float mouseY, int screenW, int screenH) {
        float scale = panelScale(screenW, screenH);
        float panelX = getPanelX(screenW, scale);
        float panelY = getPanelY(screenH, scale);
        float slot = SLOT_FULL * scale;
        for (int r = 0; r < ROWS; r++) {
            float sy = panelY + (GRID_Y + r * SLOT_FULL) * scale;
            if (mouseY < sy || mouseY > sy + slot) {
                continue;
            }
            for (int c = 0; c < COLS; c++) {
                float sx = panelX + (GRID_X + c * SLOT_FULL) * scale;
                if (mouseX >= sx && mouseX <= sx + slot) {
                    return r * COLS + c;
                }
            }
        }
        return -1;
    }

    public int getHotbarSlotAt(float mouseX, float mouseY, int screenW, int screenH) {
        float scale = panelScale(screenW, screenH);
        float panelX = getPanelX(screenW, scale);
        float panelY = getPanelY(screenH, scale);
        float slot = SLOT_FULL * scale;
        float hy = panelY + HOTBAR_Y * scale;
        if (mouseY < hy || mouseY > hy + slot) {
            return -1;
        }
        for (int c = 0; c < PlayerInventory.HOTBAR_SLOTS; c++) {
            float hx = panelX + (HOTBAR_X + c * SLOT_FULL) * scale;
            if (mouseX >= hx && mouseX <= hx + slot) {
                return c;
            }
        }
        return -1;
    }

    public boolean isTrashSlotAt(float mouseX, float mouseY, int screenW, int screenH) {
        float scale = panelScale(screenW, screenH);
        float panelX = getPanelX(screenW, scale);
        float panelY = getPanelY(screenH, scale);
        float tx = panelX + TRASH_X * scale;
        float ty = panelY + TRASH_Y * scale;
        float size = SLOT_FULL * scale;
        return mouseX >= tx && mouseX <= tx + size && mouseY >= ty && mouseY <= ty + size;
    }

    private int getScrollButtonAt(float mouseX, float mouseY, int screenW, int screenH) {
        float scale = panelScale(screenW, screenH);
        float panelX = getPanelX(screenW, scale);
        float panelY = getPanelY(screenH, scale);
        float sx = panelX + SCROLL_X * scale;
        float sw = SCROLL_W * scale;
        if (mouseX < sx || mouseX > sx + sw) {
            return 0;
        }
        float top = panelY + SCROLL_Y * scale;
        float bottom = top + (SCROLL_TRACK_H - SCROLL_H) * scale;
        if (mouseY < top || mouseY > bottom + SCROLL_H * scale) {
            return 0;
        }
        return mouseY < (top + bottom) * 0.5f ? -1 : 1;
    }

    public boolean handleClick(PlayerInventory inv, float mouseX, float mouseY,
                               int screenW, int screenH, int button, boolean shiftHeld) {
        if (!open || inv == null) {
            return false;
        }

        int tabIdx = getTabAt(mouseX, mouseY, screenW, screenH);
        if (tabIdx >= 0 && tabIdx < TABS.length) {
            setActiveTab(TABS[tabIdx]);
            return true;
        }

        int scrollDir = getScrollButtonAt(mouseX, mouseY, screenW, screenH);
        if (scrollDir != 0) {
            scroll(scrollDir);
            return true;
        }

        if (isTrashSlotAt(mouseX, mouseY, screenW, screenH)) {
            if (shiftHeld) {
                for (int s = 0; s < PlayerInventory.HOTBAR_SLOTS; s++) {
                    inv.setSlot(s, Item.NONE, 0);
                }
            }
            clearCursor();
            markDirty();
            return true;
        }

        int catalogSlot = getCatalogSlotAt(mouseX, mouseY, screenW, screenH);
        if (catalogSlot >= 0) {
            int itemIndex = (scrollRow * COLS) + catalogSlot;
            Item catalogItem = CreativeCatalog.getItem(activeTab, itemIndex);
            if (catalogItem == null || catalogItem.isNone()) {
                // Click vùng trống trong danh mục khi đang cầm đồ sẽ xóa đồ đang cầm (chuẩn Creative)
                if (hasCursor()) {
                    clearCursor();
                    markDirty();
                    return true;
                }
                return false;
            }
            return handleCatalogSlotClick(inv, catalogItem, button, shiftHeld);
        }

        int hotbarSlot = getHotbarSlotAt(mouseX, mouseY, screenW, screenH);
        if (hotbarSlot >= 0) {
            return handleHotbarSlotClick(inv, hotbarSlot, button, shiftHeld);
        }

        return false;
    }

    private boolean handleCatalogSlotClick(PlayerInventory inv, Item catalogItem, int button, boolean shiftHeld) {
        int maxStack = Math.max(1, catalogItem.getMaxStackSize());
        if (shiftHeld) {
            // Đưa thẳng 1 full stack vào ô trống hoặc cộng dồn trên Hotbar (0..8)
            SlotTransactions.moveIntoRange(inv, catalogItem, maxStack, 0, PlayerInventory.HOTBAR_SLOTS - 1);
            markDirty();
            return true;
        }
        if (button == RIGHT_CLICK) {
            if (getCursorItem() == catalogItem && getCursorCount() > 0) {
                setCursorCount(Math.min(maxStack, getCursorCount() + 1));
            } else {
                setCursor(catalogItem, 1);
            }
            markDirty();
            return true;
        }
        if (button == LEFT_CLICK) {
            if (getCursorItem() == catalogItem && getCursorCount() >= maxStack) {
                // Nhấn lại đúng món đã đầy stack sẽ bỏ khỏi con trỏ
                clearCursor();
            } else {
                setCursor(catalogItem, maxStack);
            }
            markDirty();
            return true;
        }
        return false;
    }

    private boolean handleHotbarSlotClick(PlayerInventory inv, int slot, int button, boolean shiftHeld) {
        if (shiftHeld) {
            inv.setSlot(slot, Item.NONE, 0);
            markDirty();
            return true;
        }
        if (button == LEFT_CLICK) {
            return SlotTransactions.leftClick(this, inv, slot, false, true);
        }
        if (button == RIGHT_CLICK) {
            return SlotTransactions.rightClick(this, inv, slot, false);
        }
        return false;
    }

    public void render(ShaderProgram shader, PlayerInventory inv, Texture blockAtlas,
                       ItemTextureAtlas itemAtlas, int screenW, int screenH,
                       float mouseX, float mouseY) {
        render(shader, inv, blockAtlas, itemAtlas, null, null, screenW, screenH, mouseX, mouseY);
    }

    public void render(ShaderProgram shader, PlayerInventory inv, Texture blockAtlas,
                       ItemTextureAtlas itemAtlas, GuiTextureAtlas guiAtlas, int screenW, int screenH,
                       float mouseX, float mouseY) {
        render(shader, inv, blockAtlas, itemAtlas, guiAtlas, null, screenW, screenH, mouseX, mouseY);
    }

    public void render(ShaderProgram shader, PlayerInventory inv, Texture blockAtlas,
                       ItemTextureAtlas itemAtlas, Vt323FontRenderer font, int screenW, int screenH,
                       float mouseX, float mouseY) {
        render(shader, inv, blockAtlas, itemAtlas, sharedGuiAtlas, font, screenW, screenH, mouseX, mouseY);
    }

    public void render(ShaderProgram shader, PlayerInventory inv, Texture blockAtlas,
                       ItemTextureAtlas itemAtlas, GuiTextureAtlas guiAtlas, Vt323FontRenderer font,
                       int screenW, int screenH, float mouseX, float mouseY) {
        if (!open || shader == null || inv == null || Gdx.gl == null || screenW <= 0 || screenH <= 0) {
            return;
        }
        this.sharedGuiAtlas = guiAtlas;
        boolean useVt323 = font != null && font.isReady();
        if (needsGridRebuild(inv, screenW, screenH)) {
            rebuildGridMesh(inv, !useVt323, screenW, screenH);
            syncCache(inv, screenW, screenH);
        }
        rebuildOverlayMesh(inv, !useVt323, screenW, screenH, mouseX, mouseY);

        renderGridPasses(shader, blockAtlas, itemAtlas, resolveGuiAtlas());
        if (useVt323) {
            renderGridVt323Text(shader, font, inv, screenW, screenH);
        }
        if (overlayFloatLength > 0) {
            renderOverlayPasses(shader, blockAtlas, itemAtlas, resolveGuiAtlas());
        }
        if (useVt323) {
            renderOverlayVt323Text(shader, font, inv, screenW, screenH, mouseX, mouseY);
        }
    }

    private GuiTextureAtlas resolveGuiAtlas() {
        return sharedGuiAtlas;
    }

    private void renderGridVt323Text(ShaderProgram shader, Vt323FontRenderer font, PlayerInventory inv,
                                     int screenW, int screenH) {
        float scale = panelScale(screenW, screenH);
        float panelX = getPanelX(screenW, scale);
        float panelY = getPanelY(screenH, scale);
        float slotSize = SLOT_INNER * scale;
        float tabW = ((PANEL_W - (TABS.length - 1) * TAB_GAP) / TABS.length) * scale;
        float tabH = TAB_BAR_H * scale;
        float tabY = panelY - (TAB_BAR_H + 2.0f) * scale;

        float tabPxH = Math.max(13.0f, scale * 5.6f);
        for (int i = 0; i < TABS.length; i++) {
            String label = TABS[i].getLabel();
            float tx = panelX + i * (tabW + TAB_GAP * scale);
            float lw = font.measureWidth(label, tabPxH);
            font.drawTextWithShadow(shader, label, tx + (tabW - lw) * 0.5f,
                    tabY + (tabH - tabPxH) * 0.5f, tabPxH, 1.0f, 1.0f, 1.0f, 1.0f);
        }

        float btnPxH = Math.max(14.0f, scale * 6.0f);
        font.drawCenteredTextWithShadow(shader, "X", panelX + TRASH_X * scale + slotSize * 0.5f,
                panelY + TRASH_Y * scale + (slotSize - btnPxH) * 0.5f, btnPxH, 1.0f, 1.0f, 1.0f, 1.0f);

        float hy = panelY + HOTBAR_Y * scale + 1.0f * scale;
        float countPxH = Math.max(14.0f, scale * 6.2f);
        for (int s = 0; s < PlayerInventory.HOTBAR_SLOTS; s++) {
            int count = inv.getCount(s);
            if (count > 1 && !inv.getItem(s).isNone()) {
                drawSlotCountVt323(shader, font, count,
                        panelX + (HOTBAR_X + s * SLOT_FULL) * scale, hy, slotSize, countPxH);
            }
        }
    }

    private void renderOverlayVt323Text(ShaderProgram shader, Vt323FontRenderer font, PlayerInventory inv,
                                        int screenW, int screenH, float mouseX, float mouseY) {
        float scale = panelScale(screenW, screenH);
        float slotSize = SLOT_INNER * scale;
        boolean cursorHeld = hasCursor();
        if (cursorHeld && getCursorCount() > 1) {
            drawCursorCountVt323(shader, font, getCursorCount(), mouseX, mouseY, slotSize,
                    Math.max(14.0f, scale * 6.2f));
        }

        if (!cursorHeld) {
            int hoveredCatalog = getCatalogSlotAt(mouseX, mouseY, screenW, screenH);
            int hoveredHotbar = hoveredCatalog < 0 ? getHotbarSlotAt(mouseX, mouseY, screenW, screenH) : -1;
            boolean hoveredTrash = hoveredCatalog < 0 && hoveredHotbar < 0
                    && isTrashSlotAt(mouseX, mouseY, screenW, screenH);

            Item hoveredItem = Item.NONE;
            if (hoveredCatalog >= 0) {
                hoveredItem = CreativeCatalog.getItem(activeTab, scrollRow * COLS + hoveredCatalog);
            } else if (hoveredHotbar >= 0 && inv.getCount(hoveredHotbar) > 0) {
                hoveredItem = inv.getItem(hoveredHotbar);
            }

            CharSequence tooltipLabel = null;
            if (hoveredItem != null && !hoveredItem.isNone()) {
                tooltipLabel = hoveredItem.getDisplayName();
            } else if (hoveredTrash) {
                tooltipLabel = "Clear / Shift: Clear All";
            }

            if (tooltipLabel != null) {
                drawTooltipVt323(shader, font, tooltipLabel, mouseX, mouseY, screenW, screenH);
            }
        }
    }

    private boolean needsGridRebuild(PlayerInventory inv, int screenW, int screenH) {
        if (isDirty() || gridMesh == null || screenW != cachedScreenW || screenH != cachedScreenH
                || activeTab != cachedTab || scrollRow != cachedScrollRow) {
            return true;
        }
        for (int i = 0; i < PlayerInventory.HOTBAR_SLOTS; i++) {
            if (inv.getItem(i) != cachedHotbarItems[i] || inv.getCount(i) != cachedHotbarCounts[i]) {
                return true;
            }
        }
        return false;
    }

    private void syncCache(PlayerInventory inv, int screenW, int screenH) {
        cachedScreenW = screenW;
        cachedScreenH = screenH;
        cachedTab = activeTab;
        cachedScrollRow = scrollRow;
        for (int i = 0; i < PlayerInventory.HOTBAR_SLOTS; i++) {
            cachedHotbarItems[i] = inv.getItem(i);
            cachedHotbarCounts[i] = inv.getCount(i);
        }
        clearDirty();
    }

    private void rebuildGridMesh(PlayerInventory inv, boolean bakeLegacyText, int screenW, int screenH) {
        gridFloatLength = 0;
        gridPassCount = 0;

        GuiTextureAtlas gui = resolveGuiAtlas();
        boolean hasFrame = gui != null && gui.hasCreativeFrame();
        boolean hasScroller = gui != null && gui.hasScroller();

        float scale = panelScale(screenW, screenH);
        float panelX = getPanelX(screenW, scale);
        float panelY = getPanelY(screenH, scale);
        float panelW = PANEL_W * scale;
        float panelH = PANEL_H * scale;
        float slotFull = SLOT_FULL * scale;
        float iconSize = SLOT_INNER * scale;

        int pass = beginPass(gridPassStart, gridPassTexSource, gridPassTints, gridPassCount++,
                gridFloatLength, TEXTURE_NONE, 0.0f, 0.0f, 0.0f, 0.56f);
        gridFloatLength = appendRect(gridVertices, gridFloatLength, 0f, 0f, screenW, screenH);
        endPass(gridPassStart, gridPassCountVerts, pass, gridFloatLength);

        if (hasFrame) {
            float[] uv = GuiTextureAtlas.creativeFrameUv();
            pass = beginPass(gridPassStart, gridPassTexSource, gridPassTints, gridPassCount++,
                    gridFloatLength, TEXTURE_GUI_CREATIVE_FRAME, 1f, 1f, 1f, 1f);
            gridFloatLength = appendTexturedRect(gridVertices, gridFloatLength,
                    panelX, panelY, panelW, panelH, uv[0], uv[1], uv[2], uv[3]);
            endPass(gridPassStart, gridPassCountVerts, pass, gridFloatLength);
        } else {
            pass = beginPass(gridPassStart, gridPassTexSource, gridPassTints, gridPassCount++,
                    gridFloatLength, TEXTURE_NONE, 0.78f, 0.78f, 0.78f, 0.98f);
            gridFloatLength = appendRect(gridVertices, gridFloatLength, panelX, panelY, panelW, panelH);
            endPass(gridPassStart, gridPassCountVerts, pass, gridFloatLength);
        }

        float tabW = ((PANEL_W - (TABS.length - 1) * TAB_GAP) / TABS.length) * scale;
        float tabH = TAB_BAR_H * scale;
        float tabY = panelY - (TAB_BAR_H + 2.0f) * scale;

        pass = beginPass(gridPassStart, gridPassTexSource, gridPassTints, gridPassCount++,
                gridFloatLength, TEXTURE_NONE, 0.45f, 0.45f, 0.48f, 0.98f);
        for (int i = 0; i < TABS.length; i++) {
            if (TABS[i] != activeTab) {
                float tx = panelX + i * (tabW + TAB_GAP * scale);
                gridFloatLength = appendRect(gridVertices, gridFloatLength, tx, tabY, tabW, tabH);
            }
        }
        endPass(gridPassStart, gridPassCountVerts, pass, gridFloatLength);

        pass = beginPass(gridPassStart, gridPassTexSource, gridPassTints, gridPassCount++,
                gridFloatLength, TEXTURE_NONE, 0.24f, 0.46f, 0.78f, 1.0f);
        for (int i = 0; i < TABS.length; i++) {
            if (TABS[i] == activeTab) {
                float tx = panelX + i * (tabW + TAB_GAP * scale);
                gridFloatLength = appendRect(gridVertices, gridFloatLength, tx, tabY, tabW, tabH);
            }
        }
        endPass(gridPassStart, gridPassCountVerts, pass, gridFloatLength);

        if (hasScroller) {
            float[] uv = GuiTextureAtlas.scrollerUv();
            pass = beginPass(gridPassStart, gridPassTexSource, gridPassTints, gridPassCount++,
                    gridFloatLength, TEXTURE_GUI_SCROLLER, 1f, 1f, 1f, 1f);
            float thumbY = scrollThumbY(panelY, scale);
            gridFloatLength = appendTexturedRect(gridVertices, gridFloatLength,
                    panelX + SCROLL_X * scale, thumbY, SCROLL_W * scale, SCROLL_H * scale,
                    uv[0], uv[1], uv[2], uv[3]);
            endPass(gridPassStart, gridPassCountVerts, pass, gridFloatLength);
        }

        if (bakeLegacyText) {
            float tabTextScale = Math.max(1.0f, scale * 0.45f);
            pass = beginPass(gridPassStart, gridPassTexSource, gridPassTints, gridPassCount++,
                    gridFloatLength, TEXTURE_NONE, 1.0f, 1.0f, 1.0f, 1.0f);
            for (int i = 0; i < TABS.length; i++) {
                String label = TABS[i].getLabel();
                float tx = panelX + i * (tabW + TAB_GAP * scale);
                float lw = BitmapFont.measureWidth(label, tabTextScale);
                float lh = BitmapFont.measureHeight(tabTextScale);
                gridFloatLength = BitmapFont.appendTextVertices(gridVertices, gridFloatLength, label,
                        tx + (tabW - lw) * 0.5f, tabY + (tabH - lh) * 0.5f, tabTextScale, gridVertices.length);
            }
            float xW = BitmapFont.measureWidth("X", tabTextScale);
            float xH = BitmapFont.measureHeight(tabTextScale);
            gridFloatLength = BitmapFont.appendTextVertices(gridVertices, gridFloatLength, "X",
                    panelX + TRASH_X * scale + (slotFull - xW) * 0.5f,
                    panelY + TRASH_Y * scale + (slotFull - xH) * 0.5f,
                    tabTextScale, gridVertices.length);
            endPass(gridPassStart, gridPassCountVerts, pass, gridFloatLength);
        }

        Item[] catalog = CreativeCatalog.getItems(activeTab);
        int baseIdx = scrollRow * COLS;

        pass = beginPass(gridPassStart, gridPassTexSource, gridPassTints, gridPassCount++,
                gridFloatLength, TEXTURE_BLOCK_ATLAS, 1f, 1f, 1f, 1f);
        appendCatalogIcons(catalog, baseIdx, gridVertices, panelX, panelY, scale, iconSize, inv, true);
        endPass(gridPassStart, gridPassCountVerts, pass, gridFloatLength);

        pass = beginPass(gridPassStart, gridPassTexSource, gridPassTints, gridPassCount++,
                gridFloatLength, TEXTURE_ITEM_ATLAS, 1f, 1f, 1f, 1f);
        appendCatalogIcons(catalog, baseIdx, gridVertices, panelX, panelY, scale, iconSize, inv, false);
        endPass(gridPassStart, gridPassCountVerts, pass, gridFloatLength);

        if (bakeLegacyText) {
            float countScale = Math.max(1.2f, scale * 0.55f);
            pass = beginPass(gridPassStart, gridPassTexSource, gridPassTints, gridPassCount++,
                    gridFloatLength, TEXTURE_NONE, 0.05f, 0.05f, 0.05f, 0.95f);
            for (int s = 0; s < PlayerInventory.HOTBAR_SLOTS; s++) {
                int count = inv.getCount(s);
                if (count > 1 && !inv.getItem(s).isNone()) {
                    gridFloatLength = appendSlotCountText(gridVertices, gridFloatLength, count,
                            panelX + (HOTBAR_X + s * SLOT_FULL) * scale,
                            panelY + HOTBAR_Y * scale, iconSize, countScale, 1.5f, gridVertices.length);
                }
            }
            endPass(gridPassStart, gridPassCountVerts, pass, gridFloatLength);

            pass = beginPass(gridPassStart, gridPassTexSource, gridPassTints, gridPassCount++,
                    gridFloatLength, TEXTURE_NONE, 1.0f, 1.0f, 1.0f, 1.0f);
            for (int s = 0; s < PlayerInventory.HOTBAR_SLOTS; s++) {
                int count = inv.getCount(s);
                if (count > 1 && !inv.getItem(s).isNone()) {
                    gridFloatLength = appendSlotCountText(gridVertices, gridFloatLength, count,
                            panelX + (HOTBAR_X + s * SLOT_FULL) * scale,
                            panelY + HOTBAR_Y * scale, iconSize, countScale, 0f, gridVertices.length);
                }
            }
            endPass(gridPassStart, gridPassCountVerts, pass, gridFloatLength);
        }

        ensureGridMesh();
        gridMesh.setVertices(gridVertices, 0, gridFloatLength);
    }

    private void appendCatalogIcons(Item[] catalog, int baseIdx, float[] buffer,
                                    float panelX, float panelY, float scale, float iconSize,
                                    PlayerInventory inv, boolean blocks) {
        for (int i = 0; i < VISIBLE_CATALOG_SLOTS; i++) {
            int idx = baseIdx + i;
            if (idx >= catalog.length) {
                break;
            }
            Item item = catalog[idx];
            if (item != null && !item.isNone() && item.isBlock() == blocks) {
                float sx = panelX + (GRID_X + (i % COLS) * SLOT_FULL) * scale;
                float sy = panelY + (GRID_Y + (i / COLS) * SLOT_FULL) * scale;
                gridFloatLength = appendItemIcon(buffer, gridFloatLength, item, sx, sy, iconSize);
            }
        }
        for (int s = 0; s < PlayerInventory.HOTBAR_SLOTS; s++) {
            Item item = inv.getItem(s);
            if (item != null && !item.isNone() && inv.getCount(s) > 0 && item.isBlock() == blocks) {
                float hx = panelX + (HOTBAR_X + s * SLOT_FULL) * scale;
                float hy = panelY + HOTBAR_Y * scale;
                gridFloatLength = appendItemIcon(buffer, gridFloatLength, item, hx, hy, iconSize);
            }
        }
    }

    private float scrollThumbY(float panelY, float scale) {
        int maxScroll = getMaxScrollRow();
        float top = panelY + SCROLL_Y * scale;
        float travel = (SCROLL_TRACK_H - SCROLL_H) * scale;
        if (maxScroll <= 0) {
            return top;
        }
        return top + travel * ((float) scrollRow / maxScroll);
    }

    private void rebuildOverlayMesh(PlayerInventory inv, boolean bakeLegacyText, int screenW, int screenH,
                                    float mouseX, float mouseY) {
        overlayFloatLength = 0;
        overlayPassCount = 0;

        float scale = panelScale(screenW, screenH);
        float panelX = getPanelX(screenW, scale);
        float panelY = getPanelY(screenH, scale);
        float slotSize = SLOT_INNER * scale;

        int hoveredCatalog = getCatalogSlotAt(mouseX, mouseY, screenW, screenH);
        int hoveredHotbar = hoveredCatalog < 0 ? getHotbarSlotAt(mouseX, mouseY, screenW, screenH) : -1;
        boolean hoveredTrash = hoveredCatalog < 0 && hoveredHotbar < 0
                && isTrashSlotAt(mouseX, mouseY, screenW, screenH);

        boolean cursorHeld = hasCursor();
        Item hoveredItem = Item.NONE;
        if (hoveredCatalog >= 0) {
            hoveredItem = CreativeCatalog.getItem(activeTab, scrollRow * COLS + hoveredCatalog);
        } else if (hoveredHotbar >= 0 && inv.getCount(hoveredHotbar) > 0) {
            hoveredItem = inv.getItem(hoveredHotbar);
        }

        CharSequence tooltipLabel = null;
        if (!cursorHeld) {
            if (hoveredItem != null && !hoveredItem.isNone()) {
                tooltipLabel = hoveredItem.getDisplayName();
            } else if (hoveredTrash) {
                tooltipLabel = "CLEAR / SHIFT: CLEAR ALL";
            }
        }

        if (hoveredCatalog < 0 && hoveredHotbar < 0 && !hoveredTrash && !cursorHeld) {
            return;
        }

        // Ô sáng hover
        if (hoveredCatalog >= 0 || hoveredHotbar >= 0 || hoveredTrash) {
            float hx;
            float hy;
            if (hoveredCatalog >= 0) {
                hx = panelX + (GRID_X + (hoveredCatalog % COLS) * SLOT_FULL) * scale;
                hy = panelY + (GRID_Y + (hoveredCatalog / COLS) * SLOT_FULL) * scale;
            } else if (hoveredHotbar >= 0) {
                hx = panelX + (HOTBAR_X + hoveredHotbar * SLOT_FULL) * scale;
                hy = panelY + HOTBAR_Y * scale;
            } else {
                hx = panelX + TRASH_X * scale;
                hy = panelY + TRASH_Y * scale;
            }
            int pass = beginPass(overlayPassStart, overlayPassTexSource, overlayPassTints, overlayPassCount++,
                    overlayFloatLength, TEXTURE_NONE, 1.0f, 1.0f, 1.0f, 0.38f);
            overlayFloatLength = appendRect(overlayVertices, overlayFloatLength, hx, hy, slotSize, slotSize);
            endPass(overlayPassStart, overlayPassCountVerts, pass, overlayFloatLength);
        }

        // Vật phẩm đang bám theo con trỏ chuột
        if (cursorHeld) {
            overlayFloatLength = appendCursorItemOverlay(overlayVertices, overlayFloatLength,
                    getCursorItem(), getCursorCount(), mouseX, mouseY, slotSize, scale, bakeLegacyText);
        }

        // Tooltip tên vật phẩm khi rê chuột (chỉ khi fallback 5×7)
        if (bakeLegacyText && tooltipLabel != null) {
            overlayFloatLength = appendLegacyTooltip(overlayVertices, overlayFloatLength, tooltipLabel,
                    mouseX, mouseY, screenW, screenH);
        }

        if (overlayFloatLength > 0) {
            ensureOverlayMesh();
            overlayMesh.setVertices(overlayVertices, 0, overlayFloatLength);
        }
    }

    @Override
    protected float panelWidth() {
        return PANEL_W;
    }

    @Override
    protected float panelHeight() {
        return PANEL_H;
    }

    @Override
    protected float panelScale(int screenW, int screenH) {
        if (screenW <= 0 || screenH <= 0) {
            return 2.0f;
        }
        int scaleW = screenW / 240;
        int scaleH = screenH / 200;
        return Math.max(1, Math.min(4, Math.min(scaleW, scaleH)));
    }
}
