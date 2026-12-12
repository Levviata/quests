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
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import com.levviata.reflib.gui.Rect;
import com.levviata.reflibquests.net.QuestNet;

@SideOnly(Side.CLIENT)
final class ValidItemsScreen extends GuiScreen {

    private static final int CELL = 36;
    /** The side of a drawn item: the sprite at twice its size. */
    private static final int ICON = 32;
    /** The room between two items. The same room is left around the whole grid, on every side. */
    private static final int GAP = CELL - ICON;
    private static final int MAX_COLUMNS = 5;
    private static final int PAD = 5;
    private static final int TITLE = 21;
    private static final int BUTTON_H = 20;

    private final GuiScreen parent;
    private final String title;
    private final List<ItemStack> stacks;
    private final String taskId;
    private final boolean canSubmit;

    private final java.util.function.IntConsumer picker;
    /** The text of each entry's tooltip when the window is choosing a reward, null otherwise. */
    private final List<String> labels;
    /** The entry picked in a choosing window, or -1: it is only claimed once the person confirms. */
    private int selected = -1;
    private final Glass.Pick selectedPane = new Glass.Pick();
    private int scroll;
    private int maxScrollNow;
    private final DragScroll gridDrag = new DragScroll();
    private int pendingIndex = -1;
    /** The item the keyboard has highlighted, or -1 while only the mouse is in use. */
    private int cursor = -1;
    private final Glass.Pick cursorPane = new Glass.Pick();
    private boolean barDragging;
    /** The ore dictionary names an ore window offers, null in every other window, and the items each name holds. */
    private List<String> oreNames;
    private List<List<ItemStack>> oreMembers;
    private TableTip.Content[] oreTips;
    private final TableTip.Focus oreFocus = new TableTip.Focus().recipeClicks(false);
    /** What each Item List entry needs, null in every other window, and what the team has handed in of it so far. */
    private long[] required;
    private java.util.function.IntToLongFunction haveOf;
    /** In an Item List window: the ore dictionary name of each cell that is an ore entry (null for the others), and its items. */
    private List<String> cellOreNames;
    private List<List<ItemStack>> cellOreMembers;
    private TableTip.Content[] cellOreTips;

    ValidItemsScreen(GuiScreen parent, String title, List<ItemStack> stacks, String taskId, boolean canSubmit) {
        this(parent, title, stacks, taskId, canSubmit, null, null);
    }

    /** The window that offers the entries of a choice reward: one is selected, then confirmed. {@code picker} gets its index. */
    static ValidItemsScreen forChoosing(GuiScreen parent, String title, List<ItemStack> stacks, List<String> labels,
            java.util.function.IntConsumer picker) {
        return new ValidItemsScreen(parent, title, stacks, "", false, picker, labels);
    }

    /** The window that offers the ore dictionary names of one item: clicking a name hands its index to {@code picker}. */
    static ValidItemsScreen forOreDictionary(GuiScreen parent, List<String> names, List<List<ItemStack>> members,
            java.util.function.IntConsumer picker) {
        List<ItemStack> first = new java.util.ArrayList<>();
        for (List<ItemStack> group : members) {
            first.add(group.isEmpty() ? new ItemStack(net.minecraft.init.Blocks.BARRIER) : group.get(0));
        }
        ValidItemsScreen screen = new ValidItemsScreen(parent, "", first, "", false, picker, null);
        screen.oreNames = names;
        screen.oreMembers = members;
        screen.oreTips = new TableTip.Content[names.size()];
        return screen;
    }

    /**
     * The window of a task with an Item List: one cell per entry. An entry that is full shows a mark, and clicking one
     * hands in that entry alone when the task consumes items.
     */
    static ValidItemsScreen forEntries(GuiScreen parent, String title, List<ItemStack> stacks, String taskId, boolean canSubmit,
            long[] required, java.util.function.IntToLongFunction haveOf) {
        ValidItemsScreen screen = new ValidItemsScreen(parent, title, stacks, taskId, canSubmit, null, null);
        screen.required = required;
        screen.haveOf = haveOf;
        return screen;
    }

