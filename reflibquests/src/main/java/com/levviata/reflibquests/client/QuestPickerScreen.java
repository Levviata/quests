/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.client;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Function;

import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiScreen;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import com.levviata.reflib.gui.Metrics;
import com.levviata.reflib.gui.Rect;
import com.levviata.reflibquests.model.Definitions.Chapter;
import com.levviata.reflibquests.model.Definitions.Quest;
import com.levviata.reflibquests.model.QuestBook;
import com.levviata.reflibquests.text.RichText;

/**
 * The quest book's "Select Quest Object" search as a screen of its own, for menus that need to choose a quest. Every quest of
 * the book is listed, hidden ones too, sorted by title. A quest the caller does not accept is grayed out; clicking it shows the
 * reason in red under the list and the screen stays open.
 */
@SideOnly(Side.CLIENT)
final class QuestPickerScreen extends GuiScreen {

    private static final int ROW = QuestSectionRows.ROW;

    private final GuiScreen parent;
    private final Function<String, String> refusal;
    private final Consumer<String> picked;
    private final TextEditor query = new TextEditor("", 48);
    private final List<Object[]> hits = new ArrayList<>();
    private List<QuestSectionRows.Line> rows = List.of();
    private String rowsQuery;
    private int rowsVersion = -1;
    private int scroll;
    private int visibleRows;
    private Rect bar;
    private boolean draggingBar;
    private String message = "";

