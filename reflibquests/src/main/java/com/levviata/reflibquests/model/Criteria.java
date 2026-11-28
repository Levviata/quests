/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.model;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.TreeSet;

import com.levviata.reflib.api.data.DataNode;

/**
 * The criteria an advancement task or reward is limited to. No criteria means the whole advancement.
 *
 * <p>Stored in two keys: {@code criterion} holds the alphabetically first one, which is all the FTB Quests format
 * understands, and {@code criteria} holds the full list when there is more than one.
 */
public final class Criteria {

    private static final String SINGLE = "criterion";
    private static final String LIST = "criteria";

    private static final Comparator<String> ALPHABETICAL = String.CASE_INSENSITIVE_ORDER.thenComparing(Comparator.naturalOrder());

    private Criteria() {}

    /** The selected criteria of a task or reward, alphabetically. */
    public static List<String> of(DataNode.Compound params) {
        String first = params.getString(SINGLE, "");
        if (first.isEmpty()) {
            return List.of();
        }
        List<String> all = new ArrayList<>();
        for (DataNode n : params.getList(LIST)) {
            if (n instanceof DataNode.Str s) {
                all.add(s.value());
            }
        }
        List<String> sorted = sorted(all);
        // A list that no longer agrees with the single key was left behind by an edit made elsewhere.
        return !sorted.isEmpty() && sorted.get(0).equals(first) ? sorted : List.of(first);
    }

    /** {@code params} with exactly these criteria stored. */
    public static DataNode.Compound with(DataNode.Compound params, Collection<String> selected) {
        List<String> sorted = sorted(selected);
        DataNode.Compound out = params.without(SINGLE).without(LIST);
        if (sorted.isEmpty()) {
            return out;
        }
        out = out.with(SINGLE, sorted.get(0));
        if (sorted.size() > 1) {
            out = out.with(LIST, new DataNode.Lst(sorted.stream().<DataNode>map(DataNode.Str::new).toList()));
        }
        return out;
    }

    /** The one-string form the settings rows and edit messages use: one criterion per line. */
    public static String join(Collection<String> selected) {
        return String.join("\n", sorted(selected));
    }

    /** The reverse of {@link #join}. */
    public static List<String> split(String joined) {
        return sorted(List.of(joined.split("\n")));
    }

    private static List<String> sorted(Collection<String> names) {
        TreeSet<String> set = new TreeSet<>(ALPHABETICAL);
        for (String name : names) {
            if (!name.isBlank()) {
                set.add(name.strip());
            }
        }
        return new ArrayList<>(set);
    }
}