    /**
     * Like {@link #forEntries}, for a list that holds ore entries: {@code oreNames} has the ore dictionary name of each cell
     * that is one, null for the others, and {@code oreMembers} the items of that name. An ore cell shows its items one after
     * the other, and its tooltip lists them.
     */
    static ValidItemsScreen forEntries(GuiScreen parent, String title, List<ItemStack> stacks, String taskId, boolean canSubmit,
            long[] required, java.util.function.IntToLongFunction haveOf, List<String> oreNames, List<List<ItemStack>> oreMembers) {
        ValidItemsScreen screen = forEntries(parent, title, stacks, taskId, canSubmit, required, haveOf);
        if (oreNames.stream().anyMatch(java.util.Objects::nonNull)) {
            screen.cellOreNames = oreNames;
            screen.cellOreMembers = oreMembers;
            screen.cellOreTips = new TableTip.Content[oreNames.size()];
        }
        return screen;
    }

    static ValidItemsScreen forCopying(GuiScreen parent, String title, List<ItemStack> stacks, java.util.function.IntConsumer picker) {
        return new ValidItemsScreen(parent, title, stacks, "", false, picker, null);
    }

    private ValidItemsScreen(GuiScreen parent, String title, List<ItemStack> stacks, String taskId, boolean canSubmit,
            java.util.function.IntConsumer picker, List<String> labels) {
        this.labels = labels;
        this.parent = parent;
        this.title = title;
        this.stacks = stacks;
        this.taskId = taskId;
        this.canSubmit = canSubmit;
        this.picker = picker;
    }

    private boolean entries() {
        return required != null;
    }

    private boolean full(int index) {
        return entries() && required[index] > 0 && haveOf.applyAsLong(index) >= required[index];
    }

    private boolean ore() {
        return oreNames != null;
    }

    /** Whether a tooltip with a focus is in use: the ore window, or an Item List window with ore entries. */
    private boolean tips() {
        return ore() || cellOreNames != null;
    }

    private boolean oreCell(int index) {
        return cellOreNames != null && index >= 0 && cellOreNames.get(index) != null;
    }

    /** The sprite of a cell: the name's items one after the other in an ore window. */
    private ItemStack spriteOf(int index) {
        if (cellOreNames != null && cellOreNames.get(index) != null) {
            return OreSelectorScreen.spriteOf(cellOreMembers.get(index), cellOreNames.get(index));
        }
        if (!ore() || oreMembers.get(index).isEmpty()) {
            return stacks.get(index);
        }
        List<ItemStack> group = oreMembers.get(index);
        return group.get((int) ((System.currentTimeMillis() / 1000) % group.size()));
    }

    private boolean choosing() {
        return labels != null;
    }

    /** Whether Back is the only button: the copying window has no Submit. */
    private boolean single() {
        return picker != null && !choosing();
    }

    /** The columns the grid shows: one per item up to five, so a short list gets a narrow window. */
    private int columns() {
        return Math.max(1, Math.min(MAX_COLUMNS, stacks.size()));
    }

    /** The widest label of the buttons under the grid, plus room around it. */
    private int buttonMin() {
        return Math.max(Ui.width(fontRenderer, "Back"), Ui.width(fontRenderer, "Submit")) + 16;
    }

    /** The window's title line. */
    private String head() {
        return ore() ? "Which ore dictionary?" : choosing() ? "Choose one: " + title : picker != null ? "Copy which item? " + title : "Valid Items";
    }

    private Rect window() {
        int buttons = single() ? buttonMin() + 2 * PAD : 2 * buttonMin() + 4 + 2 * PAD;
        int w = Math.max(buttons, columns() * CELL + GAP + 2 * PAD + com.levviata.reflib.gui.Metrics.SCROLL_W);
        w = Math.max(w, Math.min(width - 20, Ui.width(fontRenderer, head()) + 10 + 2 * PAD));
        int rows = Math.max(1, (stacks.size() + columns() - 1) / columns());
        int h = Math.min(Math.min(height - 20, 213), rows * CELL + GAP + TITLE + 2 * PAD + BUTTON_H + 4);
        return new Rect((width - w) / 2, (height - h) / 2, w, h);
    }

    private Rect grid(Rect win) {
        return new Rect(win.x() + PAD, win.y() + TITLE + PAD, win.width() - 2 * PAD, win.height() - TITLE - 2 * PAD - BUTTON_H - 4);
    }

    private Rect back(Rect win) {
        int bw = single() ? win.width() - 2 * PAD : (win.width() - 2 * PAD - 4) / 2;
        return new Rect(win.x() + PAD, win.y() + win.height() - PAD - BUTTON_H, bw, BUTTON_H);
    }

