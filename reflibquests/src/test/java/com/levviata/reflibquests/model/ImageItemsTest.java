/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.model;

import static com.levviata.reflibquests.model.BookEditor.Result.INVALID;
import static com.levviata.reflibquests.model.BookEditor.Result.NOT_FOUND;
import static com.levviata.reflibquests.model.BookEditor.Result.OK;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.levviata.reflib.api.data.DataNode;
import com.levviata.reflibquests.model.Definitions.Chapter;
import com.levviata.reflibquests.model.Definitions.ChapterImage;
import com.levviata.reflibquests.model.Definitions.Quest;

/** Quests and pictures moved, deleted and pasted together. */
class ImageItemsTest {

    private QuestBook book;
    private BookEditor ed;
    private Chapter chapter;

    @BeforeEach
    void setUp() {
        book = new QuestBook();
        ed = new BookEditor(book, new Random(21));
        chapter = ed.createChapter("First");
    }

    private String image(double x, double y, boolean locked) {
        String id = ed.createImage(chapter.id, "a:b.png", x, y, 1, 1);
        assertNotNull(id);
        if (locked) {
            assertEquals(OK, ed.setImageProps(id, DataNode.Compound.empty().with("position_locked", "true")));
        }
        return id;
    }

    private ChapterImage get(Chapter c, String id) {
        return c.images.stream().filter(i -> i.id().equals(id)).findFirst().orElse(null);
    }

    private static DataNode.Compound at(String id, double x, double y) {
        return DataNode.Compound.empty().with("id", id).with("x", x).with("y", y);
    }

    private static DataNode.Compound moves(List<DataNode.Compound> quests, List<DataNode.Compound> images) {
        return DataNode.Compound.empty().with("moves", new DataNode.Lst(new ArrayList<DataNode>(quests)))
                .with("images", new DataNode.Lst(new ArrayList<DataNode>(images)));
    }

    private static DataNode.Lst ids(String... ids) {
        List<DataNode> out = new ArrayList<>();
        for (String id : ids) {
            out.add(new DataNode.Str(id));
        }
        return new DataNode.Lst(out);
    }

    @Test
    void questsAndPicturesMoveTogether() {
        Quest q = ed.createQuest(chapter.id, 1, 1);
        String img = image(3, 3, false);
        assertEquals(OK, ed.moveItems(moves(List.of(at(q.id, 5, 6)), List.of(at(img, 7.13, 8)))));
        assertEquals(5, q.x);
        assertEquals(6, q.y);
        assertEquals(7.0, get(chapter, img).raw().getDouble("x", 0), "pictures snap like quests do");
        assertEquals(8, get(chapter, img).raw().getDouble("y", 0));
    }

    @Test
    void aLockedPictureStaysWhileTheRestMoves() {
        Quest q = ed.createQuest(chapter.id, 1, 1);
        String locked = image(3, 3, true);
        String free = image(4, 4, false);
        assertEquals(OK, ed.moveItems(moves(List.of(at(q.id, 2, 2)), List.of(at(locked, 9, 9), at(free, 9, 9)))));
        assertEquals(3, get(chapter, locked).raw().getDouble("x", 0));
        assertEquals(9, get(chapter, free).raw().getDouble("x", 0));
        assertEquals(2, q.x);
    }

    @Test
    void movingOnlyLockedPicturesIsRefusedAndBadInputChangesNothing() {
        String locked = image(3, 3, true);
        assertEquals(INVALID, ed.moveItems(moves(List.of(), List.of(at(locked, 9, 9)))));
        assertEquals(INVALID, ed.moveItems(moves(List.of(), List.of())));
        Quest q = ed.createQuest(chapter.id, 1, 1);
        assertEquals(NOT_FOUND, ed.moveItems(moves(List.of(at(q.id, 5, 5)), List.of(at("nope", 1, 1)))));
        assertEquals(1, q.x, "nothing moved because one entry was unknown");
        assertEquals(INVALID, ed.moveItems(moves(List.of(at(q.id, Double.NaN, 5)), List.of())));
    }

