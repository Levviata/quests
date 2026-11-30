/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.model;

import java.util.Comparator;
import java.util.List;
import java.util.Locale;

/** The choices behind "See all Dependencies": which chapter is shown and how far the map has to zoom out. */
public final class DependencyFocus {

    private DependencyFocus() {}

    /** A chapter holding some of the dependencies, with how many of its quests are completed. */
    public record Candidate(String chapterId, String title, int completed, int total) {
        double progress() {
            return total <= 0 ? 0 : (double) completed / total;
        }
    }

    /**
     * The chapter on the map when it holds a dependency; otherwise the chapter with the largest share of its quests
     * completed, equal shares going to the first title in alphabetical order. Null when there are no candidates.
     */
    public static String chapter(List<Candidate> candidates, String currentChapter) {
        if (candidates.stream().anyMatch(c -> c.chapterId().equals(currentChapter))) {
            return currentChapter;
        }
        Comparator<Candidate> best = Comparator.comparingDouble(Candidate::progress).reversed()
                .thenComparing(c -> c.title().toLowerCase(Locale.ROOT)).thenComparing(Candidate::chapterId);
        return candidates.stream().min(best).map(Candidate::chapterId).orElse(null);
    }

    /**
     * The zoom that keeps every node on screen around the centre: the current zoom when they already fit, a smaller one
     * otherwise. Each node is {distance x, distance y, half its size} from the centre in unzoomed pixels; halfWidth and
     * halfHeight are the room on screen on each side of the centre. The result is not clamped to the map's zoom range.
     */
    public static double fitZoom(double current, List<double[]> nodes, double halfWidth, double halfHeight) {
        double zoom = current;
        for (double[] n : nodes) {
            double x = Math.abs(n[0]) + n[2];
            double y = Math.abs(n[1]) + n[2];
            if (x > 0) {
                zoom = Math.min(zoom, Math.max(0, halfWidth) / x);
            }
            if (y > 0) {
                zoom = Math.min(zoom, Math.max(0, halfHeight) / y);
            }
        }
        return zoom;
    }
}
