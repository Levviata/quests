/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.game;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.nbt.NBTTagList;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.gen.structure.MapGenStructureData;

import com.levviata.reflibquests.io.RecordedStructures;
import com.levviata.reflibquests.io.RegisteredStructures;
import com.levviata.reflibquests.io.Structures;

/**
 * Decides whether a position counts as "at" a structure for a Find Structure task. A structure counts when the
 * position is inside the smallest circle (measured on the ground plane) that contains every piece of it and between
 * the lowest and the highest block of those pieces. The pieces come from the structure data the game saves with the world, so it covers vanilla
 * structures and those of HBM's Nuclear Tech Mod: Community Edition (ids starting with {@code hbm:}).
 */
final class StructureProbe {

    /** The saved data every NTM CE structure, jigsaw or not, is stored under (NBTStructure.GenStructure). */
    private static final String NTM_DATA = "NBTStructures";

    /** What NTM CE would start at a chunk, by world seed, dimension and chunk, because the save does not keep that name. */
    private static final Map<String, String> NTM_AT_CHUNK = new ConcurrentHashMap<>();

    private StructureProbe() {}

    /** True when the id names a structure this can check: a vanilla one, or any {@code hbm:} name. */
    static boolean known(String id) {
        return !TaskTracker.structureName(id).isEmpty() || id.startsWith(Structures.NTM_NAMESPACE) && id.length() > Structures.NTM_NAMESPACE.length()
                || RecordedStructures.known(id) || RegisteredStructures.startName(id).isPresent();
    }

    static boolean inside(WorldServer world, String id, BlockPos pos) {
        if (id.startsWith(Structures.NTM_NAMESPACE)) {
            return insideAny(world, NTM_DATA, id.substring(Structures.NTM_NAMESPACE.length()), "", pos);
        }
        if (RecurrentComplexData.owns(id)) {
            for (int[] bb : RecurrentComplexData.boxes(world, id)) {
                if (insideCircle(new int[] {bb[0], bb[2], bb[3], bb[5]}, pos.getX(), pos.getZ()) && insideHeights(new int[] {bb[1], bb[4]}, pos.getY())) {
                    return true;
                }
            }
            return false;
        }
        if (TaskTracker.structureName(id).isEmpty() && RecordedStructures.known(id)) {
            for (int[] bb : StructureRecords.of(world).boxes(id.toLowerCase(java.util.Locale.ROOT))) {
                if (insideCircle(new int[] {bb[0], bb[2], bb[3], bb[5]}, pos.getX(), pos.getZ()) && insideHeights(new int[] {bb[1], bb[4]}, pos.getY())) {
                    return true;
                }
            }
            return false;
        }
        Optional<String> start = RegisteredStructures.startName(id);
        if (TaskTracker.structureName(id).isEmpty() && start.isPresent()) {
            for (NBTTagCompound starts : SavedStructures.of(world)) {
                if (insideStarts(world, starts, start.get(), "", "", pos)) {
                    return true;
                }
            }
            return false;
        }
        String data = TaskTracker.structureName(id);
        if (data.isEmpty()) {
            return false;
        }
        String piece = Structures.find(id).map(Structures.Structure::templePiece).orElse("");
        return insideAny(world, data, "", piece, pos);
    }

    static List<int[]> boxes(WorldServer world, String id) {
        List<int[]> out = new ArrayList<>();
        if (id.startsWith(Structures.NTM_NAMESPACE)) {
            return out;
        }
        if (RecurrentComplexData.owns(id)) {
            return RecurrentComplexData.boxes(world, id);
        }
        if (TaskTracker.structureName(id).isEmpty() && RecordedStructures.known(id)) {
            return new ArrayList<>(StructureRecords.of(world).boxes(id.toLowerCase(java.util.Locale.ROOT)));
        }
        Optional<String> start = RegisteredStructures.startName(id);
        if (TaskTracker.structureName(id).isEmpty() && start.isPresent()) {
            for (NBTTagCompound starts : SavedStructures.of(world)) {
                startBoxes(starts, start.get(), "", out);
            }
            return out;
        }
        String data = TaskTracker.structureName(id);
        if (!data.isEmpty() && world.getPerWorldStorage().getOrLoadData(MapGenStructureData.class, data) instanceof MapGenStructureData saved) {
            String piece = Structures.find(id).map(Structures.Structure::templePiece).orElse("");
            startBoxes(saved.getTagCompound(), "", piece, out);
        }
        return out;
    }

    private static void startBoxes(NBTTagCompound starts, String startId, String piece, List<int[]> out) {
        for (String key : starts.getKeySet()) {
            NBTTagCompound start = starts.getCompoundTag(key);
            if (!startId.isEmpty() && !startId.equals(start.getString("id")) || start.hasKey("Valid") && !start.getBoolean("Valid")) {
                continue;
            }
            NBTTagList children = start.getTagList("Children", 10);
            int[] flat = boxOf(children, piece);
            int[] heights = heightsOf(children, piece);
            if (flat != null && heights != null) {
                out.add(new int[] {flat[0], heights[0], flat[1], flat[2], heights[1], flat[3]});
            }
        }
    }