    private Rect submit(Rect win) {
        Rect b = back(win);
        return new Rect(b.x() + b.width() + 4, b.y(), b.width(), BUTTON_H);
    }

    private int cellX(Rect grid, int col) {
        return grid.x() + (grid.width() - com.levviata.reflib.gui.Metrics.SCROLL_W - columns() * CELL) / 2 + col * CELL;
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        Ui.drawBehind(parent, this, partialTicks);
        drawDefaultBackground();
        Rect win = window();
        Ui.window(win, TITLE);
        String head = head();
        int headWidth = Math.min(Ui.width(fontRenderer, head), win.width() - 10);
        Ui.drawText(fontRenderer, head, win.x() + win.width() / 2 - headWidth / 2, win.y() + 7, 0xFFFFFFFF, win.width() - 10);
        Rect grid = grid(win);
        Ui.content(grid);
        int rows = (stacks.size() + columns() - 1) / columns();
        int maxScroll = Math.max(0, rows * CELL + GAP - grid.height());
        scroll = Math.max(0, Math.min(maxScroll, scroll));
        maxScrollNow = maxScroll;
        ItemStack hovered = ItemStack.EMPTY;
        int hoveredIndex = -1;
        ScaledScissor.on(grid);
        RenderHelper.enableGUIStandardItemLighting();
        for (int i = 0; i < stacks.size(); i++) {
            int x = cellX(grid, i % columns());
            int y = grid.y() + GAP / 2 + (i / columns()) * CELL - scroll;
            if (y + CELL < grid.y() || y > grid.y() + grid.height()) {
                continue;
            }
            boolean over = mouseX >= x && mouseX < x + CELL && mouseY >= y && mouseY < y + CELL && grid.contains(mouseX, mouseY);
            if (i == selected) {
                Ui.keyHighlight(new Rect(x + 1, y + 1, CELL - 2, CELL - 2), selectedPane, i, 2);
            } else if (i == cursor) {
                Ui.keyHighlight(new Rect(x + 1, y + 1, CELL - 2, CELL - 2), cursorPane, i, 2);
            }
            if (over) {
                com.levviata.reflib.gui.Draw.hoverOverlay(new Rect(x + 1, y + 1, CELL - 2, CELL - 2));
                hovered = stacks.get(i);
                hoveredIndex = i;
            }

            GlStateManager.pushMatrix();
            float s = ICON / 16f;
            GlStateManager.translate(x + (CELL - ICON) / 2f, y + (CELL - ICON) / 2f, 0);
            GlStateManager.scale(s, s, 1f);
            ItemStack sprite = spriteOf(i);
            if (QuestText.isMissing(sprite)) {
                RenderHelper.disableStandardItemLighting();
                QuestArt.missingno(0, 0, 16);
                RenderHelper.enableGUIStandardItemLighting();
            } else {
                itemRender.renderItemAndEffectIntoGUI(sprite, 0, 0);
            }
            GlStateManager.popMatrix();
            if (full(i)) {
                // The mark goes over the sprite, so it is drawn with the lighting off.
                RenderHelper.disableStandardItemLighting();
                GlStateManager.disableDepth();
                fontRenderer.drawStringWithShadow("\u2714", x + CELL - 10, y + 2, 0x55FF55);
                GlStateManager.enableDepth();
                RenderHelper.enableGUIStandardItemLighting();
            }
        }
        RenderHelper.disableStandardItemLighting();
        ScaledScissor.off();
        com.levviata.reflib.gui.Draw.scrollbar(barRect(grid), scroll, grid.height(),
                rows * CELL + GAP, Ui.palette(), false);
        if (stacks.isEmpty()) {
            com.levviata.reflib.gui.Draw.emptyState(grid, "Nothing to show.", Ui.palette());
        }

        Rect back = back(win);
        Rect submit = submit(win);
        Ui.button(back, "Back", back.contains(mouseX, mouseY));
        if (choosing()) {
            Ui.button(submit, "Claim", submit.contains(mouseX, mouseY), selected >= 0, false);
        } else if (picker == null) {
            Ui.button(submit, "Submit", submit.contains(mouseX, mouseY), canSubmit, false);
        }
        GlStateManager.color(1f, 1f, 1f, 1f);
        if (ore()) {
            TableTip.Content tip = null;
            if (hoveredIndex >= 0) {
                if (oreTips[hoveredIndex] == null) {
                    oreTips[hoveredIndex] = TableTip.ore(oreNames.get(hoveredIndex), oreMembers.get(hoveredIndex), 14, "...%d More. Press Shift to Inspect");
                }
                tip = oreTips[hoveredIndex];
            }
            oreFocus.draw(fontRenderer, tip, mouseX, mouseY, width, height);
        } else if (cellOreNames != null && (oreCell(hoveredIndex) || oreFocus.focused())) {
            TableTip.Content tip = null;
            if (oreCell(hoveredIndex)) {
                if (cellOreTips[hoveredIndex] == null) {
                    cellOreTips[hoveredIndex] = TableTip.ore(cellOreNames.get(hoveredIndex), cellOreMembers.get(hoveredIndex), 14,
                            "...%d More. Press Shift to Inspect");
                }
                long need = required[hoveredIndex];
                long have = Math.min(need, haveOf.applyAsLong(hoveredIndex));
                List<String> foot = new java.util.ArrayList<>();
                foot.add("\u00a72" + have + " / " + need + (full(hoveredIndex) ? " \u2714" : ""));
                if (canSubmit && !full(hoveredIndex)) {
                    foot.add("\u00a7eClick to hand in this entry");
                }
                TableTip.Content base = cellOreTips[hoveredIndex];
                tip = new TableTip.Content(base.head(), base.body(), base.entry(), base.rewards(), base.icons(), foot, base.limit(),
                        base.more(), base.stacks());
            }
            oreFocus.draw(fontRenderer, tip, mouseX, mouseY, width, height);
        } else if (hoveredIndex >= 0 && choosing()) {
            drawHoveringText(labels.get(hoveredIndex), mouseX, mouseY);
        } else if (entries() && hoveredIndex >= 0) {
            List<String> lines = new java.util.ArrayList<>(hovered.getTooltip(mc.player, mc.gameSettings.advancedItemTooltips
                    ? net.minecraft.client.util.ITooltipFlag.TooltipFlags.ADVANCED : net.minecraft.client.util.ITooltipFlag.TooltipFlags.NORMAL));
            long need = required[hoveredIndex];
            long have = Math.min(need, haveOf.applyAsLong(hoveredIndex));
            lines.add("\u00a72" + have + " / " + need + (full(hoveredIndex) ? " \u2714" : ""));
            if (canSubmit && !full(hoveredIndex)) {
                lines.add("\u00a7eClick to hand in this entry");
            }
            drawHoveringText(lines, mouseX, mouseY);
        } else if (!hovered.isEmpty()) {
            renderToolTip(hovered, mouseX, mouseY);
        } else if (picker == null && !canSubmit && submit.contains(mouseX, mouseY)) {
            drawHoveringText("Items are detected automatically", mouseX, mouseY);
        }
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
        if (tips() && oreFocus.press(mouseX, mouseY, button)) {
            return;
        }
        if (button != 0) {
            return;
        }
        Rect win = window();
        Rect grid = grid(win);
        if (maxScrollNow > 0 && barRect(grid).contains(mouseX, mouseY)) {
            barDragging = true;
            dragBarTo(mouseY);
        } else if (back(win).contains(mouseX, mouseY)) {
            mc.displayGuiScreen(parent);
        } else if (choosing() && submit(win).contains(mouseX, mouseY)) {
            confirm();
        } else if (picker == null && submit(win).contains(mouseX, mouseY) && canSubmit) {
            QuestNet.submit(taskId);
            mc.displayGuiScreen(parent);
        } else if (grid.contains(mouseX, mouseY)) {
            int col = Math.floorDiv(mouseX - cellX(grid, 0), CELL);
            int row = Math.floorDiv(mouseY - grid.y() - GAP / 2 + scroll, CELL);
            int index = row * columns() + col;
            boolean valid = col >= 0 && col < columns() && row >= 0 && index >= 0 && index < stacks.size();
            if (maxScrollNow > 0) {
                // Dragging the grid scrolls it; the item is only used if the button comes up without a drag.
                gridDrag.press(mouseY);
                pendingIndex = valid ? index : -1;
            } else if (valid) {
                activate(index);
            }
        } else if (!win.contains(mouseX, mouseY)) {
            mc.displayGuiScreen(parent);
        }
    }

