/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.model;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import javax.annotation.Nullable;

import net.minecraft.item.ItemStack;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.oredict.OreDictionary;

import com.levviata.reflib.api.data.DataNode;

/** The ore dictionary names of one item, and the items each name holds, as the item task's list of items stores them. */
public final class OreLists {

    private OreLists() {}

    private static ItemStack stackOf(@Nullable DataNode spec) {
        String id;
        int damage = 0;
        if (spec instanceof DataNode.Str s) {
            id = s.value();
        } else if (spec instanceof DataNode.Compound c) {
            id = c.getString("id", "");
            damage = Math.max(0, c.getInt("damage", c.getInt("meta", 0)));
        } else {
            return ItemStack.EMPTY;
        }
        if (!id.contains(":")) {
            return ItemStack.EMPTY;
        }
        ResourceLocation rl = new ResourceLocation(id);
        if (!ForgeRegistries.ITEMS.containsKey(rl)) {
            return ItemStack.EMPTY;
        }
        return new ItemStack(ForgeRegistries.ITEMS.getValue(rl), 1, damage);
    }

    /** The one item a task holds: its item, or the only entry of a list of one. Null when the list has several entries or none. */
    @Nullable
    private static DataNode single(@Nullable DataNode item) {
        if (item instanceof DataNode.Lst list) {
            return list.items().size() == 1 ? list.items().get(0) : null;
        }
        return item;
    }

    /**
     * The ore dictionary names the item is registered under, sorted. Empty when it has none, is not one known item, or the spec
     * is a list of several entries; a list of one counts as that one item.
     */
    public static List<String> namesOf(@Nullable DataNode spec) {
        ItemStack stack = stackOf(single(spec));
        if (stack.isEmpty()) {
            return List.of();
        }
        List<String> names = new ArrayList<>();
        for (int id : OreDictionary.getOreIDs(stack)) {
            names.add(OreDictionary.getOreName(id));
        }
        Collections.sort(names);
        return names;
    }

    /** One item spec per distinct item and variant registered under the name. A wildcard variant carries no damage. */
    public static List<DataNode.Compound> members(String ore) {
        List<DataNode.Compound> out = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (ItemStack s : OreDictionary.getOres(ore)) {
            if (s.isEmpty() || s.getItem().getRegistryName() == null) {
                continue;
            }
            String id = s.getItem().getRegistryName().toString();
            int meta = s.getMetadata();
            if (!seen.add(id + "@" + meta)) {
                continue;
            }
            DataNode.Compound spec = DataNode.Compound.empty().with("id", id);
            if (meta != OreDictionary.WILDCARD_VALUE) {
                spec = spec.with("damage", meta);
            }
            out.add(spec);
        }
        return out;
    }

    /**
     * The ore dictionary name an Item List entry holds, or null when it is not an ore entry. An ore entry is
     * {@code {ore: "ingotCopper", count: 2}}: it stands for every item registered under the name, with one shared count.
     */
    @Nullable
    public static String oreOf(@Nullable DataNode spec) {
        if (spec instanceof DataNode.Compound c && c.get("ore") instanceof DataNode.Str s && !s.value().isBlank()) {
            return s.value().strip();
        }
        return null;
    }

    /** Every ore dictionary name that is registered, sorted. */
    public static List<String> allNames() {
        List<String> names = new ArrayList<>(Arrays.asList(OreDictionary.getOreNames()));
        Collections.sort(names);
        return names;
    }

    /** One stack per distinct item and variant registered under the name. A wildcard variant shows as damage 0. */
    public static List<ItemStack> stacks(String ore) {
        List<ItemStack> out = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (ItemStack s : OreDictionary.getOres(ore)) {
            if (s.isEmpty() || s.getItem().getRegistryName() == null) {
                continue;
            }
            int meta = s.getMetadata();
            if (seen.add(s.getItem().getRegistryName() + "@" + meta)) {
                out.add(new ItemStack(s.getItem(), 1, meta == OreDictionary.WILDCARD_VALUE ? 0 : meta));
            }
        }
        return out;
    }
}
