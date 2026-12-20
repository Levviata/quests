/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.io;

import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;

import net.minecraftforge.fml.common.IWorldGenerator;

import com.levviata.reflibquests.game.StructureRecorder;

public final class GeneratorScan {

    static final List<String> MARKERS = List.of(
            "net/minecraft/world/gen/structure/template/",
            "net/minecraft/world/gen/structure/StructureStart",
            "net/minecraft/world/gen/structure/StructureComponent",
            "net/minecraft/world/gen/structure/MapGenStructure");

    static final Set<String> RESOURCE_WORDS = Set.of("ore", "ores", "vein", "veins", "tree", "trees", "flower", "flowers",
            "plant", "plants", "crop", "crops", "fruit", "fruits", "bush", "bushes", "berry", "berries", "rock", "rocks",
            "soil", "mushroom", "mushrooms", "fluid", "fluids", "lake", "lakes", "grass", "clay", "gravel", "cactus", "cacti",
            "sapling", "saplings", "leaves", "vine", "vines", "fern", "ferns", "kelp", "seagrass", "boulder", "boulders",
            "stump", "stumps", "bamboo", "pumpkin", "melon", "oak", "fir", "pine", "birch", "spruce", "aspen", "palm", "cedar",
            "willow", "maple", "cypress", "baobab", "mahogany", "redwood", "sequoia", "log", "logs", "leaf", "shroom", "sycamore");

    static final Set<String> ENDINGS = Set.of("tree", "trees", "bush", "bushes", "rock", "rocks", "soil", "plant", "plants",
            "flower", "flowers", "mushroom", "mushrooms", "vein", "veins", "berry", "berries", "grass", "gravel", "fruit",
            "fruits", "crop", "crops", "cactus", "cacti", "sapling", "saplings", "pine", "birch", "spruce", "aspen", "palm", "cedar",
            "willow", "maple", "cypress", "baobab", "mahogany", "redwood", "sequoia", "bamboo", "boulder", "boulders", "leaf",
            "shroom", "sycamore");

    static final Set<String> STEMS = Set.of("tree", "bush", "cactus", "mushroom", "flower", "sapling");

    static final Set<String> BUILDING_WORDS = Set.of("house", "hut", "village", "tower", "temple", "cabin", "ruin", "ruins",
            "castle", "dungeon", "camp", "shrine", "altar", "fort", "base", "manor", "mansion", "lodge", "hall", "palace",
            "church", "farm");

    private static final Map<String, Boolean> TEMPLATE_VERDICTS = new ConcurrentHashMap<>();

    static final int MAX_DEPTH = 2;
    static final int MAX_CLASSES = 32;

    private static final Set<Class<?>> REGISTERED = ConcurrentHashMap.newKeySet();

    public static final class Scan {
        public final boolean structural;
        public final Set<String> classes;

        Scan(boolean structural, Set<String> classes) {
            this.structural = structural;
            this.classes = classes;
        }
    }

    private GeneratorScan() {}

    public static void registered(IWorldGenerator generator) {
        if (generator != null) {
            REGISTERED.add(generator.getClass());
        }
    }

    public static Set<String> structureIds(boolean hideResources) {
        Set<String> out = new TreeSet<>();
        for (Class<?> generator : REGISTERED) {
            try {
                if ((!hideResources || !resourceName(generator.getSimpleName())) && looksLikeStructure(generator)) {
                    String id = StructureRecorder.generatorIdOf(generator);
                    if (!id.isEmpty()) {
                        out.add(id);
                    }
                }
            } catch (RuntimeException | LinkageError ex) {
                continue;
            }
        }
        return Collections.unmodifiableSet(out);
    }

    public static boolean resourceTemplate(String id) {
        return TEMPLATE_VERDICTS.computeIfAbsent(id, GeneratorScan::templateIsResource);
    }

    private static boolean templateIsResource(String id) {
        boolean resource = false;
        for (String word : id.split("[^A-Za-z]+|(?<=[a-z])(?=[A-Z])")) {
            String w = word.toLowerCase(java.util.Locale.ROOT);
            if (BUILDING_WORDS.contains(w)) {
                return false;
            }
            if (RESOURCE_WORDS.contains(w)) {
                resource = true;
                continue;
            }
            for (String ending : ENDINGS) {
                if (w.length() > ending.length() && w.endsWith(ending)) {
                    resource = true;
                    break;
                }
            }
            if (!resource && w.length() >= 7 && !w.contains("street") && !holdsBuilding(w)) {
                for (String stem : STEMS) {
                    if (w.contains(stem)) {
                        resource = true;
                        break;
                    }
                }
            }
        }
        return resource;
    }

