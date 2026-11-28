/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.game;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.levviata.reflibquests.io.Structures;

class StructureListTest {

    @Test
    void everyListedNameAndAliasCanBeChecked() {
        for (Structures.Structure s : Structures.ALL) {
            assertFalse(TaskTracker.structureName(s.id()).isEmpty(), s.id());
            for (String alias : s.aliases()) {
                assertEquals(TaskTracker.structureName(s.id()), TaskTracker.structureName(alias), alias);
            }
            assertEquals(TaskTracker.structureName(s.id()).equals("Temple"), !s.templePiece().isEmpty(), s.id());
        }
    }

    @Test
    void aliasesLeadToTheListedName() {
        assertEquals("minecraft:nether_fortress", Structures.find("fortress").orElseThrow().id());
        assertEquals("minecraft:jungle_temple", Structures.find("minecraft:jungle_pyramid").orElseThrow().id());
        assertEquals("minecraft:desert_pyramid", Structures.find("minecraft:desert_temple").orElseThrow().id());
        assertTrue(Structures.find("minecraft:woodland_mansion").orElseThrow().matches("minecraft:mansion"));
        assertTrue(Structures.find("aether:bronze_dungeon").isEmpty());
    }

    @Test
    void theFourTemplesAreToldApart() {
        long pieces = Structures.ALL.stream().map(Structures.Structure::templePiece).filter(p -> !p.isEmpty()).distinct().count();
        assertEquals(4, pieces);
    }
}
