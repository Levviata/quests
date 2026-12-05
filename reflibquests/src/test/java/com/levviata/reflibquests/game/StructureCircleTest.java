/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.game;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class StructureCircleTest {

    /** A 100 by 100 structure from 0,0: the circle round it reaches about 71 blocks from the centre. */
    private static final int[] BOX = {0, 0, 99, 99};

    @Test
    void theCornersOfTheBoxAreInside() {
        assertTrue(StructureProbe.insideCircle(BOX, 0, 0));
        assertTrue(StructureProbe.insideCircle(BOX, 99, 99));
        assertTrue(StructureProbe.insideCircle(BOX, 0, 99));
    }

    @Test
    void theCircleReachesPastTheEdgesButNotFarther() {
        assertTrue(StructureProbe.insideCircle(BOX, -15, 50));
        assertFalse(StructureProbe.insideCircle(BOX, -25, 50));
        assertFalse(StructureProbe.insideCircle(BOX, 150, 150));
    }

    @Test
    void aSmallStructureStillGetsACircle() {
        int[] hut = {10, 10, 16, 16};
        assertTrue(StructureProbe.insideCircle(hut, 13, 13));
        assertFalse(StructureProbe.insideCircle(hut, 40, 13));
    }

    @Test
    void heightIsLimitedByTheLowestAndHighestBlock() {
        int[] heights = {40, 70};
        assertTrue(StructureProbe.insideHeights(heights, 40));
        assertTrue(StructureProbe.insideHeights(heights, 70));
        assertFalse(StructureProbe.insideHeights(heights, 39));
        assertFalse(StructureProbe.insideHeights(heights, 71));
        assertFalse(StructureProbe.insideHeights(null, 50));
    }
}
