/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.client;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.init.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import com.levviata.reflib.gui.Rect;
import com.levviata.reflibquests.model.CellSort;
import com.levviata.reflibquests.theme.Tok;

/**
 * Shared frame of every grid selector: window, header, preview box, List Mode button, search bar, Sort by and Sort by
 * Mod buttons, scrolling grid, Accept and Cancel. A selector only supplies its cells and what each part looks like;
 * everything else (layout, sorting, scrolling, search, window widening for long headers, click and key routing) lives
 * here.
 *
 * @param <C> what one cell of the grid holds
 */
@SideOnly(Side.CLIENT)
abstract class SelectorBase<C> extends GuiScreen {

    static final int W = 185;
    /** The space between the parts of the window: under the title bar, between the rows, above the buttons and below them. */
    static final int GAP = 5;
    static final int TITLE = 18;
    static final int H = 207;
    static final int BASE_COLS = 9;
    static final int CELL = 18;
    static final Rect PREVIEW = new Rect(7, TITLE + GAP, 32, 32);
    static final Rect MODE = new Rect(7, 61, 20, 20);
    static final Rect SEARCH = new Rect(29, 63, 100, 16);
    static final Rect SORT = new Rect(133, 61, 20, 20);
    static final Rect SORT_MOD = new Rect(155, 61, 20, 20);
    /** The one 1 pixel frame around the grid and its scroll bar. */
    static final Rect FRAME0 = new Rect(3, MODE.y() + MODE.height() + GAP, 178, 91);
    /** What the frame holds: the cells on the left, the scroll bar on the right. */
    static final Rect GRID0 = new Rect(FRAME0.x() + 1, FRAME0.y() + 1, 165, FRAME0.height() - 2);
    static final Rect TRACK0 = new Rect(GRID0.x() + GRID0.width(), FRAME0.y() + 1, 11, FRAME0.height() - 2);
    static final Rect ACCEPT0 = new Rect(50, FRAME0.y() + FRAME0.height() + GAP, 62, 20);
    static final Rect CANCEL0 = new Rect(117, FRAME0.y() + FRAME0.height() + GAP, 62, 20);

    static int text() {
        return Theme.color(Tok.TEXT);
    }

    static int bg() {
        return Theme.chrome(0xFF3B4252);
    }

    static int panel() {
        return Theme.chrome(0xFF2E3440);
    }

    static int dark() {
        return Theme.chrome(0xFF1C1F27);
    }

    static int light() {
        return Theme.chrome(0xFF495366);
    }

    protected final GuiScreen parent;
    protected final TextEditor search = new TextEditor("", 60);
    protected boolean searchFocused = true;
    /** Index of the current List Mode, 0 .. modeCount() - 1. */
    protected int mode;
    protected int scroll;

    private boolean dragging;
    private List<C> shown = new ArrayList<>();
    private String shownFor = null;
    private C hovered;
    private boolean hoverMode;
    private boolean hoverSort;
    private boolean hoverSortMod;
    /** Whether the current cells come from several mods; the Sort by Mod button only shows then. */
    private boolean severalMods;
    private String modsFor = null;

    protected SelectorBase(GuiScreen parent) {
        this.parent = parent;
    }

    // ------------------------------------------------------------------ what a selector supplies

    /** Header text, may use colour codes. Also decides how wide the window gets. */
    protected abstract String titleText();

    /** Cells for the current mode; {@code needle} is the lower-cased, stripped search text. */
    protected abstract List<C> buildCells(String needle);

    /** Number of entries in the current mode before searching, shown in the List Mode tooltip. */
    protected abstract int totalCount();

    /** Name of the current List Mode for the tooltip. */
    protected abstract String modeName();

    /** Draws the List Mode icon inside the 20x20 button at {@code b}. */
    protected abstract void drawModeIcon(Rect b);

    /** Draws one cell's content; {@code (cx, cy)} is the top-left of the 18x18 cell, content area starts at +1. */
    protected abstract void drawCell(C cell, int cx, int cy);

    /** Tooltip for a hovered cell. */
    protected abstract void drawCellTooltip(C cell, int mouseX, int mouseY);

    /** A cell was clicked. */
    protected abstract void select(C cell);

