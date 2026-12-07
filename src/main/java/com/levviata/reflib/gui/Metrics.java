/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflib.gui;

/**
 * The size and behaviour standards every Reflib screen follows, so a control has the same size and a wheel notch the same
 * length wherever it appears. Colours are not here: they come from a {@link Palette}, which a mod can fill from its own theme.
 *
 * <p>Layout grid: windows are padded {@link #PAD} on every side, controls inside are {@link #GAP} apart, a row of buttons is
 * {@link #BUTTON_H} tall and a text field {@link #FIELD_H} tall. Lists scroll {@link #WHEEL_STEP} pixels per wheel notch and
 * draw their scrollbar {@link #SCROLL_W} wide.
 */
public final class Metrics {

    private Metrics() {}

    /** Space between a window's edge and its content. */
    public static final int PAD = 6;

    /** Space between two neighbouring controls. */
    public static final int GAP = 5;

    /** Height of a button. */
    public static final int BUTTON_H = 20;

    /** Height of a single-line text field. */
    public static final int FIELD_H = 16;

    /** Height of a row in a list of text entries. */
    public static final int ROW_H = 18;

    /** Height of a window title bar. */
    public static final int TITLE_H = 18;

    /** Width of a scrollbar track. */
    public static final int SCROLL_W = 10;

    /** Shortest a scrollbar thumb is drawn, so it stays easy to grab in a long list. */
    public static final int SCROLL_MIN_THUMB = 15;

    /** How far one wheel notch scrolls a list, in pixels. */
    public static final int WHEEL_STEP = 18;

    /** Margin kept between a window and the screen edge when the window has to shrink to fit. */
    public static final int SCREEN_MARGIN = 6;

    /** Pixels the mouse may move after a press before it counts as a drag rather than a click. */
    public static final int DRAG_THRESHOLD = 4;

    /**
     * Scrollbar thumb height for a view showing {@code view} of {@code content} pixels in a track {@code track} tall. A view
     * that shows everything gets the whole track.
     */
    public static int thumbHeight(int view, int content, int track) {
        if (content <= view || content <= 0) {
            return track;
        }
        int h = (int) ((long) track * view / content);
        return Math.max(Math.min(SCROLL_MIN_THUMB, track), Math.min(track, h));
    }

    /** Distance from the top of the track to the top of the thumb for a list scrolled {@code offset} of {@code max} pixels. */
    public static int thumbOffset(int offset, int max, int track, int thumb) {
        if (max <= 0) {
            return 0;
        }
        return (int) ((long) (track - thumb) * Math.max(0, Math.min(max, offset)) / max);
    }

    /** The scroll offset a thumb dragged to {@code thumbTop} (measured from the top of the track) stands for. */
    public static int offsetForThumb(int thumbTop, int max, int track, int thumb) {
        int travel = track - thumb;
        if (travel <= 0 || max <= 0) {
            return 0;
        }
        return Math.max(0, Math.min(max, (int) ((long) thumbTop * max / travel)));
    }
}