    /**
     * @param refusal gives the reason a quest can't be picked, or null when it can
     * @param picked receives the id of the quest that was picked; the screen then returns to {@code parent}
     */
    QuestPickerScreen(GuiScreen parent, Function<String, String> refusal, Consumer<String> picked) {
        this.parent = parent;
        this.refusal = refusal;
        this.picked = picked;
    }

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
        int w = Math.min(330, width - 40);
        // 12 pixels taller than the quest book's search, which has the same list; they hold the red line under it.
        int h = Math.min(260 + 12, height - 40);
        return new Rect((width - w) / 2, (height - h) / 2, w, h);
    }

    private void refreshRows() {
        String q = query.text();
        QuestBook book = ClientQuests.book();
        if (q.equals(rowsQuery) && rowsVersion == ClientQuests.bookVersion()) {
            return;
        }
        rowsQuery = q;
        rowsVersion = ClientQuests.bookVersion();
        scroll = 0;
        message = "";
        List<String> words = new ArrayList<>();
        for (String w : q.trim().toLowerCase(Locale.ROOT).split("\\s+")) {
            if (!w.isEmpty()) {
                words.add(w);
            }
        }
        List<QuestSectionRows.Line> out = new ArrayList<>();
        if (book != null) {
            Comparator<Quest> byTitle = Comparator.comparing(x -> RichText.stripCodes(QuestText.rawTitle(x)).toLowerCase(Locale.ROOT));
            for (Chapter chapter : book.chapters()) {
                List<Quest> found = new ArrayList<>();
                for (Quest quest : chapter.quests) {
                    StringBuilder hay = new StringBuilder(RichText.stripCodes(QuestText.rawTitle(quest))).append('\n')
                            .append(RichText.stripCodes(quest.subtitle));
                    for (String line : quest.description) {
                        hay.append('\n').append(RichText.stripCodes(line));
                    }
                    hay.append('\n').append(quest.id);
                    String lower = hay.toString().toLowerCase(Locale.ROOT);
                    boolean all = true;
                    for (String w : words) {
                        if (!lower.contains(w)) {
                            all = false;
                            break;
                        }
                    }
                    if (all) {
                        found.add(quest);
                    }
                }
                if (found.isEmpty()) {
                    continue;
                }
                found.sort(byTitle);
                out.add(new QuestSectionRows.Line(chapter, null));
                for (Quest quest : found) {
                    out.add(new QuestSectionRows.Line(chapter, quest));
                }
            }
        }
        rows = out;
    }

    private void choose(Quest q) {
        String reason = refusal.apply(q.id);
        if (reason != null) {
            message = reason;
            return;
        }
        picked.accept(q.id);
        mc.displayGuiScreen(parent);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        hits.clear();
        drawDefaultBackground();
        refreshRows();
        FontRenderer fr = fontRenderer;
        Rect win = window();
        Ui.window(win, 20);
        fr.drawStringWithShadow("Select Quest Object", win.x() + 7, win.y() + 7, 0xFFFFFF);
        Rect close = new Rect(win.x() + win.width() - 3 - Ui.CLOSE_SIZE, win.y() + 2, Ui.CLOSE_SIZE, Ui.CLOSE_SIZE);
        Ui.closeButton(close, close.contains(mouseX, mouseY));
        hits.add(new Object[] {close, (Runnable) () -> mc.displayGuiScreen(parent)});
        Rect field = new Rect(win.x() + 6, win.y() + 20, win.width() - 26, 14);
        RewardTablesScreen.drawFieldText(fr, field, query);
        // The last 12 pixels of the window are kept for the red line that says why a pick was refused.
        Rect list = new Rect(win.x() + 6, win.y() + 38, win.width() - 26 - Metrics.SCROLL_W, win.height() - 44 - 12);
        Ui.content(list);
        visibleRows = Math.max(1, list.height() / ROW);
        int maxScroll = Math.max(0, rows.size() - visibleRows);
        scroll = Math.max(0, Math.min(maxScroll, scroll));
        for (int i = 0; i < visibleRows && scroll + i < rows.size(); i++) {
            QuestSectionRows.Line line = rows.get(scroll + i);
            Rect rr = new Rect(list.x() + 1, list.y() + i * ROW, list.width() - 2, ROW);
            if (line.header()) {
                QuestSectionRows.draw(fr, rr, line, false, false);
                continue;
            }
            boolean refused = refusal.apply(line.quest().id) != null;
            QuestSectionRows.draw(fr, rr, line, rr.contains(mouseX, mouseY), refused);
            hits.add(new Object[] {rr, (Runnable) () -> choose(line.quest())});
        }
        if (rows.isEmpty()) {
            com.levviata.reflib.gui.Draw.emptyState(list, "Nothing found.", Ui.palette());
        }
        bar = new Rect(list.x() + list.width() + 3, list.y(), Metrics.SCROLL_W, list.height());
        com.levviata.reflib.gui.Draw.scrollbar(bar, scroll, visibleRows, rows.size(), Ui.palette(), draggingBar);
        if (!message.isEmpty()) {
            Ui.drawText(fr, message, list.x() + 1, list.y() + list.height() + 3, 0xFFFF5555, win.width() - 12);
        }
    }

    private void dragBarTo(int mouseY) {
        int maxScroll = Math.max(0, rows.size() - visibleRows);
        int thumb = Metrics.thumbHeight(visibleRows, rows.size(), bar.height());
        scroll = Metrics.offsetForThumb(mouseY - bar.y() - thumb / 2, maxScroll, bar.height(), thumb);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
        if (button != 0) {
            return;
        }
        if (bar != null && rows.size() > visibleRows && bar.contains(mouseX, mouseY)) {
            draggingBar = true;
            dragBarTo(mouseY);
            return;
        }
        for (int i = hits.size() - 1; i >= 0; i--) {
            if (((Rect) hits.get(i)[0]).contains(mouseX, mouseY)) {
                ((Runnable) hits.get(i)[1]).run();
                return;
            }
        }
    }

    @Override
    protected void mouseClickMove(int mouseX, int mouseY, int button, long timeSinceLastClick) {
        if (draggingBar && bar != null) {
            dragBarTo(mouseY);
        }
    }

    @Override
    protected void mouseReleased(int mouseX, int mouseY, int state) {
        draggingBar = false;
    }

    @Override
    protected void keyTyped(char typed, int keyCode) throws IOException {
        if (keyCode == Keyboard.KEY_ESCAPE) {
            mc.displayGuiScreen(parent);
        } else if (keyCode == Keyboard.KEY_RETURN || keyCode == Keyboard.KEY_NUMPADENTER) {
            rows.stream().filter(r -> !r.header()).findFirst().ifPresent(r -> choose(r.quest()));
        } else {
            RewardTablesScreen.typeInto(query, typed, keyCode, false);
        }
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0) {
            scroll = Math.max(0, Math.min(Math.max(0, rows.size() - visibleRows), scroll - Integer.signum(wheel) * 3));
        }
    }
}
