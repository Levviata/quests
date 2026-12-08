/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.client;

import java.util.Random;

import net.minecraft.client.gui.Gui;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import com.levviata.reflib.gui.Rect;
import com.levviata.reflibquests.theme.Tok;

/**
 * The glass panes a theme gives the panels: pane 0 is plain glass, panes 1 to 15 are the stained glass colours in their
 * 1.12.2 order, pane 15 being black. A panel that wants a random pane takes one from the theme's range, or the theme's single
 * pane when it sets one. A theme with no pane textures (a flat theme) leaves every pane empty and the caller's flat fill shows.
 */
@SideOnly(Side.CLIENT)
final class Glass {

    static final int PLAIN = 0;

    private static final Tok[] PANES = {Tok.GLASS_0, Tok.GLASS_1, Tok.GLASS_2, Tok.GLASS_3, Tok.GLASS_4, Tok.GLASS_5, Tok.GLASS_6,
            Tok.GLASS_7, Tok.GLASS_8, Tok.GLASS_9, Tok.GLASS_10, Tok.GLASS_11, Tok.GLASS_12, Tok.GLASS_13, Tok.GLASS_14, Tok.GLASS_15};
    private static final Random RNG = new Random();
    /** A glass texture is 16 pixels wide, drawn at one GUI pixel per texel. */
    private static final int TILE = 16;

    private Glass() {}

    /** The texture of one pane, or null when the theme has none for it. */
    static ResourceLocation pane(int id) {
        return Theme.texture(PANES[Math.max(0, Math.min(PANES.length - 1, id))]);
    }

    /** A random pane from the theme's range, or the theme's single pane when it sets one. */
    static ResourceLocation random() {
        ResourceLocation single = Theme.texture(Tok.GLASS_SINGLE);
        if (single != null) {
            return single;
        }
        int lo = clamp((int) Math.round(Theme.number(Tok.GLASS_RANGE_MIN)));
        int hi = clamp((int) Math.round(Theme.number(Tok.GLASS_RANGE_MAX)));
        if (hi < lo) {
            int swap = lo;
            lo = hi;
            hi = swap;
        }
        return pane(lo + RNG.nextInt(hi - lo + 1));
    }

    private static int clamp(int id) {
        return Math.max(0, Math.min(PANES.length - 1, id));
    }

    /** Tiles {@code pane} over {@code r}, or fills it with {@code flat} when there is no pane. */
    static void fill(Rect r, ResourceLocation pane, int flat) {
        if (pane != null) {
            QuestArt.tile(pane, r.x(), r.y(), r.width(), r.height(), TILE, 0xFFFFFFFF);
        } else {
            Gui.drawRect(r.x(), r.y(), r.x() + r.width(), r.y() + r.height(), flat);
        }
    }

    /** Stretches one copy of {@code pane} over the whole of {@code r}, or fills it with {@code flat} when there is no pane. */
    static void stretch(Rect r, ResourceLocation pane, int flat) {
        if (pane != null) {
            QuestArt.quad(pane, r.x(), r.y(), r.width(), r.height(), 0xFFFFFFFF);
        } else {
            Gui.drawRect(r.x(), r.y(), r.x() + r.width(), r.y() + r.height(), flat);
        }
    }

    /**
     * A random pane that stays the same until it is rolled again: a panel rolls when it opens, a highlight when it moves to
     * another cell. The pane is chosen when first asked for, so a theme change between opening and drawing is not missed.
     */
    static final class Pick {

        private ResourceLocation pane;
        private boolean rolled;
        private int key = Integer.MIN_VALUE;

        void roll() {
            pane = random();
            rolled = true;
        }

        /** The pane, rolled the first time it is asked for. */
        ResourceLocation pane() {
            if (!rolled) {
                roll();
            }
            return pane;
        }

        /** The pane for the thing numbered {@code index}: rolled again whenever the number changes. */
        ResourceLocation forIndex(int index) {
            if (!rolled || index != key) {
                key = index;
                roll();
            }
            return pane;
        }
    }
}
