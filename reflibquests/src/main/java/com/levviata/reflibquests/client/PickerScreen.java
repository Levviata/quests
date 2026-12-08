/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.client;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import net.minecraft.client.gui.GuiScreen;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import com.levviata.reflib.gui.Draw;
import com.levviata.reflib.gui.Metrics;
import com.levviata.reflib.gui.Rect;

/**
 * The window every "pick one entry from a searchable list" screen is: themed window with a title bar, a search field and a
 * close box under the title, a scrolling list of rows with hover tint, shared scrollbar and an empty-list message. A subclass
 * only says what the rows are and what picking one does, so every such picker looks and reacts the same.
 */
@SideOnly(Side.CLIENT)
abstract class PickerScreen<T> extends GuiScreen {

    private static final int HEADER = 38;
    private static final int MAX_W = 260;
    private static final int MAX_H = 214;

    private final GuiScreen parent;
    private final TextEditor search = new TextEditor("", 60);
    private final RewardTablesScreen.Scroller scroller = new RewardTablesScreen.Scroller();
    private final List<Object[]> hits = new ArrayList<>();

    PickerScreen(GuiScreen parent) {
        this.parent = parent;
    }

    /** The window title. */
    protected abstract String title();

    /** The height of one row. */
    protected abstract int rowHeight();

    /** The entries matching {@code needle} (lower case, stripped, empty for all), in display order. */
    protected abstract List<T> entries(String needle);

    /** Hover tooltip of one row; empty for none. */
    protected List<String> rowTooltip(T entry) {
        return List.of();
    }

    /** Draws the contents of one row. The hover tint is already drawn. */
    protected abstract void drawRow(Rect row, T entry);

    /** Called after the picker has closed, with the entry that was clicked. */
    protected abstract void picked(T entry);

    /** What an empty list says; {@code needle} is the current search. */
    protected String emptyMessage(String needle) {
        return "Nothing found.";
    }

    /** Whether {@code text} contains {@code needle}, both compared without case. */
    protected static boolean matches(String text, String needle) {
        return needle.isEmpty() || text.toLowerCase(Locale.ROOT).contains(needle);
    }

    /** The row the keyboard has highlighted, or -1 while only the mouse is in use. */
    private int cursor = -1;
    private final Glass.Pick cursorPane = new Glass.Pick();

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    @Override
    public void initGui() {
        super.initGui();
        Keyboard.enableRepeatEvents(true);
    }

    @Override
    public void onGuiClosed() {
        Keyboard.enableRepeatEvents(false);
        super.onGuiClosed();
    }

    private Rect window() {
        int w = Math.min(width - 2 * Metrics.SCREEN_MARGIN, MAX_W);
        int h = Math.min(height - 2 * Metrics.SCREEN_MARGIN, MAX_H);
        return new Rect((width - w) / 2, (height - h) / 2, w, h);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        hits.clear();
        Ui.drawBehind(parent, this, partialTicks);
        drawDefaultBackground();
        Rect win = window();
        Ui.window(win, HEADER);
        fontRenderer.drawStringWithShadow(title(), win.x() + Metrics.PAD, win.y() + Metrics.PAD, 0xFFFFFFFF);
        Rect field = new Rect(win.x() + Metrics.PAD, win.y() + 20, win.width() - 34, 14);
        Ui.field(field, search, true, null);
        Rect close = new Rect(win.x() + win.width() - 22, win.y() + 18, 16, 16);
        Ui.closeButton(close, close.contains(mouseX, mouseY));
        hits.add(new Object[] {close, (Runnable) () -> mc.displayGuiScreen(parent)});

        String needle = search.text().toLowerCase(Locale.ROOT).strip();
        List<T> shown = entries(needle);
        int rowH = rowHeight();
        Rect list = new Rect(win.x() + 4, win.y() + HEADER + 4, win.width() - 8, win.height() - HEADER - 8);
        Ui.content(list);
        scroller.layout(list, shown.size() * rowH, rowH);
        Draw.scissor(list);
        int rowWidth = list.width() - (scroller.max() > 0 ? Metrics.SCROLL_W + 2 : 0);
        T hovered = null;
        for (int i = 0; i < shown.size(); i++) {
            T entry = shown.get(i);
            int y = list.y() + i * rowH - scroller.offset;
            if (y + rowH < list.y() || y > list.y() + list.height()) {
                continue;
            }
            Rect row = new Rect(list.x(), y, rowWidth, rowH);
            if (i == cursor) {
                Ui.keyHighlight(row, cursorPane, i, 1);
            } else if (row.contains(mouseX, mouseY) && list.contains(mouseX, mouseY)) {
                Draw.hoverOverlay(row);
            }
            drawRow(row, entry);
            if (RewardTablesScreen.clip(row, list).contains(mouseX, mouseY)) {
                hovered = entry;
            }
            hits.add(new Object[] {RewardTablesScreen.clip(row, list), (Runnable) () -> {
                mc.displayGuiScreen(parent);
                picked(entry);
            }});
        }
        Draw.unscissor();
        if (shown.isEmpty()) {
            Draw.emptyState(list, emptyMessage(needle), Ui.palette());
        }
        scroller.draw();
        List<String> tip = hovered == null ? List.of() : rowTooltip(hovered);
        if (!tip.isEmpty()) {
            drawHoveringText(tip, mouseX, mouseY);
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
        if (!window().contains(mouseX, mouseY)) {
            mc.displayGuiScreen(parent);
        }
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
            mc.displayGuiScreen(parent);
        } else if (keyCode == Keyboard.KEY_UP || keyCode == Keyboard.KEY_DOWN) {
            List<T> shown = entries(search.text().toLowerCase(Locale.ROOT).strip());
            if (!shown.isEmpty()) {
                int step = keyCode == Keyboard.KEY_UP ? -1 : 1;
                cursor = cursor < 0 ? (step > 0 ? 0 : shown.size() - 1) : Math.max(0, Math.min(shown.size() - 1, cursor + step));
                int rowH = rowHeight();
                int view = window().height() - HEADER - 8;
                int top = cursor * rowH;
                scroller.offset = Math.max(Math.min(scroller.offset, top), top + rowH - view);
            }
        } else if ((keyCode == Keyboard.KEY_RETURN || keyCode == Keyboard.KEY_NUMPADENTER) && cursor >= 0) {
            List<T> shown = entries(search.text().toLowerCase(Locale.ROOT).strip());
            if (cursor < shown.size()) {
                T entry = shown.get(cursor);
                mc.displayGuiScreen(parent);
                picked(entry);
            }
        } else {
            // Typing edits the search again, so the highlight is dropped with the old results.
            cursor = -1;
            RewardTablesScreen.typeInto(search, typed, keyCode, false);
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
