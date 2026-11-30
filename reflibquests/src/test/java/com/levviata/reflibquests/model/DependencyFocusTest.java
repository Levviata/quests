/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.UUID;

import com.levviata.reflibquests.model.DependencyFocus.Candidate;
import com.levviata.reflibquests.model.Definitions.Chapter;
import com.levviata.reflibquests.model.Definitions.Quest;

import org.junit.jupiter.api.Test;

class DependencyFocusTest {

    @Test
    void theCurrentChapterComesFirstThenProgressThenTitle() {
        List<Candidate> all = List.of(new Candidate("z", "Zinc", 1, 2), new Candidate("a", "Apple", 2, 4),
                new Candidate("b", "Bread", 1, 10));
        assertEquals("b", DependencyFocus.chapter(all, "b"));
        assertEquals("a", DependencyFocus.chapter(all, "other"));
        assertNull(DependencyFocus.chapter(List.of(), "b"));
    }

    @Test
    void zoomChangesOnlyWhenSomethingWouldBeOffScreen() {
        assertEquals(1.5, DependencyFocus.fitZoom(1.5, List.of(new double[] {20, 20, 10}), 200, 100));
        assertEquals(0.5, DependencyFocus.fitZoom(1.5, List.of(new double[] {-390, 20, 10}), 200, 100), 1e-9);
    }

    @Test
    void theArrowNeedsOneUnlockedDependency() {
        QuestBook book = new QuestBook();
        Chapter c = new Chapter("c");
        Quest root = new Quest("root");
        Quest middle = new Quest("middle");
        Quest end = new Quest("end");
        middle.dependencies.add("root");
        end.dependencies.add("middle");
        c.quests.addAll(List.of(root, middle, end));
        book.chapters().add(c);
        book.reindex();
        TeamProgress p = new TeamProgress(UUID.randomUUID());
        assertTrue(QuestRules.anyDependencyUnlocked(book, p, middle));
        assertFalse(QuestRules.anyDependencyUnlocked(book, p, end));
        p.completed.put("root", 1L);
        assertTrue(QuestRules.anyDependencyUnlocked(book, p, end));
        assertFalse(QuestRules.anyDependencyUnlocked(book, p, root));
    }
}
