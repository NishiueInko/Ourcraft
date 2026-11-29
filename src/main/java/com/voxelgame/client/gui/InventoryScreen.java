package com.voxelgame.client.gui;

import com.voxelgame.client.render.ItemTextureAtlas;
import com.voxelgame.client.render.ShaderProgram;
import com.voxelgame.client.render.Texture;
import com.voxelgame.world.entity.ItemEntity;
import com.voxelgame.world.entity.player.Player;
import com.voxelgame.world.entity.player.PlayerInventory;
import com.voxelgame.world.item.Item;
import com.voxelgame.world.level.World;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.math.Vector3;

public class InventoryScreen extends AbstractContainerScreen {

    public static final int LEFT_CLICK = Input.Buttons.LEFT;

    public static final int RIGHT_CLICK = Input.Buttons.RIGHT;

    private static final int COLS = 9;

    private static final float INV_PANEL_W = GuiTextureAtlas.INVENTORY_PANEL_WIDTH;
    private static final float INV_PANEL_H = GuiTextureAtlas.INVENTORY_PANEL_HEIGHT;
    private static final float INV_BACKPACK_X = 8.0f;
    private static final float INV_BACKPACK_Y = 84.0f;
    private static final float INV_HOTBAR_X = 8.0f;
    private static final float INV_HOTBAR_Y = 142.0f;

    private static final float PREVIEW_SCALE = 1.9f;

    private static final int GRID_VERTEX_CAPACITY = 16384;
    private static final int OVERLAY_VERTEX_CAPACITY = 8192;
    private static final int MAX_PASSES = 10;

    private GuiTextureAtlas sharedGuiAtlas;
    private GuiTextureAtlas ownedGuiAtlas;
    private boolean ownedGuiAtlasFailed = false;

    private final Item[] cachedItems = new Item[PlayerInventory.TOTAL_SLOTS];
    private final int[] cachedCounts = new int[PlayerInventory.TOTAL_SLOTS];
    private int cachedScreenW = -1;
    private int cachedScreenH = -1;
    private boolean cachedHasGuiTexture = false;

    private final Vector3 dropOriginBuffer = new Vector3();
    private final Vector3 dropDirectionBuffer = new Vector3();
    private final Vector3 dropVelocityBuffer = new Vector3();

    public InventoryScreen() {
        super(GRID_VERTEX_CAPACITY, OVERLAY_VERTEX_CAPACITY, MAX_PASSES);
        for (int i = 0; i < PlayerInventory.TOTAL_SLOTS; i++) {
            cachedItems[i] = Item.NONE;
            cachedCounts[i] = 0;
        }
    }

    public void setGuiAtlas(GuiTextureAtlas guiAtlas) {
        this.sharedGuiAtlas = guiAtlas;
        markDirty();
    }

    public void toggle(PlayerInventory inventory) {
        if (!open) {
            open();
            return;
        }
        if (inventory != null && hasCursor()) {
            inventory.addItemUpTo(getCursorItem(), getCursorCount());
        }
        close();
    }

    public void toggle(Player player, World world) {
        if (open) {
            close(player, world);
        } else {
            open();
        }
    }

    public void close(Player player, World world) {
        if (hasCursor()) {
            Item cursor = getCursorItem();
            int remaining = getCursorCount();
            if (player != null && player.getInventory() != null) {
                int added = player.getInventory().addItemUpTo(cursor, remaining);
                remaining -= added;
            }
            if (remaining > 0 && world != null && player != null) {
                if (!player.copyAim(dropOriginBuffer, dropDirectionBuffer)) {
                    player.copyPosition(dropOriginBuffer);
                    dropOriginBuffer.y += 1.5f;
                    dropDirectionBuffer.set(0f, 0f, -1f);
                }
                float spawnX = dropOriginBuffer.x + dropDirectionBuffer.x * 0.45f;
                float spawnY = dropOriginBuffer.y - 0.25f + dropDirectionBuffer.y * 0.25f;
                float spawnZ = dropOriginBuffer.z + dropDirectionBuffer.z * 0.45f;
                dropVelocityBuffer.set(
                        dropDirectionBuffer.x * 4.5f,
                        dropDirectionBuffer.y * 4.5f + 1.6f,
                        dropDirectionBuffer.z * 4.5f
                );
                world.spawnDroppedItem(new ItemEntity(spawnX, spawnY, spawnZ,
                        dropVelocityBuffer, cursor, remaining, 1.0f));
            }
        }
        close();
    }

