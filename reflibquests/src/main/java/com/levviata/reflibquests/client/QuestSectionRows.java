/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.client;

import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import com.levviata.reflib.gui.Rect;
import com.levviata.reflibquests.model.Definitions.Chapter;
import com.levviata.reflibquests.model.Definitions.Quest;
import com.levviata.reflibquests.text.RichText;

/**
 * The rows of the "Select Quest Object" lists, drawn the same in the quest book's search and in the quest picker: a chapter
 * header on the category separator texture, then the quests of that chapter.
 */
@SideOnly(Side.CLIENT)
final class QuestSectionRows {

    /** The height of every row, headers included, so lists scroll a row at a time. */
    static final int ROW = 14;

    private QuestSectionRows() {}

    /** A chapter header when {@code quest} is null, else one quest of {@code chapter}. */
    record Line(Chapter chapter, Quest quest) {

        boolean header() {
            return quest == null;
        }
    }

    static String chapterName(Chapter c) {
        return RichText.stripCodes(c.title.isEmpty() ? c.id : c.title);
    }

    /**
     * Draws one row in {@code rr}.
     *
     * @param hover whether the mouse is over a row that can be clicked
     * @param grayed a quest that can't be picked
     */
    static void draw(FontRenderer fr, Rect rr, Line line, boolean hover, boolean grayed) {
        if (hover) {
            Gui.drawRect(rr.x(), rr.y(), rr.x() + rr.width(), rr.y() + rr.height(), 0x55FFFFFF);
        }
        if (line.header()) {
            Ui.separator(rr);
            Ui.drawHeading(fr, fr.trimStringToWidth(chapterName(line.chapter()), rr.width() - 10), rr.x() + 4, rr.y() + 3, 0xFFFF55);
        } else {
            Quest q = line.quest();
            int tx = rr.x() + 3;
            QuestIcons.draw(q, tx, rr.y() + 3, 0.5f);
            tx += 12;
            Ui.drawText(fr, QuestText.title(q), tx, rr.y() + 3, grayed ? 0xFF777777 : 0xFFFFE060, rr.x() + rr.width() - tx - 3);
        }
    }
}
