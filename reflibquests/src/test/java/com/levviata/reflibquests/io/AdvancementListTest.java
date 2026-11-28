/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.io;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

class AdvancementListTest {

    @Test
    void theListSurvivesTheTripToTheClient() {
        List<AdvancementList.Info> list = List.of(
                new AdvancementList.Info("minecraft:story/root", true, new AdvancementList.Item("minecraft:grass", 0, ""),
                        List.of("crafting_table"), false, AdvancementList.Item.NONE,
                        "{\"translate\":\"advancements.story.root.title\"}"),
                new AdvancementList.Info("mod:recipes/thing", false, AdvancementList.Item.NONE, List.of("a", "b"), true,
                        new AdvancementList.Item("mod:thing", 3, "{x:\"y\"}"), ""));
        assertEquals(list, AdvancementList.read(Gz.unpack(Gz.pack(AdvancementList.write(list)))));
    }

    @Test
    void recipeUnlocksWithoutATitleStayOutOfTheFirstMode() {
        AdvancementList.Item none = AdvancementList.Item.NONE;
        assertFalse(new AdvancementList.Info("a:b", false, none, List.of(), true, none, "").inAll());
        assertTrue(new AdvancementList.Info("a:b", true, none, List.of(), true, none, "").inAll());
        assertTrue(new AdvancementList.Info("a:b", false, none, List.of(), false, none, "").inAll());
    }

    @Test
    void lettersComeFromTheLastPart() {
        assertEquals("R", AdvancementList.letter("minecraft:story/root"));
        assertEquals("T", AdvancementList.letter("mod:thing"));
        assertEquals("?", AdvancementList.letter(""));
    }
}
