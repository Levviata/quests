/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.model;

import java.util.List;

import com.levviata.reflib.api.data.DataNode;

/**
 * The Item List of an item task: the elements of its {@code item} list, each with its own damage, NBT and count. A task
 * with two or more entries counts completed entries; a task with one entry, or a single item or filter, counts items.
 */
public final class ItemEntries {

    private ItemEntries() {}

    /** The list entries, empty when the task holds a single item or filter. */
    public static List<DataNode> list(DataNode.Compound params) {
        return params.get("item") instanceof DataNode.Lst l ? l.items() : List.of();
    }

    /** Whether progress counts completed entries instead of items. */
    public static boolean multi(DataNode.Compound params) {
        return list(params).size() >= 2;
    }

    /** The task's Count; it multiplies the count of every entry. */
    public static long taskCount(DataNode.Compound params) {
        return params.has("count") ? Math.max(1, params.getLong("count", 1)) : 1;
    }

    public static long entryCount(DataNode entry) {
        return entry instanceof DataNode.Compound c ? Math.max(1, c.getLong("count", 1)) : 1;
    }

    /** The items a list entry needs: its own count times the task's Count. */
    public static long required(DataNode.Compound params, int index) {
        return entryCount(list(params).get(index)) * taskCount(params);
    }

    /** How many entries have to be full to complete the task: at least one, at most all of them. */
    public static int minSubmitted(DataNode.Compound params) {
        return Math.max(1, Math.min(params.getInt("min_submitted", 1), Math.max(1, list(params).size())));
    }

    /** Changes whenever the list does, so progress remembered per entry is dropped with it. */
    public static long signature(DataNode.Compound params) {
        return list(params).toString().hashCode();
    }
}
