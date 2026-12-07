/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.client;

import java.io.IOException;
import java.util.function.IntConsumer;

import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiScreen;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import org.lwjgl.input.Keyboard;

import com.levviata.reflib.gui.Rect;
import com.levviata.reflibquests.theme.Tok;

/** Minecraft's 16 text colours in a small grid, for a weight group's title. */
@SideOnly(Side.CLIENT)
final class GroupColorPicker extends GuiScreen {

    static final int[] COLORS = {
        0x000000, 0x0000AA, 0x00AA00, 0x00AAAA, 0xAA0000, 0xAA00AA, 0xFFAA00, 0xAAAAAA,
        0x555555, 0x5555FF, 0x55FF55, 0x55FFFF, 0xFF5555, 0xFF55FF, 0xFFFF55, 0xFFFFFF};

    private static final int CELL = 14;
    private static final int COLUMNS = 4;

    private final GuiScreen parent;
    private final int anchorX;
    private final int anchorY;
    private final IntConsumer picked;

    GroupColorPicker(GuiScreen parent, int x, int y, IntConsumer picked) {
        this.parent = parent;
        this.anchorX = x;
        this.anchorY = y;
        this.picked = picked;
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    private Rect box() {
        int side = COLUMNS * CELL + 4;
        return new Rect(Math.min(anchorX, width - side - 2), Math.min(anchorY, height - side - 2), side, side);
    }

    private Rect cell(Rect box, int i) {
        return new Rect(box.x() + 2 + i % COLUMNS * CELL, box.y() + 2 + i / COLUMNS * CELL, CELL, CELL);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        if (parent != null) {
            parent.drawScreen(-1000, -1000, partialTicks);
        }
        Rect b = box();
        net.minecraft.client.renderer.GlStateManager.pushMatrix();
        net.minecraft.client.renderer.GlStateManager.translate(0, 0, 300);
        Ui.shadow(b);
        Ui.box(b, Theme.color(Tok.POPUP_FILL));
        for (int i = 0; i < COLORS.length; i++) {
            Rect c = cell(b, i);
            if (c.contains(mouseX, mouseY)) {
                Gui.drawRect(c.x(), c.y(), c.x() + c.width(), c.y() + c.height(), 0xFFFFFFFF);
            }
            Gui.drawRect(c.x() + 1, c.y() + 1, c.x() + c.width() - 1, c.y() + c.height() - 1, 0xFF000000 | COLORS[i]);
        }
        net.minecraft.client.renderer.GlStateManager.popMatrix();
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
        Rect b = box();
        for (int i = 0; button == 0 && i < COLORS.length; i++) {
            if (cell(b, i).contains(mouseX, mouseY)) {
                mc.displayGuiScreen(parent);
                picked.accept(i);
                return;
            }
        }
        mc.displayGuiScreen(parent);
    }

    @Override
    protected void keyTyped(char typed, int keyCode) throws IOException {
        if (keyCode == Keyboard.KEY_ESCAPE) {
            mc.displayGuiScreen(parent);
        }
    }
}
