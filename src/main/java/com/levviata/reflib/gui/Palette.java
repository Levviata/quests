/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflib.gui;

/**
 * The semantic colours of the shared controls, all as ARGB. A control asks for "the fill of a hovered button", never for a hex
 * value, so changing the look of the whole mod means changing one palette. A mod builds its palette from its own theme; the
 * {@link #DEFAULT} palette is the dark blue-grey the library ships.
 *
 * @param buttonFill        a button at rest
 * @param buttonHover       a button under the mouse
 * @param buttonPressed     a button while the mouse button is held on it
 * @param buttonDisabled    a button that cannot be used
 * @param destructiveFill   a button that deletes or discards, at rest
 * @param destructiveHover  a destructive button under the mouse
 * @param border            the one-pixel edge of buttons, fields and boxes
 * @param focus             the edge of the control that has keyboard focus
 * @param fieldFill         the inside of a text field (the one blue every field in the mod shares)
 * @param text              text on a control
 * @param textDisabled      text on a disabled control
 * @param textHint          secondary text, such as an empty list's message
 * @param accent            a selected entry's rim and other "this is chosen" marks
 * @param fieldHint         a text field's placeholder
 * @param selection         the highlight behind selected text
 * @param trackFill         a scrollbar track
 * @param thumbFill         a scrollbar thumb
 * @param thumbHover        a scrollbar thumb that is hovered or dragged
 */
public record Palette(int buttonFill, int buttonHover, int buttonPressed, int buttonDisabled, int destructiveFill,
        int destructiveHover, int border, int focus, int fieldFill, int text, int textDisabled, int textHint, int accent,
        int fieldHint, int selection, int trackFill, int thumbFill, int thumbHover) {

    /** The tint laid over a hovered list entry or grid cell, the same in every list. */
    public static final int HOVER_OVERLAY = 0x40FFFFFF;

    /** The wash laid over a disabled control's contents. */
    public static final int DISABLED_OVERLAY = 0x80000000;

    public static final Palette DEFAULT = new Palette(0xFF23262F, 0xFF3A4054, 0xFF171A21, 0xFF1A1C22, 0xFF4A2326, 0xFF7A2F34,
            0xFF1B1D1E, 0xFFB0B0FF, 0xFF5E81AC, 0xFFD8DEE9, 0xFF777788, 0xFF8890A0, 0xFFE8C220, 0xFF97ADC9, 0xAA3A6FD0,
            0xFF15171C, 0xFF3A4054, 0xFF5A6482);

    /** The same palette with another text field fill. */
    public Palette withFieldFill(int fill) {
        return new Palette(buttonFill, buttonHover, buttonPressed, buttonDisabled, destructiveFill, destructiveHover, border, focus,
                fill, text, textDisabled, textHint, accent, fieldHint, selection, trackFill, thumbFill, thumbHover);
    }

    /** The same palette with other text colours. */
    public Palette withText(int text, int textDisabled) {
        return new Palette(buttonFill, buttonHover, buttonPressed, buttonDisabled, destructiveFill, destructiveHover, border, focus,
                fieldFill, text, textDisabled, textHint, accent, fieldHint, selection, trackFill, thumbFill, thumbHover);
    }

    /** The same palette with another button fill and hover, for mods whose theme only sets those. */
    public Palette withButtons(int fill, int hover) {
        return new Palette(fill, hover, buttonPressed, buttonDisabled, destructiveFill, destructiveHover, border, focus,
                fieldFill, text, textDisabled, textHint, accent, fieldHint, selection, trackFill, thumbFill, thumbHover);
    }
}
