/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.game;

import java.util.Locale;
import java.util.function.Supplier;

import javax.annotation.Nullable;

import net.minecraft.nbt.JsonToNBT;
import net.minecraft.nbt.NBTException;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTUtil;

import com.levviata.reflib.api.data.DataNode;

/**
 * How a task compares its data with what the player has. Stored as {@code nbt_mode}; a missing value is
 * {@link #IGNORE}. Applies to item tasks, fluid tasks, the Kill Entity NBT filter and the Properties of
 * Observation and Interaction tasks, never to rewards.
 */
public enum NbtMode {
    /** The data is not checked. */
    IGNORE,
    /** Items and fluids: the data is exactly the task's data. Filters: each tag named in the filter is exactly equal. */
    MATCH,
    /** The data holds at least the task's data. */
    CONTAIN;

    public static final String KEY = "nbt_mode";

    /** The {@code {...}} filter of Observation and Interaction tasks. */
    public static final String PROPERTIES = "properties";

    public String value() {
        return name().toLowerCase(Locale.ROOT);
    }

    public static NbtMode of(DataNode.Compound params) {
        return parse(params.getString(KEY, "ignore"));
    }

    public static NbtMode parse(String value) {
        return switch (value.toLowerCase(Locale.ROOT)) {
            case "match" -> MATCH;
            case "contain" -> CONTAIN;
            default -> IGNORE;
        };
    }

    private static boolean empty(@Nullable NBTTagCompound tag) {
        return tag == null || tag.isEmpty();
    }

    /** Items and fluids. With MATCH and no wanted data, the stack must carry no data either. */
    public boolean test(@Nullable NBTTagCompound wanted, @Nullable NBTTagCompound have) {
        return switch (this) {
            case IGNORE -> true;
            case CONTAIN -> empty(wanted) || NBTUtil.areNBTEquals(wanted, have, true);
            case MATCH -> empty(wanted) ? empty(have) : !empty(have) && wanted.equals(have);
        };
    }

    /**
     * Properties of an Observation or Interaction task. The data is only read when there is something to check; a target
     * without data (a block with no block entity) never passes a filter.
     */
    public boolean testProperties(String filter, Supplier<NBTTagCompound> data) {
        if (this == IGNORE || filter.isEmpty()) {
            return true;
        }
        NBTTagCompound have = data.get();
        if (have == null) {
            return false;
        }
        try {
            return testFilter(JsonToNBT.getTagFromJson(filter), have);
        } catch (NBTException ex) {
            return false;
        }
    }

    /** Entity filters. An entity's data always holds position, UUID and so on, so MATCH compares only the named tags. */
    public boolean testFilter(NBTTagCompound filter, NBTTagCompound mob) {
        return switch (this) {
            case IGNORE -> true;
            case CONTAIN -> NBTUtil.areNBTEquals(filter, mob, true);
            case MATCH -> {
                for (String key : filter.getKeySet()) {
                    if (!mob.hasKey(key) || !filter.getTag(key).equals(mob.getTag(key))) {
                        yield false;
                    }
                }
                yield true;
            }
        };
    }
}
