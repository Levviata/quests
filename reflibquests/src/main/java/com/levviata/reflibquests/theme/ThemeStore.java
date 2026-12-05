/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.theme;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;

/** Theme files in a folder: {@code player_<name>.txt} on the client, {@code quest_book_<name>.txt} in the book's {@code themes} folder. */
public final class ThemeStore {

    public static final int MAX_BYTES = 32 * 1024;
    public static final String EXPORT_FOLDER = "export";
    public static final String EXPORT_FILE = "ftb_quests_theme.txt";

    private ThemeStore() {}

    /** Every theme of a scope in a folder, by name; unreadable and oversized files are skipped. */
    public static Map<String, String> readAll(Path dir, ThemeFile.Scope scope) {
        Map<String, String> out = new TreeMap<>();
        if (!Files.isDirectory(dir)) {
            return out;
        }
        try (Stream<Path> files = Files.list(dir)) {
            for (Path p : (Iterable<Path>) files::iterator) {
                String name = ThemeFile.nameOf(scope, p.getFileName().toString());
                if (name == null || !Files.isRegularFile(p) || Files.size(p) > MAX_BYTES) {
                    continue;
                }
                out.put(name, new String(Files.readAllBytes(p), StandardCharsets.UTF_8));
            }
        } catch (IOException | RuntimeException ignored) {
            // A folder that cannot be listed has no themes.
        }
        return out;
    }

    /** Writes a theme; returns false when the name or the size is not acceptable. */
    public static boolean write(Path dir, ThemeFile.Scope scope, String name, String text) {
        if (ThemeFile.cleanName(name).isEmpty() || !ThemeFile.cleanName(name).equals(name) || text.getBytes(StandardCharsets.UTF_8).length > MAX_BYTES) {
            return false;
        }
        try {
            Files.createDirectories(dir);
            Files.write(dir.resolve(ThemeFile.fileName(scope, name)), text.getBytes(StandardCharsets.UTF_8));
            return true;
        } catch (IOException ex) {
            return false;
        }
    }

    public static boolean delete(Path dir, ThemeFile.Scope scope, String name) {
        if (!ThemeFile.cleanName(name).equals(name) || name.isEmpty()) {
            return false;
        }
        try {
            return Files.deleteIfExists(dir.resolve(ThemeFile.fileName(scope, name)));
        } catch (IOException ex) {
            return false;
        }
    }

    /** Writes the FTB form of a theme to {@code <dir>/export/ftb_quests_theme.txt}. Returns the file, or null on failure. */
    public static Path exportFtb(Path dir, String text) {
        Path file = dir.resolve(EXPORT_FOLDER).resolve(EXPORT_FILE);
        try {
            Files.createDirectories(file.getParent());
            Files.write(file, ThemeFile.parse(text).exportFtb().getBytes(StandardCharsets.UTF_8));
            return file;
        } catch (IOException ex) {
            return null;
        }
    }
}
