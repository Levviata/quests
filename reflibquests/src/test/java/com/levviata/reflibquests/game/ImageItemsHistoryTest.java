/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.levviata.reflib.api.data.DataNode;
import com.levviata.reflibquests.model.BookEditor;
import com.levviata.reflibquests.model.Definitions.Chapter;
import com.levviata.reflibquests.model.Definitions.Quest;
import com.levviata.reflibquests.model.QuestBook;

/** A move, delete or paste of quests and pictures is one undo step. */
class ImageItemsHistoryTest {

    private QuestBook book;
    private BookEditor ed;
    private History history;
    private Chapter chapter;
    private Quest quest;
    private String image;

    @BeforeEach
    void setUp() {
        book = new QuestBook();
        ed = new BookEditor(book, new Random(3));
        history = new History();
        chapter = ed.createChapter("One");
        quest = ed.createQuest(chapter.id, 1, 1);
        image = ed.createImage(chapter.id, "a:b.png", 5, 5, 1, 1);
    }

    private static DataNode.Lst list(DataNode... items) {
        return new DataNode.Lst(new ArrayList<>(List.of(items)));
    }

    private void edit(String op, DataNode.Compound a, Runnable change) {
        History.Open open = History.begin(book, op, a);
        assertNotNull(open);
        change.run();
        history.commit(book, open);
    }

    private double imageX() {
        return book.chapter(chapter.id).images.get(0).raw().getDouble("x", 0);
    }

    @Test
    void movingQuestsAndPicturesIsOneUndoStep() {
        DataNode.Compound a = DataNode.Compound.empty()
                .with("moves", list(DataNode.Compound.empty().with("id", quest.id).with("x", 9.0).with("y", 9.0)))
                .with("images", list(DataNode.Compound.empty().with("id", image).with("x", 8.0).with("y", 8.0)));
        edit("move_items", a, () -> ed.moveItems(a));
        assertEquals(9, quest.x);
        assertEquals(8, imageX());
        assertEquals(1, history.undoCount());
        assertEquals("Moved 1 quest and 1 picture", history.undoLabel());
        history.undo(book);
        book.reindex();
        assertEquals(1, book.quest(quest.id).x);
        assertEquals(5, imageX());
        history.redo(book);
        book.reindex();
        assertEquals(9, book.quest(quest.id).x);
        assertEquals(8, imageX());
    }

    @Test
    void deletingAndPastingCanBeUndone() {
        DataNode.Compound del = DataNode.Compound.empty().with("ids", list(new DataNode.Str(quest.id))).with("images", list(new DataNode.Str(image)));
        edit("delete_items", del, () -> ed.deleteItems(del));
        assertTrue(chapter.quests.isEmpty() && chapter.images.isEmpty());
        history.undo(book);
        book.reindex();
        Chapter back = book.chapter(chapter.id);
        assertEquals(1, back.quests.size());
        assertEquals(1, back.images.size());

        DataNode.Compound paste = DataNode.Compound.empty().with("chapter", chapter.id);
        edit("paste_items", paste, () -> ed.pasteItems(chapter.id, List.of(quest.id), List.of(image), 20, 20, true));
        assertEquals(2, book.chapter(chapter.id).images.size());
        history.undo(book);
        book.reindex();
        assertEquals(1, book.chapter(chapter.id).images.size());
        assertEquals(1, book.chapter(chapter.id).quests.size());
    }
}
