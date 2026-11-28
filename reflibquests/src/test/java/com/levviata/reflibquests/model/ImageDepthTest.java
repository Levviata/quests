/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import com.levviata.reflib.api.data.DataNode;
import com.levviata.reflibquests.model.Definitions.Chapter;
import com.levviata.reflibquests.model.Definitions.ChapterImage;
import com.levviata.reflibquests.model.Definitions.Quest;

import org.junit.jupiter.api.Test;

class ImageDepthTest {

    private static ChapterImage ordered(String id, int order) {
        return new ChapterImage(id, DataNode.Compound.empty().with("order", order));
    }

    private static List<Double> upgraded(double questZ, ChapterImage... images) {
        QuestBook book = new QuestBook();
        Chapter c = new Chapter("c");
        Quest q = new Quest("q");
        q.z = questZ;
        c.quests.add(q);
        c.images.addAll(List.of(images));
        book.chapters().add(c);
        book.reindex();
        book.reindex();
        assertTrue(c.images.stream().noneMatch(i -> i.raw().has("order")), "only the export writes the old ordering");
        return c.images.stream().map(ImageDepth::of).toList();
    }

    @Test
    void oldOrderingMovesDownToZeroAndBelow() {
        assertEquals(List.of(-2.0, -1.0, 0.0), upgraded(0, ordered("a", 0), ordered("b", 1), ordered("c", 2)));
    }

    @Test
    void orderingAlreadyBelowZeroIsKept() {
        assertEquals(List.of(-7.0, -3.0), upgraded(0, ordered("a", -7), ordered("b", -3)));
    }

    @Test
    void picturesStayUnderAQuestBelowZero() {
        assertEquals(List.of(-7.0, -5.0), upgraded(-5, ordered("a", 0), ordered("b", 2)));
    }

    @Test
    void anExistingZIsLeftAlone() {
        ChapterImage placed = new ChapterImage("p", DataNode.Compound.empty().with("z", 8.5).with("order", 3));
        assertEquals(List.of(8.5, 0.0), upgraded(0, placed, ordered("a", 4)));
    }

    @Test
    void exportCarriesTheOrderFtbQuestsReads() {
        assertEquals(-3, ImageDepth.forExport(DataNode.Compound.empty().with("z", -2.6)).getInt("order", 0));
    }
}
