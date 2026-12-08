/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.game;

import com.levviata.reflib.api.data.DataNode;

/**
 * Everything a task reads from its own options when it compares what the player has with what the task wants.
 * Never applies to rewards.
 */
public record MatchRules(NbtMode nbt, boolean ignoreMetadata, boolean ignoreDamage) {

    public static final String IGNORE_METADATA = "ignore_metadata";
    public static final String IGNORE_DAMAGE = "ignore_damage";

    public static MatchRules of(DataNode.Compound params) {
        return new MatchRules(NbtMode.of(params), params.getBool(IGNORE_METADATA, false), params.getBool(IGNORE_DAMAGE, true));
    }
}