    public int getSlotAt(float mouseX, float mouseY, int screenW, int screenH) {
        float scale = panelScale(screenW, screenH);
        float panelX = getPanelX(screenW, scale);
        float panelY = getPanelY(screenH, scale);
        float slotSize = slotSize(scale);

        for (int slot = 0; slot < PlayerInventory.TOTAL_SLOTS; slot++) {
            float sx = getSlotX(panelX, scale, slot);
            float sy = getSlotY(panelY, scale, slot);
            if (mouseX >= sx && mouseX <= sx + slotSize && mouseY >= sy && mouseY <= sy + slotSize) {
                return slot;
            }
        }
        return -1;
    }

    public boolean handleClick(PlayerInventory inv, float mouseX, float mouseY,
                               int screenW, int screenH, int button, boolean shiftDown) {
        if (!open || inv == null) {
            return false;
        }
        int slot = getSlotAt(mouseX, mouseY, screenW, screenH);
        if (slot >= 0) {
            handleSlotInteraction(inv, slot, button, shiftDown);
            return true;
        }
        float scale = panelScale(screenW, screenH);
        float panelW = INV_PANEL_W * scale;
        float panelH = INV_PANEL_H * scale;
        float panelX = getPanelX(screenW, scale);
        float panelY = getPanelY(screenH, scale);
        return mouseX >= panelX && mouseX <= panelX + panelW
                && mouseY >= panelY && mouseY <= panelY + panelH;
    }

    public boolean handleSlotInteraction(PlayerInventory inv, int slot, int button, boolean shiftDown) {
        if (inv == null || slot < 0 || slot >= PlayerInventory.TOTAL_SLOTS) {
            return false;
        }

        Item slotItem = inv.getItem(slot);
        int slotCount = inv.getCount(slot);

        // Shift + Chuột trái: chuyển nhanh giữa Balo và Hotbar
        if (shiftDown && button == LEFT_CLICK) {
            if (isEmpty(slotItem, slotCount)) {
                return false;
            }
            int rangeStart = (slot >= PlayerInventory.HOTBAR_SLOTS) ? 0 : PlayerInventory.HOTBAR_SLOTS;
            int rangeEnd = (slot >= PlayerInventory.HOTBAR_SLOTS)
                    ? PlayerInventory.HOTBAR_SLOTS - 1
                    : PlayerInventory.TOTAL_SLOTS - 1;
            int remaining = SlotTransactions.moveIntoRange(inv, slotItem, slotCount, rangeStart, rangeEnd);
            if (remaining != slotCount) {
                inv.setSlot(slot, remaining > 0 ? slotItem : Item.NONE, remaining);
                markDirty();
                return true;
            }
            return false;
        }

        if (button == LEFT_CLICK) {
            return SlotTransactions.leftClick(this, inv, slot, true, false);
        }
        if (button == RIGHT_CLICK) {
            return SlotTransactions.rightClick(this, inv, slot, true);
        }
        return false;
    }

    private GuiTextureAtlas resolveGuiAtlas(GuiTextureAtlas explicitAtlas) {
        if (explicitAtlas != null) {
            return explicitAtlas;
        }
        if (sharedGuiAtlas != null) {
            return sharedGuiAtlas;
        }
        if (ownedGuiAtlas == null && !ownedGuiAtlasFailed && Gdx.gl != null) {
            try {
                ownedGuiAtlas = new GuiTextureAtlas();
            } catch (RuntimeException | Error e) {
                ownedGuiAtlasFailed = true;
            }
        }
        return ownedGuiAtlas;
    }

