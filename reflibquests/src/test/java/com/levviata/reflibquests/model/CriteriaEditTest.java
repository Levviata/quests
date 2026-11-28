/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.model;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.levviata.reflib.api.data.DataNode;
import com.levviata.reflibquests.io.UpstreamExporter;
import com.levviata.reflibquests.io.UpstreamImporter;
import com.levviata.reflibquests.model.Definitions.Chapter;
import com.levviata.reflibquests.model.Definitions.Quest;
import com.levviata.reflibquests.model.Definitions.Reward;
import com.levviata.reflibquests.model.Definitions.Task;

class CriteriaEditTest {

    @TempDir
    Path dir;

    private static QuestBook book() {
        QuestBook book = new QuestBook();
        Chapter chapter = new Chapter("0000000000000001");
        Quest quest = new Quest("00000000000000A1");
        DataNode.Compound params = DataNode.Compound.empty().with("advancement", "minecraft:husbandry/balanced_diet");
        quest.tasks.add(new Task("00000000000000B1", "advancement", params));
        quest.rewards.add(new Reward("00000000000000C1", "advancement", params));
        chapter.quests.add(quest);
        book.chapters().add(chapter);
        book.reindex();
        return book;
    }

    private static Quest quest(QuestBook book) {
        return book.chapters().get(0).quests.get(0);
    }

    @Test
    void criteriaSurviveSavingAndLoading() throws IOException {
        QuestBook book = book();
        BookEditor ed = new BookEditor(book, new java.util.Random(1));
        assertEquals(BookEditor.Result.OK, ed.setTaskProp("00000000000000B1", "criterion", "bread\napple"));
        assertEquals(BookEditor.Result.OK, ed.setRewardProp("00000000000000C1", "criterion", "carrot\nbeef"));
        UpstreamExporter.export(book, dir);
        Quest back = quest(UpstreamImporter.load(dir).book());
        assertEquals("apple", back.tasks.get(0).params().getString("criterion", ""));
        assertEquals(List.of("apple", "bread"), Criteria.of(back.tasks.get(0).params()));
        assertEquals("beef", back.rewards.get(0).params().getString("criterion", ""));
        assertEquals(List.of("beef", "carrot"), Criteria.of(back.rewards.get(0).params()));
    }

    @Test
    void anotherAdvancementClearsTheCriteria() {
        QuestBook book = book();
        BookEditor ed = new BookEditor(book, new java.util.Random(1));
        ed.setTaskProp("00000000000000B1", "criterion", "apple\nbread");
        ed.setRewardProp("00000000000000C1", "criterion", "apple");
        assertEquals(BookEditor.Result.OK, ed.setTaskProp("00000000000000B1", "target", "minecraft:husbandry/balanced_diet"));
        assertEquals(List.of("apple", "bread"), Criteria.of(quest(book).tasks.get(0).params()));
        assertEquals(BookEditor.Result.OK, ed.setTaskProp("00000000000000B1", "target", "minecraft:story/mine_stone"));
        assertEquals(BookEditor.Result.OK, ed.setRewardProp("00000000000000C1", "advancement", "minecraft:story/mine_stone"));
        assertEquals(List.of(), Criteria.of(quest(book).tasks.get(0).params()));
        assertEquals(List.of(), Criteria.of(quest(book).rewards.get(0).params()));
    }

    @Test
    void overlongCriteriaAreRefused() {
        BookEditor ed = new BookEditor(book(), new java.util.Random(1));
        assertEquals(BookEditor.Result.INVALID, ed.setTaskProp("00000000000000B1", "criterion", "x".repeat(201)));
        assertEquals(BookEditor.Result.INVALID, ed.setRewardProp("00000000000000C1", "criterion", "abcdefghi\n".repeat(900)));
    }
}
