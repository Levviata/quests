/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.game;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.world.WorldServer;
import net.minecraft.world.gen.structure.MapGenStructureData;
import net.minecraft.world.storage.MapStorage;
import net.minecraft.world.storage.WorldSavedData;
import net.minecraftforge.common.util.Constants;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

final class SavedStructures {

    private record OnDisk(long modified, long length, NBTTagCompound features) {}

    private static final Map<String, OnDisk> DISK = new HashMap<>();
    private static Field loadedField;

    private SavedStructures() {}

    static List<NBTTagCompound> of(WorldServer world) {
        List<NBTTagCompound> out = new ArrayList<>();
        Map<String, WorldSavedData> loaded = loaded(world.getPerWorldStorage());
        for (WorldSavedData d : loaded.values()) {
            if (d instanceof MapGenStructureData data) {
                out.add(data.getTagCompound());
            }
        }
        File[] files = new File(world.getChunkSaveLocation(), "data").listFiles((dir, n) -> n.endsWith(".dat"));
        if (files == null) {
            return out;
        }
        for (File f : files) {
            String name = f.getName().substring(0, f.getName().length() - ".dat".length());
            if (loaded.containsKey(name)) {
                continue;
            }
            OnDisk known = DISK.get(f.getAbsolutePath());
            if (known == null || known.modified() != f.lastModified() || known.length() != f.length()) {
                known = new OnDisk(f.lastModified(), f.length(), features(f));
                DISK.put(f.getAbsolutePath(), known);
            }
            if (known.features() != null) {
                out.add(known.features());
            }
        }
        return out;
    }

    @SuppressWarnings("unchecked")
    private static Map<String, WorldSavedData> loaded(MapStorage storage) {
        try {
            if (loadedField == null) {
                loadedField = ReflectionHelper.findField(MapStorage.class, "loadedDataMap", "field_75749_b");
            }
            Map<String, WorldSavedData> map = (Map<String, WorldSavedData>) loadedField.get(storage);
            return map == null ? Map.of() : map;
        } catch (ReflectiveOperationException | RuntimeException ex) {
            return Map.of();
        }
    }

    private static NBTTagCompound features(File f) {
        try (InputStream in = new FileInputStream(f)) {
            NBTTagCompound data = CompressedStreamTools.readCompressed(in).getCompoundTag("data");
            return data.hasKey("Features", Constants.NBT.TAG_COMPOUND) ? data.getCompoundTag("Features") : null;
        } catch (IOException | RuntimeException ex) {
            return null;
        }
    }
}
