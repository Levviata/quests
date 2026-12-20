/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.game;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagIntArray;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.world.WorldServer;
import net.minecraft.world.storage.MapStorage;
import net.minecraft.world.storage.WorldSavedData;
import net.minecraftforge.common.util.Constants;

public final class StructureRecords extends WorldSavedData {

    static final String NAME = "reflibquests_structures";

    private final Map<String, List<int[]>> boxes = new HashMap<>();

    public StructureRecords(String name) {
        super(name);
    }

    static StructureRecords of(WorldServer world) {
        MapStorage storage = world.getPerWorldStorage();
        if (storage.getOrLoadData(StructureRecords.class, NAME) instanceof StructureRecords records) {
            return records;
        }
        StructureRecords records = new StructureRecords(NAME);
        storage.setData(NAME, records);
        return records;
    }

    void add(String id, int[] box) {
        boxes.computeIfAbsent(id, k -> new ArrayList<>()).add(box);
        markDirty();
    }

    java.util.Set<String> ids() {
        return java.util.Set.copyOf(boxes.keySet());
    }

    List<int[]> boxes(String id) {
        return boxes.getOrDefault(id, List.of());
    }

    @Override
    public void readFromNBT(NBTTagCompound tag) {
        boxes.clear();
        NBTTagList list = tag.getTagList("Structures", Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound entry = list.getCompoundTagAt(i);
            int[] box = entry.getIntArray("BB");
            if (box.length == 6 && !entry.getString("id").isEmpty()) {
                boxes.computeIfAbsent(entry.getString("id"), k -> new ArrayList<>()).add(box);
            }
        }
    }

    @Override
    public NBTTagCompound writeToNBT(NBTTagCompound tag) {
        NBTTagList list = new NBTTagList();
        for (Map.Entry<String, List<int[]>> e : boxes.entrySet()) {
            for (int[] box : e.getValue()) {
                NBTTagCompound entry = new NBTTagCompound();
                entry.setString("id", e.getKey());
                entry.setTag("BB", new NBTTagIntArray(box));
                list.appendTag(entry);
            }
        }
        tag.setTag("Structures", list);
        return tag;
    }
}
