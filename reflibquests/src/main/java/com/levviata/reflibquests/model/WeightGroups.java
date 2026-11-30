/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.model;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import com.levviata.reflib.api.data.DataNode;
import com.levviata.reflibquests.model.Definitions.RewardTable;
import com.levviata.reflibquests.model.Definitions.WeightGroup;
import com.levviata.reflibquests.model.Definitions.WeightedReward;
import com.levviata.reflibquests.text.RichText;

/**
 * The rules of reward table weight groups. A group gives all its entries one weight. Entries are matched to reward ids;
 * the methods change the table they are given, so an editor works on a copy and then sends the result.
 */
public final class WeightGroups {

    public static final String DEFAULT_TITLE = "Weight Group ";
    public static final int MAX_TITLE = 100;
    public static final int WHITE = 15;

    private static final Pattern DEFAULT = Pattern.compile("weight group (\\d{1,9})");

    private WeightGroups() {}

    /** What two titles are compared by: colour codes, case and outer spaces do not make a title different. */
    public static String key(String title) {
        return RichText.stripCodes(title).strip().toLowerCase(Locale.ROOT);
    }

    public static WeightGroup byId(RewardTable t, String groupId) {
        for (WeightGroup g : t.groups) {
            if (g.id().equals(groupId)) {
                return g;
            }
        }
        return null;
    }

    public static WeightGroup groupOf(RewardTable t, String rewardId) {
        for (WeightGroup g : t.groups) {
            if (g.members().contains(rewardId)) {
                return g;
            }
        }
        return null;
    }

    /** The entries of a group, in table order. */
    public static List<WeightedReward> members(RewardTable t, WeightGroup g) {
        return t.entries.stream().filter(w -> g.members().contains(w.reward().id())).toList();
    }

    /** The entries that are in no group, in table order. */
    public static List<WeightedReward> loose(RewardTable t) {
        return t.entries.stream().filter(w -> groupOf(t, w.reward().id()) == null).toList();
    }

    public static float totalWeight(RewardTable t) {
        float total = t.emptyWeight;
        for (WeightedReward w : t.entries) {
            total += w.weight();
        }
        return total;
    }

    /** The chance, from 0 to 100, of one entry with this weight. */
    public static double chance(RewardTable t, float weight) {
        float total = totalWeight(t);
        return total <= 0 ? 0 : weight * 100.0 / total;
    }

    /** "Weight Group N" with the smallest N that no group of the table uses. */
    public static String nextTitle(RewardTable t) {
        for (int n = 1; ; n++) {
            String title = DEFAULT_TITLE + n;
            if (!used(t, title, "")) {
                return title;
            }
        }
    }

    /** The wanted title, with the smallest number from 2 added when another group already has it. */
    public static String uniqueTitle(RewardTable t, String wanted, String exceptId) {
        String base = wanted.strip();
        if (base.length() > MAX_TITLE) {
            base = base.substring(0, MAX_TITLE).strip();
        }
        if (!used(t, base, exceptId)) {
            return base;
        }
        for (int n = 2; ; n++) {
            String tail = " " + n;
            String title = base.substring(0, Math.min(base.length(), MAX_TITLE - tail.length())).strip() + tail;
            if (!used(t, title, exceptId)) {
                return title;
            }
        }
    }

    private static boolean used(RewardTable t, String title, String exceptId) {
        String wanted = key(title);
        return t.groups.stream().anyMatch(g -> !g.id().equals(exceptId) && key(g.title()).equals(wanted));
    }

    /** The group sorting puts an entry of this weight into: default titles by number first, then the rest alphabetically. */
    public static WeightGroup target(RewardTable t, float weight) {
        Comparator<WeightGroup> order = Comparator.<WeightGroup>comparingInt(g -> DEFAULT.matcher(key(g.title())).matches() ? 0 : 1)
                .thenComparingInt(g -> defaultNumber(g.title())).thenComparing(g -> key(g.title()));
        return t.groups.stream().filter(g -> g.weight() == weight).min(order).orElse(null);
    }

    private static int defaultNumber(String title) {
        Matcher m = DEFAULT.matcher(key(title));
        return m.matches() ? Integer.parseInt(m.group(1)) : 0;
    }

