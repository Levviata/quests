/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.Test;

class PathClipTest {

    private static PathClip.Cover box(double left, double top, double right, double bottom) {
        return new PathClip.Cover(left, top, right, bottom, (x, y) -> true);
    }

    private static void ends(PathClip.Piece p, double first, double last) {
        assertEquals(first, p.xs()[0], 0.51);
        assertEquals(last, p.xs()[p.xs().length - 1], 0.51);
    }

    @Test
    void aLineStartsAndEndsAtTheEdgesOfItsTwoNodes() {
        List<PathClip.Piece> out = PathClip.outside(new double[] {0, 100}, new double[] {0, 0},
                List.of(box(-10, -10, 10, 10), box(90, -10, 110, 10)));
        assertEquals(1, out.size());
        ends(out.get(0), 10, 90);
        assertEquals(10, out.get(0).from(), 0.51);
    }

    @Test
    void anUncoveredPathStaysWhole() {
        List<PathClip.Piece> out = PathClip.outside(new double[] {0, 10, 20}, new double[] {0, 5, 0}, List.of(box(50, 50, 60, 60)));
        assertEquals(1, out.size());
        assertEquals(3, out.get(0).xs().length);
        assertEquals(0, out.get(0).from());
    }

    @Test
    void aShapeInTheMiddleSplitsThePathAndKeepsItsDistance() {
        List<PathClip.Piece> out = PathClip.outside(new double[] {0, 50, 100}, new double[] {0, 0, 0}, List.of(box(40, -5, 60, 5)));
        assertEquals(2, out.size());
        ends(out.get(0), 0, 40);
        ends(out.get(1), 60, 100);
        assertEquals(60, out.get(1).from(), 0.51);
    }

    @Test
    void onlyTheShapeItselfCoversNotItsBox() {
        PathClip.Cover circle = new PathClip.Cover(-10, -10, 10, 10, (x, y) -> Math.hypot(x, y) <= 10);
        // A diagonal leaves the circle before it leaves the box.
        List<PathClip.Piece> out = PathClip.outside(new double[] {0, 100}, new double[] {0, 100}, List.of(circle));
        assertEquals(1, out.size());
        assertEquals(10 / Math.sqrt(2), out.get(0).xs()[0], 0.51);
    }

    @Test
    void aFullyCoveredPathDrawsNothing() {
        assertTrue(PathClip.outside(new double[] {1, 5, 9}, new double[] {1, 1, 1}, List.of(box(0, 0, 10, 10))).isEmpty());
    }

    @Test
    void aCoveredStretchAcrossSegmentsLeavesNoJoin() {
        List<PathClip.Piece> out = PathClip.outside(new double[] {0, 10, 20, 30}, new double[] {0, 0, 0, 0}, List.of(box(5, -1, 25, 1)));
        assertEquals(2, out.size());
        ends(out.get(0), 0, 5);
        ends(out.get(1), 25, 30);
    }
}