    @Test
    void deletingKeepsLockedPictures() {
        Quest q = ed.createQuest(chapter.id, 1, 1);
        String locked = image(3, 3, true);
        String free = image(4, 4, false);
        assertEquals(OK, ed.deleteItems(DataNode.Compound.empty().with("ids", ids(q.id)).with("images", ids(locked, free))));
        assertTrue(chapter.quests.isEmpty());
        assertEquals(1, chapter.images.size());
        assertEquals(locked, chapter.images.get(0).id());
        assertEquals(INVALID, ed.deleteItems(DataNode.Compound.empty().with("ids", ids()).with("images", ids(locked))),
                "only a locked picture was left to delete");
        assertEquals(NOT_FOUND, ed.deleteItems(DataNode.Compound.empty().with("ids", ids("zz")).with("images", ids("yy"))));
        assertEquals(INVALID, ed.deleteImage(locked), "a lone delete is refused for a locked picture too");
        assertEquals(1, chapter.images.size());
    }

    @Test
    void pastingPicturesAndQuestsKeepsTheirDistancesAndProperties() {
        Quest q = ed.createQuest(chapter.id, 4, 4);
        String img = image(2, 6, false);
        assertEquals(OK, ed.setImageProps(img, DataNode.Compound.empty().with("z", "3").with("alpha", "120")));
        Chapter other = ed.createChapter("Second");
        List<String> made = ed.pasteItems(other.id, List.of(q.id), List.of(img), 10, 10, true);
        assertNotNull(made);
        assertEquals(2, made.size());
        // The corner is the smallest x (2, from the picture) and the smallest y (4, from the quest).
        Quest copy = other.quests.get(0);
        assertEquals(12, copy.x);
        assertEquals(10, copy.y);
        ChapterImage pic = other.images.get(0);
        assertEquals(10, pic.raw().getDouble("x", 0));
        assertEquals(12, pic.raw().getDouble("y", 0));
        assertNotEquals(img, pic.id());
        assertEquals(pic.id(), pic.raw().getString("id", ""));
        assertEquals(3.0, pic.raw().getDouble("z", 0), "Z is kept");
        assertEquals(120, pic.raw().getInt("alpha", 0), "so is everything else");
        assertEquals(1, chapter.images.size(), "the original stays");
    }

    @Test
    void aCopyOfALockedPictureIsLocked() {
        String locked = image(2, 2, true);
        List<String> made = ed.pasteItems(chapter.id, List.of(), List.of(locked), 8, 8, true);
        assertNotNull(made);
        ChapterImage copy = get(chapter, made.get(0));
        assertTrue(BookEditor.isLocked(copy));
        assertEquals(8, copy.raw().getDouble("x", 0));
    }

    @Test
    void pasteLimitsAndEmptyPastesAreRefused() {
        assertNull(ed.pasteItems(chapter.id, List.of(), List.of(), 1, 1, true));
        assertNull(ed.pasteItems(chapter.id, List.of("nope"), List.of("nope"), 1, 1, true));
        assertNull(ed.pasteItems("nope", List.of(), List.of(image(1, 1, false)), 1, 1, true));
        List<String> many = new ArrayList<>();
        for (int i = 0; i <= BookEditor.MAX_PASTE; i++) {
            many.add("x" + i);
        }
        assertNull(ed.pasteItems(chapter.id, many, List.of(), 1, 1, true));
    }

    @Test
    void pasteQuestsStillWorksOnItsOwn() {
        Quest q = ed.createQuest(chapter.id, 4, 4);
        List<String> made = ed.pasteQuests(chapter.id, List.of(q.id), 10, 10, true);
        assertNotNull(made);
        assertEquals(2, chapter.quests.size());
        assertEquals(10, chapter.quests.get(1).x);
    }
}
