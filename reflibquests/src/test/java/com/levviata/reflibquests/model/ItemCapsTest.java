/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

import com.levviata.reflib.api.data.DataNode;

class ItemCapsTest {

    private static DataNode.Compound withCaps(DataNode.Compound extraNbt) {
        DataNode.Compound caps = DataNode.Compound.empty().with("mod:energy", DataNode.Compound.empty().with("stored", 500));
        return DataNode.Compound.empty().with("id", "minecraft:stone").with("nbt", extraNbt.with(ItemCaps.KEY, caps));
    }

    @Test
    void splitMovesTheCapabilitiesOutOfTheTag() {
        DataNode.Compound spec = ItemCaps.split(withCaps(DataNode.Compound.empty().with("Unbreakable", 1)));
        assertEquals(500, spec.getCompound("caps").getCompound("mod:energy").getInt("stored", 0));
        assertFalse(spec.getCompound("nbt").has(ItemCaps.KEY));
        assertEquals(1, spec.getCompound("nbt").getInt("Unbreakable", 0));
    }

    @Test
    void splitDropsAnEmptyTag() {
        DataNode.Compound spec = ItemCaps.split(withCaps(DataNode.Compound.empty()));
        assertFalse(spec.has("nbt"));
        assertTrue(spec.has("caps"));
    }

    @Test
    void splitLeavesASpecWithoutCapabilitiesAlone() {
        DataNode.Compound plain = DataNode.Compound.empty().with("id", "minecraft:stone").with("nbt", DataNode.Compound.empty().with("a", 1));
        assertSame(plain, ItemCaps.split(plain));
    }

    @Test
    void joinNbtIsTheInverseOfSplit() {
        DataNode.Compound spec = ItemCaps.split(withCaps(DataNode.Compound.empty().with("Unbreakable", 1)));
        DataNode.Compound back = ItemCaps.split(DataNode.Compound.empty().with("id", "minecraft:stone").with("nbt", ItemCaps.joinNbt(spec)));
        assertEquals(spec, back);
    }
}
