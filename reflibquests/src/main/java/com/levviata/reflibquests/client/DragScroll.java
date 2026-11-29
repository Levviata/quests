/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.client;

/**
 * Press-and-drag scrolling for a list or panel: hold the left button, move the mouse up and down, and the content
 * follows the cursor. A press only turns into a drag after the mouse has moved a few pixels, so a plain click stays a
 * click. The owner decides what a click does and calls {@link #release()} to learn whether the press was a drag.
 */
final class DragScroll {

    /** Pixels the mouse has to travel before a press counts as a drag. */
    static final int THRESHOLD = 4;

    private boolean pressed;
    private boolean dragging;
    private int startY;
    private int lastY;
    private int remainder;

    void press(int y) {
        pressed = true;
        dragging = false;
        startY = y;
        lastY = y;
        remainder = 0;
    }

    boolean pressed() {
        return pressed;
    }

    boolean dragging() {
        return dragging;
    }

    /**
     * How far the scroll offset should move for the mouse now being at {@code y}, in whole {@code unit}s (1 for pixels,
     * the row height for lists that scroll by row). Positive means further down the content. Zero until the press has
     * become a drag. The part of a move smaller than one unit is carried over to the next call.
     */
    int drag(int y, int unit) {
        if (!pressed) {
            return 0;
        }
        if (!dragging) {
            if (Math.abs(y - startY) < THRESHOLD) {
                return 0;
            }
            dragging = true;
            lastY = startY;
            remainder = 0;
        }
        remainder += lastY - y;
        lastY = y;
        int step = Math.max(1, unit);
        int whole = remainder / step;
        remainder -= whole * step;
        return whole;
    }

    /** Ends the press. True when it had become a drag, so the click it started must not go ahead. */
    boolean release() {
        boolean wasDrag = pressed && dragging;
        pressed = false;
        dragging = false;
        remainder = 0;
        return wasDrag;
    }
}