    /** Accept was pressed (button or Enter). Must leave this screen. */
    protected abstract void accept();

    /** Draws the contents of the preview box (the box itself is drawn here). */
    protected abstract void drawPreview(Rect p);

    /** The name this selector's sort choices are remembered under. */
    protected abstract String sortName();

    /** What a cell is sorted by. */
    protected abstract CellSort.Key sortKey(C cell);

    // ------------------------------------------------------------------ optional hooks

    /** Number of List Modes; clicking the mode button cycles through them when more than one. */
    protected int modeCount() {
        return 1;
    }

    protected boolean showPreview() {
        return true;
    }

    /** False for a selector that never has a preview: the controls move up and the grid grows into the space. */
    protected boolean previewSpace() {
        return true;
    }

    /** Changes when the unsearched cells do; override when they depend on more than the List Mode. */
    protected String dataKey() {
        return String.valueOf(mode);
    }

    /** Forces the cells to be rebuilt on the next frame. */
    protected void invalidate() {
        shownFor = null;
        modsFor = null;
    }

    /** Extra widgets between the preview and the List Mode button. */
    protected void drawExtras(Rect win, int mouseX, int mouseY) {
    }

    /** Clicks on those extra widgets; return true if the click was used. */
    protected boolean clickExtras(Rect win, int mouseX, int mouseY) {
        return false;
    }

    /** Tooltip of an extra widget; return true if one was drawn. */
    protected boolean drawExtraTooltip(int mouseX, int mouseY) {
        return false;
    }

    /** True when every key press goes to the search bar (no other text field exists). */
    protected boolean searchOnly() {
        return false;
    }

    /** Key press while the search bar is not focused. */
    protected void typeExtras(char typed, int keyCode) {
    }

    protected final C hovered() {
        return hovered;
    }

    // ------------------------------------------------------------------ layout

    protected final int extra() {
        int need = fontRenderer.getStringWidth(titleText()) + 14 - W;
        return need <= 0 ? 0 : (need + CELL - 1) / CELL * CELL;
    }

    protected final int cols() {
        return BASE_COLS + extra() / CELL;
    }

    /** How far the List Mode button, search bar and grid move up when there is no preview space. */
    private int lift() {
        return previewSpace() && showPreview() ? 0 : MODE.y() - PREVIEW.y();
    }

    private Rect modeR() {
        return new Rect(MODE.x(), MODE.y() - lift(), MODE.width(), MODE.height());
    }

    private Rect searchR() {
        return new Rect(SEARCH.x(), SEARCH.y() - lift(), SEARCH.width(), SEARCH.height());
    }

    private Rect sortR() {
        return new Rect(SORT.x(), SORT.y() - lift(), SORT.width(), SORT.height());
    }

    private Rect sortModR() {
        return new Rect(SORT_MOD.x(), SORT_MOD.y() - lift(), SORT_MOD.width(), SORT_MOD.height());
    }

    protected final Rect frameR() {
        return new Rect(FRAME0.x(), FRAME0.y() - lift(), FRAME0.width() + extra(), FRAME0.height() + lift());
    }

    protected final Rect gridR() {
        return new Rect(GRID0.x(), GRID0.y() - lift(), GRID0.width() + extra(), GRID0.height() + lift());
    }

    protected final Rect trackR() {
        return new Rect(TRACK0.x() + extra(), TRACK0.y() - lift(), TRACK0.width(), TRACK0.height() + lift());
    }

    protected final Rect acceptR() {
        return new Rect(ACCEPT0.x() + extra(), ACCEPT0.y(), ACCEPT0.width(), ACCEPT0.height());
    }

    protected final Rect cancelR() {
        return new Rect(CANCEL0.x() + extra(), CANCEL0.y(), CANCEL0.width(), CANCEL0.height());
    }

    protected final Rect win() {
        return new Rect((width - W - extra()) / 2, (height - H) / 2, W + extra(), H);
    }

    protected static Rect at(Rect win, Rect r) {
        return new Rect(win.x() + r.x(), win.y() + r.y(), r.width(), r.height());
    }

    private int viewHeight() {
        return gridR().height() - 1;
    }

    private int maxScroll(List<C> list) {
        int rows = (list.size() + cols() - 1) / cols();
        return Math.max(0, rows * CELL + 2 - viewHeight());
    }

