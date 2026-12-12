/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.client;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import com.levviata.reflib.api.data.DataNode;
import com.levviata.reflib.api.data.Snbt;
import com.levviata.reflib.gui.Rect;
import com.levviata.reflibquests.model.ItemEntries;
import com.levviata.reflibquests.model.OreLists;

/**
 * The Item List of an item task: one row per entry, each with its own item, damage, NBT and count. A row opens the item
 * selector, the cross removes it, and the Ore button swaps the entry for one ore entry holding one of its ore dictionary
 * names. An ore entry opens the ore dictionary selector.
 */
@SideOnly(Side.CLIENT)
final class ItemListScreen extends GuiScreen {

    private static final int ROW = 26;
    /** The header and footer of the Edit Reward Tables menu, whose buttons this screen uses. */
    private static final int HEADER = 28;
    private static final int BAR = 30;

    private final GuiScreen parent;
    private final Consumer<String> accepted;
    private final List<DataNode.Compound> entries = new ArrayList<>();
    private final RewardTablesScreen.Scroller scroller = new RewardTablesScreen.Scroller();
    private final List<Object[]> hits = new ArrayList<>();
    private String hoverTip = "";

    ItemListScreen(GuiScreen parent, String text, Consumer<String> accepted) {
        this.parent = parent;
        this.accepted = accepted;
        entries.addAll(parse(text));
    }

    /** The entries of a list written as SNBT, as the Item List row keeps it. */
    static List<DataNode.Compound> parse(String text) {
        List<DataNode.Compound> out = new ArrayList<>();
        if (text == null || text.isBlank()) {
            return out;
        }
        try {
            if (Snbt.parse("{l:" + text + "}").get("l") instanceof DataNode.Lst list) {
                for (DataNode n : list.items()) {
                    if (n instanceof DataNode.Compound c) {
                        out.add(c);
                    } else if (n instanceof DataNode.Str s) {
                        out.add(DataNode.Compound.empty().with("id", s.value()));
                    }
                }
            }
        } catch (RuntimeException ex) {
            // A list that does not read is shown as an empty one.
        }
        return out;
    }

    static String write(List<DataNode.Compound> entries) {
        return Snbt.printCompact(new DataNode.Lst(new ArrayList<DataNode>(entries)));
    }

