/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.model;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.levviata.reflibquests.model.Definitions.Chapter;
import com.levviata.reflibquests.model.Definitions.Quest;

class DependencyLoopTest {

    private QuestBook book;
    private BookEditor ed;
    private Quest a;
    private Quest b;
    private Quest c;

    @BeforeEach
    void setUp() {
        book = new QuestBook();
        ed = new BookEditor(book, new Random(7));
        Chapter chapter = ed.createChapter("Chapter");
        a = ed.createQuest(chapter.id, 0, 0);
        b = ed.createQuest(chapter.id, 1, 0);
        c = ed.createQuest(chapter.id, 2, 0);
    }

    @Test
    void aQuestCannotNeedItself() {
        assertTrue(QuestRules.dependencyLoops(book, a.id, a.id));
    }

    @Test
    void unrelatedQuestsDoNotLoop() {
        assertFalse(QuestRules.dependencyLoops(book, a.id, b.id));
        assertFalse(QuestRules.dependencyLoops(book, b.id, a.id));
    }

    @Test
    void loopsAreFoundDirectlyAndThroughOtherQuests() {
        ed.toggleDependency(b.id, a.id);
        ed.toggleDependency(c.id, b.id);
        assertTrue(QuestRules.dependencyLoops(book, a.id, b.id), "a needs b, b needs a");
        assertTrue(QuestRules.dependencyLoops(book, a.id, c.id), "a needs c, c needs b, b needs a");
        assertFalse(QuestRules.dependencyLoops(book, c.id, a.id), "c already needs a through b, nothing loops");
    }

    @Test
    void anUnknownQuestNeverLoops() {
        assertFalse(QuestRules.dependencyLoops(book, a.id, "missing"));
    }
}
