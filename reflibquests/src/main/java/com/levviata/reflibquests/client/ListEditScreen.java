/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.client;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiScreen;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import com.levviata.reflib.gui.Rect;
import com.levviata.reflibquests.client.RewardTablesScreen.Scroller;

/**
 * A menu that edits a plain list of ids: a title bar with a + button, one row per entry with an X to remove it, and a Back
 * button. It is the table edit menu of the reward tables without its weights, groups and sorting. Nothing is applied while it
 * is open: Back hands the whole list over, and the caller decides when to save it.
 */
@SideOnly(Side.CLIENT)
final class ListEditScreen extends GuiScreen {

    private static final int ROW = 26;
    private static final int TITLE_BAR = 32;

    /** Draws an icon with its top left corner at (x, y). */
    @FunctionalInterface
    interface IconDrawer {
        void draw(int x, int y);
    }

    /** What a row shows: a title, a gray line under it and an optional icon. */
    record Row(String id, String title, String subtitle, IconDrawer icon) {}

    /** Opens whatever chooses a new entry; {@code add} takes the chosen id, and {@code from} is the screen to return to. */
    @FunctionalInterface
    interface Adder {
        void open(ListEditScreen from, List<String> current, Consumer<String> add);
    }

    private final GuiScreen parent;
    private final String title;
    private final List<String> ids;
    private final Function<String, Row> describe;
    private final Adder adder;
    private final String emptyText;
    private final Consumer<List<String>> done;
    private final List<Object[]> hits = new ArrayList<>();
    private final Scroller scroller = new Scroller();

