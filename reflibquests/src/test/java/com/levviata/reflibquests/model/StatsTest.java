/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.HashSet;

import org.junit.jupiter.api.Test;

class StatsTest {

    @Test
    void idsAreUnique() {
        assertEquals(Stats.IDS.size(), new HashSet<>(Stats.IDS).size());
    }

    @Test
    void everyIdIsItsOwnCanonicalForm() {
        for (String id : Stats.IDS) {
            assertEquals(id, Stats.canonical(id));
            assertEquals(id, Stats.canonical("minecraft:" + id));
        }
    }

    @Test
    void theStatsThatNeverProgressedAreKnown() {
        assertEquals("sneak_time", Stats.canonical("minecraft:sneak_time"));
        assertEquals("dive_one_cm", Stats.canonical("minecraft:dive_one_cm"));
        assertEquals("aviate_one_cm", Stats.canonical("minecraft:aviate_one_cm"));
    }

    @Test
    void newerNamesReachTheSameStatistic() {
        assertEquals("play_one_minute", Stats.canonical("minecraft:play_time"));
        assertEquals("furnace_interaction", Stats.canonical("minecraft:interact_with_furnace"));
        assertEquals("chest_opened", Stats.canonical("minecraft:open_chest"));
        assertEquals("shulker_box_opened", Stats.canonical("open_shulker_box"));
        assertEquals("dropper_inspected", Stats.canonical("minecraft:inspect_dropper"));
    }

    @Test
    void fishedItemsAreSortedIntoJunkAndTreasure() {
        assertEquals("junk_fished", Stats.canonical("minecraft:junk_fished"));
        assertEquals("treasure_fished", Stats.canonical("minecraft:treasure_fished"));
        assertEquals("junk_fished", Stats.fishingStat("minecraft:waterlily", false));
        assertEquals("junk_fished", Stats.fishingStat("minecraft:dye", false));
        assertEquals("treasure_fished", Stats.fishingStat("minecraft:saddle", false));
        assertEquals("treasure_fished", Stats.fishingStat("minecraft:enchanted_book", false));
        assertEquals("junk_fished", Stats.fishingStat("minecraft:fishing_rod", false));
        assertEquals("treasure_fished", Stats.fishingStat("minecraft:fishing_rod", true));
        assertNull(Stats.fishingStat("minecraft:fish", false), "fish are not junk or treasure");
        assertNull(Stats.fishingStat("othermod:thing", false));
    }

    @Test
    void statisticsThisVersionDoesNotKeepStayUnknown() {
        assertNull(Stats.canonical("minecraft:not_a_stat"));
        assertNull(Stats.canonical(""));
    }
}
