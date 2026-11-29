/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.model;

/**
 * Where a selection box and a picture meet. A picture is a rectangle of the given size around its centre, turned by
 * its rotation in degrees (the same turn the screen draws and clicks use); the box is upright. All numbers share one
 * unit, in practice screen pixels.
 */
public final class ImageBox {

    private ImageBox() {}

    /** Whether the box touches the picture's rectangle at all, transparent pixels included. */
    public static boolean touches(double cx, double cy, double width, double height, double rotation,
            double x0, double y0, double x1, double y1) {
        double a = Math.toRadians(rotation);
        double c = Math.cos(a);
        double s = Math.sin(a);
        double hw = width / 2;
        double hh = height / 2;
        double reachX = Math.abs(c) * hw + Math.abs(s) * hh;
        double reachY = Math.abs(s) * hw + Math.abs(c) * hh;
        if (cx + reachX < x0 || cx - reachX > x1 || cy + reachY < y0 || cy - reachY > y1) {
            return false;
        }
        double dx = (x0 + x1) / 2 - cx;
        double dy = (y0 + y1) / 2 - cy;
        double bhx = (x1 - x0) / 2;
        double bhy = (y1 - y0) / 2;
        double alongWidth = Math.abs(dx * c + dy * s);
        if (alongWidth > hw + bhx * Math.abs(c) + bhy * Math.abs(s)) {
            return false;
        }
        double alongHeight = Math.abs(-dx * s + dy * c);
        return alongHeight <= hh + bhx * Math.abs(s) + bhy * Math.abs(c);
    }

    /** Whether the whole box lies inside the picture's rectangle. */
    public static boolean inside(double cx, double cy, double width, double height, double rotation,
            double x0, double y0, double x1, double y1) {
        return contains(cx, cy, width, height, rotation, x0, y0) && contains(cx, cy, width, height, rotation, x1, y0)
                && contains(cx, cy, width, height, rotation, x0, y1) && contains(cx, cy, width, height, rotation, x1, y1);
    }

    private static boolean contains(double cx, double cy, double width, double height, double rotation, double px, double py) {
        double a = Math.toRadians(rotation);
        double dx = px - cx;
        double dy = py - cy;
        double lx = dx * Math.cos(a) + dy * Math.sin(a);
        double ly = -dx * Math.sin(a) + dy * Math.cos(a);
        return Math.abs(lx) <= width / 2 && Math.abs(ly) <= height / 2;
    }
}
