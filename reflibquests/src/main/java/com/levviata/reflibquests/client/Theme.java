/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.client;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import com.levviata.reflib.api.assets.SuppliedAssets;
import com.levviata.reflibquests.ReflibQuestsMod;
import com.levviata.reflibquests.model.Definitions.Quest;
import com.levviata.reflibquests.theme.OneColor;
import com.levviata.reflibquests.theme.ThemeFile;
import com.levviata.reflibquests.theme.Tok;

@SideOnly(Side.CLIENT)
final class Theme {

    private static final String ALL = "*";

    private static Map<String, Map<String, String>> sections;

    private Theme() {}

    /**
     * Every layer, lowest first: FTB's theme file, the resource pack's own file, the quest book's theme, the player's theme. Each
     * later layer replaces the keys it has, so the order of winning is player, then quest book, then resource pack.
     */
    private static synchronized Map<String, Map<String, String>> sections() {
        long now = System.nanoTime();
        if (sections != null && now - checkedAt > 250_000_000L) {

            checkedAt = now;
            if (!signature().equals(signature)) {
                sections = null;
            }
        }
        if (sections == null) {
            Minecraft mc = Minecraft.getMinecraft();
            if (mc == null || mc.getResourceManager() == null) {

                return new HashMap<>();
            }
            Map<String, Map<String, String>> out = new HashMap<>();
            for (String file : new String[] {"ftb_quests_theme.txt"}) {
                readPack(QuestArt.DOMAIN, file, out);
            }
            if (out.isEmpty()) {
                byte[] data = SuppliedAssets.read(QuestArt.DOMAIN, "ftb_quests_theme.txt");
                if (data != null) {
                    parse(new String(data, StandardCharsets.UTF_8), out);
                }
            }
            readPack(ReflibQuestsMod.ID, Themes.PACK_FILE, out);
            String book = Themes.bookText();
            if (book != null) {
                parse(book, out);
            }
            String player = Themes.playerText();
            if (player != null) {
                parse(player, out);
            }
            sections = out;
            signature = signature();
            checkedAt = now;
        }
        return sections;
    }

    private static long checkedAt;
    private static String signature = "";

    /** Which themes are chosen and what they say now, so a change of choice or of a file takes effect without a reload. */
    private static String signature() {
        ClientPrefs.ensureLoaded();
        com.levviata.reflibquests.model.QuestBook b = ClientQuests.book();
        return ClientPrefs.themeName + "|" + (b == null ? "" : b.settings.getString("reflib_theme", "")) + "|"
                + java.util.Objects.hashCode(Themes.bookText()) + "|" + java.util.Objects.hashCode(Themes.playerText());
    }

    private static void readPack(String domain, String path, Map<String, Map<String, String>> out) {
        try {
            for (net.minecraft.client.resources.IResource res : Minecraft.getMinecraft().getResourceManager()
                    .getAllResources(new net.minecraft.util.ResourceLocation(domain, path))) {
                try (java.io.InputStream in = res.getInputStream()) {
                    parse(new String(in.readAllBytes(), StandardCharsets.UTF_8), out);
                }
            }
        } catch (java.io.IOException | RuntimeException ignored) {

        }
    }

    static synchronized void invalidate() {
        sections = null;
    }

    static void parse(String text, Map<String, Map<String, String>> out) {
        ThemeFile.parseInto(text, out);
    }

    private static String lookup(String key, Quest q) {
        Map<String, Map<String, String>> all = sections();
        if (q != null) {
            Map<String, String> byId = all.get(q.id.toLowerCase(Locale.ROOT));
            if (byId != null && byId.containsKey(key)) {
                return byId.get(key);
            }
            for (String tag : q.tags) {
                Map<String, String> byTag = all.get(tag.strip().toLowerCase(Locale.ROOT));
                if (byTag != null && byTag.containsKey(key)) {
                    return byTag.get(key);
                }
            }
        }
        Map<String, String> general = all.get(ALL);
        return general == null ? null : general.get(key);
    }

    static boolean has(String key) {
        return lookup(key, null) != null;
    }

    /** Whether the key is set for this quest: by its id, by one of its tags or for everything. */
    static boolean has(String key, Quest q) {
        return lookup(key, q) != null;
    }

    static int color(String key, int fallback) {
        return color(key, fallback, null);
    }

    static int color(String key, int fallback, Quest q) {
        return parseColor(lookup(key, q), fallback);
    }

    static int parseColor(String v, int fallback) {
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

    static double number(String key, double fallback) {
        String v = lookup(key, null);
        if (v == null) {
            return fallback;
        }
        try {
            return Double.parseDouble(v);
        } catch (NumberFormatException ex) {
            return fallback;
        }
    }

    static double number(String key, double fallback, Quest q) {
        String v = lookup(key, q);
        if (v == null) {
            return fallback;
        }
        try {
            return Double.parseDouble(v);
        } catch (NumberFormatException ex) {
            return fallback;
        }
    }

    /** The value of a token in the active theme, or the Minecraft theme's value when no layer sets it. */
    static String tok(Tok t) {
        String v = lookup(t.key, null);
        return v == null ? t.fallback : v;
    }

    static int color(Tok t) {
        return parseColor(tok(t), parseColor(t.fallback, 0xFF000000));
    }

    static double number(Tok t) {
        return number(t.key, parseNumber(t.fallback));
    }

    private static double parseNumber(String v) {
        try {
            return Double.parseDouble(v);
        } catch (NumberFormatException ex) {
            return 0;
        }
    }

    /** The texture of a token, or null when the theme has none (a flat panel) or the name is not a valid resource name. */
    static net.minecraft.util.ResourceLocation texture(Tok t) {
        String v = tok(t);
        if (v == null || v.isBlank() || v.strip().equalsIgnoreCase("none")) {
            return null;
        }
        try {
            return new net.minecraft.util.ResourceLocation(v.strip());
        } catch (RuntimeException ex) {
            return null;
        }
    }

    static boolean flatButtons() {
        return "flat".equalsIgnoreCase(tok(Tok.BUTTON_STYLE));
    }

    /**
     * Moves a panel color the way the theme's base color moved from the default one. Without a base color (the Minecraft theme,
     * or any theme that does not set one) the color comes back as it is.
     */
    static int chrome(int argb) {
        String base = lookup(Tok.BASE_COLOR.key, null);
        if (base == null || base.isBlank() || base.equalsIgnoreCase("none")) {
            return argb;
        }
        return OneColor.shade(parseColor(base, OneColor.DEFAULT_BASE), argb);
    }
}