    private static Rect barRect(Rect grid) {
        return new Rect(grid.x() + grid.width() - com.levviata.reflib.gui.Metrics.SCROLL_W, grid.y(), com.levviata.reflib.gui.Metrics.SCROLL_W, grid.height());
    }

    /** Scrolls so the thumb is centred on {@code mouseY}, as dragging the bar does. */
    private void dragBarTo(int mouseY) {
        Rect bar = barRect(grid(window()));
        int thumb = com.levviata.reflib.gui.Metrics.thumbHeight(bar.height(), 1, bar.height());
        scroll = com.levviata.reflib.gui.Metrics.offsetForThumb(mouseY - bar.y() - thumb / 2, maxScrollNow, bar.height(), thumb);
    }

    /** Claims the selected entry, if there is one. */
    private void confirm() {
        if (selected >= 0 && selected < stacks.size()) {
            mc.displayGuiScreen(parent);
            picker.accept(selected);
        }
    }

    private void activate(int index) {
        if (choosing()) {
            selected = index;
        } else if (picker != null) {
            mc.displayGuiScreen(parent);
            picker.accept(index);
        } else if (entries()) {
            // A task that does not consume has nothing to hand in: its progress comes from the inventory.
            if (canSubmit && !full(index)) {
                QuestNet.submitEntry(taskId, index);
            }
        } else {
            JeiBridge.showRecipes(stacks.get(index));
        }
    }

