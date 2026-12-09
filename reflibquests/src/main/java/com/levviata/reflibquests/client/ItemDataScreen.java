/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.client;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import net.minecraft.client.gui.GuiScreen;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import org.lwjgl.input.Keyboard;

import com.levviata.reflib.gui.Rect;
import com.levviata.reflibquests.model.ItemCaps;

/** Everything the item selector's preview holds: id, count, metadata, display name, NBT and capabilities. Read only; Copy puts it on the clipboard. */
@SideOnly(Side.CLIENT)
final class ItemDataScreen extends GuiScreen {

    private static final int W = 260;
    private static final int PAD = 8;

    private final GuiScreen parent;
    private final List<String> plain = new ArrayList<>();
    private final List<String> shown = new ArrayList<>();
    private List<String> wrapped = List.of();
    /** For each wrapped line, the number of the row it belongs to, so a click on any line of a row copies that row. */
    private List<Integer> wrappedRow = List.of();
    private int wrappedWidth = -1;
    /** When the last copy happened, for the small message at the top right; zero before any copy. */
    private long copiedAt;
    private static final long MESSAGE_MS = 1500;

    ItemDataScreen(GuiScreen parent, ItemStack stack, long count) {
        this.parent = parent;
        NBTTagCompound tag = stack.hasTagCompound() ? stack.getTagCompound().copy() : new NBTTagCompound();
        NBTTagCompound caps = tag.hasKey(ItemCaps.KEY) ? tag.getCompoundTag(ItemCaps.KEY) : null;
        tag.removeTag(ItemCaps.KEY);
        row("ID", String.valueOf(stack.getItem().getRegistryName()));
        row("Count", String.valueOf(count));
        row("Metadata", String.valueOf(stack.getMetadata()));
        row("Display Name", stack.hasDisplayName() ? stack.getDisplayName() : "none");
        row("NBT", tag.isEmpty() ? "none" : tag.toString());
        row("Capabilities", caps == null || caps.isEmpty() ? "none" : caps.toString());
    }

    private void row(String label, String value) {
        plain.add(label + ": " + value);
        shown.add("\u00a77" + label + ": \u00a7f" + value);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    private List<String> lines(int inner) {
        if (wrappedWidth != inner) {
            List<String> out = new ArrayList<>();
            List<Integer> rows = new ArrayList<>();
            for (int i = 0; i < shown.size(); i++) {
                for (String part : fontRenderer.listFormattedStringToWidth(shown.get(i), inner)) {
                    out.add(part);
                    rows.add(i);
                }
            }
            wrapped = out;
            wrappedRow = rows;
            wrappedWidth = inner;
        }
        return wrapped;
    }

    private Rect win() {
        int w = Math.min(W, width - 20);
        int h = Math.min(height - 20, SelectorBase.TITLE + PAD + lines(w - 2 * PAD).size() * 10 + PAD + Ui.DIALOG_H + PAD);
        return new Rect((width - w) / 2, (height - h) / 2, w, h);
    }

    private Rect closeR(Rect win) {
        return new Rect(win.x() + PAD, win.y() + win.height() - PAD - Ui.DIALOG_H, Ui.DIALOG_W, Ui.DIALOG_H);
    }

    private Rect copyR(Rect win) {
        return new Rect(win.x() + win.width() - PAD - Ui.DIALOG_W, win.y() + win.height() - PAD - Ui.DIALOG_H, Ui.DIALOG_W, Ui.DIALOG_H);
    }

    /** The row number of the wrapped line under the mouse, or -1. */
    private int rowAt(Rect win, int mouseX, int mouseY) {
        if (mouseX < win.x() + PAD || mouseX >= win.x() + win.width() - PAD) {
            return -1;
        }
        int top = win.y() + SelectorBase.TITLE + PAD;
        int line = (mouseY - top) / 10;
        List<String> ls = lines(win.width() - 2 * PAD);
        if (mouseY < top || line < 0 || line >= ls.size() || top + (line + 1) * 10 > win.y() + win.height() - PAD - Ui.DIALOG_H) {
            return -1;
        }
        return wrappedRow.get(line);
    }

    private void copied(String text) {
        setClipboardString(text);
        copiedAt = System.currentTimeMillis();
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        Ui.drawBehind(parent, this, partialTicks);
        Rect win = win();
        Ui.shadow(win);
        Ui.window(win, SelectorBase.TITLE);
        fontRenderer.drawString("Item Data", win.x() + 7, win.y() + 6, SelectorBase.text());
        if (System.currentTimeMillis() - copiedAt < MESSAGE_MS) {
            String msg = "Copied to clipboard";
            fontRenderer.drawStringWithShadow(msg, win.x() + win.width() - 7 - fontRenderer.getStringWidth(msg), win.y() + 6, 0xFF55FF55);
        }
        int hoverRow = rowAt(win, mouseX, mouseY);
        int y = win.y() + SelectorBase.TITLE + PAD;
        List<String> ls = lines(win.width() - 2 * PAD);
        for (int i = 0; i < ls.size(); i++) {
            if (y + 10 > win.y() + win.height() - PAD - Ui.DIALOG_H) {
                break;
            }
            if (wrappedRow.get(i) == hoverRow) {
                com.levviata.reflib.gui.Draw.hoverOverlay(new Rect(win.x() + PAD - 1, y - 1, win.width() - 2 * PAD + 2, 10));
            }
            fontRenderer.drawString(ls.get(i), win.x() + PAD, y, SelectorBase.text());
            y += 10;
        }
        for (Rect r : new Rect[] {copyR(win), closeR(win)}) {
            Ui.vanillaButton(r, r.contains(mouseX, mouseY));
            String label = r.equals(copyR(win)) ? "Copy" : "Close";
            fontRenderer.drawStringWithShadow(label, r.x() + (r.width() - fontRenderer.getStringWidth(label)) / 2f,
                    r.y() + (r.height() - 8) / 2f, 0xFFFFFF);
        }
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
        Rect win = win();
        if (button != 0) {
            return;
        }
        int row = rowAt(win, mouseX, mouseY);
        if (copyR(win).contains(mouseX, mouseY)) {
            copied(String.join("\n", plain));
        } else if (row >= 0) {
            copied(plain.get(row));
        } else if (closeR(win).contains(mouseX, mouseY) || !win.contains(mouseX, mouseY)) {
            mc.displayGuiScreen(parent);
        }
    }

    @Override
    protected void keyTyped(char typed, int keyCode) throws IOException {
        if (keyCode == Keyboard.KEY_ESCAPE) {
            mc.displayGuiScreen(parent);
        }
    }
}
