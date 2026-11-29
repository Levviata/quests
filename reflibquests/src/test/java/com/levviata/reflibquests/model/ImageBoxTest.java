/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.model;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ImageBoxTest {

    @Test
    void anUprightPictureIsTouchedByAnOverlappingBoxOnly() {
        assertTrue(ImageBox.touches(100, 100, 40, 20, 0, 110, 95, 200, 200), "the box overlaps the right end");
        assertFalse(ImageBox.touches(100, 100, 40, 20, 0, 121, 95, 200, 200), "the box starts past the right edge");
        assertFalse(ImageBox.touches(100, 100, 40, 20, 0, 0, 0, 200, 89), "the box ends above the top edge");
        assertTrue(ImageBox.touches(100, 100, 40, 20, 0, 0, 0, 300, 300), "a box around the whole picture touches it");
    }

    @Test
    void aTurnedPictureIsTouchedWhereItIsAndNotWhereItsBoundingBoxIs() {
        // A 100 x 10 bar turned 45 degrees runs corner to corner of its bounding box.
        assertTrue(ImageBox.touches(0, 0, 100, 10, 45, -2, -2, 2, 2), "the middle of the bar");
        assertTrue(ImageBox.touches(0, 0, 100, 10, 45, 30, 30, 36, 36), "along the bar");
        assertFalse(ImageBox.touches(0, 0, 100, 10, 45, 30, -36, 36, -30), "in the bounding box's empty corner");
        assertFalse(ImageBox.touches(0, 0, 100, 10, 90, 20, -2, 40, 2), "turned a quarter, the bar is now upright");
    }

    @Test
    void aBoxInsideAPictureIsInsideOnlyWhenEveryCornerIs() {
        assertTrue(ImageBox.inside(0, 0, 100, 100, 0, -10, -10, 10, 10));
        assertFalse(ImageBox.inside(0, 0, 100, 100, 0, -10, -10, 60, 10), "one side sticks out");
        assertTrue(ImageBox.inside(0, 0, 100, 100, 45, -10, -10, 10, 10), "a turned square still holds a small central box");
        assertFalse(ImageBox.inside(0, 0, 100, 100, 45, 30, 30, 45, 45), "that corner of the bounding box is outside the turned square");
    }
}
