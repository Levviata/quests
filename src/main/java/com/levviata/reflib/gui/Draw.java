/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflib.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.ScaledResolution;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import org.lwjgl.opengl.GL11;

/**
 * The one implementation of the drawing every screen shares: clipping, buttons in all their states, scrollbars, field boxes,
 * hover and selection marks and empty-list messages. Screens call these instead of drawing rectangles themselves, so a button
 * or scrollbar looks and reacts the same wherever it is.
 *
 * <p>State standard for every control: <b>normal</b> uses the fill, <b>hover</b> the hover fill, <b>pressed</b> the darker
 * pressed fill, <b>disabled</b> the muted fill with muted text and no hover, <b>focused</b> a {@link Palette#focus} edge,
 * <b>selected</b> the {@link Palette#accent} rim. A destructive control (delete, discard) uses the red fills.
 */
@SideOnly(Side.CLIENT)
public final class Draw {

    private Draw() {}

    /** Restricts drawing to {@code r}, in GUI pixels. Pair every call with {@link #unscissor()}. */
    public static void scissor(Rect r) {
        Minecraft mc = Minecraft.getMinecraft();
        int f = new ScaledResolution(mc).getScaleFactor();
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor(r.x() * f, mc.displayHeight - (r.y() + r.height()) * f, Math.max(0, r.width() * f), Math.max(0, r.height() * f));
    }

    public static void unscissor() {
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
    }

    public static void fill(Rect r, int argb) {
        Gui.drawRect(r.x(), r.y(), r.x() + r.width(), r.y() + r.height(), argb);
    }

    /** A one-pixel frame inside {@code r}. */
    public static void outline(Rect r, int argb) {
        Gui.drawRect(r.x(), r.y(), r.x() + r.width(), r.y() + 1, argb);
        Gui.drawRect(r.x(), r.y() + r.height() - 1, r.x() + r.width(), r.y() + r.height(), argb);
        Gui.drawRect(r.x(), r.y(), r.x() + 1, r.y() + r.height(), argb);
        Gui.drawRect(r.x() + r.width() - 1, r.y(), r.x() + r.width(), r.y() + r.height(), argb);
    }

    /** What a button looks like right now. */
    public enum Look { NORMAL, DESTRUCTIVE }

    /** A flat button: fill by state, one-pixel border. The label is drawn by {@link #buttonLabel}. */
    public static void button(Rect r, Palette p, Look look, boolean hover, boolean pressed, boolean enabled) {
        int fill;
        if (!enabled) {
            fill = p.buttonDisabled();
        } else if (pressed) {
            fill = p.buttonPressed();
        } else if (look == Look.DESTRUCTIVE) {
            fill = hover ? p.destructiveHover() : p.destructiveFill();
        } else {
            fill = hover ? p.buttonHover() : p.buttonFill();
        }
        fill(r, p.border());
        Gui.drawRect(r.x() + 1, r.y() + 1, r.x() + r.width() - 1, r.y() + r.height() - 1, fill);
    }

    /** The label of a button, centred, muted when the button is disabled. */
    public static void buttonLabel(Rect r, String label, Palette p, boolean enabled) {
        FontRenderer fr = Minecraft.getMinecraft().fontRenderer;
        fr.drawStringWithShadow(label, r.x() + (r.width() - fr.getStringWidth(label)) / 2f,
                r.y() + (r.height() - 8) / 2f, enabled ? p.text() : p.textDisabled());
    }

    /** The box of a text field: the border (the focus colour while focused) around the field fill. */
    public static void fieldBox(Rect r, Palette p, boolean focused) {
        fill(r, focused ? p.focus() : p.border());
        Gui.drawRect(r.x() + 1, r.y() + 1, r.x() + r.width() - 1, r.y() + r.height() - 1, p.fieldFill());
    }

    /** The tint every list and grid lays over the entry under the mouse. */
    public static void hoverOverlay(Rect r) {
        fill(r, Palette.HOVER_OVERLAY);
    }

    /** The rim of a selected entry or cell, {@code thickness} pixels inside {@code r}. */
    public static void selectionRim(Rect r, int argb, int thickness) {
        int t = Math.max(1, thickness);
        Gui.drawRect(r.x(), r.y(), r.x() + r.width(), r.y() + t, argb);
        Gui.drawRect(r.x(), r.y() + r.height() - t, r.x() + r.width(), r.y() + r.height(), argb);
        Gui.drawRect(r.x(), r.y(), r.x() + t, r.y() + r.height(), argb);
        Gui.drawRect(r.x() + r.width() - t, r.y(), r.x() + r.width(), r.y() + r.height(), argb);
    }

    private static final net.minecraft.util.ResourceLocation SCROLLER =
            new net.minecraft.util.ResourceLocation("textures/gui/container/creative_inventory/tabs.png");

    /**
     * A vertical scrollbar in {@code track}, for a view of {@code view} pixels onto {@code content} pixels scrolled
     * {@code offset}. It is the vanilla creative-inventory scroller: a recessed track with the 12x15 grey thumb, centred in
     * the track. Draws nothing when everything fits. Returns the thumb so a screen can hit-test it for dragging.
     */
    public static Rect scrollbar(Rect track, int offset, int view, int content, Palette p, boolean hover) {
        if (content <= view) {
            return null;
        }
        int thumb = Metrics.thumbHeight(view, content, track.height());
        int top = track.y() + Metrics.thumbOffset(offset, content - view, track.height(), thumb);
        Rect t = new Rect(track.x(), top, track.width(), thumb);
        // Recessed slot, as the creative inventory's: dark top-left edge, light bottom-right edge.
        Gui.drawRect(track.x(), track.y(), track.x() + track.width(), track.y() + track.height(), 0xFFFFFFFF);
        Gui.drawRect(track.x(), track.y(), track.x() + track.width() - 1, track.y() + track.height() - 1, 0xFF373737);
        Gui.drawRect(track.x() + 1, track.y() + 1, track.x() + track.width() - 1, track.y() + track.height() - 1, 0xFF8B8B8B);
        Minecraft.getMinecraft().getTextureManager().bindTexture(SCROLLER);
        float shade = hover ? 1.12f : 1f;
        net.minecraft.client.renderer.GlStateManager.color(shade, shade, shade, 1f);
        Gui.drawModalRectWithCustomSizedTexture(track.x() + (track.width() - 12) / 2, top, 232, 0, 12, thumb, 256, 256);
        net.minecraft.client.renderer.GlStateManager.color(1f, 1f, 1f, 1f);
        return t;
    }

    /** The message of a list or grid with nothing to show, centred in {@code area}: "Nothing found.", "No tables yet.". */
    public static void emptyState(Rect area, String message, Palette p) {
        FontRenderer fr = Minecraft.getMinecraft().fontRenderer;
        fr.drawStringWithShadow(message, area.x() + (area.width() - fr.getStringWidth(message)) / 2f,
                area.y() + Math.min(area.height() / 2f - 4, 24), p.textHint());
    }
}
