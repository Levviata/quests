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

    static final int W = 188;
    /** The space between the parts of the window: under the title bar, between the rows, above the buttons and below them. */
    static final int GAP = 5;
    static final int TITLE = 18;
    static final int H = 207;
    static final int BASE_COLS = 9;
    static final int CELL = 18;
    static final Rect PREVIEW = new Rect(7, TITLE + GAP, 32, 32);
    static final Rect MODE = new Rect(7, 61, 20, 20);
    static final Rect SEARCH = new Rect(29, 63, 102, 16);
    static final Rect SORT = new Rect(133, 61, 20, 20);
    static final Rect SORT_MOD = new Rect(155, 61, 20, 20);
    /** The one 1 pixel frame around the grid and its scroll bar. */
    static final Rect FRAME0 = new Rect(3, MODE.y() + MODE.height() + GAP, 181, 91);
    /** What the frame holds: the cells on the left, the scroll bar on the right. */
    static final Rect GRID0 = new Rect(FRAME0.x() + 1, FRAME0.y() + 1, 165, FRAME0.height() - 2);
    static final Rect TRACK0 = new Rect(GRID0.x() + GRID0.width(), FRAME0.y() + 1, com.levviata.reflib.gui.Metrics.SCROLL_W, FRAME0.height() - 2);
    static final Rect ACCEPT0 = new Rect(44, FRAME0.y() + FRAME0.height() + GAP, Ui.DIALOG_W, Ui.DIALOG_H);
    static final Rect CANCEL0 = new Rect(114, FRAME0.y() + FRAME0.height() + GAP, Ui.DIALOG_W, Ui.DIALOG_H);

    static int text() {
        return Theme.color(Tok.TEXT);
    }

    /** The fill behind a cell or the showcase where the theme has no glass: the theme's panel fill. */
    static int panel() {
        return Theme.color(Tok.PANEL_FILL);
    }

    /** The shadow edge of a bevel: the theme's box border. */
    static int dark() {
        return Theme.color(Tok.BOX_BORDER);
    }

    /** The lit edge of a bevel: the panel fill lifted towards white. */
    static int light() {
        int c = Theme.color(Tok.PANEL_FILL);
        return 0xFF000000 | lift(c >> 16 & 255) << 16 | lift(c >> 8 & 255) << 8 | lift(c & 255);
    }

    private static int lift(int channel) {
        return channel + (255 - channel) * 3 / 10;
    }

    /** The glass pane under the keyboard-highlighted cell, rolled again whenever the highlight moves. */
    private final Glass.Pick cursorPane = new Glass.Pick();

    protected final GuiScreen parent;
    protected final TextEditor search = new TextEditor("", 60);
    protected boolean searchFocused = true;
    /** The cell the keyboard has highlighted, or -1 while only the mouse is in use. */
    private int cursor = -1;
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

    /** Whether this selector has the ID button. */
    protected boolean takesId() {
        return false;
    }

    /**
     * Selects what {@code typed} (stripped, not empty) names, switching the List Mode if it takes that. Returns false, and
     * changes nothing, when it names nothing in the lists.
     */
    protected boolean pickId(String typed) {
        return false;
    }

    /** Whether typed text names {@code id}: capitals don't matter and {@code minecraft:} may be left out. */
    static boolean sameId(String typed, String id) {
        return typed.equalsIgnoreCase(id) || ("minecraft:" + typed).equalsIgnoreCase(id);
    }

    /** The cell {@code typed} names: one written exactly like that first, else by {@link #sameId}; null when none. */
    static <T> T findId(List<T> cells, java.util.function.Function<T, String> id, String typed) {
        for (T cell : cells) {
            if (typed.equals(id.apply(cell))) {
                return cell;
            }
        }
        for (T cell : cells) {
            if (sameId(typed, id.apply(cell))) {
                return cell;
            }
        }
        return null;
    }

    /** Number of List Modes; clicking the mode button cycles through them when more than one. */
    protected int modeCount() {
        return 1;
    }

    protected boolean showPreview() {
        return true;
    }

    /** True when the preview box holds an item, so it is drawn as an inventory slot like the grid cells. Every selector does, but an image or a fluid texture. */
    protected boolean previewIsSlot() {
        return true;
    }

    /** False for a selector that never has a preview: the controls move up and the grid grows into the space. */
    protected boolean previewSpace() {
        return true;
    }

    /** The text of a button that takes the place of the Sort by button, or null to keep Sort by. */
    protected String sortButtonLabel() {
        return null;
    }

    protected List<String> sortButtonTooltip() {
        return List.of();
    }

    protected void sortButtonClicked() {}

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

    /** Right of the preview box; without one, in the place of the Sort by Mod button. */
    private Rect idR() {
        if (lift() != 0) {
            return sortModR();
        }
        return new Rect(PREVIEW.x() + PREVIEW.width() + 4, PREVIEW.y() + (PREVIEW.height() - MODE.height()) / 2,
                MODE.width(), MODE.height());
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
        String key = data + "|" + sort + "|" + search.text() + "|" + sortButtonLabel();
        if (key.equals(shownFor)) {
            return shown;
        }
        shownFor = key;
        List<C> found = buildCells(search.text().toLowerCase(Locale.ROOT).strip());
        shown = CellSort.sort(found, this::sortKey, sortButtonLabel() != null ? CellSort.Order.NONE : sort.order(), sort.byMod() && severalMods);
        scroll = 0;
        return shown;
    }

    private void drawSortButtons(Rect win, int mouseX, int mouseY) {
        ClientPrefs.SortChoice sort = ClientPrefs.sortOf(sortName());
        Rect sb = at(win, sortR());
        hoverSort = sb.contains(mouseX, mouseY);
        button(sb, hoverSort);
        drawButtonText(sb, sortButtonLabel() != null ? sortButtonLabel()
                : sort.order() == CellSort.Order.NONE ? "NaN" : sort.order() == CellSort.Order.AZ ? "A^" : "Z^");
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

    /** The selector buttons are the shared themed buttons, so they follow the theme like every other screen's buttons. */
    static void button(Rect r, boolean hover) {
        Ui.vanillaButton(r, hover);
    }

    protected final void field(Rect r, TextEditor edit, boolean focused, String placeholder) {
        Ui.field(r, edit, focused, placeholder);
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

    /** An item scaled up to fill the inside of the preview box, touching its sides without covering the border. */
    protected final void renderItemBig(Rect p, ItemStack stack) {
        final int inset = 2;
        float scale = (p.width() - 2 * inset) / 16f;
        GlStateManager.pushMatrix();
        GlStateManager.translate(p.x() + inset, p.y() + inset, 0);
        GlStateManager.scale(scale, scale, 1);
        RenderHelper.enableGUIStandardItemLighting();
        itemRender.renderItemAndEffectIntoGUI(stack, 0, 0);
        RenderHelper.disableStandardItemLighting();
        GlStateManager.popMatrix();
        GlStateManager.disableLighting();
    }

    private int contentHeight(List<C> list) {
        return (list.size() + cols() - 1) / cols() * CELL + 2;
    }

    private int thumbHeight(List<C> list) {
        return com.levviata.reflib.gui.Metrics.thumbHeight(viewHeight(), contentHeight(list), trackR().height() - 4);
    }

    private void drawScrollBar(Rect win, List<C> list) {
        Ui.scrollTrack(at(win, trackR()), scroll, viewHeight(), contentHeight(list), dragging);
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
        Ui.drawBehind(parent, this, partialTicks);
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
            if (previewIsSlot()) {
                Ui.slot(p);
            } else {
                Glass.fill(p, Glass.pane(Glass.PLAIN), panel());
                Ui.bevel(p, light(), dark());
            }
            drawPreview(p);
        }

        drawExtras(win, mouseX, mouseY);

        Rect mb = at(win, modeR());
        hoverMode = mb.contains(mouseX, mouseY);
        button(mb, hoverMode);
        drawModeIcon(mb);
        field(at(win, searchR()), search, searchFocused, "Search...");
        drawSortButtons(win, mouseX, mouseY);
        boolean hoverId = false;
        if (takesId()) {
            Rect id = at(win, idR());
            hoverId = id.contains(mouseX, mouseY);
            button(id, hoverId);
            drawButtonText(id, "ID");
        }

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
                Rect cellBox = new Rect(cx, cy, CELL, CELL);
                boolean over = view.contains(mouseX, mouseY) && cellBox.contains(mouseX, mouseY);
                Ui.slot(cellBox);
                if (index == cursor) {
                    Ui.keyHighlight(cellBox, cursorPane, index, 2);
                }
                drawCell(cell, cx, cy);
                if (over) {
                    Ui.slotHover(cellBox);
                    hovered = cell;
                }
            }
        }
        RewardTablesScreen.unscissor();
        if (list.isEmpty()) {
            com.levviata.reflib.gui.Draw.emptyState(view, search.text().isBlank() ? "Nothing to show." : "Nothing found.", Ui.palette());
        }
        drawScrollBar(win, list);
        Ui.bevel(frame, light(), dark());

        for (Rect r : new Rect[] {acceptR(), cancelR()}) {
            Rect b = at(win, r);
            boolean accept = r.x() == acceptR().x();
            Ui.dialogButton(b, accept, b.contains(mouseX, mouseY));
        }

        if (at(win, acceptR()).contains(mouseX, mouseY)) {
            drawHoveringText("§7[Enter]", mouseX, mouseY);
        } else if (at(win, cancelR()).contains(mouseX, mouseY)) {
            drawHoveringText("§7[ESC]", mouseX, mouseY);
        } else if (drawExtraTooltip(mouseX, mouseY)) {
            return;
        } else if (hoverId) {
            drawHoveringText("ID", mouseX, mouseY);
        } else if (hoverMode) {
            drawHoveringText(java.util.List.of("List Mode", "§7" + modeName() + " §8[" + totalCount() + "]"), mouseX, mouseY);
        } else if (hoverSort) {
            drawHoveringText(sortButtonLabel() != null ? sortButtonTooltip()
                    : java.util.List.of("Sort by", "§7" + orderName(ClientPrefs.sortOf(sortName()).order())), mouseX, mouseY);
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
        } else if (takesId() && at(win, idR()).contains(mouseX, mouseY)) {
            mc.displayGuiScreen(QuickPromptScreen.id(this, this::pickId));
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
            if (sortButtonLabel() != null) {
                sortButtonClicked();
                scroll = 0;
            } else {
                ClientPrefs.SortChoice sort = ClientPrefs.sortOf(sortName());
                ClientPrefs.setSort(sortName(), new ClientPrefs.SortChoice(sort.order().next(), sort.byMod()));
            }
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
        } else if (arrowKey(keyCode)) {
            return;
        } else if (keyCode == Keyboard.KEY_SPACE && cursor >= 0 && cursor < cells().size()) {
            select(cells().get(cursor));
        } else if (searchFocused || searchOnly()) {
            searchFocused = true;
            // Typing goes back to editing the search, so the highlight is dropped.
            cursor = -1;
            RewardTablesScreen.typeInto(search, typed, keyCode, false);
        } else {
            typeExtras(typed, keyCode);
        }
    }

    /**
     * Arrow keys move the highlighted cell: Up and Down always, Left and Right only when the search box is not taking them
     * for its caret. Returns whether the key was used.
     */
    private boolean arrowKey(int keyCode) {
        boolean vertical = keyCode == Keyboard.KEY_UP || keyCode == Keyboard.KEY_DOWN;
        boolean horizontal = keyCode == Keyboard.KEY_LEFT || keyCode == Keyboard.KEY_RIGHT;
        if (!vertical && !(horizontal && !(searchFocused || searchOnly()))) {
            return false;
        }
        List<C> list = cells();
        if (list.isEmpty()) {
            return true;
        }
        int step = keyCode == Keyboard.KEY_UP ? -cols() : keyCode == Keyboard.KEY_DOWN ? cols()
                : keyCode == Keyboard.KEY_LEFT ? -1 : 1;
        cursor = cursor < 0 ? 0 : Math.max(0, Math.min(list.size() - 1, cursor + step));
        int top = cursor / cols() * CELL;
        scroll = Math.max(Math.min(scroll, top), top + CELL + 2 - viewHeight());
        scroll = Math.max(0, Math.min(maxScroll(list), scroll));
        return true;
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