    private List<C> cells() {
        String data = dataKey();
        if (!data.equals(modsFor)) {
            modsFor = data;
            severalMods = CellSort.severalMods(buildCells("").stream().map(this::sortKey).toList());
        }
        ClientPrefs.SortChoice sort = ClientPrefs.sortOf(sortName());
        String key = data + "|" + sort + "|" + search.text();
        if (key.equals(shownFor)) {
            return shown;
        }
        shownFor = key;
        List<C> found = buildCells(search.text().toLowerCase(Locale.ROOT).strip());
        shown = CellSort.sort(found, this::sortKey, sort.order(), sort.byMod() && severalMods);
        scroll = 0;
        return shown;
    }

    private void drawSortButtons(Rect win, int mouseX, int mouseY) {
        ClientPrefs.SortChoice sort = ClientPrefs.sortOf(sortName());
        Rect sb = at(win, sortR());
        hoverSort = sb.contains(mouseX, mouseY);
        button(sb, hoverSort);
        drawButtonText(sb, sort.order() == CellSort.Order.NONE ? "NaN" : sort.order() == CellSort.Order.AZ ? "A^" : "Z^");
        hoverSortMod = false;
        if (severalMods) {
            Rect mb = at(win, sortModR());
            hoverSortMod = mb.contains(mouseX, mouseY);
            button(mb, hoverSortMod);
            if (sort.byMod()) {
                renderItem(new ItemStack(Blocks.END_PORTAL_FRAME), mb.x() + 2, mb.y() + 2);
            } else {
                drawButtonText(mb, "NaN");
            }
        }
    }

    private void drawButtonText(Rect b, String text) {
        fontRenderer.drawStringWithShadow(text, b.x() + (b.width() - fontRenderer.getStringWidth(text)) / 2, b.y() + 6, text());
    }

    private static String orderName(CellSort.Order order) {
        return switch (order) {
            case NONE -> "None";
            case AZ -> "Alphabetical";
            case ZA -> "Reverse alphabetical";
        };
    }

    // ------------------------------------------------------------------ drawing helpers

    /** The tooltip of a plain id: the id itself, and the game's name under vanilla ones. */
    static List<String> idTooltip(String id) {
        return id.startsWith("minecraft:") ? List.of(idTitle(id), "\u00a79\u00a7oMinecraft") : List.of(idTitle(id));
    }

    /** The item written {@code namespace:name[:damage]}, or a barrier when there is no such item. */
    static ItemStack itemOf(String spec) {
        String[] parts = spec.split(":");
        Item item = Item.getByNameOrId(parts.length > 1 ? parts[0] + ":" + parts[1] : spec);
        if (item == null) {
            return new ItemStack(Blocks.BARRIER);
        }
        return new ItemStack(item, 1, parts.length > 2 ? Integer.parseInt(parts[2]) : 0);
    }

    /** A single letter in the middle of a cell, standing in for an icon. */
    protected final void drawLetter(String letter, int cx, int cy) {
        fontRenderer.drawStringWithShadow(letter, cx + (CELL - fontRenderer.getStringWidth(letter)) / 2 + 1, cy + 5, text());
    }

