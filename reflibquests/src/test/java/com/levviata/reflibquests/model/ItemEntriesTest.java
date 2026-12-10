/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.levviata.reflib.api.data.DataNode;

import com.levviata.reflibquests.model.Definitions.Task;

class ItemEntriesTest {

    private static DataNode.Compound entry(String id, long count) {
        DataNode.Compound c = DataNode.Compound.empty().with("id", id);
        return count > 1 ? c.with("count", count) : c;
    }

    private static DataNode.Compound params(long taskCount, DataNode.Compound... entries) {
        List<DataNode> list = new ArrayList<>(List.of(entries));
        DataNode.Compound p = DataNode.Compound.empty().with("item", new DataNode.Lst(list));
        return taskCount > 1 ? p.with("count", taskCount) : p;
    }

    @Test
    void anEntryNeedsItsCountTimesTheTaskCount() {
        DataNode.Compound p = params(3, entry("minecraft:stone", 2), entry("minecraft:dirt", 1));
        assertEquals(6, ItemEntries.required(p, 0));
        assertEquals(3, ItemEntries.required(p, 1));
    }

    @Test
    void aListOfOneEntryCountsItems() {
        DataNode.Compound p = params(2, entry("minecraft:stone", 5));
        assertFalse(ItemEntries.multi(p));
        assertEquals(10, Task.itemCount(p));
        assertEquals(10, new Task("t", "item", p).maxProgress());
    }

    @Test
    void aListOfSeveralEntriesCountsEntriesAndOneIsEnoughByDefault() {
        DataNode.Compound p = params(1, entry("a:a", 1), entry("b:b", 1), entry("c:c", 1));
        assertTrue(ItemEntries.multi(p));
        assertEquals(1, ItemEntries.minSubmitted(p));
        assertEquals(1, new Task("t", "item", p).maxProgress());
        assertEquals(2, new Task("t", "item", p.with("min_submitted", 2)).maxProgress());
        assertEquals(3, new Task("t", "item", p.with("min_submitted", 9)).maxProgress(), "never more than the entries there are");
        assertEquals(1, new Task("t", "item", p.with("min_submitted", 0)).maxProgress(), "never less than one");
    }

    @Test
    void theSignatureChangesWithTheList() {
        long before = ItemEntries.signature(params(1, entry("a:a", 1), entry("b:b", 1)));
        assertEquals(before, ItemEntries.signature(params(5, entry("a:a", 1), entry("b:b", 1))), "the task's Count is not part of it");
        assertFalse(before == ItemEntries.signature(params(1, entry("b:b", 1), entry("a:a", 1))));
    }

    @Test
    void entryProgressBelongsToOneList() {
        TeamProgress p = new TeamProgress(UUID.randomUUID());
        assertTrue(p.setEntryProgress("t", 0, 4, 11));
        assertEquals(4, p.entryProgress("t", 0, 11));
        assertFalse(p.setEntryProgress("t", 0, 4, 11), "nothing changed");
        assertEquals(0, p.entryProgress("t", 0, 12), "another list");
        p.setEntryProgress("t", 1, 2, 12);
        assertEquals(0, p.entryProgress("t", 0, 12), "the old list's progress was dropped");
        assertEquals(2, p.entryProgress("t", 1, 12));
    }

    @Test
    void entryProgressSurvivesTheSavedFile() {
        UUID id = UUID.randomUUID();
        TeamProgress p = new TeamProgress(id);
        p.setEntryProgress("t", 2, 7, 99);
        TeamProgress back = ProgressCodec.read(id, ProgressCodec.write(p));
        assertEquals(7, back.entryProgress("t", 2, 99));
        assertTrue(back.clearEntries("t"));
        assertEquals(0, back.entryProgress("t", 2, 99));
    }
}
