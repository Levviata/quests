/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

/**
 * Reflib's shared GUI toolkit and the design system every screen builds on.
 *
 * <ul>
 * <li>{@link com.levviata.reflib.gui.Metrics} holds the sizes and behaviour standards: padding, gaps, control heights, scrollbar
 * width, wheel step, drag threshold and the scrollbar thumb arithmetic.</li>
 * <li>{@link com.levviata.reflib.gui.Palette} holds the semantic colours. A mod fills one from its theme; no screen writes a
 * hex colour for a button, field, scrollbar or hover.</li>
 * <li>{@link com.levviata.reflib.gui.Draw} draws the shared controls in every state (normal, hover, pressed, disabled,
 * focused, selected, destructive), clips, and shows empty lists.</li>
 * <li>{@link com.levviata.reflib.gui.Widgets} are retained widgets built from the same three.</li>
 * </ul>
 *
 * <p>Interaction standard: Escape and a click outside a modal close it, a modal's destructive answer is never bound to Enter,
 * wheel notches scroll {@link com.levviata.reflib.gui.Metrics#WHEEL_STEP} pixels, a drag past
 * {@link com.levviata.reflib.gui.Metrics#DRAG_THRESHOLD} pixels scrolls instead of clicking, and a list with nothing to show says so.
 */
package com.levviata.reflib.gui;
