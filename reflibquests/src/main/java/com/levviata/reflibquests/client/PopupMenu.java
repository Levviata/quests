/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.client;

import java.io.IOException;
import java.util.List;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import org.lwjgl.input.Keyboard;

import com.levviata.reflib.gui.Rect;

@SideOnly(Side.CLIENT)
final class PopupMenu extends GuiScreen {

    record Item(String label, String icon, Runnable action) {}

    private static final int ROW = 13;
    /** Ends an icon name to grey the row out: it does nothing when clicked. */
    static final String OFF = "@off";

    private final GuiScreen parent;
    private final int anchorX;
    private final int anchorY;
    private final List<Item> items;
    /** The row the keyboard has highlighted, or -1 while only the mouse is in use. */
    private int cursor = -1;
    private final Glass.Pick pane = new Glass.Pick();
    /** One glass pane per row, each rolled when the menu opens. */
    private final java.util.List<Glass.Pick> rowPanes = new java.util.ArrayList<>();

    PopupMenu(GuiScreen parent, int x, int y, List<Item> items) {
        this.parent = parent;
        this.anchorX = x;
        this.anchorY = y;
        this.items = items;
        for (int i = 0; i < items.size(); i++) {
            Glass.Pick pick = new Glass.Pick();
            pick.roll();
            rowPanes.add(pick);
        }
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    private Rect box() {
        int w = 40;
        for (Item i : items) {
            w = Math.max(w, fontRenderer.getStringWidth(i.label()) + 26);
        }
        int h = items.size() * ROW + 4;
        return new Rect(Math.min(anchorX, width - w - 2), Math.min(anchorY, height - h - 2), w, h);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        Ui.drawBehind(parent, this, partialTicks);
        Rect b = box();
        Ui.shadow(b);
        if (rowPanes.isEmpty() || rowPanes.get(0).pane() == null) {
            Ui.popup(b);
        } else {
            java.util.List<int[]> bands = new java.util.ArrayList<>();
            for (int i = 0; i < items.size(); i++) {
                bands.add(new int[] {b.y() + 2 + i * ROW, b.y() + 2 + (i + 1) * ROW});
            }
            Ui.glassMenuRows(b, bands, new boolean[items.size()], rowPanes);
        }
        int y = b.y() + 2;
        for (Item item : items) {
            Rect row = new Rect(b.x() + 1, y, b.width() - 2, ROW);
            boolean off = item.icon().endsWith(OFF);
            boolean hover = !off && (row.contains(mouseX, mouseY) || items.indexOf(item) == cursor);
            if (hover && items.indexOf(item) == cursor) {
                Ui.keyHighlight(row, pane, cursor, 1);
            } else if (hover) {
                com.levviata.reflib.gui.Draw.hoverOverlay(row);
            }
            int tx = b.x() + 6;
            String icon = off ? item.icon().substring(0, item.icon().length() - OFF.length()) : item.icon();
            int iconColor = off ? 0x66FFFFFF : 0xFFFFFFFF;
            if (icon.startsWith("item:")) {
                net.minecraft.item.Item it = net.minecraft.item.Item.getByNameOrId(icon.substring(5));
                if (it != null) {
                    GlStateManager.pushMatrix();
                    GlStateManager.translate(tx, y + 1, 0);
                    GlStateManager.scale(0.6875f, 0.6875f, 1f);
                    RenderHelper.enableGUIStandardItemLighting();
                    itemRender.renderItemAndEffectIntoGUI(new ItemStack(it), 0, 0);
                    RenderHelper.disableStandardItemLighting();
                    GlStateManager.popMatrix();
                    GlStateManager.disableLighting();
                }
            } else if (icon.startsWith("lib:")) {
                Ui.icon(Ui.LIBRARY, "textures/icons/" + icon.substring(4) + ".png", tx, y + 1, Ui.rowIcon(ROW), Ui.rowIcon(ROW), iconColor);
            } else if (icon.startsWith("quests:")) {
                Ui.questsGui(icon.substring(7), tx, y + 1, Ui.rowIcon(ROW), Ui.rowIcon(ROW), iconColor);
            }
            fontRenderer.drawStringWithShadow(item.label(), tx + 16, y + 3, off ? 0xFF8A8D96 : hover ? Ui.HOVER_TEXT : 0xFFFFFFFF);
            y += ROW;
        }
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
        Rect b = box();
        if (b.contains(mouseX, mouseY)) {
            int i = (mouseY - b.y() - 2) / ROW;
            if (i >= 0 && i < items.size()) {
                if (items.get(i).icon().endsWith(OFF)) {
                    return;
                }
                mc.displayGuiScreen(parent);
                items.get(i).action().run();
                return;
            }
        }
        mc.displayGuiScreen(parent);
    }

    @Override
    protected void keyTyped(char typed, int keyCode) throws IOException {
        if (keyCode == Keyboard.KEY_ESCAPE) {
            mc.displayGuiScreen(parent);
        } else if (keyCode == Keyboard.KEY_UP || keyCode == Keyboard.KEY_DOWN) {
            int step = keyCode == Keyboard.KEY_UP ? -1 : 1;
            cursor = cursor < 0 ? (step > 0 ? 0 : items.size() - 1) : Math.floorMod(cursor + step, items.size());
        } else if ((keyCode == Keyboard.KEY_RETURN || keyCode == Keyboard.KEY_NUMPADENTER) && cursor >= 0
                && !items.get(cursor).icon().endsWith(OFF)) {
            mc.displayGuiScreen(parent);
            items.get(cursor).action().run();
        }
    }
}