    /**
     * {@code ntmName} filters NTM CE starts by the name it would have given them; {@code piece} keeps only the
     * temple starts whose piece has that saved id.
     */
    private static boolean insideAny(WorldServer world, String dataName, String ntmName, String piece, BlockPos pos) {
        if (!(world.getPerWorldStorage().getOrLoadData(MapGenStructureData.class, dataName) instanceof MapGenStructureData data)) {
            return false;
        }
        return insideStarts(world, data.getTagCompound(), "", ntmName, piece, pos);
    }

    private static boolean insideStarts(WorldServer world, NBTTagCompound starts, String startId, String ntmName, String piece, BlockPos pos) {
        for (String key : starts.getKeySet()) {
            NBTTagCompound start = starts.getCompoundTag(key);
            if (!startId.isEmpty() && !startId.equals(start.getString("id"))) {
                continue;
            }
            // A village that never got more than two buildings is saved as not valid.
            if (start.hasKey("Valid") && !start.getBoolean("Valid")) {
                continue;
            }
            if (!ntmName.isEmpty() && !ntmName.equals(ntmNameAt(world, start.getInteger("ChunkX"), start.getInteger("ChunkZ")))) {
                continue;
            }
            NBTTagList children = start.getTagList("Children", 10);
            int[] box = boxOf(children, piece);
            int[] heights = heightsOf(children, piece);
            if (box != null && insideCircle(box, pos.getX(), pos.getZ()) && insideHeights(heights, pos.getY())) {
                return true;
            }
        }
        return false;
    }

    /** The box {minX, minZ, maxX, maxZ} around the saved pieces, only those with the id {@code piece} when it is set. */
    static int[] boxOf(NBTTagList children, String piece) {
        int[] out = null;
        for (int i = 0; i < children.tagCount(); i++) {
            NBTTagCompound child = children.getCompoundTagAt(i);
            int[] bb = child.getIntArray("BB");
            if (bb.length != 6 || !piece.isEmpty() && !child.getString("id").equals(piece)) {
                continue;
            }
            if (out == null) {
                out = new int[] {bb[0], bb[2], bb[3], bb[5]};
            } else {
                out[0] = Math.min(out[0], bb[0]);
                out[1] = Math.min(out[1], bb[2]);
                out[2] = Math.max(out[2], bb[3]);
                out[3] = Math.max(out[3], bb[5]);
            }
        }
        return out;
    }

    /** The lowest and highest block {minY, maxY} of the saved pieces, only those with the id {@code piece} when it is set. */
    static int[] heightsOf(NBTTagList children, String piece) {
        int[] out = null;
        for (int i = 0; i < children.tagCount(); i++) {
            NBTTagCompound child = children.getCompoundTagAt(i);
            int[] bb = child.getIntArray("BB");
            if (bb.length != 6 || !piece.isEmpty() && !child.getString("id").equals(piece)) {
                continue;
            }
            if (out == null) {
                out = new int[] {bb[1], bb[4]};
            } else {
                out[0] = Math.min(out[0], bb[1]);
                out[1] = Math.max(out[1], bb[4]);
            }
        }
        return out;
    }

    /** True when the block height is between the lowest and the highest block of the structure, both included. */
    static boolean insideHeights(int[] heights, int blockY) {
        return heights != null && blockY >= heights[0] && blockY <= heights[1];
    }

    /** True when the block column is inside the smallest circle that contains the box {minX, minZ, maxX, maxZ}. */
    static boolean insideCircle(int[] box, int blockX, int blockZ) {
        double width = box[2] - box[0] + 1;
        double depth = box[3] - box[1] + 1;
        double centreX = box[0] + width / 2;
        double centreZ = box[1] + depth / 2;
        double radiusSquared = (width * width + depth * depth) / 4;
        double dx = blockX + 0.5 - centreX;
        double dz = blockZ + 0.5 - centreZ;
        return dx * dx + dz * dz <= radiusSquared;
    }

    /** The name NTM CE gives the structure that starts in the chunk (what its /locate uses), or empty. */
    private static String ntmNameAt(World world, int chunkX, int chunkZ) {
        return NTM_AT_CHUNK.computeIfAbsent(world.getSeed() + ":" + world.provider.getDimension() + ":" + chunkX + ":" + chunkZ, k -> {
            try {
                Object generator = Class.forName("com.hbm.lib.HbmWorld").getField("worldGenerator").get(null);
                Method at = generator.getClass().getMethod("getStructureAt", World.class, int.class, int.class);
                Object spawn = at.invoke(generator, world, chunkX, chunkZ);
                return spawn == null ? "" : String.valueOf(spawn.getClass().getField("name").get(spawn));
            } catch (ReflectiveOperationException | LinkageError | RuntimeException ex) {
                return "";
            }
        });
    }
}
