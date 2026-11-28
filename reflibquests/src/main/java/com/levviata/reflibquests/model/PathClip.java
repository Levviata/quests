/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.model;

import java.util.ArrayList;
import java.util.List;

/** Cuts out of a line the parts that lie on given shapes, so that it appears to pass underneath them. */
public final class PathClip {

    /** Precision of the cut, in the units of the path. */
    private static final double STEP = 0.5;

    /** Whether a point is on a shape. */
    public interface Inside {
        boolean test(double x, double y);
    }

    /** A shape within a box; {@code inside} is only asked about points in the box. */
    public record Cover(double left, double top, double right, double bottom, Inside inside) {}

    /** A visible part of the path; {@code from} is how far along the whole path it starts. */
    public record Piece(double[] xs, double[] ys, double from) {}

    private PathClip() {}

    public static List<Piece> outside(double[] xs, double[] ys, List<Cover> covers) {
        List<Piece> out = new ArrayList<>();
        List<double[]> open = new ArrayList<>();
        double openFrom = 0;
        double along = 0;
        for (int i = 0; i + 1 < xs.length; i++) {
            double x = xs[i];
            double y = ys[i];
            double dx = xs[i + 1] - x;
            double dy = ys[i + 1] - y;
            double length = Math.hypot(dx, dy);
            List<double[]> hidden = new ArrayList<>();
            for (Cover cover : covers) {
                hide(hidden, cover, x, y, dx, dy, length);
            }
            hidden.sort((a, b) -> Double.compare(a[0], b[0]));
            double t = 0;
            for (int h = 0; h <= hidden.size(); h++) {
                double from = h < hidden.size() ? hidden.get(h)[0] : 1;
                if (from > t + 1e-9) {
                    if (t > 1e-9 || open.isEmpty()) {
                        openFrom = close(out, open, openFrom, along + t * length);
                        open.add(new double[] {x + dx * t, y + dy * t});
                    }
                    open.add(new double[] {x + dx * from, y + dy * from});
                    if (from < 1 - 1e-9) {
                        openFrom = close(out, open, openFrom, along + from * length);
                    }
                }
                if (h < hidden.size()) {
                    // Something hidden starting here ends whatever came from the segment before.
                    if (from <= 1e-9) {
                        openFrom = close(out, open, openFrom, along);
                    }
                    t = Math.max(t, hidden.get(h)[1]);
                }
            }
            along += length;
        }
        close(out, open, openFrom, along);
        return out;
    }

    /** Stores the piece being built, if any, and returns where the next one starts. */
    private static double close(List<Piece> out, List<double[]> open, double from, double next) {
        if (open.size() > 1) {
            out.add(new Piece(open.stream().mapToDouble(p -> p[0]).toArray(), open.stream().mapToDouble(p -> p[1]).toArray(), from));
        }
        open.clear();
        return next;
    }

    /** Adds the stretches, as fractions of the segment, where it lies on the shape. */
    private static void hide(List<double[]> hidden, Cover c, double x, double y, double dx, double dy, double length) {
        double[] range = {0, 1};
        if (!within(range, x, dx, c.left(), c.right()) || !within(range, y, dy, c.top(), c.bottom())) {
            return;
        }
        int steps = Math.max(1, (int) Math.min(4000, Math.ceil((range[1] - range[0]) * length / STEP)));
        double step = (range[1] - range[0]) / steps;
        double[] run = null;
        for (int i = 0; i < steps; i++) {
            double mid = range[0] + (i + 0.5) * step;
            if (c.inside().test(x + dx * mid, y + dy * mid)) {
                if (run == null) {
                    run = new double[] {range[0] + i * step, 0};
                    hidden.add(run);
                }
                run[1] = range[0] + (i + 1) * step;
            } else {
                run = null;
            }
        }
    }

    /** Narrows the range to the fractions where one coordinate is between the two limits. */
    private static boolean within(double[] range, double start, double change, double low, double high) {
        if (Math.abs(change) < 1e-12) {
            return start >= low && start <= high;
        }
        double a = (low - start) / change;
        double b = (high - start) / change;
        range[0] = Math.max(range[0], Math.min(a, b));
        range[1] = Math.min(range[1], Math.max(a, b));
        return range[0] < range[1];
    }
}
