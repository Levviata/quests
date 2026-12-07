/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.theme;

import java.util.ArrayList;
import java.util.List;

/**
 * Every value a theme can change. Keys that start with {@code reflib_} are ours and are left out when a theme is exported to
 * FTB Quests; the others are FTB's own keys, written under the same names so an exported file works there.
 */
public enum Tok {

    WINDOW_TEXTURE("reflib_window_texture", Kind.TEXTURE, "Panels", "Window texture", "minecraft:textures/gui/options_background.png"),
    WINDOW_TINT("reflib_window_tint", Kind.COLOR, "Panels", "Window texture tint", "#FF3C414D"),
    HEADER_TEXTURE("reflib_header_texture", Kind.TEXTURE, "Panels", "Title bar texture", "minecraft:textures/blocks/grass_top.png"),
    HEADER_TINT("reflib_header_tint", Kind.COLOR, "Panels", "Title bar texture tint", "#FF5A8A3C"),
    CONTENT_TEXTURE("reflib_content_texture", Kind.TEXTURE, "Panels", "Content area texture", "minecraft:textures/blocks/stone.png"),
    CONTENT_TINT("reflib_content_tint", Kind.COLOR, "Panels", "Content area texture tint", "#FF3E444E"),
    SIDEBAR_TEXTURE("reflib_sidebar_texture", Kind.TEXTURE, "Panels", "Chapter panel texture", "minecraft:textures/blocks/dirt.png"),
    SIDEBAR_TINT("reflib_sidebar_tint", Kind.COLOR, "Panels", "Chapter panel texture tint", "#FF7A7A7A"),
    MAP_TEXTURE("reflib_map_texture", Kind.TEXTURE, "Panels", "Map background texture", "minecraft:textures/blocks/stone.png"),
    MAP_TINT("reflib_map_tint", Kind.COLOR, "Panels", "Map background tint", "#FF57616E"),
    SEPARATOR_TEXTURE("reflib_separator_texture", Kind.TEXTURE, "Panels", "Category separator texture", "minecraft:textures/blocks/cobblestone.png"),
    SEPARATOR_TINT("reflib_separator_tint", Kind.COLOR, "Panels", "Category separator texture tint", "#FFA0A4AE"),
    BORDER_TEXTURE("reflib_border_texture", Kind.TEXTURE, "Panels", "Window border texture (nine-slice, 3 pixel edge)", "minecraft:textures/gui/widgets.png"),
    BORDER_TINT("reflib_border_tint", Kind.COLOR, "Panels", "Window border texture tint", "#8CFFFFFF"),
    MAP_FILL("reflib_map_fill", Kind.COLOR, "Panels", "Map background fill (used without a texture)", "#FF1F2228"),

    WINDOW_FILL("reflib_window_fill", Kind.COLOR, "Flat panels", "Window fill (used without a texture)", "#F51F2228"),
    WINDOW_BORDER("reflib_window_border", Kind.COLOR, "Flat panels", "Window border", "#FF0E0F12"),
    HEADER_FILL("reflib_header_fill", Kind.COLOR, "Flat panels", "Title bar fill (used without a texture)", "#FF2B2F3A"),
    PANEL_FILL("reflib_panel_fill", Kind.COLOR, "Flat panels", "Content area fill (used without a texture)", "#FF22252C"),
    SEPARATOR_FILL("reflib_separator_fill", Kind.COLOR, "Flat panels", "Category separator fill (used without a texture)", "#FF3B4151"),
    SEPARATOR_BORDER("reflib_separator_border", Kind.COLOR, "Flat panels", "Category separator border (used without a texture)", "#FF576074"),
    SCREEN_DIM("reflib_screen_dim", Kind.COLOR, "Flat panels", "Dim behind the quest window", "#A0202426"),

    BOX_BORDER("reflib_box_border", Kind.COLOR, "Controls", "Box border", "#FF1B1D1E"),
    BORDER_THICKNESS("reflib_border_thickness", Kind.NUMBER, "Controls", "Box border thickness (pixels)", "1"),
    FIELD_FILL("reflib_field_fill", Kind.COLOR, "Controls", "Text field fill", "#FF181A20"),
    INPUT_FILL("reflib_input_fill", Kind.COLOR, "Controls", "Search and name field fill", "#FF5E81AC"),
    BUTTON_FILL("reflib_button_fill", Kind.COLOR, "Controls", "Button fill", "#FF23262F"),
    BUTTON_HOVER("reflib_button_hover", Kind.COLOR, "Controls", "Button fill when hovered", "#FF3A4054"),
    BUTTON_STYLE("reflib_button_style", Kind.CHOICE, "Controls", "Button style", "vanilla"),
    POPUP_FILL("reflib_popup_fill", Kind.COLOR, "Controls", "Menu and popup fill", "#FF2F343B"),
    TEXT("reflib_text", Kind.COLOR, "Controls", "Text on flat panels", "#FFD8DEE9"),

