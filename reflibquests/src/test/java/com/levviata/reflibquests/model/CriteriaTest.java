/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.levviata.reflib.api.data.DataNode;

class CriteriaTest {

    @Test
    void noSelectionStoresNothing() {
        DataNode.Compound p = Criteria.with(DataNode.Compound.empty().with("criterion", "old"), List.of());
        assertFalse(p.has("criterion"));
        assertFalse(p.has("criteria"));
        assertEquals(List.of(), Criteria.of(p));
    }

    @Test
    void oneCriterionNeedsNoList() {
        DataNode.Compound p = Criteria.with(DataNode.Compound.empty(), List.of("get_stone"));
        assertEquals("get_stone", p.getString("criterion", ""));
        assertFalse(p.has("criteria"));
        assertEquals(List.of("get_stone"), Criteria.of(p));
    }

    @Test
    void theSingleKeyHoldsTheAlphabeticallyFirst() {
        DataNode.Compound p = Criteria.with(DataNode.Compound.empty(), List.of("plains", "Forest", "desert"));
        assertEquals("desert", p.getString("criterion", ""));
        assertEquals(List.of("desert", "Forest", "plains"), Criteria.of(p));
    }

    @Test
    void aListThatNoLongerAgreesIsIgnored() {
        DataNode.Compound p = Criteria.with(DataNode.Compound.empty(), List.of("a", "b"));
        assertEquals(List.of("c"), Criteria.of(p.with("criterion", "c")));
        assertEquals(List.of(), Criteria.of(p.without("criterion")));
    }

    @Test
    void joinedFormRoundTrips() {
        assertEquals(List.of("a", "b"), Criteria.split(Criteria.join(List.of("b", "a"))));
        assertEquals(List.of(), Criteria.split(""));
    }
}
