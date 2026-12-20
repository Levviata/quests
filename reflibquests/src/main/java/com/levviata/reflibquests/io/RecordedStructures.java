/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.io;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.LoaderState;
import net.minecraftforge.fml.common.ModContainer;

public final class RecordedStructures {

    private static final String IAF = "com.github.alexthe666.iceandfire.world.";
    private static final String MOWZIE = "com.bobmowzie.mowziesmobs.server.world.structure.";
    private static final String WASTELAND = "com.legacy.wasteland.world.biome.decorations.gen.";

    public static final Map<String, String> GENERATORS = Map.ofEntries(
            Map.entry(IAF + "gen.WorldGenFireDragonRoosts", "iceandfire:fire_dragon_roosts"),
            Map.entry(IAF + "gen.WorldGenIceDragonRoosts", "iceandfire:ice_dragon_roosts"),
            Map.entry(IAF + "gen.WorldGenFireDragonCave", "iceandfire:fire_dragon_cave"),
            Map.entry(IAF + "gen.WorldGenIceDragonCave", "iceandfire:ice_dragon_cave"),
            Map.entry(IAF + "gen.WorldGenCyclopsCave", "iceandfire:cyclops_cave"),
            Map.entry(IAF + "gen.WorldGenHydraCave", "iceandfire:hydra_cave"),
            Map.entry(IAF + "gen.WorldGenGorgonTemple", "iceandfire:gorgon_temple"),
            Map.entry(IAF + "gen.WorldGenMausoleum", "iceandfire:mausoleum"),
            Map.entry(IAF + "gen.WorldGenMyrmexHive", "iceandfire:myrmex_hive"),
            Map.entry(IAF + "gen.WorldGenSirenIsland", "iceandfire:siren_island"),
            Map.entry(IAF + "gen.WorldGenDreadRuin", "iceandfire:dread_ruin"),
            Map.entry(IAF + "village.MapGenSnowVillage", "iceandfire:snow_village"),
            Map.entry(IAF + "village.MapGenPixieVillage", "iceandfire:pixie_village"),
            Map.entry("lykrast.defiledlands.common.world.feature.WorldGenConjuringAltar", "defiledlands:conjuring_altar"),
            Map.entry("lykrast.defiledlands.common.world.feature.WorldGenDungeonsDefiled", "defiledlands:defiled_dungeon"),
            Map.entry(WASTELAND + "WorldGenOasis", "wastelands:oasis"),
            Map.entry(WASTELAND + "ruins.WorldGenSurvivalTent", "wastelands:survival_tent"),
            Map.entry(WASTELAND + "ruins.WorldGenRuinedRuins", "wastelands:ruined_ruins"),
            Map.entry(WASTELAND + "ruins.WorldGenTreeHouse", "wastelands:tree_house"),
            Map.entry(WASTELAND + "ruins.WorldGenCivilizationRuins", "wastelands:civilization_ruins"),
            Map.entry(MOWZIE + "StructureBarakoaVillage", "mowziesmobs:barakoa_village"),
            Map.entry(MOWZIE + "StructureWroughtnautRoom", "mowziesmobs:wroughtnaut_room"));

    public static final Set<String> GENERATOR_MODS = Set.of("iceandfire", "mowziesmobs", "defiledlands", "wastelands");

    private static List<String> ids;
    private static List<String> rawIds;

    private RecordedStructures() {}

    public static String generatorId(String className) {
        return GENERATORS.getOrDefault(className, "");
    }

    public static boolean templateRecorded(String id) {
        int colon = id.indexOf(':');
        if (colon <= 0) {
            return false;
        }
        return namespaceListed(id) && !GeneratorScan.resourceTemplate(id.substring(colon + 1));
    }

    private static boolean namespaceListed(String id) {
        int colon = id.indexOf(':');
        if (colon <= 0) {
            return false;
        }
        String ns = id.substring(0, colon);
        return !ns.equals("minecraft") && !GENERATOR_MODS.contains(ns);
    }

