/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.io;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import com.levviata.reflib.api.data.DataNode;

/**
 * What the editor's advancement and criterion selectors need to know about the server's advancements, and its wire
 * form.
 */
public final class AdvancementList {

    /** An item; an empty {@code id} means none. */
    public record Item(String id, int damage, String nbt) {

        public static final Item NONE = new Item("", 0, "");
    }

    /**
     * {@code display} is true for advancements with a title and icon, {@code recipe} for those that unlock at least
     * one recipe, {@code output} is what the first of those recipes makes, {@code title} is the title as a JSON text
     * component, empty when there is none.
     */
    public record Info(String id, boolean display, Item icon, List<String> criteria, boolean recipe, Item output, String title) {

        /** Listed under "All Advancements": everything except recipe unlocks that have nothing of their own to show. */
        public boolean inAll() {
            return display || !recipe;
        }
    }

    private AdvancementList() {}

    /** The letter an iconless advancement is shown as: the first of the last part of its id. */
    public static String letter(String id) {
        return initial(id.substring(Math.max(id.lastIndexOf('/'), id.lastIndexOf(':')) + 1));
    }

    /** The first letter of a name, in upper case. */
    public static String initial(String name) {
        return name.isEmpty() ? "?" : name.substring(0, name.offsetByCodePoints(0, 1)).toUpperCase(Locale.ROOT);
    }

    public static DataNode.Compound write(List<Info> list) {
        List<DataNode> out = new ArrayList<>(list.size());
        for (Info a : list) {
            DataNode.Compound c = DataNode.Compound.empty().with("id", a.id())
                    .with("criteria", new DataNode.Lst(a.criteria().stream().<DataNode>map(DataNode.Str::new).toList()));
            if (a.display()) {
                c = c.with("display", true).with("icon", item(a.icon())).with("title", a.title());
            }
            if (a.recipe()) {
                c = c.with("recipe", true).with("output", item(a.output()));
            }
            out.add(c);
        }
        return DataNode.Compound.empty().with("advancements", new DataNode.Lst(out));
    }

    public static List<Info> read(DataNode.Compound data) {
        List<Info> out = new ArrayList<>();
        for (DataNode n : data.getList("advancements")) {
            if (!(n instanceof DataNode.Compound c)) {
                continue;
            }
            List<String> criteria = new ArrayList<>();
            for (DataNode name : c.getList("criteria")) {
                if (name instanceof DataNode.Str s) {
                    criteria.add(s.value());
                }
            }
            out.add(new Info(c.getString("id", ""), c.getBool("display", false), item(c.getCompound("icon")), List.copyOf(criteria),
                    c.getBool("recipe", false), item(c.getCompound("output")), c.getString("title", "")));
        }
        return out;
    }

    private static DataNode.Compound item(Item i) {
        return DataNode.Compound.empty().with("id", i.id()).with("damage", i.damage()).with("nbt", i.nbt());
    }

    private static Item item(DataNode.Compound c) {
        return new Item(c.getString("id", ""), c.getInt("damage", 0), c.getString("nbt", ""));
    }
}
