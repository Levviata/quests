/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.io;

import java.util.HashMap;
import java.util.Map;

/**
 * The item each biome is shown as in the biome selector. Items are written {@code namespace:name[:damage]}.
 */
public final class BiomeIcons {

    /** Shown for modded biomes, and for stored values that are not in a selector's list. */
    public static final String UNKNOWN = "minecraft:end_portal_frame";

    private static final Map<String, String> VANILLA = new HashMap<>();

    static {
        put("ocean", "fish");
        put("deep_ocean", "prismarine");
        put("frozen_ocean", "ice");
        put("river", "water_bucket");
        put("frozen_river", "snowball");
        put("beaches", "sand");
        put("stone_beach", "stone");
        put("cold_beach", "snow_layer");
        put("plains", "grass");
        put("mutated_plains", "double_plant");
        put("desert", "cactus");
        put("desert_hills", "sandstone");
        put("mutated_desert", "deadbush");
        put("extreme_hills", "emerald_ore");
        put("smaller_extreme_hills", "cobblestone");
        put("extreme_hills_with_trees", "leaves:1");
        put("mutated_extreme_hills", "gravel");
        put("mutated_extreme_hills_with_trees", "log:1");
        put("forest", "log");
        put("forest_hills", "leaves");
        put("mutated_forest", "red_flower:2");
        put("birch_forest", "sapling:2");
        put("birch_forest_hills", "log:2");
        put("mutated_birch_forest", "leaves:2");
        put("mutated_birch_forest_hills", "planks:2");
        put("roofed_forest", "sapling:5");
        put("mutated_roofed_forest", "brown_mushroom_block");
        put("taiga", "sapling:1");
        put("taiga_hills", "tallgrass:2");
        put("mutated_taiga", "double_plant:3");
        put("taiga_cold", "snow");
        put("taiga_cold_hills", "planks:1");
        put("mutated_taiga_cold", "pumpkin");
        put("redwood_taiga", "dirt:2");
        put("redwood_taiga_hills", "brown_mushroom");
        put("mutated_redwood_taiga", "log2:1");
        put("mutated_redwood_taiga_hills", "mossy_cobblestone");
        put("swampland", "waterlily");
        put("mutated_swampland", "red_flower:1");
        put("ice_flats", "snow");
        put("ice_mountains", "packed_ice");
        put("mutated_ice_flats", "packed_ice");
        put("mushroom_island", "red_mushroom_block");
        put("mushroom_island_shore", "mycelium");
        put("jungle", "sapling:3");
        put("jungle_hills", "log:3");
        put("jungle_edge", "vine");
        put("mutated_jungle", "melon_block");
        put("mutated_jungle_edge", "leaves:3");
        put("savanna", "sapling:4");
        put("savanna_rock", "log2");
        put("mutated_savanna", "dirt:1");
        put("mutated_savanna_rock", "planks:4");
        put("mesa", "hardened_clay");
        put("mesa_rock", "stained_hardened_clay:4");
        put("mesa_clear_rock", "red_sandstone");
        put("mutated_mesa", "stained_hardened_clay:1");
        put("mutated_mesa_rock", "stained_hardened_clay:12");
        put("mutated_mesa_clear_rock", "sand:1");
        put("hell", "netherrack");
        put("sky", "end_stone");
        put("void", "barrier");
    }

    private BiomeIcons() {}

    private static void put(String biome, String item) {
        VANILLA.put("minecraft:" + biome, "minecraft:" + item);
    }

    public static String of(String biomeId) {
        return VANILLA.getOrDefault(biomeId, UNKNOWN);
    }
}