    public void render(ShaderProgram shader, PlayerInventory inv, Texture blockAtlas,
                       ItemTextureAtlas itemAtlas, int screenW, int screenH,
                       float mouseX, float mouseY) {
        render(shader, inv, blockAtlas, itemAtlas, null, screenW, screenH, mouseX, mouseY);
    }

    public void render(ShaderProgram shader, PlayerInventory inv, Texture blockAtlas,
                       ItemTextureAtlas itemAtlas, GuiTextureAtlas guiAtlas,
                       int screenW, int screenH, float mouseX, float mouseY) {
        render(shader, inv, blockAtlas, itemAtlas, guiAtlas, null, screenW, screenH, mouseX, mouseY);
    }

    public void render(ShaderProgram shader, PlayerInventory inv, Texture blockAtlas,
                       ItemTextureAtlas itemAtlas, GuiTextureAtlas guiAtlas, Vt323FontRenderer font,
                       int screenW, int screenH, float mouseX, float mouseY) {
        if (!open || shader == null || inv == null || screenW <= 0 || screenH <= 0 || Gdx.gl == null) {
            return;
        }

        GuiTextureAtlas activeGui = resolveGuiAtlas(guiAtlas);
        boolean hasGuiTexture = activeGui != null;
        boolean hasSlotGlyphs = hasGuiTexture && activeGui.hasSlotGlyphs();
        boolean hasPlayerSkin = hasGuiTexture && activeGui.hasPlayerSkin();
        boolean useVt323 = font != null && font.isReady();

        boolean changed = isDirty() || screenW != cachedScreenW || screenH != cachedScreenH
                || hasGuiTexture != cachedHasGuiTexture;
        for (int i = 0; i < PlayerInventory.TOTAL_SLOTS; i++) {
            Item item = inv.getItem(i);
            int count = inv.getCount(i);
            if (item != cachedItems[i] || count != cachedCounts[i]) {
                cachedItems[i] = item;
                cachedCounts[i] = count;
                changed = true;
            }
        }

        if (changed) {
            cachedScreenW = screenW;
            cachedScreenH = screenH;
            cachedHasGuiTexture = hasGuiTexture;
            clearDirty();
            rebuildGridMesh(inv, hasGuiTexture, hasSlotGlyphs, hasPlayerSkin, !useVt323, screenW, screenH);
        }

        renderGridPasses(shader, blockAtlas, itemAtlas, activeGui);

        if (useVt323) {
            renderGridVt323Text(shader, font, inv, hasGuiTexture, screenW, screenH);
        }

        rebuildOverlayMesh(inv, !useVt323, screenW, screenH, mouseX, mouseY);
        if (overlayFloatLength > 0) {
            renderOverlayPasses(shader, blockAtlas, itemAtlas, activeGui);
        }

        if (useVt323) {
            renderOverlayVt323Text(shader, font, inv, screenW, screenH, mouseX, mouseY);
        }
    }

    private void renderGridVt323Text(ShaderProgram shader, Vt323FontRenderer font, PlayerInventory inv,
                                     boolean hasGuiTexture, int screenW, int screenH) {
        float scale = panelScale(screenW, screenH);
        float panelX = getPanelX(screenW, scale);
        float panelY = getPanelY(screenH, scale);
        float slotSize = slotSize(scale);

        if (hasGuiTexture) {
            float titlePxH = Math.max(15.0f, scale * 6.8f);
            font.drawText(shader, "Inventory", panelX + 97.0f * scale, panelY + 5.5f * scale,
                    titlePxH, 0.25f, 0.25f, 0.25f, 1.0f);
        }

        float countPxH = Math.max(14.0f, scale * 6.2f);
        for (int s = 0; s < PlayerInventory.TOTAL_SLOTS; s++) {
            Item item = inv.getItem(s);
            int count = inv.getCount(s);
            if (item != null && !item.isNone() && count > 1) {
                drawSlotCountVt323(shader, font, count,
                        getSlotX(panelX, scale, s), getSlotY(panelY, scale, s), slotSize, countPxH);
            }
        }
    }