    public static boolean known(String id) {
        String lower = id.toLowerCase(Locale.ROOT);
        return LearnedGenerators.contains(lower) || fixed(false).contains(lower) || fixed(true).contains(lower);
    }

    public static List<String> ids() {
        Set<String> out = new TreeSet<>(fixed(false));
        out.addAll(LearnedGenerators.ids());
        out.removeIf(id -> GeneratorScan.resourceTemplate(id.substring(id.indexOf(':') + 1)));
        return List.copyOf(out);
    }

    public static List<String> everyId() {
        Set<String> out = new TreeSet<>(fixed(true));
        out.addAll(LearnedGenerators.ids());
        return List.copyOf(out);
    }

    private static synchronized List<String> fixed(boolean raw) {
        List<String> cached = raw ? rawIds : ids;
        if (cached != null) {
            return cached;
        }
        List<String> built;
        boolean ready;
        try {
            built = build(raw);
            ready = Loader.instance().hasReachedState(LoaderState.POSTINITIALIZATION);
        } catch (RuntimeException | LinkageError ex) {
            return List.of();
        }
        if (ready) {
            if (raw) {
                rawIds = built;
            } else {
                ids = built;
            }
        }
        return built;
    }

    private static List<String> build(boolean raw) {
        Set<String> out = new TreeSet<>();
        for (String id : GENERATORS.values()) {
            if (Loader.isModLoaded(id.substring(0, id.indexOf(':')))) {
                out.add(id);
            }
        }
        out.addAll(GeneratorScan.structureIds(!raw));
        Set<File> seen = new HashSet<>();
        for (ModContainer m : Loader.instance().getActiveModList()) {
            File source = m.getSource();
            if (source != null && seen.add(source)) {
                templates(source, out, raw);
            }
        }
        return List.copyOf(out);
    }

    private static void templates(File source, Set<String> out, boolean raw) {
        if (source.isDirectory()) {
            Path assets = source.toPath().resolve("assets");
            if (!Files.isDirectory(assets)) {
                return;
            }
            try (Stream<Path> files = Files.walk(assets)) {
                files.filter(Files::isRegularFile).forEach(p -> addTemplate(source.toPath().relativize(p).toString().replace('\\', '/'), out, raw));
            } catch (IOException | RuntimeException ex) {
                return;
            }
        } else if (source.isFile()) {
            try (ZipFile zip = new ZipFile(source)) {
                Enumeration<? extends ZipEntry> entries = zip.entries();
                while (entries.hasMoreElements()) {
                    addTemplate(entries.nextElement().getName(), out, raw);
                }
            } catch (IOException | RuntimeException ex) {
                return;
            }
        }
    }

    private static final String RECURRENT_COMPLEX = "assets/reccomplex/structures/active/structures/";

    static void addTemplate(String entry, Set<String> out) {
        addTemplate(entry, out, false);
    }

    static void addTemplate(String entry, Set<String> out, boolean raw) {
        if (entry.startsWith(RECURRENT_COMPLEX) && entry.endsWith(".rcst")) {
            String file = entry.substring(entry.lastIndexOf('/') + 1);
            out.add("reccomplex:" + file.substring(0, file.length() - ".rcst".length()).toLowerCase(Locale.ROOT));
            return;
        }
        String[] parts = entry.split("/", 4);
        if (parts.length < 4 || !parts[0].equals("assets") || !parts[2].equals("structures") || !parts[3].endsWith(".nbt")) {
            return;
        }
        String id = (parts[1] + ":" + parts[3].substring(0, parts[3].length() - ".nbt".length())).toLowerCase(Locale.ROOT);
        if (raw ? namespaceListed(id) : templateRecorded(id)) {
            out.add(raw ? id : group(id));
        }
    }

    public static String group(String id) {
        int slash = id.indexOf('/', Math.max(0, id.indexOf(':')) + 1);
        return slash < 0 ? id : id.substring(0, slash);
    }
}