    private static boolean holdsBuilding(String word) {
        for (String b : BUILDING_WORDS) {
            if (b.length() >= 4 && word.contains(b)) {
                return true;
            }
        }
        return false;
    }

    static boolean resourceName(String simpleName) {
        for (String word : simpleName.split("(?<=[a-z0-9])(?=[A-Z])|(?<=[A-Z])(?=[A-Z][a-z])|_")) {
            if (RESOURCE_WORDS.contains(word.toLowerCase(java.util.Locale.ROOT))) {
                return true;
            }
        }
        return false;
    }

    static boolean looksLikeStructure(Class<?> generator) {
        ClassLoader loader = generator.getClassLoader();
        if (loader == null) {
            return false;
        }
        String start = generator.getName().replace('.', '/');
        return looksLikeStructure(name -> bytes(loader, name), start);
    }

    interface Source {
        byte[] bytes(String internalName);
    }

    static boolean looksLikeStructure(Source source, String start) {
        String prefix = prefix(start);
        Set<String> seen = new HashSet<>();
        ArrayDeque<String> level = new ArrayDeque<>(List.of(start));
        seen.add(start);
        for (int depth = 0; depth <= MAX_DEPTH && !level.isEmpty() && seen.size() <= MAX_CLASSES; depth++) {
            ArrayDeque<String> next = new ArrayDeque<>();
            for (String name : level) {
                byte[] data = source.bytes(name);
                if (data == null) {
                    continue;
                }
                Scan scan = scan(data);
                if (scan.structural) {
                    return true;
                }
                for (String ref : scan.classes) {
                    if (ref.startsWith(prefix) && seen.size() < MAX_CLASSES && seen.add(ref)) {
                        next.add(ref);
                    }
                }
            }
            level = next;
        }
        return false;
    }

    static String prefix(String internalName) {
        int slash = internalName.lastIndexOf('/');
        if (slash < 0) {
            return "";
        }
        String[] parts = internalName.substring(0, slash).split("/");
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < Math.min(3, parts.length); i++) {
            out.append(parts[i]).append('/');
        }
        return out.toString();
    }

    private static byte[] bytes(ClassLoader loader, String internalName) {
        try (InputStream in = loader.getResourceAsStream(internalName + ".class")) {
            return in == null ? null : in.readAllBytes();
        } catch (IOException | RuntimeException ex) {
            return null;
        }
    }

    static Scan scan(byte[] data) {
        try (DataInputStream in = new DataInputStream(new java.io.ByteArrayInputStream(data))) {
            if (in.readInt() != 0xCAFEBABE) {
                return new Scan(false, Set.of());
            }
            in.readUnsignedShort();
            in.readUnsignedShort();
            int count = in.readUnsignedShort();
            String[] utf = new String[count];
            int[] classIndex = new int[count];
            boolean structural = false;
            for (int i = 1; i < count; i++) {
                int tag = in.readUnsignedByte();
                switch (tag) {
                    case 1:
                        utf[i] = in.readUTF();
                        if (isMarker(utf[i])) {
                            structural = true;
                        }
                        break;
                    case 3:
                    case 4:
                    case 9:
                    case 10:
                    case 11:
                    case 12:
                    case 17:
                    case 18:
                        in.skipBytes(4);
                        break;
                    case 5:
                    case 6:
                        in.skipBytes(8);
                        i++;
                        break;
                    case 7:
                        classIndex[i] = in.readUnsignedShort();
                        break;
                    case 8:
                    case 16:
                    case 19:
                    case 20:
                        in.skipBytes(2);
                        break;
                    case 15:
                        in.skipBytes(3);
                        break;
                    default:
                        return new Scan(structural, Set.of());
                }
            }
            List<String> names = new ArrayList<>();
            for (int i = 1; i < count; i++) {
                if (classIndex[i] > 0 && classIndex[i] < count && utf[classIndex[i]] != null) {
                    names.add(utf[classIndex[i]]);
                }
            }
            return new Scan(structural, Set.copyOf(names));
        } catch (IOException | RuntimeException ex) {
            return new Scan(false, Set.of());
        }
    }

    private static boolean isMarker(String text) {
        for (String marker : MARKERS) {
            if (text.contains(marker)) {
                return true;
            }
        }
        return text.endsWith(".nbt");
    }
}