    /** A single letter at double size in the middle of the preview box. */
    protected final void drawLetterBig(Rect p, String letter) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(p.x() + p.width() / 2 - fontRenderer.getStringWidth(letter) + 1, p.y() + 9, 0);
        GlStateManager.scale(2, 2, 1);
        fontRenderer.drawStringWithShadow(letter, 0, 0, text());
        GlStateManager.popMatrix();
    }

    static void box(int x, int y, int w, int h, int fill, int topLeft, int bottomRight) {
        Gui.drawRect(x, y, x + w, y + h, fill);
        Gui.drawRect(x, y, x + w, y + 1, topLeft);
        Gui.drawRect(x, y, x + 1, y + h, topLeft);
        Gui.drawRect(x, y + h - 1, x + w, y + h, bottomRight);
        Gui.drawRect(x + w - 1, y, x + w, y + h, bottomRight);
    }

    static void button(Rect r, boolean hover) {
        Gui.drawRect(r.x(), r.y(), r.x() + r.width(), r.y() + r.height(), 0xFF000000);
        box(r.x() + 1, r.y() + 1, r.width() - 2, r.height() - 2, bg(), Theme.chrome(0xFF4F5666), Theme.chrome(0xFF2F3645));
        if (hover) {
            int x = r.x() + 1;
            int y = r.y() + 1;
            int w = r.width() - 2;
            int h = r.height() - 2;
            Gui.drawRect(x, y, x + w, y + 1, 0xFFFFFFFF);
            Gui.drawRect(x, y + h - 1, x + w, y + h, 0xFFFFFFFF);
            Gui.drawRect(x, y, x + 1, y + h, 0xFFFFFFFF);
            Gui.drawRect(x + w - 1, y, x + w, y + h, 0xFFFFFFFF);
        }
    }

    protected final void field(Rect r, TextEditor edit, boolean focused, String placeholder) {
        box(r.x(), r.y(), r.width(), r.height(), 0xFF5E81AC, 0xFF506E93, 0xFF739ED2);
        String text = edit.text();
        int x = r.x() + 4;
        int y = r.y() + 4;
        int room = r.width() - 8;
        if (text.isEmpty() && !focused && placeholder != null) {
            fontRenderer.drawString("§o" + placeholder, x, y, 0xFF97ADC9);
            return;
        }
        int caret = Math.min(edit.caret(), text.length());
        int first = 0;
        while (first < caret && fontRenderer.getStringWidth(text.substring(first, caret)) > room - 6) {
            first++;
        }
        String visible = fontRenderer.trimStringToWidth(text.substring(first), room);
        if (edit.hasSelection() && focused) {
            int s0 = Math.max(first, edit.selStart());
            int s1 = Math.min(first + visible.length(), edit.selEnd());
            if (s1 > s0) {
                Gui.drawRect(x + fontRenderer.getStringWidth(text.substring(first, s0)), r.y() + 2,
                        x + fontRenderer.getStringWidth(text.substring(first, s1)), r.y() + r.height() - 2, 0xAA3A6FD0);
            }
        }
        fontRenderer.drawString(visible, x, y, text());
        if (focused && (System.currentTimeMillis() / 500) % 2 == 0) {
            int cx = x + fontRenderer.getStringWidth(text.substring(first, Math.max(first, caret)));
            fontRenderer.drawString("_", cx, y, text());
        }
    }

    /** Colours {@code namespace:path} the way every selector header and tooltip shows an id. */
    static String idTitle(String id) {
        int colon = id.indexOf(':');
        return colon < 0 ? "§e" + id : "§6" + id.substring(0, colon + 1) + "§e" + id.substring(colon + 1);
    }

    protected final void renderItem(ItemStack stack, int x, int y) {
        RenderHelper.enableGUIStandardItemLighting();
        itemRender.renderItemAndEffectIntoGUI(stack, x, y);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.disableLighting();
    }

    /** An item at double size filling the preview box. */
    protected final void renderItemBig(Rect p, ItemStack stack) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(p.x() + 0, p.y() + 0, 0);
        GlStateManager.scale(2, 2, 1);
        RenderHelper.enableGUIStandardItemLighting();
        itemRender.renderItemAndEffectIntoGUI(stack, 0, 0);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.popMatrix();
        GlStateManager.disableLighting();
    }

    private int thumbHeight(List<C> list) {
        int content = (list.size() + cols() - 1) / cols() * CELL + 2;
        int room = trackR().height() - 4;
        return Math.max(7, Math.min(room, room * viewHeight() / Math.max(1, content)));
    }

    private void drawScrollBar(Rect win, List<C> list) {
        Rect t = at(win, trackR());
        Gui.drawRect(t.x(), t.y(), t.x() + t.width(), t.y() + t.height(), panel());
        int max = maxScroll(list);
        int th = thumbHeight(list);
        int travel = t.height() - 4 - th;
        int ty = t.y() + 2 + (max == 0 ? 0 : travel * scroll / max);
        int tx = t.x() + 2;
        Gui.drawRect(tx, ty, tx + 7, ty + th, Theme.chrome(0xFF313745));
        Gui.drawRect(tx, ty, tx + 7, ty + 1, 0xFF5E6B84);
        Gui.drawRect(tx, ty + 1, tx + 6, ty + th - 1, Theme.chrome(0xFF434C5E));
    }

    private void dragTo(int mouseY) {
        List<C> list = cells();
        Rect t = at(win(), trackR());
        int th = thumbHeight(list);
        int travel = Math.max(1, t.height() - 4 - th);
        double f = (mouseY - t.y() - 2 - th / 2.0) / travel;
        scroll = (int) Math.round(Math.max(0, Math.min(1, f)) * maxScroll(list));
    }

    // ------------------------------------------------------------------ screen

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

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        if (parent != null) {
            parent.drawScreen(-1000, -1000, partialTicks);
        }
        drawDefaultBackground();
        Rect win = win();
        int wx = win.x();
        int wy = win.y();
        hovered = null;
        hoverMode = false;
        List<C> list = cells();
        scroll = Math.max(0, Math.min(maxScroll(list), scroll));

        final int ww = W + extra();
        Ui.window(new Rect(wx, wy, ww, H), TITLE);

        String title = titleText();
        fontRenderer.drawString(fontRenderer.trimStringToWidth(title, ww - 14), wx + 7, wy + 6, text());

        if (showPreview()) {
            Rect p = at(win, PREVIEW);
            box(p.x(), p.y(), p.width(), p.height(), panel(), dark(), light());
            drawPreview(p);
        }

        drawExtras(win, mouseX, mouseY);

        Rect mb = at(win, modeR());
        hoverMode = mb.contains(mouseX, mouseY);
        button(mb, hoverMode);
        drawModeIcon(mb);
        field(at(win, searchR()), search, searchFocused, "Search...");
        drawSortButtons(win, mouseX, mouseY);

        Rect frame = at(win, frameR());
        Ui.content(new Rect(frame.x() + 1, frame.y() + 1, frame.width() - 2, frame.height() - 2));
        Rect view = at(win, gridR());
        RewardTablesScreen.scissor(mc, view);
        int first = Math.max(0, (scroll - 2) / CELL);
        int last = Math.min((list.size() + cols() - 1) / cols() - 1, (scroll + view.height()) / CELL + 1);
        for (int r = first; r <= last; r++) {
            for (int c = 0; c < cols(); c++) {
                int index = r * cols() + c;
                if (index >= list.size()) {
                    break;
                }
                C cell = list.get(index);
                int cx = wx + 5 + c * CELL;
                int cy = view.y() + 1 + r * CELL - scroll;
                box(cx, cy, CELL, CELL, panel(), dark(), light());
                drawCell(cell, cx, cy);
                if (view.contains(mouseX, mouseY) && mouseX >= cx && mouseX < cx + CELL && mouseY >= cy && mouseY < cy + CELL) {
                    Gui.drawRect(cx + 1, cy + 1, cx + CELL - 1, cy + CELL - 1, 0x40FFFFFF);
                    hovered = cell;
                }
            }
        }
        RewardTablesScreen.unscissor();
        drawScrollBar(win, list);
        Ui.bevel(frame, light(), dark());

        for (Rect r : new Rect[] {acceptR(), cancelR()}) {
            Rect b = at(win, r);
            boolean accept = r.x() == acceptR().x();
            button(b, b.contains(mouseX, mouseY));
            String icon = accept ? "textures/icons/accept.png" : "textures/icons/cancel.png";
            if (!Ui.icon(Ui.LIBRARY, icon, b.x() + 4, b.y() + 2, 16, 16, 0xFFFFFFFF)) {
                fontRenderer.drawStringWithShadow(accept ? "✔" : "✘", b.x() + 8, b.y() + (b.height() - 8) / 2, accept ? 0xFF98C600 : 0xFFFF3F27);
            }
            fontRenderer.drawStringWithShadow(accept ? "Accept" : "Cancel", b.x() + 22, b.y() + (b.height() - 8) / 2, b.contains(mouseX, mouseY) ? 0xFFEBCB8B : text());
        }

        if (at(win, acceptR()).contains(mouseX, mouseY)) {
            drawHoveringText("§7[⇧ + Enter]", mouseX, mouseY);
        } else if (at(win, cancelR()).contains(mouseX, mouseY)) {
            drawHoveringText("§7[ESC]", mouseX, mouseY);
        } else if (drawExtraTooltip(mouseX, mouseY)) {
            return;
        } else if (hoverMode) {
            drawHoveringText(java.util.List.of("List Mode", "§7" + modeName() + " §8[" + totalCount() + "]"), mouseX, mouseY);
        } else if (hoverSort) {
            drawHoveringText(java.util.List.of("Sort by", "§7" + orderName(ClientPrefs.sortOf(sortName()).order())), mouseX, mouseY);
        } else if (hoverSortMod) {
            drawHoveringText(java.util.List.of("Sort by Mod", ClientPrefs.sortOf(sortName()).byMod() ? "§7Mod ID" : "§7None"), mouseX, mouseY);
        } else if (hovered != null) {
            drawCellTooltip(hovered, mouseX, mouseY);
        }
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
        Rect win = win();
        if (button != 0) {
            return;
        }
        if (!win.contains(mouseX, mouseY)) {
            mc.displayGuiScreen(parent);
            return;
        }
        if (at(win, acceptR()).contains(mouseX, mouseY)) {
            accept();
        } else if (at(win, cancelR()).contains(mouseX, mouseY)) {
            mc.displayGuiScreen(parent);
        } else if (clickExtras(win, mouseX, mouseY)) {
            return;
        } else if (at(win, modeR()).contains(mouseX, mouseY)) {
            if (modeCount() > 1) {
                mode = (mode + 1) % modeCount();
                scroll = 0;
            }
        } else if (at(win, searchR()).contains(mouseX, mouseY)) {
            searchFocused = true;
        } else if (at(win, sortR()).contains(mouseX, mouseY)) {
            ClientPrefs.SortChoice sort = ClientPrefs.sortOf(sortName());
            ClientPrefs.setSort(sortName(), new ClientPrefs.SortChoice(sort.order().next(), sort.byMod()));
        } else if (severalMods && at(win, sortModR()).contains(mouseX, mouseY)) {
            ClientPrefs.SortChoice sort = ClientPrefs.sortOf(sortName());
            ClientPrefs.setSort(sortName(), new ClientPrefs.SortChoice(sort.order(), !sort.byMod()));
        } else if (at(win, trackR()).contains(mouseX, mouseY)) {
            dragging = true;
            dragTo(mouseY);
        } else if (at(win, gridR()).contains(mouseX, mouseY) && maxScroll(cells()) > 0) {
            // Dragging the grid scrolls it; the cell under the press is only picked if the button comes up without a drag.
            pendingCell = hovered;
            gridDrag.press(mouseY);
        } else if (hovered != null) {
            select(hovered);
        }
    }

    private final DragScroll gridDrag = new DragScroll();
    private C pendingCell;

    @Override
    protected void mouseClickMove(int mouseX, int mouseY, int button, long timeSinceLastClick) {
        if (dragging) {
            dragTo(mouseY);
        } else if (gridDrag.pressed()) {
            int moved = gridDrag.drag(mouseY, 1);
            if (moved != 0) {
                scroll = Math.max(0, Math.min(maxScroll(cells()), scroll + moved));
            }
        }
    }

    @Override
    protected void mouseReleased(int mouseX, int mouseY, int state) {
        dragging = false;
        if (gridDrag.pressed()) {
            boolean dragged = gridDrag.release();
            C cell = pendingCell;
            pendingCell = null;
            if (!dragged && cell != null) {
                select(cell);
            }
        }
    }

    @Override
    protected void keyTyped(char typed, int keyCode) throws IOException {
        if (keyCode == Keyboard.KEY_ESCAPE) {
            mc.displayGuiScreen(parent);
        } else if (keyCode == Keyboard.KEY_RETURN || keyCode == Keyboard.KEY_NUMPADENTER) {
            accept();
        } else if (searchFocused || searchOnly()) {
            searchFocused = true;
            RewardTablesScreen.typeInto(search, typed, keyCode, false);
        } else {
            typeExtras(typed, keyCode);
        }
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0) {
            scroll -= (wheel > 0 ? 1 : -1) * CELL;
            scroll = Math.max(0, Math.min(maxScroll(cells()), scroll));
        }
    }
}
