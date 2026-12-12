/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.client;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.IntConsumer;

import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import com.levviata.reflib.gui.Rect;
import com.levviata.reflibquests.model.Definitions.Chapter;
import com.levviata.reflibquests.model.Definitions.Quest;
import com.levviata.reflibquests.model.Definitions.Reward;
import com.levviata.reflibquests.model.Definitions.RewardTable;
import com.levviata.reflibquests.model.Definitions.WeightedReward;
import com.levviata.reflibquests.model.ProgressEngine;
import com.levviata.reflibquests.model.QuestBook;
import com.levviata.reflibquests.model.TeamProgress;
import com.levviata.reflibquests.net.QuestNet;
import com.levviata.reflibquests.text.RichText;

@SideOnly(Side.CLIENT)
final class RewardsScreen extends GuiScreen {

    private static final int ROW = 14;

    private record Entry(Chapter chapter, Quest quest, List<Reward> rewards, List<Reward> choices) {}

    private final GuiScreen parent;
    private final List<Entry> entries = new ArrayList<>();
    private long refreshAt;
    private int scroll;
    private int maxScrollNow;
    private Rect listView;
    private final DragScroll listDrag = new DragScroll();
    private Runnable heldClick;
    private final List<Object[]> hits = new ArrayList<>();

    RewardsScreen(GuiScreen parent) {
        this.parent = parent;
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    private void refresh() {
        long now = System.currentTimeMillis();
        if (now < refreshAt) {
            return;
        }
        refreshAt = now + 250;
        entries.clear();
        QuestBook book = ClientQuests.book();
        TeamProgress p = ClientQuests.progress();
        ProgressEngine engine = ClientQuests.engine();
        UUID me = mc.player == null ? null : mc.player.getUniqueID();
        if (book == null || p == null || engine == null || me == null) {
            return;
        }
        for (Chapter c : book.chapters()) {
            for (Quest q : c.quests) {
                if (!p.isCompleted(q.id)) {
                    continue;
                }
                List<Reward> ready = new ArrayList<>();
                List<Reward> choices = new ArrayList<>();
                for (Reward r : q.rewards) {
                    if (engine.canClaim(p, me, r) && QuestText.grantable(book, r, 0)) {
                        if (r.type().equals("choice")) {
                            choices.add(r);
                        } else {
                            ready.add(r);
                        }
                    }
                }
                if (!ready.isEmpty() || !choices.isEmpty()) {
                    entries.add(new Entry(c, q, ready, choices));
                }
            }
        }
    }

    private Rect window() {
        int w = Math.min(width - 20, 270);
        int h = Math.min(height - 20, 240);
        return new Rect((width - w) / 2, (height - h) / 2, w, h);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        hits.clear();
        refresh();
        drawDefaultBackground();
        FontRenderer fr = fontRenderer;
        Rect win = window();
        Ui.window(win, 20);
        fr.drawStringWithShadow("Select Rewards", win.x() + 6, win.y() + 6, 0xFFFFFF);
        Rect list = new Rect(win.x() + 4, win.y() + 20 + 4, win.width() - 8, win.height() - 20 - 4 - 30);
        Ui.content(list);

        int contentHeight = 0;
        Chapter lastChapter = null;
        List<Object[]> rows = new ArrayList<>();
        for (Entry e : entries) {
            if (e.chapter() != lastChapter) {
                rows.add(new Object[] {e.chapter(), contentHeight});
                contentHeight += ROW;
                lastChapter = e.chapter();
            }
            rows.add(new Object[] {e, contentHeight});
            contentHeight += ROW;
        }
        int maxScroll = Math.max(0, contentHeight - list.height());
        scroll = Math.max(0, Math.min(maxScroll, scroll));
        maxScrollNow = maxScroll;
        listView = list;
        scissor(list);
        for (Object[] row : rows) {
            int y = list.y() + (Integer) row[1] - scroll;
            if (y + ROW < list.y() || y > list.y() + list.height()) {
                continue;
            }
            if (row[0] instanceof Chapter c) {
                if (!Ui.questsGui("arrow_expanded", list.x() + 3, y + 3, 8, 8, 0xFF55FF55)) {
                    fr.drawString("v", list.x() + 4, y + 3, 0x55FF55);
                }
                Ui.drawText(fr, c.title.isEmpty() ? c.id : RichText.toRainbowAware(c.title), list.x() + 14, y + 3, 0xFF55FF55, list.width() - 18);
                continue;
            }
            Entry e = (Entry) row[0];
            Rect line = new Rect(list.x() + 1, y, list.width() - 2, ROW);
            boolean hover = line.contains(mouseX, mouseY);
            if (hover) {
                Gui.drawRect(line.x(), line.y(), line.x() + line.width(), line.y() + line.height(), 0x33FFFFFF);
            }
            int iconRight = line.x() + line.width() - 4;
            if (!e.choices().isEmpty()) {
                fr.drawString("choose", iconRight - fr.getStringWidth("choose"), y + 3, 0xFFAA00);
                iconRight -= fr.getStringWidth("choose") + 4;
            }
            for (Reward rw : e.rewards()) {
                iconRight -= 14;
                ItemStack icon = rewardIcon(rw);
                if (icon != null) {
                    RenderHelper.enableGUIStandardItemLighting();
                    itemRender.renderItemAndEffectIntoGUI(icon, iconRight, y - 1);
                    RenderHelper.disableStandardItemLighting();
                } else {
                    fr.drawString("?", iconRight + 3, y + 3, 0xAAAAAA);
                }
            }
            Ui.drawText(fr, QuestText.title(e.quest()), line.x() + 8, y + 3, hover ? 0xFFFFFFA0 : 0xFFFFFFFF, Math.max(10, iconRight - line.x() - 12));
            hits.add(new Object[] {line, (Runnable) () -> claim(e)});
        }
        unscissor();
        if (entries.isEmpty()) {
            fr.drawStringWithShadow("Nothing to claim right now.", list.x() + 8, list.y() + 8, 0x888899);
        }
        if (maxScroll > 0) {
            int knob = Math.max(12, list.height() * list.height() / contentHeight);
            int ky = list.y() + (list.height() - knob) * scroll / maxScroll;
            Gui.drawRect(list.x() + list.width() - 3, ky, list.x() + list.width(), ky + knob, 0xFF808080);
        }

        int by = win.y() + win.height() - 24;
        int bw = (win.width() - 16) / 3;
        Rect xp = new Rect(win.x() + 4, by, bw, 18);
        Rect all = new Rect(win.x() + 8 + bw, by, bw, 18);
        Rect close = new Rect(win.x() + 12 + 2 * bw, by, bw, 18);
        button(fr, xp, "Claim XP", mouseX, mouseY, hasXp());
        button(fr, all, "Claim All", mouseX, mouseY, !entries.isEmpty());
        button(fr, close, "Close", mouseX, mouseY, true);
        hits.add(new Object[] {xp, (Runnable) this::claimXp});
        hits.add(new Object[] {all, (Runnable) () -> {
            if (!entries.isEmpty()) {
                QuestNet.claimAll();
            }
        }});
        hits.add(new Object[] {close, (Runnable) () -> mc.displayGuiScreen(parent)});
    }

    private void button(FontRenderer fr, Rect b, String label, int mx, int my, boolean enabled) {
        Ui.button(b, label, b.contains(mx, my), enabled, false);
    }

    static ItemStack rewardIcon(Reward rw) {
        return SlotIcons.rewardStack(rw);
    }

    private boolean hasXp() {
        for (Entry e : entries) {
            for (Reward r : e.rewards()) {
                if (r.type().startsWith("xp")) {
                    return true;
                }
            }
        }
        return false;
    }

    private void claim(Entry e) {
        for (Reward r : e.rewards()) {
            QuestNet.claim(r.id(), -1);
        }
        chooseNext(e.quest(), e.choices(), 0);
    }

    /**
     * Opens the window of each choice reward in turn, starting at {@code from}. Claiming one opens the next; Back or Esc
     * returns here and leaves the rest unclaimed.
     */
    private void chooseNext(Quest q, List<Reward> choices, int from) {
        QuestBook book = ClientQuests.book();
        if (book == null) {
            return;
        }
        for (int i = from; i < choices.size(); i++) {
            String id = choices.get(i).id();
            int next = i + 1;
            ValidItemsScreen window = choiceWindow(this, book, q, choices.get(i), index -> {
                QuestNet.claim(id, index);
                chooseNext(q, choices, next);
            });
            if (window != null) {
                mc.displayGuiScreen(window);
                return;
            }
        }
    }

    /** The window that offers the entries of a choice reward, or null when its table has none. */
    static ValidItemsScreen choiceWindow(GuiScreen parent, QuestBook book, Quest q, Reward rw, IntConsumer picker) {
        RewardTable table = book.tables().get(QuestText.tableId(rw));
        if (table == null || table.entries.isEmpty()) {
            return null;
        }
        List<ItemStack> icons = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        for (WeightedReward wr : table.entries) {
            ItemStack icon = rewardIcon(wr.reward());
            icons.add(icon == null || icon.isEmpty() ? new ItemStack(Blocks.CHEST) : icon);
            labels.add(QuestText.reward(wr.reward()));
        }
        return ValidItemsScreen.forChoosing(parent, QuestText.title(q), icons, labels, picker);
    }

    private void claimXp() {
        for (Entry e : entries) {
            for (Reward r : e.rewards()) {
                if (r.type().startsWith("xp")) {
                    QuestNet.claim(r.id(), -1);
                }
            }
        }
    }

    private void scissor(Rect r) {
        com.levviata.reflib.gui.Draw.scissor(r);
    }

    private void unscissor() {
        com.levviata.reflib.gui.Draw.unscissor();
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
        if (button != 0) {
            return;
        }
        boolean inList = listView != null && maxScrollNow > 0 && listView.contains(mouseX, mouseY);
        for (int i = hits.size() - 1; i >= 0; i--) {
            if (((Rect) hits.get(i)[0]).contains(mouseX, mouseY)) {
                Runnable action = (Runnable) hits.get(i)[1];
                if (inList) {
                    // Dragging scrolls the list; the click only goes through if the button comes up without a drag.
                    listDrag.press(mouseY);
                    heldClick = action;
                } else {
                    action.run();
                }
                return;
            }
        }
        if (inList) {
            listDrag.press(mouseY);
            heldClick = null;
            return;
        }
        if (!window().contains(mouseX, mouseY)) {
            mc.displayGuiScreen(parent);
        }
    }

    @Override
    protected void mouseClickMove(int mouseX, int mouseY, int button, long timeSinceLastClick) {
        int moved = listDrag.drag(mouseY, 1);
        if (moved != 0) {
            scroll = Math.max(0, Math.min(maxScrollNow, scroll + moved));
        }
    }

    @Override
    protected void mouseReleased(int mouseX, int mouseY, int state) {
        if (listDrag.pressed()) {
            boolean dragged = listDrag.release();
            Runnable held = heldClick;
            heldClick = null;
            if (!dragged && held != null) {
                held.run();
            }
        }
    }

    @Override
    protected void keyTyped(char typed, int keyCode) throws IOException {
        if (keyCode == Keyboard.KEY_ESCAPE) {
            mc.displayGuiScreen(parent);
        }
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0) {
            scroll -= Integer.signum(wheel) * 14;
        }
    }
}