    private void renderOverlayVt323Text(ShaderProgram shader, Vt323FontRenderer font, PlayerInventory inv,
                                        int screenW, int screenH, float mouseX, float mouseY) {
        float scale = panelScale(screenW, screenH);
        float slotSize = slotSize(scale);
        boolean hasCursorItem = hasCursor();
        if (hasCursorItem && getCursorCount() > 1) {
            drawCursorCountVt323(shader, font, getCursorCount(), mouseX, mouseY, slotSize,
                    Math.max(14.0f, scale * 6.2f));
        }

        int hoveredSlot = getSlotAt(mouseX, mouseY, screenW, screenH);
        if (!hasCursorItem && hoveredSlot >= 0) {
            Item hoveredItem = inv.getItem(hoveredSlot);
            int hoveredCount = inv.getCount(hoveredSlot);
            if (hoveredItem != null && !hoveredItem.isNone() && hoveredCount > 0) {
                drawTooltipVt323(shader, font, hoveredItem.getDisplayName(), mouseX, mouseY, screenW, screenH);
            }
        }
    }

    private void rebuildGridMesh(PlayerInventory inv, boolean hasGuiTexture, boolean hasSlotGlyphs,
                                 boolean hasPlayerSkin, boolean bakeLegacyText,
                                 int screenW, int screenH) {
        gridFloatLength = 0;
        gridPassCount = 0;

        float scale = panelScale(screenW, screenH);
        float panelW = INV_PANEL_W * scale;
        float panelH = INV_PANEL_H * scale;
        float panelX = getPanelX(screenW, scale);
        float panelY = getPanelY(screenH, scale);
        float slotSize = slotSize(scale);

        int pass = beginPass(gridPassStart, gridPassTexSource, gridPassTints, gridPassCount++,
                gridFloatLength, TEXTURE_NONE, 0.04f, 0.05f, 0.08f, 0.65f);
        gridFloatLength = appendRect(gridVertices, gridFloatLength, 0f, 0f, screenW, screenH);
        endPass(gridPassStart, gridPassCountVerts, pass, gridFloatLength);

        if (hasGuiTexture) {
            float[] invUv = GuiTextureAtlas.INVENTORY_PANEL_UV;
            pass = beginPass(gridPassStart, gridPassTexSource, gridPassTints, gridPassCount++,
                    gridFloatLength, TEXTURE_GUI_INVENTORY, 1f, 1f, 1f, 1f);
            gridFloatLength = appendTexturedRect(gridVertices, gridFloatLength,
                    panelX, panelY, panelW, panelH, invUv[0], invUv[1], invUv[2], invUv[3]);
            endPass(gridPassStart, gridPassCountVerts, pass, gridFloatLength);

            if (bakeLegacyText) {
                float titleScale = Math.max(1.0f, scale * 0.55f);
                pass = beginPass(gridPassStart, gridPassTexSource, gridPassTints, gridPassCount++,
                        gridFloatLength, TEXTURE_NONE, 0.25f, 0.25f, 0.25f, 1.0f);
                gridFloatLength = BitmapFont.appendTextVertices(gridVertices, gridFloatLength, "INVENTORY",
                        panelX + 97.0f * scale, panelY + 7.0f * scale, titleScale, gridVertices.length);
                endPass(gridPassStart, gridPassCountVerts, pass, gridFloatLength);
            }
        } else {
            pass = beginPass(gridPassStart, gridPassTexSource, gridPassTints, gridPassCount++,
                    gridFloatLength, TEXTURE_NONE, 0.65f, 0.68f, 0.75f, 0.96f);
            gridFloatLength = appendRect(gridVertices, gridFloatLength,
                    panelX - 3f, panelY - 3f, panelW + 6f, panelH + 6f);
            endPass(gridPassStart, gridPassCountVerts, pass, gridFloatLength);

            pass = beginPass(gridPassStart, gridPassTexSource, gridPassTints, gridPassCount++,
                    gridFloatLength, TEXTURE_NONE, 0.14f, 0.16f, 0.21f, 0.96f);
            gridFloatLength = appendRect(gridVertices, gridFloatLength, panelX, panelY, panelW, panelH);
            endPass(gridPassStart, gridPassCountVerts, pass, gridFloatLength);

            pass = beginPass(gridPassStart, gridPassTexSource, gridPassTints, gridPassCount++,
                    gridFloatLength, TEXTURE_NONE, 0.23f, 0.25f, 0.31f, 0.96f);
            for (int s = 0; s < PlayerInventory.TOTAL_SLOTS; s++) {
                float sx = getSlotX(panelX, scale, s);
                float sy = getSlotY(panelY, scale, s);
                gridFloatLength = appendRect(gridVertices, gridFloatLength, sx, sy, slotSize, slotSize);
            }
            endPass(gridPassStart, gridPassCountVerts, pass, gridFloatLength);
        }

        // Khung túi đồ chuẩn Minecraft: biểu tượng gợi ý cho 4 ô giáp và ô offhand
        if (hasSlotGlyphs) {
            pass = beginPass(gridPassStart, gridPassTexSource, gridPassTints, gridPassCount++,
                    gridFloatLength, TEXTURE_GUI_SLOT_GLYPHS, 1f, 1f, 1f, 1f);
            GuiTextureAtlas.SlotGlyph[] glyphs = {
                    GuiTextureAtlas.SlotGlyph.HELMET,
                    GuiTextureAtlas.SlotGlyph.CHESTPLATE,
                    GuiTextureAtlas.SlotGlyph.LEGGINGS,
                    GuiTextureAtlas.SlotGlyph.BOOTS
            };
            for (int i = 0; i < glyphs.length; i++) {
                if (armorSlotEmpty(inv, i)) {
                    float[] uv = GuiTextureAtlas.uvOfSlotGlyph(glyphs[i]);
                    float gx = panelX + 8.0f * scale;
                    float gy = panelY + (8.0f + i * SLOT_PITCH) * scale;
                    gridFloatLength = appendTexturedRect(gridVertices, gridFloatLength,
                            gx, gy, slotSize, slotSize, uv[0], uv[1], uv[2], uv[3]);
                }
            }
            if (inv.getOffhandItem() == null || inv.getOffhandItem().isNone()
                    || inv.getOffhandCount() <= 0) {
                float[] uv = GuiTextureAtlas.uvOfSlotGlyph(GuiTextureAtlas.SlotGlyph.SHIELD);
                float gx = panelX + 77.0f * scale;
                float gy = panelY + 62.0f * scale;
                gridFloatLength = appendTexturedRect(gridVertices, gridFloatLength,
                        gx, gy, slotSize, slotSize, uv[0], uv[1], uv[2], uv[3]);
            }
            endPass(gridPassStart, gridPassCountVerts, pass, gridFloatLength);
        }

        // Ô xem trước nhân vật: vẽ skin người chơi theo bố cục phẳng chuẩn 64 × 64
        if (hasPlayerSkin) {
            pass = beginPass(gridPassStart, gridPassTexSource, gridPassTints, gridPassCount++,
                    gridFloatLength, TEXTURE_GUI_PLAYER_SKIN, 1f, 1f, 1f, 1f);
            gridFloatLength = appendPlayerPreview(gridVertices, gridFloatLength, panelX, panelY, scale);
            endPass(gridPassStart, gridPassCountVerts, pass, gridFloatLength);
        }

        // Trang bị và ô chế tạo: hiển thị vật phẩm đang chứa nếu có
        pass = beginPass(gridPassStart, gridPassTexSource, gridPassTints, gridPassCount++,
                gridFloatLength, TEXTURE_BLOCK_ATLAS, 1f, 1f, 1f, 1f);
        gridFloatLength = appendExtraSlotBlocks(inv, gridVertices, gridFloatLength, panelX, panelY, scale, slotSize, true);
        endPass(gridPassStart, gridPassCountVerts, pass, gridFloatLength);

        pass = beginPass(gridPassStart, gridPassTexSource, gridPassTints, gridPassCount++,
                gridFloatLength, TEXTURE_ITEM_ATLAS, 1f, 1f, 1f, 1f);
        gridFloatLength = appendExtraSlotBlocks(inv, gridVertices, gridFloatLength, panelX, panelY, scale, slotSize, false);
        endPass(gridPassStart, gridPassCountVerts, pass, gridFloatLength);

        pass = beginPass(gridPassStart, gridPassTexSource, gridPassTints, gridPassCount++,
                gridFloatLength, TEXTURE_BLOCK_ATLAS, 1f, 1f, 1f, 1f);
        for (int s = 0; s < PlayerInventory.TOTAL_SLOTS; s++) {
            Item item = inv.getItem(s);
            int count = inv.getCount(s);
            if (item != null && !item.isNone() && count > 0 && item.isBlock()) {
                float sx = getSlotX(panelX, scale, s);
                float sy = getSlotY(panelY, scale, s);
                gridFloatLength = appendItemIcon(gridVertices, gridFloatLength, item, sx, sy, slotSize);
            }
        }
        endPass(gridPassStart, gridPassCountVerts, pass, gridFloatLength);

        pass = beginPass(gridPassStart, gridPassTexSource, gridPassTints, gridPassCount++,
                gridFloatLength, TEXTURE_ITEM_ATLAS, 1f, 1f, 1f, 1f);
        for (int s = 0; s < PlayerInventory.TOTAL_SLOTS; s++) {
            Item item = inv.getItem(s);
            int count = inv.getCount(s);
            if (item != null && !item.isNone() && count > 0 && !item.isBlock()) {
                float sx = getSlotX(panelX, scale, s);
                float sy = getSlotY(panelY, scale, s);
                gridFloatLength = appendItemIcon(gridVertices, gridFloatLength, item, sx, sy, slotSize);
            }
        }
        endPass(gridPassStart, gridPassCountVerts, pass, gridFloatLength);

        if (bakeLegacyText) {
            float countScale = Math.max(1.2f, scale * 0.55f);
            pass = beginPass(gridPassStart, gridPassTexSource, gridPassTints, gridPassCount++,
                    gridFloatLength, TEXTURE_NONE, 0.05f, 0.05f, 0.05f, 0.95f);
            for (int s = 0; s < PlayerInventory.TOTAL_SLOTS; s++) {
                Item item = inv.getItem(s);
                int count = inv.getCount(s);
                if (item != null && !item.isNone() && count > 1) {
                    float sx = getSlotX(panelX, scale, s);
                    float sy = getSlotY(panelY, scale, s);
                    gridFloatLength = appendSlotCountText(gridVertices, gridFloatLength, count,
                            sx, sy, slotSize, countScale, 1.5f, gridVertices.length);
                }
            }
            endPass(gridPassStart, gridPassCountVerts, pass, gridFloatLength);

            pass = beginPass(gridPassStart, gridPassTexSource, gridPassTints, gridPassCount++,
                    gridFloatLength, TEXTURE_NONE, 1.0f, 1.0f, 1.0f, 1.0f);
            for (int s = 0; s < PlayerInventory.TOTAL_SLOTS; s++) {
                Item item = inv.getItem(s);
                int count = inv.getCount(s);
                if (item != null && !item.isNone() && count > 1) {
                    float sx = getSlotX(panelX, scale, s);
                    float sy = getSlotY(panelY, scale, s);
                    gridFloatLength = appendSlotCountText(gridVertices, gridFloatLength, count,
                            sx, sy, slotSize, countScale, 0f, gridVertices.length);
                }
            }
            endPass(gridPassStart, gridPassCountVerts, pass, gridFloatLength);
        }

        ensureGridMesh();
        gridMesh.setVertices(gridVertices, 0, gridFloatLength);
    }

