/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.game;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.nbt.NBTTagCompound;

import org.junit.jupiter.api.Test;

class NbtModeTest {

    @Test
    void propertiesFilterTargetData() {
        NBTTagCompound data = new NBTTagCompound();
        data.setString("CustomName", "test");
        data.setInteger("x", 4);
        String filter = "{CustomName:\"test\"}";
        assertTrue(NbtMode.CONTAIN.testProperties(filter, () -> data));
        assertTrue(NbtMode.MATCH.testProperties(filter, () -> data), "tags the filter doesn't name are not compared");
        assertFalse(NbtMode.CONTAIN.testProperties("{CustomName:\"other\"}", () -> data));
        assertFalse(NbtMode.CONTAIN.testProperties(filter, () -> null), "no block entity, no data");
        assertTrue(NbtMode.IGNORE.testProperties(filter, () -> null));
        assertTrue(NbtMode.CONTAIN.testProperties("", () -> null));
    }
}