    /** Sorts every groupless entry: into a group of its weight, or into a new group shared with others of that weight. */
    public static void sortAll(RewardTable t, Supplier<String> ids) {
        Map<Float, List<String>> rest = new LinkedHashMap<>();
        for (WeightedReward w : loose(t)) {
            if (!(w.weight() > 0)) {
                continue;
            }
            WeightGroup g = target(t, w.weight());
            if (g != null) {
                add(t, g.id(), w.reward().id());
            } else {
                rest.computeIfAbsent(w.weight(), k -> new ArrayList<>()).add(w.reward().id());
            }
        }
        rest.forEach((weight, members) -> {
            if (members.size() > 1) {
                t.groups.add(new WeightGroup(ids.get(), nextTitle(t), WHITE, weight, members));
            }
        });
    }

    /**
     * Sorts one groupless entry the same way. Entries in {@code heldOut} (dragged out of a group by hand) are not pulled
     * into a new group along with it.
     */
    public static void sortOne(RewardTable t, String rewardId, Set<String> heldOut, Supplier<String> ids) {
        WeightedReward w = entry(t, rewardId);
        if (w == null || !(w.weight() > 0) || groupOf(t, rewardId) != null) {
            return;
        }
        WeightGroup g = target(t, w.weight());
        if (g != null) {
            add(t, g.id(), rewardId);
            return;
        }
        List<String> members = loose(t).stream().filter(o -> o.weight() == w.weight())
                .map(o -> o.reward().id()).filter(id -> id.equals(rewardId) || !heldOut.contains(id)).toList();
        if (members.size() > 1) {
            t.groups.add(new WeightGroup(ids.get(), nextTitle(t), WHITE, w.weight(), members));
        }
    }

    /** Gives one entry a new weight, which takes it out of its group; automatic sorting then finds it a new place. */
    public static void setEntryWeight(RewardTable t, String rewardId, float weight, boolean auto, Set<String> heldOut,
                                      Supplier<String> ids) {
        WeightedReward w = entry(t, rewardId);
        if (w == null || w.weight() == weight) {
            return;
        }
        leave(t, rewardId);
        heldOut.remove(rewardId);
        weigh(t, rewardId, weight);
        if (auto) {
            sortOne(t, rewardId, heldOut, ids);
        }
    }

    /** Gives a group and all its entries a new weight. With automatic sorting, groupless entries of that weight join. */
    public static void setGroupWeight(RewardTable t, String groupId, float weight, boolean auto, Set<String> heldOut) {
        WeightGroup g = byId(t, groupId);
        if (g == null || g.weight() == weight) {
            return;
        }
        replace(t, g.withWeight(weight));
        g.members().forEach(id -> weigh(t, id, weight));
        if (auto) {
            for (WeightedReward w : loose(t)) {
                WeightGroup into = w.weight() == weight && !heldOut.contains(w.reward().id()) ? target(t, weight) : null;
                if (into != null) {
                    add(t, into.id(), w.reward().id());
                }
            }
        }
    }

    /** Moves an entry into a group, where it takes the group's weight. */
    public static void join(RewardTable t, String rewardId, String groupId) {
        WeightGroup g = byId(t, groupId);
        if (g == null || entry(t, rewardId) == null || g.members().contains(rewardId)) {
            return;
        }
        leave(t, rewardId);
        add(t, groupId, rewardId);
        weigh(t, rewardId, g.weight());
    }

    /** Takes an entry out of its group by hand; it keeps the weight it had. */
    public static void dragOut(RewardTable t, String rewardId, Set<String> heldOut) {
        if (groupOf(t, rewardId) != null) {
            leave(t, rewardId);
            heldOut.add(rewardId);
        }
    }

    /**
     * An entry dropped onto another: it joins the other's group; onto a groupless entry of the same weight the two form a
     * new group; onto a groupless entry of a different weight no group is made (a grouped entry just comes out).
     */
    public static void dropOnEntry(RewardTable t, String dragged, String onto, Set<String> heldOut, Supplier<String> ids) {
        WeightedReward from = entry(t, dragged);
        WeightedReward to = entry(t, onto);
        if (from == null || to == null || dragged.equals(onto)) {
            return;
        }
        WeightGroup there = groupOf(t, onto);
        if (there != null) {
            join(t, dragged, there.id());
        } else if (from.weight() == to.weight()) {
            leave(t, dragged);
            heldOut.remove(dragged);
            heldOut.remove(onto);
            t.groups.add(new WeightGroup(ids.get(), nextTitle(t), WHITE, to.weight(), List.of(onto, dragged)));
        } else {
            dragOut(t, dragged, heldOut);
        }
    }