    /** What the row of the properties panel shows: the title the task would get from this list. */
    static String summary(String text) {
        List<DataNode.Compound> list = parse(text);
        return list.isEmpty() ? "[]" : QuestText.listTitle(new DataNode.Lst(new ArrayList<DataNode>(list)));
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    private Rect win() {
        int w = Math.min(width - 20, 300);
        int h = Math.min(height - 20, 240);
        return new Rect((width - w) / 2, (height - h) / 2, w, h);
    }

    private Rect listArea(Rect win) {
        return new Rect(win.x() + 1, win.y() + HEADER, win.width() - 2, win.height() - HEADER - BAR);
    }

    private Rect addR(Rect win) {
        return new Rect(win.x() + win.width() - 6 - 20, win.y() + 4, 20, 20);
    }

    private Rect okR(Rect win) {
        Rect no = noR(win);
        return new Rect(no.x() - 4 - Ui.DIALOG_W, no.y(), Ui.DIALOG_W, Ui.DIALOG_H);
    }

    private Rect noR(Rect win) {
        return new Rect(win.x() + win.width() - 6 - Ui.DIALOG_W, win.y() + win.height() - 26, Ui.DIALOG_W, Ui.DIALOG_H);
    }

    private ItemStack stackOf(DataNode.Compound entry) {
        ItemStack s = QuestText.stackOf(entry);
        return s == null ? QuestText.missing(QuestText.entryLabel(entry)) : s;
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        hits.clear();
        hoverTip = "";
        Ui.drawBehind(parent, this, partialTicks);
        Rect win = win();
        Ui.shadow(win);
        Ui.window(win, HEADER);
        fontRenderer.drawStringWithShadow("Item List", win.x() + 8, win.y() + 10, 0xFFFFFF);

        Rect add = addR(win);
        Ui.vanillaButton(add, add.contains(mouseX, mouseY));
        if (!Ui.icon(Ui.LIBRARY, "textures/icons/add.png", add.x() + 3, add.y() + 3, 14, 14, 0xFFFFFFFF)) {
            fontRenderer.drawStringWithShadow("+", add.x() + (add.width() - fontRenderer.getStringWidth("+")) / 2f, add.y() + 6, 0x7BD21E);
        }
        hits.add(new Object[] {add, (Runnable) () -> mc.displayGuiScreen(
                SelectorScreen.items(this, true, (stack, n) -> entries.add(entrySpec(stack, n))))});

        Rect list = listArea(win);
        scroller.layout(list, entries.size() * ROW, ROW);
        int rowWidth = list.width() - (scroller.max() > 0 ? com.levviata.reflib.gui.Metrics.SCROLL_W + 1 : 2);
        RewardTablesScreen.scissor(mc, list);
        int y = list.y() - scroller.offset;
        for (int i = 0; i < entries.size(); i++, y += ROW) {
            if (y + ROW >= list.y() && y <= list.y() + list.height()) {
                drawRow(i, new Rect(list.x() + 1, y, rowWidth, ROW - 1), list, mouseX, mouseY);
            }
        }
        RewardTablesScreen.unscissor();
        if (entries.isEmpty()) {
            fontRenderer.drawStringWithShadow("Nothing in this list yet. Press + to add.", list.x() + 8, list.y() + 8, 0x888899);
        }
        scroller.draw();

        Rect ok = okR(win);
        Rect no = noR(win);
        Ui.dialogButton(ok, true, ok.contains(mouseX, mouseY));
        Ui.dialogButton(no, false, no.contains(mouseX, mouseY));
        if (ok.contains(mouseX, mouseY)) {
            hoverTip = "\u00a77[\u21e7 + Enter]";
        } else if (no.contains(mouseX, mouseY)) {
            hoverTip = "\u00a77[ESC]";
        }
        if (!hoverTip.isEmpty()) {
            drawHoveringText(hoverTip, mouseX, mouseY);
        }
    }

    private void drawRow(int i, Rect row, Rect list, int mouseX, int mouseY) {
        DataNode.Compound entry = entries.get(i);
        // The row is added first so the buttons on it, which are added after, are looked at first.
        hits.add(new Object[] {RewardTablesScreen.clip(row, list), (Runnable) () -> edit(i)});
        boolean over = row.contains(mouseX, mouseY) && list.contains(mouseX, mouseY) && !scroller.dragging;
        if (over) {
            com.levviata.reflib.gui.Draw.hoverOverlay(row);
        }
        Ui.entryLine(row.x(), row.y() + row.height(), row.width());
        ItemStack icon = stackOf(entry);
        if (QuestText.isMissing(icon)) {
            QuestArt.missingno(row.x() + 5, row.y() + 2, 20);
        } else {
            RenderHelper.enableGUIStandardItemLighting();
            GlStateManager.pushMatrix();
            GlStateManager.translate(row.x() + 5, row.y() + 2, 0);
            GlStateManager.scale(1.25f, 1.25f, 1f);
            itemRender.renderItemAndEffectIntoGUI(icon, 0, 0);
            GlStateManager.popMatrix();
            RenderHelper.disableStandardItemLighting();
        }
        GlStateManager.disableLighting();

        Rect del = new Rect(row.x() + row.width() - 4 - 13, row.y() + 6, 13, 13);
        Ui.closeButton(del, del.contains(mouseX, mouseY) && list.contains(mouseX, mouseY));
        int right = del.x() - 4;
        boolean ore = !OreLists.namesOf(entry).isEmpty();
        if (ore) {
            Rect oreR = new Rect(del.x() - 4 - 24, row.y() + 6, 24, 13);
            boolean overOre = oreR.contains(mouseX, mouseY) && list.contains(mouseX, mouseY);
            Ui.vanillaButton(oreR, overOre);
            fontRenderer.drawStringWithShadow("Ore", oreR.x() + 4, oreR.y() + 3, 0xFFFFFF);
            if (overOre) {
                hoverTip = "Convert to Ore Dictionary items";
            }
            right = oreR.x() - 4;
            hits.add(new Object[] {RewardTablesScreen.clip(oreR, list), (Runnable) () -> chooseOre(i)});
        }
        long count = ItemEntries.entryCount(entry);
        String oreName = OreLists.oreOf(entry);
        String name = (count > 1 ? "\u00a7bx" + count + " \u00a7f" : "") + (oreName != null ? oreName : icon.getDisplayName());
        Ui.drawText(fontRenderer, name, row.x() + 32, row.y() + 9, 0xFFFFFFFF, Math.max(10, right - row.x() - 34));
        hits.add(new Object[] {RewardTablesScreen.clip(del, list), (Runnable) () -> entries.remove(i)});
    }

    private static DataNode.Compound entrySpec(ItemStack stack, int count) {
        DataNode.Compound spec = QuestBookWidget.itemSpec(stack);
        return count > 1 ? spec.with("count", count) : spec;
    }

    private void edit(int i) {
        DataNode.Compound entry = entries.get(i);
        String oreName = OreLists.oreOf(entry);
        if (oreName != null) {
            // An ore entry is changed in the ore dictionary selector, which also sets its count.
            mc.displayGuiScreen(new OreSelectorScreen(this, oreName, ItemEntries.entryCount(entry), (picked, n) -> {
                DataNode.Compound changed = entry.with("ore", picked);
                entries.set(i, n > 1 ? changed.with("count", n) : changed.without("count"));
            }));
            return;
        }
        ItemStack stack = selectorStack(entry);
        SelectorScreen screen = SelectorScreen.items(this, true, (picked, n) -> entries.set(i, entrySpec(picked, n)));
        if (stack != null) {
            screen.preselectItem(stack).preselectCount(ItemEntries.entryCount(entry));
        }
        mc.displayGuiScreen(screen);
    }

    /**
     * The entry as the item selector takes it, the way the old Item row built it: its capabilities sit under
     * {@link com.levviata.reflibquests.model.ItemCaps#KEY} in the tag, so Item Options shows them and picking keeps them.
     */
    private static ItemStack selectorStack(DataNode.Compound entry) {
        net.minecraft.item.Item item = net.minecraft.item.Item.getByNameOrId(entry.getString("id", ""));
        if (item == null) {
            return QuestText.stackOf(entry);
        }
        ItemStack stack = new ItemStack(item, 1, Math.max(0, entry.getInt("damage", 0)));
        DataNode.Compound nbt = com.levviata.reflibquests.model.ItemCaps.joinNbt(entry);
        if (!nbt.entries().isEmpty()) {
            try {
                stack.setTagCompound(net.minecraft.nbt.JsonToNBT.getTagFromJson(Snbt.printCompact(nbt)));
            } catch (net.minecraft.nbt.NBTException ex) {
                // A tag that does not read is left off, as the old Item row did.
            }
        }
        return stack;
    }

    /** Swaps the entry for one ore entry of an ore dictionary name it belongs to, keeping the entry's count. */
    private void chooseOre(int i) {
        DataNode.Compound entry = entries.get(i);
        List<String> names = OreLists.namesOf(entry);
        List<List<ItemStack>> members = new ArrayList<>();
        for (String name : names) {
            List<ItemStack> group = new ArrayList<>();
            for (DataNode.Compound spec : OreLists.members(name)) {
                ItemStack stack = QuestText.stackOf(spec);
                if (stack != null) {
                    group.add(stack);
                }
            }
            members.add(group);
        }
        long count = ItemEntries.entryCount(entry);
        mc.displayGuiScreen(ValidItemsScreen.forOreDictionary(this, names, members, index -> {
            DataNode.Compound ore = DataNode.Compound.empty().with("ore", names.get(index));
            entries.set(i, count > 1 ? ore.with("count", count) : ore);
        }));
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
        Rect win = win();
        if (button != 0) {
            return;
        }
        if (okR(win).contains(mouseX, mouseY)) {
            accept();
            return;
        }
        if (noR(win).contains(mouseX, mouseY) || !win.contains(mouseX, mouseY)) {
            mc.displayGuiScreen(parent);
            return;
        }
        if (scroller.press(mouseX, mouseY)) {
            return;
        }
        for (int k = hits.size() - 1; k >= 0; k--) {
            Rect r = (Rect) hits.get(k)[0];
            Runnable action = (Runnable) hits.get(k)[1];
            if (r.contains(mouseX, mouseY)) {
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
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0) {
            scroller.wheel(wheel);
        }
    }

    private void accept() {
        mc.displayGuiScreen(parent);
        accepted.accept(write(entries));
    }

    @Override
    protected void keyTyped(char typed, int keyCode) throws IOException {
        if (keyCode == Keyboard.KEY_ESCAPE) {
            mc.displayGuiScreen(parent);
        } else if ((keyCode == Keyboard.KEY_RETURN || keyCode == Keyboard.KEY_NUMPADENTER) && isShiftKeyDown()) {
            accept();
        }
    }
}
