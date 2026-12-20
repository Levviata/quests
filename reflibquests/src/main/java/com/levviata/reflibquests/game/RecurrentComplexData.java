/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.game;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import net.minecraft.nbt.CompressedStreamTools;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.world.WorldServer;
import net.minecraft.world.storage.WorldSavedData;
import net.minecraftforge.common.util.Constants;

import com.levviata.reflibquests.io.LearnedGenerators;

public final class RecurrentComplexData {

    public static final String NAMESPACE = "reccomplex:";

    private static final String DATA = "reccomplex-structuredata";

    private RecurrentComplexData() {}

    public static boolean owns(String id) {
        return id.regionMatches(true, 0, NAMESPACE, 0, NAMESPACE.length());
    }

    static List<int[]> boxes(WorldServer world, String id) {
        String wanted = id.substring(NAMESPACE.length()).toLowerCase(Locale.ROOT);
        List<int[]> out = new ArrayList<>();
        NBTTagCompound data = data(world);
        if (data == null) {
            return out;
        }
        for (String list : new String[] {"entries", "customEntries"}) {
            NBTTagList entries = data.getTagList(list, Constants.NBT.TAG_COMPOUND);
            for (int i = 0; i < entries.tagCount(); i++) {
                NBTTagCompound e = entries.getCompoundTagAt(i);
                int[] bb = e.getIntArray("boundingBox");
                if (bb.length == 6 && nameOf(e).toLowerCase(Locale.ROOT).equals(wanted)) {
                    out.add(bb);
                }
            }
        }
        return out;
    }

    public static void learn(WorldServer world) {
        NBTTagCompound data = data(world);
        if (data == null) {
            return;
        }
        for (String list : new String[] {"entries", "customEntries"}) {
            NBTTagList entries = data.getTagList(list, Constants.NBT.TAG_COMPOUND);
            for (int i = 0; i < entries.tagCount(); i++) {
                String name = nameOf(entries.getCompoundTagAt(i));
                if (!name.isEmpty()) {
                    LearnedGenerators.add(NAMESPACE + name.toLowerCase(Locale.ROOT));
                }
            }
        }
    }

    private static String nameOf(NBTTagCompound entry) {
        return entry.hasKey("structureID") ? entry.getString("structureID") : entry.getString("name");
    }

    private static NBTTagCompound data(WorldServer world) {
        WorldSavedData loaded = SavedStructures.loaded(world.getPerWorldStorage()).get(DATA);
        if (loaded != null) {
            return loaded.writeToNBT(new NBTTagCompound());
        }
        File f = new File(new File(world.getChunkSaveLocation(), "data"), DATA + ".dat");
        if (!f.isFile()) {
            return null;
        }
        try (InputStream in = new FileInputStream(f)) {
            return CompressedStreamTools.readCompressed(in).getCompoundTag("data");
        } catch (IOException | RuntimeException ex) {
            return null;
        }
    }
}
