/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.theme;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * A theme file: FTB Quests' theme syntax, with {@code [*]}, {@code [questId]} and {@code [tag]} sections and one
 * {@code key: value} per line, plus our own {@code reflib_} keys in the {@code [*]} section.
 */
public final class ThemeFile {

    /** Where a theme file lives, which is also the start of its file name: {@code player_<name>.txt}, {@code quest_book_<name>.txt}. */
    public enum Scope {
        PLAYER("player"), QUEST_BOOK("quest_book"), PACK("");

        public final String prefix;

        Scope(String prefix) {
            this.prefix = prefix;
        }
    }

    public static final String ALL = "*";
    public static final int MAX_NAME = 32;

    private final Map<String, Map<String, String>> sections = new LinkedHashMap<>();

    public Map<String, Map<String, String>> sections() {
        return sections;
    }

    public Map<String, String> general() {
        return sections.computeIfAbsent(ALL, k -> new LinkedHashMap<>());
    }

    /** The value of a key in {@code [*]}, or null. */
    public String get(String key) {
        Map<String, String> g = sections.get(ALL);
        return g == null ? null : g.get(key);
    }

    /** Sets a key in {@code [*]}; an empty value removes it. */
    public ThemeFile set(String key, String value) {
        if (value == null || value.isBlank()) {
            Map<String, String> g = sections.get(ALL);
            if (g != null) {
                g.remove(key);
            }
        } else {
            general().put(key, value.strip());
        }
        return this;
    }

    public boolean isEmpty() {
        for (Map<String, String> m : sections.values()) {
            if (!m.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    public static ThemeFile parse(String text) {
        ThemeFile out = new ThemeFile();
        parseInto(text, out.sections);
        return out;
    }

    /** Reads theme text into {@code target}, later values replacing earlier ones, the way FTB reads its file. */
    public static void parseInto(String text, Map<String, Map<String, String>> target) {
        String current = ALL;
        for (String raw : text.split("\r?\n")) {
            String rest = raw.strip();
            if (rest.startsWith("#") || rest.startsWith("//")) {
                continue;
            }
            while (!rest.isEmpty()) {
                if (rest.startsWith("[")) {
                    int close = rest.indexOf(']');
                    if (close < 0) {
                        break;
                    }
                    String header = rest.substring(1, close).strip();
                    current = header.equals(ALL) ? ALL : header.toLowerCase(Locale.ROOT);
                    rest = rest.substring(close + 1).strip();
                    continue;
                }
                int next = rest.indexOf('[');
                String property = (next < 0 ? rest : rest.substring(0, next)).strip();
                rest = next < 0 ? "" : rest.substring(next);
                int colon = property.indexOf(':');
                if (colon <= 0) {
                    continue;
                }
                String value = property.substring(colon + 1);
                int semi = value.indexOf(';');
                target.computeIfAbsent(current, k -> new LinkedHashMap<>())
                        .put(property.substring(0, colon).strip(), (semi < 0 ? value : value.substring(0, semi)).strip());
            }
        }
    }

    /** Puts every section of {@code over} on top of {@code target}. */
    public static void layer(Map<String, Map<String, String>> target, Map<String, Map<String, String>> over) {
        for (Map.Entry<String, Map<String, String>> e : over.entrySet()) {
            target.computeIfAbsent(e.getKey(), k -> new LinkedHashMap<>()).putAll(e.getValue());
        }
    }

    public String write() {
        return write(false);
    }

    private String write(boolean ftbOnly) {
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, Map<String, String>> e : sections.entrySet()) {
            StringBuilder body = new StringBuilder();
            for (Map.Entry<String, String> kv : e.getValue().entrySet()) {
                if (ftbOnly && Tok.isOurs(kv.getKey())) {
                    continue;
                }
                body.append(kv.getKey()).append(": ").append(kv.getValue()).append('\n');
            }
            if (body.length() > 0) {
                sb.append('[').append(e.getKey()).append("]\n").append(body).append('\n');
            }
        }
        return sb.toString();
    }

    /** The file as FTB Quests reads it: our own keys are left out, because FTB has no such keys. */
    public String exportFtb() {
        return write(true);
    }

    /** A theme name made of lowercase letters, digits, underscores and hyphens; empty when nothing usable is left. */
    public static String cleanName(String raw) {
        if (raw == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (char c : raw.strip().toLowerCase(Locale.ROOT).toCharArray()) {
            if (c >= 'a' && c <= 'z' || c >= '0' && c <= '9' || c == '_' || c == '-') {
                sb.append(c);
            } else if (c == ' ') {
                sb.append('_');
            }
            if (sb.length() >= MAX_NAME) {
                break;
            }
        }
        return sb.toString();
    }

    public static String fileName(Scope scope, String name) {
        return scope.prefix.isEmpty() ? name + ".txt" : scope.prefix + "_" + name + ".txt";
    }

    /** The theme name a file name stands for in this scope, or null when it is not a theme file of that scope. */
    public static String nameOf(Scope scope, String fileName) {
        if (!fileName.endsWith(".txt")) {
            return null;
        }
        String stem = fileName.substring(0, fileName.length() - 4);
        if (!scope.prefix.isEmpty()) {
            if (!stem.startsWith(scope.prefix + "_")) {
                return null;
            }
            stem = stem.substring(scope.prefix.length() + 1);
        } else if (stem.startsWith("player_") || stem.startsWith("quest_book_")) {
            return null;
        }
        return cleanName(stem).equals(stem) && !stem.isEmpty() ? stem : null;
    }

    public static int parseColor(String v, int fallback) {
        if (v == null || !v.startsWith("#")) {
            return fallback;
        }
        try {
            String hex = v.substring(1);
            if (hex.length() == 6) {
                return 0xFF000000 | Integer.parseInt(hex, 16);
            }
            if (hex.length() == 8) {
                return (int) Long.parseLong(hex, 16);
            }
        } catch (NumberFormatException ignored) {

        }
        return fallback;
    }

    public static String hex(int argb) {
        return String.format(Locale.ROOT, "#%08X", argb);
    }
}
