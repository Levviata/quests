/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.io;

import java.lang.reflect.Field;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

import net.minecraft.world.gen.structure.MapGenStructureIO;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.ModContainer;
import net.minecraftforge.fml.relauncher.ReflectionHelper;

public final class RegisteredStructures {

    private static final String NTM_MOD = "hbm";

    private static Field startsField;
    private static Map<String, String> byId = Map.of();
    private static int builtFrom = -1;

    private RegisteredStructures() {}

    public static synchronized Map<String, String> byId() {
        Map<String, Class<?>> starts = starts();
        if (starts.size() != builtFrom) {
            byId = build(starts);
            builtFrom = starts.size();
        }
        return byId;
    }

    public static Optional<String> startName(String id) {
        return Optional.ofNullable(byId().get(id.toLowerCase(Locale.ROOT)));
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Class<?>> starts() {
        try {
            if (startsField == null) {
                startsField = ReflectionHelper.findField(MapGenStructureIO.class, "startNameToClassMap", "field_143040_a");
            }
            return (Map<String, Class<?>>) startsField.get(null);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ex) {
            return Map.of();
        }
    }

    private static Map<String, String> build(Map<String, Class<?>> starts) {
        List<ModContainer> mods;
        try {
            mods = Loader.instance().getActiveModList();
        } catch (RuntimeException | LinkageError ex) {
            return Map.of();
        }
        Map<String, String> out = new TreeMap<>();
        for (Map.Entry<String, Class<?>> e : new TreeMap<>(starts).entrySet()) {
            if (e.getValue().getName().startsWith("net.minecraft.")) {
                continue;
            }
            String owner = ownerOf(e.getValue(), mods);
            if (owner.equals(NTM_MOD) || RecordedStructures.GENERATOR_MODS.contains(owner)) {
                continue;
            }
            String name = e.getKey().toLowerCase(Locale.ROOT);
            out.putIfAbsent(owner.isEmpty() ? name : owner + ":" + name, e.getKey());
        }
        return Collections.unmodifiableMap(out);
    }

    public static String ownerOf(Class<?> start, List<ModContainer> mods) {
        String name = start.getName();
        String pkg = name.substring(0, Math.max(0, name.lastIndexOf('.')));
        for (ModContainer m : mods) {
            if (m.getOwnedPackages().contains(pkg)) {
                return m.getModId().toLowerCase(Locale.ROOT);
            }
        }
        return "";
    }
}