    @Override
    protected void mouseClickMove(int mouseX, int mouseY, int button, long timeSinceLastClick) {
        if (tips() && oreFocus.drag(mouseY)) {
            return;
        }
        if (barDragging) {
            dragBarTo(mouseY);
            return;
        }
        int moved = gridDrag.drag(mouseY, 1);
        if (moved != 0) {
            scroll = Math.max(0, Math.min(maxScrollNow, scroll + moved));
        }
    }

    @Override
    protected void mouseReleased(int mouseX, int mouseY, int state) {
        if (tips() && oreFocus.release()) {
            return;
        }
        barDragging = false;
        if (gridDrag.pressed()) {
            boolean dragged = gridDrag.release();
            int index = pendingIndex;
            pendingIndex = -1;
            if (!dragged && index >= 0 && index < stacks.size()) {
                activate(index);
            }
        }
    }

    @Override
    protected void keyTyped(char typed, int keyCode) throws IOException {
        if (tips() && keyCode == Keyboard.KEY_ESCAPE && oreFocus.focused()) {
            oreFocus.cancel();
            return;
        }
        if (tips() && oreFocus.key(keyCode)) {
            return;
        }
        if (keyCode == Keyboard.KEY_ESCAPE) {
            mc.displayGuiScreen(parent);
        } else if (stacks.isEmpty()) {
            return;
        } else if (keyCode == Keyboard.KEY_RETURN || keyCode == Keyboard.KEY_NUMPADENTER || keyCode == Keyboard.KEY_SPACE) {
            if (choosing() && cursor == selected && selected >= 0) {
                confirm();
            } else if (cursor >= 0 && cursor < stacks.size()) {
                activate(cursor);
            }
        } else {
            int step = keyCode == Keyboard.KEY_UP ? -columns() : keyCode == Keyboard.KEY_DOWN ? columns()
                    : keyCode == Keyboard.KEY_LEFT ? -1 : keyCode == Keyboard.KEY_RIGHT ? 1 : 0;
            if (step != 0) {
                cursor = cursor < 0 ? 0 : Math.max(0, Math.min(stacks.size() - 1, cursor + step));
                int top = cursor / columns() * CELL;
                int view = grid(window()).height();
                scroll = Math.max(Math.min(scroll, top), top + CELL + GAP - view);
                scroll = Math.max(0, Math.min(maxScrollNow, scroll));
            }
        }
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0 && !(tips() && oreFocus.wheel(wheel))) {
            scroll -= Integer.signum(wheel) * com.levviata.reflib.gui.Metrics.WHEEL_STEP;
        }
    }

    private static final class ScaledScissor {
        static void on(Rect r) {
            com.levviata.reflib.gui.Draw.scissor(r);
        }

        static void off() {
            com.levviata.reflib.gui.Draw.unscissor();
        }
    }
}