    ListEditScreen(GuiScreen parent, String title, List<String> initial, Function<String, Row> describe, Adder adder, String emptyText,
                   Consumer<List<String>> done) {
        this.parent = parent;
        this.title = title;
        this.ids = new ArrayList<>(initial);
        this.describe = describe;
        this.adder = adder;
        this.emptyText = emptyText;
        this.done = done;
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    private Rect window() {
        int w = Math.min(width - 20, 300);
        int h = Math.min(height - 20, 300);
        return new Rect((width - w) / 2, (height - h) / 2, w, h);
    }

    private void add(String id) {
        if (!ids.contains(id)) {
            ids.add(id);
        }
    }

    private void back() {
        done.accept(new ArrayList<>(ids));
        mc.displayGuiScreen(parent);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        hits.clear();
        drawDefaultBackground();
        FontRenderer fr = fontRenderer;
        Rect win = window();
        Ui.window(win, TITLE_BAR);
        Rect plus = new Rect(win.x() + win.width() - 26, win.y() + 5, 20, 20);
        Ui.drawText(fr, title, win.x() + 8, win.y() + 11, 0xFFFFFFFF, plus.x() - win.x() - 12);
        Ui.vanillaButton(plus, plus.contains(mouseX, mouseY));
        if (!Ui.icon(Ui.LIBRARY, "textures/icons/add.png", plus.x() + 2, plus.y() + 2, 16, 16, 0xFFFFFFFF)) {
            fr.drawStringWithShadow("+", plus.x() + 7, plus.y() + 6, 0x7BD21E);
        }
        hits.add(new Object[] {plus, (Runnable) () -> adder.open(this, new ArrayList<>(ids), this::add)});

        Rect list = new Rect(win.x() + 6, win.y() + TITLE_BAR + 6, win.width() - 12, win.height() - TITLE_BAR - 6 - 30);
        Ui.content(list);
        scroller.layout(list, ids.size() * ROW, ROW);
        int rowWidth = list.width() - (scroller.max() > 0 ? com.levviata.reflib.gui.Metrics.SCROLL_W + 1 : 2);
        String removeTip = null;
        RewardTablesScreen.scissor(mc, list);
        for (int i = 0; i < ids.size(); i++) {
            int y = list.y() + i * ROW - scroller.offset;
            if (y + ROW < list.y() || y > list.y() + list.height()) {
                continue;
            }
            String id = ids.get(i);
            Row row = describe.apply(id);
            Rect rect = new Rect(list.x() + 1, y, rowWidth, ROW - 1);
            boolean inList = list.contains(mouseX, mouseY) && !scroller.dragging;
            if (rect.contains(mouseX, mouseY) && inList) {
                Gui.drawRect(rect.x(), rect.y(), rect.x() + rect.width(), rect.y() + rect.height(), com.levviata.reflib.gui.Palette.HOVER_OVERLAY);
            }
            Gui.drawRect(rect.x(), rect.y() + rect.height(), rect.x() + rect.width(), rect.y() + rect.height() + 1, Theme.chrome(0xFF3A3F4B));
            if (row.icon() != null) {
                row.icon().draw(rect.x() + 5, rect.y() + 2);
            }
            Rect del = new Rect(rect.x() + rect.width() - 4 - 13, rect.y() + 6, 13, 13);
            boolean overDel = del.contains(mouseX, mouseY) && inList;
            Ui.closeButton(del, overDel);
            if (overDel) {
                removeTip = "Remove";
            }
            int textX = rect.x() + 32;
            int textWidth = Math.max(10, del.x() - 4 - textX);
            if (row.subtitle().isEmpty()) {
                Ui.drawText(fr, row.title(), textX, rect.y() + 9, 0xFFFFFFFF, textWidth);
            } else {
                Ui.drawText(fr, row.title(), textX, rect.y() + 4, 0xFFFFFFFF, textWidth);
                Ui.drawText(fr, row.subtitle(), textX, rect.y() + 14, 0xFF888899, textWidth);
            }
            hits.add(new Object[] {RewardTablesScreen.clip(del, list), (Runnable) () -> ids.remove(id)});
        }
        RewardTablesScreen.unscissor();
        if (ids.isEmpty()) {
            fr.drawStringWithShadow(emptyText, list.x() + 8, list.y() + 8, 0x888899);
        }
        scroller.draw();

        Rect backButton = new Rect(win.x() + win.width() - 6 - Ui.DIALOG_W, win.y() + win.height() - 26, Ui.DIALOG_W, Ui.DIALOG_H);
        Ui.vanillaButton(backButton, backButton.contains(mouseX, mouseY));
        fr.drawStringWithShadow("Back", backButton.x() + (backButton.width() - fr.getStringWidth("Back")) / 2,
                backButton.y() + (backButton.height() - 8) / 2, 0xFFFFFF);
        hits.add(new Object[] {backButton, (Runnable) this::back});

        if (removeTip != null) {
            Ui.drawTooltip(fr, List.of(removeTip), mouseX, mouseY, width, height);
        } else if (plus.contains(mouseX, mouseY)) {
            Ui.drawTooltip(fr, List.of("Add"), mouseX, mouseY, width, height);
        }
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
        if (button != 0) {
            return;
        }
        if (scroller.press(mouseX, mouseY)) {
            return;
        }
        for (int i = hits.size() - 1; i >= 0; i--) {
            if (((Rect) hits.get(i)[0]).contains(mouseX, mouseY)) {
                Runnable action = (Runnable) hits.get(i)[1];
                if (!scroller.deferPress(mouseX, mouseY, action)) {
                    action.run();
                }
                return;
            }
        }
        scroller.beginDrag(mouseX, mouseY);
    }

    @Override
    protected void mouseClickMove(int mouseX, int mouseY, int button, long timeSinceLastClick) {
        scroller.drag(mouseY);
    }

    @Override
    protected void mouseReleased(int mouseX, int mouseY, int state) {
        scroller.release();
    }

    @Override
    protected void keyTyped(char typed, int keyCode) throws IOException {
        if (keyCode == Keyboard.KEY_ESCAPE) {
            back();
        }
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0) {
            scroller.wheel(wheel);
        }
    }
}
