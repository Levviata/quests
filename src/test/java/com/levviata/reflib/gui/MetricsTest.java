/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflib.gui;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;

class MetricsTest {

    @Test
    void thumbFillsTheTrackWhenEverythingFits() {
        assertEquals(100, Metrics.thumbHeight(100, 100, 100));
        assertEquals(100, Metrics.thumbHeight(100, 40, 100));
    }

    @Test
    void thumbIsProportionalButNeverBelowTheMinimum() {
        assertEquals(50, Metrics.thumbHeight(100, 200, 100));
        assertEquals(Metrics.SCROLL_MIN_THUMB, Metrics.thumbHeight(100, 100000, 100));
    }

    @Test
    void thumbNeverExceedsAShortTrack() {
        assertEquals(10, Metrics.thumbHeight(100, 100000, 10));
    }

    @Test
    void thumbOffsetSpansTheTravel() {
        int thumb = Metrics.thumbHeight(100, 200, 100);
        assertEquals(0, Metrics.thumbOffset(0, 100, 100, thumb));
        assertEquals(100 - thumb, Metrics.thumbOffset(100, 100, 100, thumb));
        assertEquals(0, Metrics.thumbOffset(5, 0, 100, thumb));
    }

    @Test
    void draggingTheThumbInvertsTheOffset() {
        int thumb = Metrics.thumbHeight(100, 200, 100);
        assertEquals(100, Metrics.offsetForThumb(100 - thumb, 100, 100, thumb));
        assertEquals(0, Metrics.offsetForThumb(-5, 100, 100, thumb));
        assertEquals(0, Metrics.offsetForThumb(10, 100, 100, 100));
    }
}
