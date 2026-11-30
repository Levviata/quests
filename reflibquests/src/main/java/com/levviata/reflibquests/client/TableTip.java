/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;

import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiScreen;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import com.levviata.reflib.gui.Rect;
import com.levviata.reflibquests.model.Definitions.Reward;
import com.levviata.reflibquests.model.Definitions.RewardTable;
import com.levviata.reflibquests.model.Definitions.WeightGroup;
import com.levviata.reflibquests.model.Definitions.WeightedReward;
import com.levviata.reflibquests.model.WeightGroups;
import com.levviata.reflibquests.text.RichText;

/** The tooltip listing what a reward table holds, by weight group, which Shift focuses so that it can be scrolled. */
@SideOnly(Side.CLIENT)
final class TableTip {

    /**
     * The tooltip's parts. {@code body} is the scrollable list, of which {@code limit} lines show; {@code entry} says
     * which of its lines are rewards rather than group titles; {@code more} counts the rewards left out.
     */
    record Content(String head, List<String> body, List<Boolean> entry, List<String> foot, int limit, String more) {

        boolean scrolls() {
            return body.size() > limit;
        }

        /** The lines shown while the tooltip is not focused. */
        List<String> collapsed() {
            List<String> out = new ArrayList<>();
            out.add(head);
            int shown = Math.min(limit, body.size());
            // A group title with none of its rewards under it says nothing, so it is left out too.
            if (scrolls() && shown > 0 && !entry.get(shown - 1)) {
                shown--;
            }
            out.addAll(body.subList(0, shown));
            if (scrolls()) {
                int hidden = 0;
                for (int i = shown; i < body.size(); i++) {
                    hidden += entry.get(i) ? 1 : 0;
                }
                out.add("§7" + String.format(more, hidden));
            }
            out.addAll(foot);
            return out;
        }
    }

    private TableTip() {}

    static String percent(double chance) {
        return String.format(Locale.getDefault(), "%.2f", chance) + "%";
    }

    /** A group's heading: its title in its colour, then the chance of each of its entries. */
    static String groupLine(RewardTable t, WeightGroup g) {
        return "§" + Integer.toHexString(g.color() & 15) + RichText.toRainbowAware(g.title())
                + Ui.RAINBOW_END + "§r§7 " + percent(WeightGroups.chance(t, g.weight())) + " Weight";
    }

    static Content content(RewardTable t, String head, Function<Reward, String> name, int limit, String more) {
        List<String> body = new ArrayList<>();
        List<Boolean> entry = new ArrayList<>();
        for (WeightGroup g : t.groups) {
            List<WeightedReward> members = WeightGroups.members(t, g);
            if (members.isEmpty()) {
                continue;
            }
            body.add(groupLine(t, g));
            entry.add(false);
            for (int i = 0; i < members.size(); i++) {
                body.add("§7" + (i == 0 ? "- " : " - ") + name.apply(members.get(i).reward()));
                entry.add(true);
            }
        }
        for (WeightedReward w : WeightGroups.loose(t)) {
            body.add("§7- " + name.apply(w.reward()) + " §8[" + percent(WeightGroups.chance(t, w.weight())) + "]");
            entry.add(true);
        }
        List<String> foot = new ArrayList<>();
        if (t.emptyWeight > 0 && WeightGroups.totalWeight(t) > 0) {
            foot.add("§7- Nothing §8[" + percent(WeightGroups.chance(t, t.emptyWeight)) + "]");
        }
        return new Content(head, body, entry, foot, limit, more);
    }

    /**
     * One screen's tooltip focus. The screen calls {@link #draw} every frame with what the mouse is over, and offers its
     * mouse events first; they are taken while the tooltip is focused. A drag or the wheel scrolls, a click anywhere
     * ends the focus, and the owner calls {@link #cancel} for Escape.
     */
    static final class Focus {

        private static final int BAR = 8;

        private Content focused;
        private int anchorX;
        private int anchorY;
        private int offset;
        private boolean shiftWasDown = true;
        private final DragScroll contentDrag = new DragScroll();
        private boolean pressed;
        private boolean barDrag;
        private Rect bar;
        private int thumb;