    private void rebuildOverlayMesh(PlayerInventory inv, boolean bakeLegacyText, int screenW, int screenH,
                                    float mouseX, float mouseY) {
        overlayFloatLength = 0;
        overlayPassCount = 0;

        float scale = panelScale(screenW, screenH);
        float slotSize = slotSize(scale);
        int hoveredSlot = getSlotAt(mouseX, mouseY, screenW, screenH);
        boolean hasCursorItem = hasCursor();
        Item hoveredItem = (hoveredSlot >= 0) ? inv.getItem(hoveredSlot) : Item.NONE;
        int hoveredCount = (hoveredSlot >= 0) ? inv.getCount(hoveredSlot) : 0;
        boolean showTooltip = !hasCursorItem && hoveredSlot >= 0
                && hoveredItem != null && !hoveredItem.isNone() && hoveredCount > 0;

        if (hoveredSlot < 0 && !hasCursorItem) {
            return;
        }

        if (hoveredSlot >= 0) {
            float panelX = getPanelX(screenW, scale);
            float panelY = getPanelY(screenH, scale);
            float hx = getSlotX(panelX, scale, hoveredSlot);
            float hy = getSlotY(panelY, scale, hoveredSlot);

            int pass = beginPass(overlayPassStart, overlayPassTexSource, overlayPassTints, overlayPassCount++,
                    overlayFloatLength, TEXTURE_NONE, 1.0f, 1.0f, 1.0f, 0.42f);
            overlayFloatLength = appendRect(overlayVertices, overlayFloatLength, hx, hy, slotSize, slotSize);
            endPass(overlayPassStart, overlayPassCountVerts, pass, overlayFloatLength);
        }

        if (hasCursorItem) {
            overlayFloatLength = appendCursorItemOverlay(overlayVertices, overlayFloatLength,
                    getCursorItem(), getCursorCount(), mouseX, mouseY, slotSize, scale, bakeLegacyText);
        }

        if (bakeLegacyText && showTooltip) {
            overlayFloatLength = appendLegacyTooltip(overlayVertices, overlayFloatLength,
                    hoveredItem.getDisplayName(), mouseX, mouseY, screenW, screenH);
        }

        if (overlayFloatLength > 0) {
            ensureOverlayMesh();
            overlayMesh.setVertices(overlayVertices, 0, overlayFloatLength);
        }
    }

