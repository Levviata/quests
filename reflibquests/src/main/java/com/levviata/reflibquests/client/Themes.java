/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.client;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import com.levviata.reflibquests.ReflibQuestsMod;
import com.levviata.reflibquests.model.QuestBook;
import com.levviata.reflibquests.theme.OneColor;
import com.levviata.reflibquests.theme.ThemeFile;
import com.levviata.reflibquests.theme.ThemeStore;
import com.levviata.reflibquests.theme.Tok;

/**
 * The themes a player can pick and how a choice finds its text. A choice is a reference: {@code builtin:<name>} for the two built-in
 * themes, {@code player:<name>} for a file in the player's themes folder, {@code book:<name>} for one in the quest book's
 * themes folder and {@code pack:<name>} for one a resource pack lists. An empty reference means "no choice".
 */
@SideOnly(Side.CLIENT)
final class Themes {

    static final String PACK_FILE = "themes/resource_pack.txt";
    static final String PACK_INDEX = "themes/index.txt";
    static final String MINECRAFT = "builtin:minecraft";
    static final String ONE_COLOR = "builtin:one_color";

    record Entry(String ref, String label) {}

    private static Map<String, String> player;
    private static Map<String, String> pack;

    private Themes() {}

    static Path playerDir() {
        return new File(Minecraft.getMinecraft().gameDir, "config/reflibquests/themes").toPath();
    }

    static synchronized Map<String, String> playerThemes() {
        if (player == null) {
            player = ThemeStore.readAll(playerDir(), ThemeFile.Scope.PLAYER);
        }
        return player;
    }

    /** Themes a resource pack offers: the names listed, one per line, in assets/reflibquests/themes/index.txt. */
    static synchronized Map<String, String> packThemes() {
        if (pack == null) {
            Map<String, String> out = new TreeMap<>();
            try {
                for (net.minecraft.client.resources.IResource res : Minecraft.getMinecraft().getResourceManager()
                        .getAllResources(new net.minecraft.util.ResourceLocation(ReflibQuestsMod.ID, PACK_INDEX))) {
                    try (java.io.InputStream in = res.getInputStream()) {
                        for (String line : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\r?\n")) {
                            String name = ThemeFile.cleanName(line);
                            if (!name.isEmpty() && name.equals(line.strip()) && !out.containsKey(name)) {
                                byte[] data = readPackTheme(name);
                                if (data != null) {
                                    out.put(name, new String(data, StandardCharsets.UTF_8));
                                }
                            }
                        }
                    }
                }
            } catch (java.io.IOException | RuntimeException ignored) {

            }
            pack = out;
        }
        return pack;
    }

    private static byte[] readPackTheme(String name) {
        try (java.io.InputStream in = Minecraft.getMinecraft().getResourceManager()
                .getResource(new net.minecraft.util.ResourceLocation(ReflibQuestsMod.ID, "themes/" + ThemeFile.fileName(ThemeFile.Scope.PACK, name)))
                .getInputStream()) {
            return in.readAllBytes();
        } catch (java.io.IOException | RuntimeException ex) {
            return null;
        }
    }

    /** Forget what was read, after a resource reload or a change of the files. */
    static synchronized void refresh() {
        player = null;
        pack = null;
        Theme.invalidate();
    }

    static String builtinText(String name) {
        if (name.equals("minecraft")) {
            ThemeFile f = new ThemeFile();
            for (Tok t : Tok.values()) {
                if (!t.ftb) {
                    f.general().put(t.key, t.fallback.isEmpty() ? OneColor.NONE : t.fallback);
                }
            }
            return f.write();
        }
        if (name.equals("one_color")) {
            return OneColor.theme(OneColor.DEFAULT_BASE).write();
        }
        return null;
    }

    /** The text a reference stands for, or null when it does not exist (any more). */
    static String text(String ref) {
        if (ref == null || ref.isEmpty()) {
            return null;
        }
        int colon = ref.indexOf(':');
        if (colon < 0) {
            return null;
        }
        String kind = ref.substring(0, colon);
        String name = ref.substring(colon + 1);
        switch (kind) {
            case "builtin":
                return builtinText(name);
            case "player":
                return playerThemes().get(name);
            case "pack":
                return packThemes().get(name);
            case "book": {
                QuestBook b = ClientQuests.book();
                return b == null ? null : b.themeFiles.get(name);
            }
            default:
                return null;
        }
    }

    static String playerText() {
        ClientPrefs.ensureLoaded();
        return text(ClientPrefs.themeName);
    }

    /** The quest book's choice; a theme from the player's own folder cannot be a book's choice, since other players do not have it. */
    static String bookText() {
        QuestBook b = ClientQuests.book();
        if (b == null) {
            return null;
        }
        String ref = b.settings.getString("reflib_theme", "");
        return ref.startsWith("player:") ? null : text(ref);
    }

    static String labelOf(String ref) {
        if (ref == null || ref.isEmpty()) {
            return "None";
        }
        String name = ref.substring(ref.indexOf(':') + 1);
        return switch (ref.substring(0, Math.max(0, ref.indexOf(':')))) {
            case "builtin" -> name.equals("one_color") ? "One Color" : "Minecraft";
            case "player" -> name + " (yours)";
            case "book" -> name + " (quest book)";
            case "pack" -> name + " (resource pack)";
            default -> ref;
        };
    }

    /** What can be picked. The quest book can not pick themes from the player's folder. */
    static List<Entry> choices(boolean forBook) {
        List<Entry> out = new ArrayList<>();
        out.add(new Entry("", "None"));
        out.add(new Entry(MINECRAFT, labelOf(MINECRAFT)));
        out.add(new Entry(ONE_COLOR, labelOf(ONE_COLOR)));
        for (String n : packThemes().keySet()) {
            out.add(new Entry("pack:" + n, labelOf("pack:" + n)));
        }
        QuestBook b = ClientQuests.book();
        if (b != null) {
            for (String n : b.themeFiles.keySet()) {
                out.add(new Entry("book:" + n, labelOf("book:" + n)));
            }
        }
        if (!forBook) {
            for (String n : playerThemes().keySet()) {
                out.add(new Entry("player:" + n, labelOf("player:" + n)));
            }
        }
        return out;
    }

    static boolean reserved(String name) {
        return name.equals("minecraft") || name.equals("one_color");
    }

    static boolean savePlayer(String name, String text) {
        boolean ok = !reserved(name) && ThemeStore.write(playerDir(), ThemeFile.Scope.PLAYER, name, text);
        refresh();
        return ok;
    }

    static boolean deletePlayer(String name) {
        boolean ok = ThemeStore.delete(playerDir(), ThemeFile.Scope.PLAYER, name);
        refresh();
        return ok;
    }
}
