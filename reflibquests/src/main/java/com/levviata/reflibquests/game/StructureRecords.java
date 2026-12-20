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

    static final int MAX_COPIES = 1000;

    private final Map<String, List<int[]>> boxes = new HashMap<>();
    private final java.util.Set<String> dropped = new java.util.HashSet<>();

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
        if (dropped.contains(id)) {
            return;
        }
        List<int[]> list = boxes.computeIfAbsent(id, k -> new ArrayList<>());
        list.add(box);
        if (list.size() > MAX_COPIES) {
            boxes.remove(id);
            dropped.add(id);
        }
        markDirty();
    }

    boolean dropped(String id) {
        return dropped.contains(id);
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
        dropped.clear();
        NBTTagList dead = tag.getTagList("Dropped", Constants.NBT.TAG_STRING);
        for (int i = 0; i < dead.tagCount(); i++) {
            dropped.add(dead.getStringTagAt(i));
        }
        NBTTagList list = tag.getTagList("Structures", Constants.NBT.TAG_COMPOUND);
        for (int i = 0; i < list.tagCount(); i++) {
            NBTTagCompound entry = list.getCompoundTagAt(i);
            int[] box = entry.getIntArray("BB");
            if (box.length == 6 && !entry.getString("id").isEmpty()) {
                boxes.computeIfAbsent(entry.getString("id"), k -> new ArrayList<>()).add(box);
            }
        }
        for (Map.Entry<String, List<int[]>> e : new ArrayList<>(boxes.entrySet())) {
            if (e.getValue().size() > MAX_COPIES) {
                boxes.remove(e.getKey());
                dropped.add(e.getKey());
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
        NBTTagList dead = new NBTTagList();
        for (String id : dropped) {
            dead.appendTag(new net.minecraft.nbt.NBTTagString(id));
        }
        tag.setTag("Dropped", dead);
        return tag;
    }
}