    private static boolean armorSlotEmpty(PlayerInventory inv, int index) {
        Item item = inv.getArmorItem(index);
        return item == null || item.isNone() || inv.getArmorCount(index) <= 0;
    }

    private int appendExtraSlotBlocks(PlayerInventory inv, float[] buffer, int offset,
                                      float panelX, float panelY, float scale, float slotSize,
                                      boolean blocks) {
        for (int i = 0; i < PlayerInventory.ARMOR_SLOTS; i++) {
            offset = appendSlotItem(inv, inv.getArmorItem(i), inv.getArmorCount(i), buffer, offset,
                    panelX + 8.0f * scale, panelY + (8.0f + i * SLOT_PITCH) * scale, slotSize, blocks);
        }
        offset = appendSlotItem(inv, inv.getOffhandItem(), inv.getOffhandCount(), buffer, offset,
                panelX + 77.0f * scale, panelY + 62.0f * scale, slotSize, blocks);
        for (int i = 0; i < PlayerInventory.CRAFT_SLOTS; i++) {
            float cx = panelX + (98.0f + (i % 2) * SLOT_PITCH) * scale;
            float cy = panelY + (18.0f + (i / 2) * SLOT_PITCH) * scale;
            offset = appendSlotItem(inv, inv.getCraftItem(i), inv.getCraftCount(i), buffer, offset,
                    cx, cy, slotSize, blocks);
        }
        return offset;
    }

