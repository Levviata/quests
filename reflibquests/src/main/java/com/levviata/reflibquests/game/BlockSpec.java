/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.game;

/**
 * A block named by an Observation or Interaction task: {@code namespace:name}, or {@code namespace:name@meta} for one
 * metadata value (0 to 15). Without {@code @meta} every metadata value matches.
 */
public final class BlockSpec {

    public record Parsed(String id, int meta) {

        public boolean hasMeta() {
            return meta >= 0;
        }
    }

    private BlockSpec() {}

    public static Parsed parse(String spec) {
        String s = spec == null ? "" : spec.strip();
        int at = s.lastIndexOf('@');
        if (at > 0) {
            try {
                int meta = Integer.parseInt(s.substring(at + 1));
                if (meta >= 0 && meta <= 15) {
                    return new Parsed(s.substring(0, at), meta);
                }
            } catch (NumberFormatException ex) {
                return new Parsed(s, -1);
            }
        }
        return new Parsed(s, -1);
    }

    public static String idOf(String spec) {
        return parse(spec).id();
    }

    public static boolean matches(String seenId, int seenMeta, String spec, boolean ignoreMetadata) {
        Parsed wanted = parse(spec);
        return wanted.id().equals(seenId) && (ignoreMetadata || !wanted.hasMeta() || wanted.meta() == seenMeta);
    }
}