    /**
     * Makes a new group. With an entry, the group holds it and takes its weight; without one the group is empty and takes
     * the biggest weight in the table, or 1 when the table has none. Returns the new group's id.
     */
    public static String create(RewardTable t, String rewardId, Supplier<String> ids) {
        WeightedReward from = rewardId == null ? null : entry(t, rewardId);
        float weight = 0;
        if (from != null) {
            weight = from.weight();
        } else {
            for (WeightedReward w : t.entries) {
                weight = Math.max(weight, w.weight());
            }
            for (WeightGroup g : t.groups) {
                weight = Math.max(weight, g.weight());
            }
        }
        if (from != null) {
            leave(t, rewardId);
        }
        String id = ids.get();
        t.groups.add(new WeightGroup(id, nextTitle(t), WHITE, weight > 0 ? weight : 1, from == null ? List.of() : List.of(rewardId)));
        return id;
    }

    /** Removes a group; its entries are either left groupless or removed with it. */
    public static void delete(RewardTable t, String groupId, boolean withEntries) {
        WeightGroup g = byId(t, groupId);
        if (g == null) {
            return;
        }
        t.groups.remove(g);
        if (withEntries) {
            t.entries.removeIf(w -> g.members().contains(w.reward().id()));
        }
    }

    public static void leave(RewardTable t, String rewardId) {
        WeightGroup g = groupOf(t, rewardId);
        if (g != null) {
            List<String> members = new ArrayList<>(g.members());
            members.remove(rewardId);
            replace(t, g.withMembers(members));
        }
    }

    /** Drops members that no longer exist and gives every member its group's weight. */
    public static void normalize(RewardTable t) {
        for (WeightGroup g : List.copyOf(t.groups)) {
            replace(t, g.withMembers(g.members().stream().filter(id -> entry(t, id) != null).toList()));
            g.members().forEach(id -> weigh(t, id, g.weight()));
        }
    }

    private static void add(RewardTable t, String groupId, String rewardId) {
        WeightGroup g = byId(t, groupId);
        if (g != null) {
            List<String> members = new ArrayList<>(g.members());
            members.add(rewardId);
            replace(t, g.withMembers(members));
        }
    }

    public static void replace(RewardTable t, WeightGroup next) {
        for (int i = 0; i < t.groups.size(); i++) {
            if (t.groups.get(i).id().equals(next.id())) {
                t.groups.set(i, next);
            }
        }
    }

    private static WeightedReward entry(RewardTable t, String rewardId) {
        for (WeightedReward w : t.entries) {
            if (w.reward().id().equals(rewardId)) {
                return w;
            }
        }
        return null;
    }

    private static void weigh(RewardTable t, String rewardId, float weight) {
        for (int i = 0; i < t.entries.size(); i++) {
            WeightedReward w = t.entries.get(i);
            if (w.reward().id().equals(rewardId)) {
                t.entries.set(i, new WeightedReward(weight, w.reward()));
            }
        }
    }

    public static DataNode.Lst write(List<WeightGroup> groups) {
        List<DataNode> out = new ArrayList<>();
        for (WeightGroup g : groups) {
            List<DataNode> members = new ArrayList<>();
            g.members().forEach(id -> members.add(new DataNode.Str(id)));
            out.add(DataNode.Compound.empty().with("id", g.id()).with("title", g.title()).with("color", g.color())
                    .with("weight", (double) g.weight()).with("members", new DataNode.Lst(members)));
        }
        return new DataNode.Lst(out);
    }

    public static List<WeightGroup> read(List<DataNode> list) {
        List<WeightGroup> out = new ArrayList<>();
        for (DataNode n : list) {
            if (n instanceof DataNode.Compound c) {
                List<String> members = new ArrayList<>();
                for (DataNode m : c.getList("members")) {
                    if (m instanceof DataNode.Str s) {
                        members.add(s.value());
                    }
                }
                out.add(new WeightGroup(c.getString("id", ""), c.getString("title", ""), c.getInt("color", WHITE),
                        (float) c.getDouble("weight", 1), members));
            }
        }
        return out;
    }
}
