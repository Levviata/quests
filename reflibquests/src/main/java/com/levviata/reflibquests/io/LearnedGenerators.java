/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.io;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.Collection;
import java.util.Set;
import java.util.TreeSet;

import net.minecraftforge.fml.common.Loader;

public final class LearnedGenerators {

    private static final String FILE = "reflibquests_generators.txt";

    private static final Set<String> IDS = new TreeSet<>();
    private static boolean loaded;

    private LearnedGenerators() {}

    public static synchronized boolean contains(String id) {
        load();
        return IDS.contains(id);
    }

    public static synchronized Collection<String> ids() {
        load();
        return Set.copyOf(IDS);
    }

    public static synchronized void add(String id) {
        load();
        if (IDS.add(id)) {
            save();
        }
    }

    private static File file() {
        try {
            return new File(Loader.instance().getConfigDir(), FILE);
        } catch (RuntimeException | LinkageError ex) {
            return null;
        }
    }

    private static void load() {
        if (loaded) {
            return;
        }
        File f = file();
        if (f == null) {
            return;
        }
        loaded = true;
        if (!f.isFile()) {
            return;
        }
        try {
            for (String line : Files.readAllLines(f.toPath(), StandardCharsets.UTF_8)) {
                String id = line.trim();
                if (!id.isEmpty()) {
                    IDS.add(id);
                }
            }
        } catch (IOException | RuntimeException ex) {
            return;
        }
    }

    private static void save() {
        File f = file();
        if (f == null) {
            return;
        }
        try {
            Files.write(f.toPath(), IDS, StandardCharsets.UTF_8);
        } catch (IOException | RuntimeException ex) {
            return;
        }
    }
}
