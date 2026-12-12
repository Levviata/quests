/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BiConsumer;

import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.init.Items;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import com.levviata.reflib.gui.Rect;
import com.levviata.reflibquests.model.CellSort;
import com.levviata.reflibquests.model.OreLists;

/**
 * Picks an ore dictionary name and a count for an ore entry of an Item List. It lists every registered name and has none of
 * the item selector's item-only controls (NBT, item options). A cell shows the name's items one after the other.
 */
@SideOnly(Side.CLIENT)
final class OreSelectorScreen extends SelectorBase<OreSelectorScreen.Cell> {

    /** How many items the tooltip of a name lists before it says how many more there are. */
    private static final int TIP_ITEMS = 14;

    record Cell(String name, List<ItemStack> members) {}

    private static final Rect COUNT = new Rect(48, 27 + GAP, 46, 16);
    private static final Rect PLUS = new Rect(94, 23 + GAP, 12, 12);
    private static final Rect MINUS = new Rect(94, 35 + GAP, 12, 12);

    private final BiConsumer<String, Long> picked;
    private final List<Cell> all = new ArrayList<>();
    private final TextEditor countText = new TextEditor("1", 10);
    private long count = 1;
    private Cell selected;

    /** {@code picked} gets the chosen name and the count; {@code startCount} is the count the entry has now. */
    OreSelectorScreen(GuiScreen parent, String current, long startCount, BiConsumer<String, Long> picked) {
        super(parent);
        this.picked = picked;
        this.count = Math.max(1, Math.min(Integer.MAX_VALUE, startCount));
        this.countText.replaceAllText(String.valueOf(count));
        for (String name : OreLists.allNames()) {
            Cell cell = new Cell(name, OreLists.stacks(name));
            all.add(cell);
            if (name.equals(current)) {
                selected = cell;
            }
        }
    }

    /** The sprite a name shows now: one of its items, changing every second, or the missing texture when it has none. */
    static ItemStack spriteOf(List<ItemStack> members, String name) {
        if (members.isEmpty()) {
            return QuestText.missing(name);
        }
        return members.get((int) ((System.currentTimeMillis() / 1000) % members.size()));
    }

    @Override
    protected String titleText() {
        return selected == null ? "\u00a77None" : "\u00a7e" + selected.name();
    }

    @Override
    protected List<Cell> buildCells(String needle) {
        List<Cell> out = new ArrayList<>();
        for (Cell c : all) {
            if (needle.isEmpty() || c.name().toLowerCase(Locale.ROOT).contains(needle)) {
                out.add(c);
            }
        }
        return out;
    }

    @Override
    protected int totalCount() {
        return all.size();
    }

    @Override
    protected String modeName() {
        return "Ore Dictionary";
    }

    @Override
    protected void drawExtras(Rect win, int mouseX, int mouseY) {
        if (selected == null) {
            return;
        }
        fontRenderer.drawString("\u00d7", win.x() + 41, win.y() + 31 + GAP, text());
        field(at(win, COUNT), countText, !searchFocused, null);
        for (Rect r : new Rect[] {PLUS, MINUS}) {
            Rect b = at(win, r);
            button(b, b.contains(mouseX, mouseY));
            int cx = b.x() + b.width() / 2;
            int cy = b.y() + b.height() / 2;
            Gui.drawRect(cx - 2, cy, cx + 3, cy + 1, text());
            if (r == PLUS) {
                Gui.drawRect(cx, cy - 2, cx + 1, cy + 3, text());
            }
        }
    }

    @Override
    protected boolean clickExtras(Rect win, int mouseX, int mouseY) {
        if (selected == null) {
            return false;
        }
        if (at(win, COUNT).contains(mouseX, mouseY)) {
            searchFocused = false;
            return true;
        }
        if (at(win, PLUS).contains(mouseX, mouseY)) {
            setCount(count + (isShiftKeyDown() ? 10 : 1));
            return true;
        }
        if (at(win, MINUS).contains(mouseX, mouseY)) {
            setCount(count - (isShiftKeyDown() ? 10 : 1));
            return true;
        }
        return false;
    }

    @Override
    protected void typeExtras(char typed, int keyCode) {
        RewardTablesScreen.typeInto(countText, typed, keyCode, true);
        try {
            count = Math.max(1, Math.min(Integer.MAX_VALUE, Long.parseLong(countText.text().isBlank() ? "1" : countText.text())));
        } catch (NumberFormatException ex) {
            count = countText.text().length() > 18 ? Integer.MAX_VALUE : 1;
        }
    }

    private void setCount(long n) {
        count = Math.max(1, Math.min(Integer.MAX_VALUE, n));
        countText.replaceAllText(String.valueOf(count));
    }

    @Override
    protected void drawModeIcon(Rect mb) {
        renderItem(new ItemStack(Items.IRON_INGOT), mb.x() + 2, mb.y() + 2);
    }

    @Override
    protected void drawPreview(Rect p) {
        if (selected == null) {
            return;
        }
        ItemStack sprite = spriteOf(selected.members(), selected.name());
        if (QuestText.isMissing(sprite)) {
            QuestArt.missingno(p.x() + 2, p.y() + 2, p.width() - 4);
        } else {
            renderItemBig(p, sprite);
        }
    }

    @Override
    protected void drawCell(Cell cell, int cx, int cy) {
        ItemStack sprite = spriteOf(cell.members(), cell.name());
        if (QuestText.isMissing(sprite)) {
            QuestArt.missingno(cx + 1, cy + 1, 16);
        } else {
            renderItem(sprite, cx + 1, cy + 1);
        }
    }

    @Override
    protected void drawCellTooltip(Cell cell, int mouseX, int mouseY) {
        List<String> lines = new ArrayList<>();
        lines.add("\u00a7f" + cell.name());
        for (int i = 0; i < cell.members().size() && i < TIP_ITEMS; i++) {
            lines.add("\u00a77" + cell.members().get(i).getDisplayName());
        }
        if (cell.members().size() > TIP_ITEMS) {
            lines.add("\u00a77...and " + (cell.members().size() - TIP_ITEMS) + " more");
        }
        if (cell.members().isEmpty()) {
            lines.add("\u00a77No items are registered under this name");
        }
        drawHoveringText(lines, mouseX, mouseY);
    }

    @Override
    protected void select(Cell cell) {
        selected = cell;
        searchFocused = false;
    }

    @Override
    protected void accept() {
        mc.displayGuiScreen(parent);
        if (selected != null) {
            picked.accept(selected.name(), count);
        }
    }

    @Override
    protected String sortName() {
        return "ore_dictionary";
    }

    @Override
    protected CellSort.Key sortKey(Cell cell) {
        return CellSort.Key.of(cell.name(), cell.name(), "");
    }
}
