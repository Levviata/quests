/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.model;

import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;
import java.util.regex.Pattern;

/**
 * The order of a selector's cells: their own, or alphabetical either way, and optionally grouped by mod. Both work at
 * once, and the alphabetical direction also decides the order of the mods (A to Z when there is none).
 */
public final class CellSort {

    /** The choices of the Sort by button, in the order it cycles through them. */
    public enum Order {
        NONE, AZ, ZA;

        public Order next() {
            return values()[(ordinal() + 1) % values().length];
        }
    }

    /** Whether a cell takes part in sorting or is held at one end. */
    public enum Place { FIRST, SORTED, LAST }

    /** What a cell is sorted by. {@code name} is its in-game name and may be empty, as may {@code mod}. */
    public record Key(String name, String id, String mod, Place place) {

        /** The empty cell. */
        public static final Key FIRST = new Key("", "", "", Place.FIRST);
        /** The extra cell of a stored value that is not in the list. */
        public static final Key LAST = new Key("", "", "", Place.LAST);

        public static Key of(String name, String id, String mod) {
            return new Key(name, id, mod, Place.SORTED);
        }
    }

    private static final Pattern FORMATTING = Pattern.compile("§.");
    private static final Pattern ACCENTS = Pattern.compile("\\p{M}+");
    /** What the game shows when a name has no translation. */
    private static final Pattern UNTRANSLATED = Pattern.compile("(tile|item|entity)\\.\\S+\\.name");

    private CellSort() {}

    /** The mod part of a registry name, empty when it has none. */
    public static String modOf(String id) {
        return id.substring(0, Math.max(0, id.indexOf(':')));
    }

    /** True when the cells come from more than one mod, so that sorting by mod can change something. */
    public static boolean severalMods(List<Key> keys) {
        return keys.stream().filter(k -> k.place() == Place.SORTED && !k.mod().isEmpty()).map(Key::mod).distinct().limit(2).count() > 1;
    }

    /** The cells in the chosen order. Cells that compare equal keep their original order. */
    public static <C> List<C> sort(List<C> cells, Function<? super C, Key> keyOf, Order order, boolean byMod) {
        if (order == Order.NONE && !byMod) {
            return cells;
        }
        record Sortable<T>(T cell, Key key, String text) {}
        List<C> out = new ArrayList<>(cells.size());
        List<C> last = new ArrayList<>();
        List<Sortable<C>> middle = new ArrayList<>(cells.size());
        for (C cell : cells) {
            Key key = keyOf.apply(cell);
            switch (key.place()) {
                case FIRST -> out.add(cell);
                case LAST -> last.add(cell);
                default -> middle.add(new Sortable<>(cell, key, text(key)));
            }
        }
        Comparator<Sortable<C>> by = (a, b) -> 0;
        if (byMod) {
            Comparator<String> mods = order == Order.ZA ? Comparator.reverseOrder() : Comparator.naturalOrder();
            // Cells without a mod come after all the others in both directions.
            by = by.thenComparing((Sortable<C> s) -> s.key().mod().isEmpty())
                    .thenComparing(s -> s.key().mod().toLowerCase(Locale.ROOT), mods);
        }
        if (order != Order.NONE) {
            Comparator<String> names = order == Order.ZA ? Comparator.reverseOrder() : Comparator.naturalOrder();
            by = by.thenComparing(Sortable::text, names);
        }
        middle.sort(by);
        middle.forEach(s -> out.add(s.cell()));
        out.addAll(last);
        return out;
    }

    /** The compared text: the in-game name, or the id when there is none; case, accents and colours don't count. */
    private static String text(Key key) {
        String name = FORMATTING.matcher(key.name()).replaceAll("").strip();
        if (name.isEmpty() || UNTRANSLATED.matcher(name).matches()) {
            name = key.id();
        }
        return ACCENTS.matcher(Normalizer.normalize(name, Normalizer.Form.NFD)).replaceAll("").toLowerCase(Locale.ROOT);
    }
}
