/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.game;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class BlockSpecTest {

    @Test
    void aPlainIdMatchesEveryMetadata() {
        assertTrue(BlockSpec.matches("minecraft:wool", 0, "minecraft:wool", false));
        assertTrue(BlockSpec.matches("minecraft:wool", 14, "minecraft:wool", false));
        assertFalse(BlockSpec.matches("minecraft:stone", 0, "minecraft:wool", false));
    }

    @Test
    void aMetadataSuffixNeedsThatMetadata() {
        assertTrue(BlockSpec.matches("minecraft:wool", 5, "minecraft:wool@5", false));
        assertFalse(BlockSpec.matches("minecraft:wool", 4, "minecraft:wool@5", false));
    }

    @Test
    void ignoreMetadataDropsTheSuffixCheck() {
        assertTrue(BlockSpec.matches("minecraft:wool", 4, "minecraft:wool@5", true));
        assertFalse(BlockSpec.matches("minecraft:stone", 5, "minecraft:wool@5", true));
    }

    @Test
    void aSuffixThatIsNotAMetadataStaysPartOfTheId() {
        assertEquals("minecraft:wool@16", BlockSpec.parse("minecraft:wool@16").id());
        assertEquals("minecraft:wool@x", BlockSpec.parse("minecraft:wool@x").id());
        assertFalse(BlockSpec.parse("minecraft:wool@16").hasMeta());
    }
}