    BASE_COLOR("reflib_base_color", Kind.COLOR, "One color", "Base color (recolors every panel color not listed above)", ""),

    DEP_THICKNESS("dependency_line_thickness", Kind.NUMBER, "FTB: dependency lines", "Line thickness", "", true),
    DEP_REQUIRES_COLOR("dependency_line_requires_color", Kind.COLOR, "FTB: dependency lines", "Requires color", "", true),
    DEP_REQUIRED_FOR_COLOR("dependency_line_required_for_color", Kind.COLOR, "FTB: dependency lines", "Required for color", "", true),
    DEP_COMPLETED_COLOR("dependency_line_completed_color", Kind.COLOR, "FTB: dependency lines", "Completed color", "", true),
    DEP_UNCOMPLETED_COLOR("dependency_line_uncompleted_color", Kind.COLOR, "FTB: dependency lines", "Uncompleted color", "", true),
    DEP_UNAVAILABLE_COLOR("dependency_line_unavailable_color", Kind.COLOR, "FTB: dependency lines", "Unavailable color", "", true),
    DEP_REQUIRES_SPEED("dependency_line_requires_speed", Kind.NUMBER, "FTB: dependency lines", "Requires animation speed", "", true),
    DEP_REQUIRED_FOR_SPEED("dependency_line_required_for_speed", Kind.NUMBER, "FTB: dependency lines", "Required for animation speed", "", true),
    DEP_COMPLETED_SPEED("dependency_line_completed_speed", Kind.NUMBER, "FTB: dependency lines", "Completed animation speed", "", true),
    DEP_UNCOMPLETED_SPEED("dependency_line_uncompleted_speed", Kind.NUMBER, "FTB: dependency lines", "Uncompleted animation speed", "", true),
    DEP_UNAVAILABLE_SPEED("dependency_line_unavailable_speed", Kind.NUMBER, "FTB: dependency lines", "Unavailable animation speed", "", true),

    QUEST_NOT_STARTED("quest_not_started_color", Kind.COLOR, "FTB: quests", "Not started outline", "", true),
    QUEST_STARTED("quest_started_color", Kind.COLOR, "FTB: quests", "Started outline", "", true),
    QUEST_COMPLETED("quest_completed_color", Kind.COLOR, "FTB: quests", "Completed outline", "", true),
    QUEST_LOCKED("quest_locked_color", Kind.COLOR, "FTB: quests", "Locked outline", "", true),
    FULL_SCREEN_QUEST("full_screen_quest", Kind.NUMBER, "FTB: quests", "Quest windows fill the screen (0 or 1)", "", true);

    public enum Kind { COLOR, TEXTURE, NUMBER, CHOICE }

    /** The prefix of keys that exist only here. */
    public static final String PREFIX = "reflib_";

    public final String key;
    public final Kind kind;
    public final String group;
    public final String label;
    /** The value the Minecraft theme gives it; empty means "not set", which is the case for FTB's keys and the base color. */
    public final String fallback;
    /** Whether FTB Quests knows this key. */
    public final boolean ftb;

    Tok(String key, Kind kind, String group, String label, String fallback) {
        this(key, kind, group, label, fallback, false);
    }

    Tok(String key, Kind kind, String group, String label, String fallback, boolean ftb) {
        this.key = key;
        this.kind = kind;
        this.group = group;
        this.label = label;
        this.fallback = fallback;
        this.ftb = ftb;
    }

    public static boolean isOurs(String key) {
        return key.startsWith(PREFIX);
    }

    public static Tok of(String key) {
        for (Tok t : values()) {
            if (t.key.equals(key)) {
                return t;
            }
        }
        return null;
    }

    public static List<Tok> inGroup(String group) {
        List<Tok> out = new ArrayList<>();
        for (Tok t : values()) {
            if (t.group.equals(group)) {
                out.add(t);
            }
        }
        return out;
    }

    public static List<String> groups() {
        List<String> out = new ArrayList<>();
        for (Tok t : values()) {
            if (!out.contains(t.group)) {
                out.add(t.group);
            }
        }
        return out;
    }
}