    private int appendSlotItem(PlayerInventory inv, Item item, int count, float[] buffer, int offset,
                               float x, float y, float slotSize, boolean blocks) {
        if (item == null || item.isNone() || count <= 0 || item.isBlock() != blocks) {
            return offset;
        }
        return appendItemIcon(buffer, offset, item, x, y, slotSize);
    }

    private int appendPlayerPreview(float[] buffer, int offset, float panelX, float panelY, float scale) {
        final float unitScale = PREVIEW_SCALE;
        float modelWidth = 16f * unitScale;
        float modelHeight = 32f * unitScale;
        // Vùng tối thực tế của inventory.png là 49 × 70 tại (26, 8); canh giữa theo vùng này
        float baseX = panelX + (26f + (49f - modelWidth) * 0.5f) * scale;
        float baseY = panelY + (8f + (70f - modelHeight) * 0.5f) * scale;
        float unit = unitScale * scale;
        float[] uv = itemUvBuffer;

        // Chân phải, chân trái, thân, tay trái, tay phải, rồi đầu ở trên cùng
        GuiTextureAtlas.skinUv(4, 20, 4, 12, uv);
        offset = appendTexturedRect(buffer, offset, baseX + 4 * unit, baseY + 20 * unit,
                4 * unit, 12 * unit, uv[0], uv[1], uv[2], uv[3]);
        GuiTextureAtlas.skinUv(20, 52, 4, 12, uv);
        offset = appendTexturedRect(buffer, offset, baseX + 8 * unit, baseY + 20 * unit,
                4 * unit, 12 * unit, uv[0], uv[1], uv[2], uv[3]);
        GuiTextureAtlas.skinUv(20, 20, 8, 12, uv);
        offset = appendTexturedRect(buffer, offset, baseX + 4 * unit, baseY + 8 * unit,
                8 * unit, 12 * unit, uv[0], uv[1], uv[2], uv[3]);
        GuiTextureAtlas.skinUv(36, 52, 4, 12, uv);
        offset = appendTexturedRect(buffer, offset, baseX, baseY + 8 * unit,
                4 * unit, 12 * unit, uv[0], uv[1], uv[2], uv[3]);
        GuiTextureAtlas.skinUv(44, 20, 4, 12, uv);
        offset = appendTexturedRect(buffer, offset, baseX + 12 * unit, baseY + 8 * unit,
                4 * unit, 12 * unit, uv[0], uv[1], uv[2], uv[3]);
        GuiTextureAtlas.skinUv(8, 8, 8, 8, uv);
        offset = appendTexturedRect(buffer, offset, baseX + 4 * unit, baseY,
                8 * unit, 8 * unit, uv[0], uv[1], uv[2], uv[3]);
        return offset;
    }

