/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class StructureRecorderTest {

    @Test
    void generatorNamesBecomeSnakeCase() {
        assertEquals("world_gen_dungeon", StructureRecorder.snake("WorldGenDungeon"));
        assertEquals("tfc_world_gen2", StructureRecorder.snake("TFCWorldGen2"));
        assertEquals("map_gen_snow_village", StructureRecorder.snake("MapGenSnowVillage"));
    }

    @Test
    void smallOrHugeAreasAreNotStructures() {
        int[] castle = {0, 60, 0, 40, 90, 50};
        assertTrue(StructureRecorder.qualifies(2000, castle));
        assertFalse(StructureRecorder.qualifies(149, castle));
        assertTrue(StructureRecorder.qualifies(150, castle));
        assertFalse(StructureRecorder.qualifies(5000, new int[] {0, 60, 0, 128, 70, 20}));
        assertTrue(StructureRecorder.qualifies(5000, new int[] {0, 60, 0, 127, 70, 127}));
    }
}
