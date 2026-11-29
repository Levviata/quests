/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.model;

import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The statistics a stat task can count in 1.12.2, and the other names that reach the same one. Pure strings, so the
 * editor and the tests can use it without Minecraft; {@code TaskTracker.statOf} turns an id from here into the game's
 * statistic.
 */
public final class Stats {

    /** Canonical ids, in the order the stat picker shows them. Every one has a matching case in {@code TaskTracker.statOf}. */
    public static final List<String> IDS = List.of(
            "mob_kills", "player_kills", "deaths", "jump", "damage_dealt", "damage_taken",
            "play_one_minute", "time_since_death", "sneak_time", "leave_game", "drop",
            "walk_one_cm", "sprint_one_cm", "crouch_one_cm", "swim_one_cm", "dive_one_cm", "fall_one_cm",
            "climb_one_cm", "fly_one_cm", "aviate_one_cm", "boat_one_cm", "horse_one_cm", "minecart_one_cm", "pig_one_cm",
            "animals_bred", "fish_caught", "junk_fished", "treasure_fished", "talked_to_villager", "traded_with_villager",
            "cake_slices_eaten", "cauldron_filled", "cauldron_used", "armor_cleaned", "banner_cleaned",
            "item_enchanted", "record_played", "noteblock_played", "noteblock_tuned", "flower_potted", "sleep_in_bed",
            "chest_opened", "enderchest_opened", "shulker_box_opened", "trapped_chest_triggered",
            "furnace_interaction", "crafting_table_interaction", "brewingstand_interaction", "beacon_interaction",
            "dropper_inspected", "hopper_inspected", "dispenser_inspected");

    /** Names from newer versions (and FTB Quests files) for statistics that 1.12.2 also keeps, under another name. */
    private static final Map<String, String> ALIASES = Map.ofEntries(
            Map.entry("play_time", "play_one_minute"),
            Map.entry("eat_cake_slice", "cake_slices_eaten"),
            Map.entry("fill_cauldron", "cauldron_filled"),
            Map.entry("use_cauldron", "cauldron_used"),
            Map.entry("clean_armor", "armor_cleaned"),
            Map.entry("clean_banner", "banner_cleaned"),
            Map.entry("enchant_item", "item_enchanted"),
            Map.entry("play_record", "record_played"),
            Map.entry("play_noteblock", "noteblock_played"),
            Map.entry("tune_noteblock", "noteblock_tuned"),
            Map.entry("pot_flower", "flower_potted"),
            Map.entry("open_chest", "chest_opened"),
            Map.entry("open_enderchest", "enderchest_opened"),
            Map.entry("open_shulker_box", "shulker_box_opened"),
            Map.entry("trigger_trapped_chest", "trapped_chest_triggered"),
            Map.entry("interact_with_furnace", "furnace_interaction"),
            Map.entry("interact_with_crafting_table", "crafting_table_interaction"),
            Map.entry("interact_with_brewingstand", "brewingstand_interaction"),
            Map.entry("interact_with_beacon", "beacon_interaction"),
            Map.entry("inspect_dropper", "dropper_inspected"),
            Map.entry("inspect_hopper", "hopper_inspected"),
            Map.entry("inspect_dispenser", "dispenser_inspected"));

    /** Fished items that only come from the junk table of 1.12.2 (a fishing rod counts as junk when it is not enchanted). */
    private static final Set<String> JUNK = Set.of("minecraft:bowl", "minecraft:leather", "minecraft:leather_boots",
            "minecraft:rotten_flesh", "minecraft:stick", "minecraft:string", "minecraft:potion", "minecraft:bone",
            "minecraft:dye", "minecraft:tripwire_hook", "minecraft:waterlily");

    /** Fished items that only come from the treasure table (a fishing rod counts as treasure when it is enchanted). */
    private static final Set<String> TREASURE = Set.of("minecraft:bow", "minecraft:enchanted_book", "minecraft:name_tag",
            "minecraft:saddle");

    private Stats() {
    }

    /**
     * The custom statistic a fished item adds to: {@code junk_fished}, {@code treasure_fished}, or {@code null} for fish
     * and for anything the vanilla fishing tables do not hold.
     */
    public static String fishingStat(String itemId, boolean enchanted) {
        if (itemId.equals("minecraft:fishing_rod")) {
            return enchanted ? "treasure_fished" : "junk_fished";
        }
        return JUNK.contains(itemId) ? "junk_fished" : TREASURE.contains(itemId) ? "treasure_fished" : null;
    }

    /** The canonical id for a stat id with or without a namespace, or {@code null} when 1.12.2 keeps no such statistic. */
    public static String canonical(String id) {
        String path = id.contains(":") ? id.substring(id.indexOf(':') + 1) : id;
        String named = ALIASES.getOrDefault(path, path);
        return IDS.contains(named) ? named : null;
    }
}