    private float getSlotX(float panelX, float scale, int slot) {
        int col = (slot < PlayerInventory.HOTBAR_SLOTS)
                ? slot
                : (slot - PlayerInventory.HOTBAR_SLOTS) % COLS;
        float baseX = (slot < PlayerInventory.HOTBAR_SLOTS) ? INV_HOTBAR_X : INV_BACKPACK_X;
        return panelX + (baseX + col * SLOT_PITCH) * scale;
    }

    private float getSlotY(float panelY, float scale, int slot) {
        if (slot < PlayerInventory.HOTBAR_SLOTS) {
            return panelY + INV_HOTBAR_Y * scale;
        }
        int row = (slot - PlayerInventory.HOTBAR_SLOTS) / COLS;
        return panelY + (INV_BACKPACK_Y + row * SLOT_PITCH) * scale;
    }

    @Override
    protected float panelWidth() {
        return INV_PANEL_W;
    }

    @Override
    protected float panelHeight() {
        return INV_PANEL_H;
    }

    @Override
    protected float panelScale(int screenW, int screenH) {
        if (screenW <= 0 || screenH <= 0) {
            return 2.0f;
        }
        int scaleW = screenW / 380;
        int scaleH = screenH / 240;
        return Math.max(1, Math.min(4, Math.min(scaleW, scaleH)));
    }

    @Override
    public void dispose() {
        super.dispose();
        if (ownedGuiAtlas != null) {
            ownedGuiAtlas.dispose();
            ownedGuiAtlas = null;
        }
        sharedGuiAtlas = null;
        cachedScreenW = -1;
        cachedScreenH = -1;
        cachedHasGuiTexture = false;
        markDirty();
    }
}