        boolean focused() {
            return focused != null;
        }

        void cancel() {
            focused = null;
            pressed = false;
            barDrag = false;
            bar = null;
            contentDrag.release();
        }

        /** Draws the focused tooltip, or else the hovered one. False when there is neither. */
        boolean draw(FontRenderer fr, Content hovered, int mouseX, int mouseY, int screenW, int screenH) {
            boolean shift = GuiScreen.isShiftKeyDown();
            if (focused == null && shift && !shiftWasDown && hovered != null && hovered.scrolls()) {
                focused = hovered;
                anchorX = mouseX;
                anchorY = mouseY;
                offset = 0;
            }
            shiftWasDown = shift;
            if (focused == null) {
                if (hovered == null) {
                    return false;
                }
                Ui.drawTooltip(fr, hovered.collapsed(), mouseX, mouseY, screenW, screenH);
                return true;
            }
            int width = Ui.width(fr, focused.head());
            for (String line : focused.body()) {
                width = Math.max(width, Ui.width(fr, line));
            }
            for (String line : focused.foot()) {
                width = Math.max(width, Ui.width(fr, line));
            }
            offset = Math.max(0, Math.min(max(), offset));
            List<String> lines = new ArrayList<>();
            lines.add(focused.head());
            lines.addAll(focused.body().subList(offset, offset + focused.limit()));
            lines.addAll(focused.foot());
            Rect text = Ui.drawTooltipBox(fr, lines, width + BAR + 2, anchorX, anchorY, screenW, screenH);
            // The bar runs beside the scrolled lines, which start under the heading.
            int height = focused.limit() * 11;
            bar = new Rect(text.x() + width + 2, text.y() + 12, BAR, height);
            thumb = Math.max(8, height * focused.limit() / focused.body().size());
            int ty = bar.y() + (bar.height() - thumb) * offset / Math.max(1, max());
            net.minecraft.client.renderer.GlStateManager.pushMatrix();
            net.minecraft.client.renderer.GlStateManager.translate(0, 0, 310);
            net.minecraft.client.renderer.GlStateManager.disableDepth();
            Gui.drawRect(bar.x(), bar.y(), bar.x() + BAR, bar.y() + bar.height(), 0xFF373737);
            Gui.drawRect(bar.x() + 1, ty, bar.x() + BAR - 1, ty + thumb, 0xFFC6C6C6);
            net.minecraft.client.renderer.GlStateManager.enableDepth();
            net.minecraft.client.renderer.GlStateManager.popMatrix();
            return true;
        }

        private int max() {
            return focused == null ? 0 : Math.max(0, focused.body().size() - focused.limit());
        }

        boolean press(int mouseX, int mouseY, int button) {
            if (focused == null) {
                return false;
            }
            pressed = true;
            if (button == 0 && bar != null && bar.contains(mouseX, mouseY)) {
                barDrag = true;
                follow(mouseY);
            } else {
                contentDrag.press(mouseY);
            }
            return true;
        }

        boolean drag(int mouseY) {
            if (focused == null) {
                return false;
            }
            if (barDrag) {
                follow(mouseY);
            } else {
                offset = Math.max(0, Math.min(max(), offset + contentDrag.drag(mouseY, 11)));
            }
            return true;
        }

        boolean release() {
            if (focused == null) {
                return false;
            }
            if (pressed) {
                pressed = false;
                if (barDrag) {
                    barDrag = false;
                } else if (!contentDrag.release()) {
                    cancel();
                }
            }
            return true;
        }

        boolean wheel(int direction) {
            if (focused == null) {
                return false;
            }
            offset = Math.max(0, Math.min(max(), offset - Integer.signum(direction)));
            return true;
        }

        private void follow(int mouseY) {
            double f = (mouseY - bar.y() - thumb / 2.0) / Math.max(1, bar.height() - thumb);
            offset = (int) Math.round(Math.max(0, Math.min(1, f)) * max());
        }
    }
}
