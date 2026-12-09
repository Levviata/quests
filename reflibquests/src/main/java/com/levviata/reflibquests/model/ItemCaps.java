/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.model;

import com.levviata.reflib.api.data.DataNode;

/**
 * The capabilities of an item spec: the stack's {@code ForgeCaps} data, kept in the spec's {@code caps} compound. While a
 * stack travels from the item selector to the editor, its capabilities sit under {@link #KEY} inside the stack's tag.
 */
public final class ItemCaps {

    /** Where the item selector keeps a stack's capabilities inside the stack's tag compound. */
    public static final String KEY = "ReflibCaps";

    private ItemCaps() {}

    /** Moves {@link #KEY} out of the spec's {@code nbt} into its {@code caps}. A spec without it is returned as it is. */
    public static DataNode.Compound split(DataNode.Compound spec) {
        DataNode.Compound nbt = spec.getCompound("nbt");
        if (!nbt.has(KEY)) {
            return spec;
        }
        DataNode.Compound caps = nbt.getCompound(KEY);
        DataNode.Compound rest = nbt.without(KEY);
        DataNode.Compound out = rest.entries().isEmpty() ? spec.without("nbt") : spec.with("nbt", rest);
        return caps.entries().isEmpty() ? out : out.with("caps", caps);
    }

    /** The spec's {@code nbt} with its {@code caps} under {@link #KEY}, as the item selector and the item rows take it. */
    public static DataNode.Compound joinNbt(DataNode.Compound spec) {
        DataNode.Compound nbt = spec.getCompound("nbt");
        DataNode.Compound caps = spec.getCompound("caps");
        return caps.entries().isEmpty() ? nbt : nbt.with(KEY, caps);
    }
}
