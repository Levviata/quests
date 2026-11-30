/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.function.Supplier;

import com.levviata.reflib.api.data.DataNode;
import com.levviata.reflibquests.io.BookCodec;
import com.levviata.reflibquests.model.Definitions.Reward;
import com.levviata.reflibquests.model.Definitions.RewardTable;
import com.levviata.reflibquests.model.Definitions.WeightGroup;
import com.levviata.reflibquests.model.Definitions.WeightedReward;

import org.junit.jupiter.api.Test;

class WeightGroupsTest {

    private final Set<String> heldOut = new HashSet<>();
    private int made;
    private final Supplier<String> ids = () -> "g" + ++made;

    private static RewardTable table(float... weights) {
        RewardTable t = new RewardTable("t");
        for (int i = 0; i < weights.length; i++) {
            t.entries.add(new WeightedReward(weights[i], new Reward("r" + i, "custom", DataNode.Compound.empty())));
        }
        return t;
    }

    private static float weight(RewardTable t, int i) {
        return t.entries.get(i).weight();
    }

    @Test
    void sortingGroupsSharedWeightsOnly() {
        RewardTable t = table(2, 5, 2, 7);
        WeightGroups.sortAll(t, ids);
        assertEquals(1, t.groups.size());
        assertEquals("Weight Group 1", t.groups.get(0).title());
        assertEquals(List.of("r0", "r2"), t.groups.get(0).members());
        assertEquals(WeightGroups.WHITE, t.groups.get(0).color());
    }

    @Test
    void sortingPrefersExistingGroupsByDefaultNumberThenTitle() {
        RewardTable t = table(3);
        t.groups.add(new WeightGroup("a", "Alpha", 15, 3, List.of()));
        t.groups.add(new WeightGroup("n10", "Weight Group 10", 15, 3, List.of()));
        t.groups.add(new WeightGroup("n2", "Weight Group 2", 15, 3, List.of()));
        assertEquals("n2", WeightGroups.target(t, 3).id());
        WeightGroups.sortAll(t, ids);
        assertEquals("n2", WeightGroups.groupOf(t, "r0").id());
        t.groups.removeIf(g -> g.id().startsWith("n"));
        t.groups.add(new WeightGroup("b", "beta", 15, 3, List.of()));
        assertEquals("a", WeightGroups.target(t, 3).id());
    }

    @Test
    void titlesAreUniqueAndDefaultsReuseTheSmallestNumber() {
        RewardTable t = table();
        t.groups.add(new WeightGroup("a", "Weight Group 1", 15, 1, List.of()));
        t.groups.add(new WeightGroup("c", "Weight Group 3", 15, 1, List.of()));
        assertEquals("Weight Group 2", WeightGroups.nextTitle(t));
        t.groups.add(new WeightGroup("d", "Rare", 15, 1, List.of()));
        assertEquals("rare 2", WeightGroups.uniqueTitle(t, "rare", "a"));
        assertEquals("Rare", WeightGroups.uniqueTitle(t, "Rare", "d"));
    }

    @Test
    void changingAWeightLeavesTheGroup() {
        RewardTable t = table(2, 2, 4, 4);
        WeightGroups.sortAll(t, ids);
        WeightGroups.setEntryWeight(t, "r0", 4, false, heldOut, ids);
        assertNull(WeightGroups.groupOf(t, "r0"));
        WeightGroups.setEntryWeight(t, "r1", 4, true, heldOut, ids);
        assertEquals("g2", WeightGroups.groupOf(t, "r1").id());
    }

    @Test
    void automaticSortingMakesAGroupWithAnotherLooseEntry() {
        RewardTable t = table(2, 9);
        WeightGroups.setEntryWeight(t, "r1", 2, true, heldOut, ids);
        assertEquals(List.of("r0", "r1"), t.groups.get(0).members());
    }

    @Test
    void draggedOutEntriesStayOut() {
        RewardTable t = table(2, 2, 2);
        WeightGroups.sortAll(t, ids);
        WeightGroups.dragOut(t, "r0", heldOut);
        assertEquals(2f, weight(t, 0));
        WeightGroups.setGroupWeight(t, "g1", 6, true, heldOut);
        WeightGroups.setGroupWeight(t, "g1", 2, true, heldOut);
        assertNull(WeightGroups.groupOf(t, "r0"));
        heldOut.clear();
        WeightGroups.sortAll(t, ids);
        assertEquals("g1", WeightGroups.groupOf(t, "r0").id());
    }

    @Test
    void droppingEntries() {
        RewardTable t = table(2, 2, 5);
        WeightGroups.dropOnEntry(t, "r0", "r2", heldOut, ids);
        assertTrue(t.groups.isEmpty());
        WeightGroups.dropOnEntry(t, "r0", "r1", heldOut, ids);
        assertEquals(1, t.groups.size());
        WeightGroups.dropOnEntry(t, "r2", "r0", heldOut, ids);
        assertEquals(2f, weight(t, 2));
        assertEquals(3, t.groups.get(0).members().size());
    }

    @Test
    void creatingAndDeleting() {
        RewardTable t = table(2, 8);
        String empty = WeightGroups.create(t, null, ids);
        assertEquals(8f, WeightGroups.byId(t, empty).weight());
        String with = WeightGroups.create(t, "r0", ids);
        assertEquals(2f, WeightGroups.byId(t, with).weight());
        WeightGroups.delete(t, with, false);
        assertEquals(2, t.entries.size());
        String again = WeightGroups.create(t, "r0", ids);
        WeightGroups.delete(t, again, true);
        assertEquals(1, t.entries.size());
    }

    @Test
    void theEditorAppliesGroupsAndKeepsThemThroughSaving() {
        QuestBook book = new QuestBook();
        BookEditor ed = new BookEditor(book, new Random(1));
        String id = ed.createTable("Loot", "").id;
        String first = ed.addTableEntry(id, "custom", DataNode.Compound.empty(), 1);
        String second = ed.addTableEntry(id, "custom", DataNode.Compound.empty(), 3);
        List<WeightGroup> groups = List.of(new WeightGroup("0000000000000009", "Rare", 12, 3, List.of(first, second, "gone")));
        assertEquals(BookEditor.Result.OK,
                ed.setTableGroups(id, WeightGroups.write(groups).items(), DataNode.Compound.empty().with(first, 3.0)));
        RewardTable t = book.tables().get(id);
        assertEquals(List.of(first, second), t.groups.get(0).members());
        assertEquals(3f, weight(t, 0));
        RewardTable read = BookCodec.tableFrom(BookCodec.tableData(t));
        assertEquals(t.groups, read.groups);
        assertEquals(t.groups, DeepCopy.table(t).groups);
        ed.removeTableEntry(id, first);
        assertEquals(List.of(second), t.groups.get(0).members());
        List<WeightGroup> twice = List.of(new WeightGroup("1", "Rare", 15, 1, List.of()), new WeightGroup("2", "rare", 15, 1, List.of()));
        assertEquals(BookEditor.Result.INVALID, ed.setTableGroups(id, WeightGroups.write(twice).items(), DataNode.Compound.empty()));
    }
}
