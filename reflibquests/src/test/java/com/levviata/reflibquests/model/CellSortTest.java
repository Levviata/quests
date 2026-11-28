/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

class CellSortTest {

    private static final Map<String, CellSort.Key> KEYS = Map.of(
            "empty", CellSort.Key.FIRST,
            "gear", key("Gear", "thermal:gear"),
            "stone", key("Stone", "minecraft:stone"),
            "apple", key("\u00a76apple", "minecraft:apple"),
            "cable", key("Cable", "appliedenergistics2:cable"),
            "unnamed", key("", "minecraft:bare"),
            "unknown", CellSort.Key.LAST);

    private static final List<String> ORIGINAL = List.of("empty", "gear", "stone", "apple", "cable", "unnamed", "unknown");

    private static CellSort.Key key(String name, String id) {
        return CellSort.Key.of(name, id, CellSort.modOf(id));
    }

    private static List<String> sorted(CellSort.Order order, boolean byMod) {
        return CellSort.sort(ORIGINAL, KEYS::get, order, byMod);
    }

    @Test
    void noneKeepsTheOriginalOrder() {
        assertEquals(ORIGINAL, sorted(CellSort.Order.NONE, false));
    }

    @Test
    void namesDecideAndTheIdStandsInForAMissingOne() {
        // "minecraft:bare" is compared by its id.
        assertEquals(List.of("empty", "apple", "cable", "gear", "unnamed", "stone", "unknown"), sorted(CellSort.Order.AZ, false));
    }

    @Test
    void reverseKeepsTheEmptyCellFirstAndTheUnknownOneLast() {
        assertEquals(List.of("empty", "stone", "unnamed", "gear", "cable", "apple", "unknown"), sorted(CellSort.Order.ZA, false));
    }

    @Test
    void modAloneGroupsFromAToZAndKeepsTheOrderInside() {
        assertEquals(List.of("empty", "cable", "stone", "apple", "unnamed", "gear", "unknown"), sorted(CellSort.Order.NONE, true));
    }

    @Test
    void bothAtOnce() {
        assertEquals(List.of("empty", "cable", "apple", "unnamed", "stone", "gear", "unknown"), sorted(CellSort.Order.AZ, true));
        assertEquals(List.of("empty", "gear", "stone", "unnamed", "apple", "cable", "unknown"), sorted(CellSort.Order.ZA, true));
    }

    @Test
    void cellsWithoutAModComeAfterTheModsBothWays() {
        Map<String, CellSort.Key> keys = Map.of("a", key("a", "a"), "b", key("b", "x:b"), "c", key("c", "y:c"));
        assertEquals(List.of("b", "c", "a"), CellSort.sort(List.of("a", "b", "c"), keys::get, CellSort.Order.AZ, true));
        assertEquals(List.of("c", "b", "a"), CellSort.sort(List.of("a", "b", "c"), keys::get, CellSort.Order.ZA, true));
    }

    @Test
    void accentsAndUntranslatedNames() {
        Map<String, CellSort.Key> keys = Map.of("z", key("Zeta", "m:z"), "a", key("\u00c1rbol", "m:a"), "m", key("tile.thing.name", "m:m"));
        assertEquals(List.of("a", "m", "z"), CellSort.sort(List.of("z", "m", "a"), keys::get, CellSort.Order.AZ, false));
    }

    @Test
    void sortingByModNeedsTwoMods() {
        assertTrue(CellSort.severalMods(List.of(key("a", "x:a"), key("b", "y:b"))));
        assertFalse(CellSort.severalMods(List.of(key("a", "x:a"), key("b", "x:b"))));
        // Criteria and modded dimensions have no mod, and the fixed cells don't count.
        assertFalse(CellSort.severalMods(List.of(key("a", "minecraft:a"), key("b", "b"), CellSort.Key.FIRST, CellSort.Key.LAST)));
    }

    @Test
    void theButtonCycles() {
        assertEquals(CellSort.Order.AZ, CellSort.Order.NONE.next());
        assertEquals(CellSort.Order.ZA, CellSort.Order.AZ.next());
        assertEquals(CellSort.Order.NONE, CellSort.Order.ZA.next());
    }
}
