/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.io;

import java.util.List;
import java.util.Optional;

/**
 * The structures a Find Structure task can check in 1.12.2, each listed once under its most descriptive name.
 */
public final class Structures {

    /**
     * {@code aliases} are other names for the same structure, {@code icon} an item as {@code namespace:name[:damage]},
     * {@code templePiece} the saved piece id for the four structures the game generates together as "Temple" (empty
     * for the others).
     */
    public record Structure(String id, List<String> aliases, String icon, String templePiece) {

        /** True when the lower-case search text is part of the name or of an alias. */
        public boolean matches(String needle) {
            return id.contains(needle) || aliases.stream().anyMatch(a -> a.contains(needle));
        }
    }

    public static final List<Structure> ALL = List.of(
            of("village", "minecraft:emerald", ""),
            of("mineshaft", "minecraft:rail", ""),
            of("stronghold", "minecraft:ender_eye", ""),
            of("nether_fortress", "minecraft:nether_brick", "", "fortress"),
            of("woodland_mansion", "minecraft:totem_of_undying", "", "mansion"),
            of("ocean_monument", "minecraft:sea_lantern", "", "monument"),
            of("desert_pyramid", "minecraft:sandstone:1", "TeDP", "desert_temple"),
            of("jungle_temple", "minecraft:mossy_cobblestone", "TeJP", "jungle_pyramid"),
            of("igloo", "minecraft:snow", "Iglu"),
            of("swamp_hut", "minecraft:cauldron", "TeSH"),
            of("end_city", "minecraft:purpur_block", ""));

    private Structures() {}

    private static Structure of(String name, String icon, String templePiece, String... aliases) {
        return new Structure("minecraft:" + name, java.util.Arrays.stream(aliases).map(a -> "minecraft:" + a).toList(), icon, templePiece);
    }

    /** The structure a stored value names, by its listed name or an alias, with or without {@code minecraft:}. */
    public static Optional<Structure> find(String value) {
        String id = value.contains(":") ? value : "minecraft:" + value;
        return ALL.stream().filter(s -> s.id().equals(id) || s.aliases().contains(id)).findFirst();
    }
}
