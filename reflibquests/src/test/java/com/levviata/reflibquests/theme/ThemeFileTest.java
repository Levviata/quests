/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.theme;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ThemeFileTest {

    @Test
    void readsKeysAndSections() {
        ThemeFile f = ThemeFile.parse("[*]\nreflib_window_fill: #F51F2228\nquest_completed_color: #FF00FF00\n[mytag]\nquest_completed_color: #FFFF0000\n");
        assertEquals("#F51F2228", f.get("reflib_window_fill"));
        assertEquals("#FFFF0000", f.sections().get("mytag").get("quest_completed_color"));
    }

    @Test
    void commentsAreSkipped() {
        ThemeFile f = ThemeFile.parse("# a: b\n[*]\n// c: d\nreflib_text: #FFFFFFFF\n");
        assertEquals(1, f.general().size());
    }

    @Test
    void writeThenParseKeepsEverything() {
        ThemeFile f = new ThemeFile().set("reflib_text", "#FF112233").set("dependency_line_thickness", "0.2");
        ThemeFile back = ThemeFile.parse(f.write());
        assertEquals("#FF112233", back.get("reflib_text"));
        assertEquals("0.2", back.get("dependency_line_thickness"));
    }

    @Test
    void settingAnEmptyValueRemovesTheKey() {
        ThemeFile f = new ThemeFile().set("reflib_text", "#FF112233").set("reflib_text", " ");
        assertNull(f.get("reflib_text"));
        assertTrue(f.isEmpty());
    }

    @Test
    void ftbExportDropsOurKeysAndKeepsSections() {
        ThemeFile f = ThemeFile.parse("[*]\nreflib_window_fill: #F51F2228\nquest_completed_color: #FF00FF00\n[tag]\nreflib_text: #FFFFFFFF\nquest_locked_color: #FF222222\n");
        String out = f.exportFtb();
        assertFalse(out.contains("reflib_"));
        assertTrue(out.contains("quest_completed_color: #FF00FF00"));
        assertTrue(out.contains("[tag]"));
        assertTrue(out.contains("quest_locked_color: #FF222222"));
    }

    @Test
    void ftbExportOfOnlyOurKeysIsEmpty() {
        assertEquals("", ThemeFile.parse("[*]\nreflib_text: #FFFFFFFF\n").exportFtb());
    }

    @Test
    void namesAreCleaned() {
        assertEquals("my_theme-2", ThemeFile.cleanName("  My Theme-2!  "));
        assertEquals("", ThemeFile.cleanName("???"));
        assertEquals("player_dusk.txt", ThemeFile.fileName(ThemeFile.Scope.PLAYER, "dusk"));
        assertEquals("quest_book_dusk.txt", ThemeFile.fileName(ThemeFile.Scope.QUEST_BOOK, "dusk"));
    }

    @Test
    void fileNamesBelongToOneScope() {
        assertEquals("dusk", ThemeFile.nameOf(ThemeFile.Scope.PLAYER, "player_dusk.txt"));
        assertNull(ThemeFile.nameOf(ThemeFile.Scope.QUEST_BOOK, "player_dusk.txt"));
        assertEquals("dusk", ThemeFile.nameOf(ThemeFile.Scope.QUEST_BOOK, "quest_book_dusk.txt"));
        assertNull(ThemeFile.nameOf(ThemeFile.Scope.PACK, "player_dusk.txt"));
        assertEquals("dusk", ThemeFile.nameOf(ThemeFile.Scope.PACK, "dusk.txt"));
        assertNull(ThemeFile.nameOf(ThemeFile.Scope.PLAYER, "player_.txt"));
        assertNull(ThemeFile.nameOf(ThemeFile.Scope.PLAYER, "player_dusk.json"));
    }

    @Test
    void layersOverride() {
        ThemeFile low = ThemeFile.parse("[*]\nreflib_text: #FF111111\nreflib_field_fill: #FF222222\n");
        ThemeFile high = ThemeFile.parse("[*]\nreflib_text: #FF333333\n");
        ThemeFile.layer(low.sections(), high.sections());
        assertEquals("#FF333333", low.get("reflib_text"));
        assertEquals("#FF222222", low.get("reflib_field_fill"));
    }

    @Test
    void everyTokenKeyIsUnique() {
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (Tok t : Tok.values()) {
            assertTrue(seen.add(t.key), t.key);
            assertEquals(!t.ftb, Tok.isOurs(t.key), t.key);
        }
    }

    @Test
    void glassPanesStartAtPlainGlassAndTheSinglePaneIsEmpty() {
        assertEquals("minecraft:textures/blocks/glass.png", Tok.GLASS_0.fallback);
        assertEquals("minecraft:textures/blocks/glass_black.png", Tok.GLASS_15.fallback);
        assertEquals("", Tok.GLASS_SINGLE.fallback);
        assertEquals("1", Tok.GLASS_RANGE_MIN.fallback);
        assertEquals("15", Tok.GLASS_RANGE_MAX.fallback);
    }
}
