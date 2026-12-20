/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.io;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import java.util.TreeSet;

import org.junit.jupiter.api.Test;

class RecordedStructuresTest {

    @Test
    void templateFilesBecomeIds() {
        Set<String> out = new TreeSet<>();
        RecordedStructures.addTemplate("assets/additionalstructures/structures/villager_house.nbt", out);
        RecordedStructures.addTemplate("assets/somemod/structures/ruins/Big_Tower.nbt", out);
        RecordedStructures.addTemplate("assets/minecraft/structures/igloo/igloo_top.nbt", out);
        RecordedStructures.addTemplate("assets/iceandfire/structures/gorgon_temple.nbt", out);
        RecordedStructures.addTemplate("assets/somemod/textures/structures/a.nbt", out);
        RecordedStructures.addTemplate("assets/somemod/structures/readme.txt", out);
        assertEquals(Set.of("additionalstructures:villager_house", "somemod:ruins"), out);
    }

    @Test
    void piecesOfOneFolderShareOneId() {
        Set<String> out = new TreeSet<>();
        RecordedStructures.addTemplate("assets/da/structures/nether_arena/arena_1.nbt", out);
        RecordedStructures.addTemplate("assets/da/structures/nether_arena/Arena_2.nbt", out);
        RecordedStructures.addTemplate("assets/da/structures/nether_arena/deep/room.nbt", out);
        RecordedStructures.addTemplate("assets/da/structures/trader/trader_1.nbt", out);
        RecordedStructures.addTemplate("assets/da/structures/aspect_forge.nbt", out);
        assertEquals(Set.of("da:nether_arena", "da:trader", "da:aspect_forge"), out);
        assertEquals("da:nether_arena", RecordedStructures.group("da:nether_arena/deep/room"));
        assertEquals("da:aspect_forge", RecordedStructures.group("da:aspect_forge"));
    }

    @Test
    void theEverythingLevelKeepsEveryFileAndResourceName() {
        Set<String> raw = new TreeSet<>();
        RecordedStructures.addTemplate("assets/da/structures/nether_arena/arena_1.nbt", raw, true);
        RecordedStructures.addTemplate("assets/da/structures/nether_arena/arena_2.nbt", raw, true);
        RecordedStructures.addTemplate("assets/byg/structures/aspentree1.nbt", raw, true);
        RecordedStructures.addTemplate("assets/minecraft/structures/igloo/igloo_top.nbt", raw, true);
        assertEquals(Set.of("da:nether_arena/arena_1", "da:nether_arena/arena_2", "byg:aspentree1"), raw);
        Set<String> grouped = new TreeSet<>();
        RecordedStructures.addTemplate("assets/da/structures/nether_arena/arena_1.nbt", grouped);
        RecordedStructures.addTemplate("assets/byg/structures/aspentree1.nbt", grouped);
        assertEquals(Set.of("da:nether_arena"), grouped);
    }

    @Test
    void generatorsAndTemplatesAreToldApart() {
        assertEquals("iceandfire:hydra_cave", RecordedStructures.generatorId("com.github.alexthe666.iceandfire.world.gen.WorldGenHydraCave"));
        assertEquals("", RecordedStructures.generatorId("com.github.alexthe666.iceandfire.world.gen.WorldGenDreadSpike"));
        assertTrue(RecordedStructures.templateRecorded("additionalstructures:camp"));
        assertFalse(RecordedStructures.templateRecorded("minecraft:igloo/igloo_top"));
        assertFalse(RecordedStructures.templateRecorded("mowziesmobs:anything"));
    }
}
