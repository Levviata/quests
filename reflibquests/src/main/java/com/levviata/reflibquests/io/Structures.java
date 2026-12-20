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

    /** Namespace of the structures that HBM's Nuclear Tech Mod: Community Edition registers. */
    public static final String NTM_NAMESPACE = "hbm:";
    /** The item shown for those structures, since the mod gives them no icon. */
    private static final String NTM_ICON = "minecraft:structure_block";

    private Structures() {}

    /** Every structure a task can pick: the vanilla ones, then those NTM CE has registered, if it is installed. */
    public static List<Structure> all() {
        return all(Accuracy.GROUPED);
    }

    public enum Accuracy {
        REGISTERED, GROUPED, EVERYTHING;

        public Accuracy next() {
            return values()[(ordinal() + 1) % values().length];
        }

        public static Accuracy of(int index) {
            return values()[Math.max(0, Math.min(values().length - 1, index))];
        }
    }

    public static List<Structure> all(Accuracy accuracy) {
        List<Structure> out = new java.util.ArrayList<>(ALL);
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (Structure s : ALL) {
            seen.add(s.id());
        }
        for (String name : ntmNames()) {
            Structure s = ntm(name);
            if (seen.add(s.id())) {
                out.add(s);
            }
        }
        for (String id : RegisteredStructures.byId().keySet()) {
            if (seen.add(id)) {
                out.add(registered(id));
            }
        }
        if (accuracy != Accuracy.REGISTERED) {
            for (String id : accuracy == Accuracy.EVERYTHING ? RecordedStructures.everyId() : RecordedStructures.ids()) {
                if (seen.add(id)) {
                    out.add(registered(id));
                }
            }
        }
        return out;
    }

    private static Structure ntm(String name) {
        return new Structure(NTM_NAMESPACE + name, List.of(), NTM_ICON, "");
    }

    private static Structure registered(String id) {
        return new Structure(id, List.of(), NTM_ICON, "");
    }

    /** The names NTM CE has registered (NBTStructure.listStructures), or none when it is not installed. */
    @SuppressWarnings("unchecked")
    public static List<String> ntmNames() {
        try {
            return (List<String>) Class.forName("com.hbm.world.gen.nbt.NBTStructure").getMethod("listStructures").invoke(null);
        } catch (ReflectiveOperationException | LinkageError | ClassCastException ex) {
            return List.of();
        }
    }

    private static Structure of(String name, String icon, String templePiece, String... aliases) {
        return new Structure("minecraft:" + name, java.util.Arrays.stream(aliases).map(a -> "minecraft:" + a).toList(), icon, templePiece);
    }

    /** The structure a stored value names, by its listed name or an alias, with or without {@code minecraft:}. */
    public static Optional<Structure> find(String value) {
        if (value.startsWith(NTM_NAMESPACE) && value.length() > NTM_NAMESPACE.length()) {
            return Optional.of(ntm(value.substring(NTM_NAMESPACE.length())));
        }
        String id = value.contains(":") ? value : "minecraft:" + value;
        Optional<Structure> vanilla = ALL.stream().filter(s -> s.id().equals(id) || s.aliases().contains(id)).findFirst();
        if (vanilla.isPresent()) {
            return vanilla;
        }
        String registered = value.toLowerCase(java.util.Locale.ROOT);
        return RecordedStructures.known(registered) || RegisteredStructures.byId().containsKey(registered)
                ? Optional.of(registered(registered)) : Optional.empty();
    }
}
