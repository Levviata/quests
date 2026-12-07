/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.client;

import java.io.IOException;
import java.util.List;

import net.minecraft.client.gui.GuiScreen;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import org.lwjgl.input.Keyboard;

import com.levviata.reflib.gui.Metrics;
import com.levviata.reflib.gui.Rect;

/**
 * The one yes or no dialog of the mod, in the themed window every other screen uses: a "You sure?" heading, the specific
 * question under it, Yes and No. Escape or a click outside the window answers no. A destructive question (the default: delete,
 * discard, reset) draws Yes in the red destructive look and does not accept Enter, so a stray key press cannot confirm it.
 */
@SideOnly(Side.CLIENT)
final class Confirm {

    private Confirm() {}

    static GuiScreen screen(GuiScreen back, String question, Runnable yes) {
        return screen(back, question, yes, true);
    }

    static GuiScreen screen(GuiScreen back, String question, Runnable yes, boolean destructive) {
        return new Dialog(back, question, yes, destructive);
    }

    private static final class Dialog extends GuiScreen {

        private static final int BUTTON_W = 62;
        private static final String HEADING = "You sure?";

        private final GuiScreen back;
        private final String question;
        private final Runnable yes;
        private final boolean destructive;

        Dialog(GuiScreen back, String question, Runnable yes, boolean destructive) {
            this.back = back;
            this.question = question;
            this.yes = yes;
            this.destructive = destructive;
        }

        @Override
        public boolean doesGuiPauseGame() {
            return false;
        }

        private List<String> lines(int w) {
            return fontRenderer.listFormattedStringToWidth(question, w - 2 * Metrics.PAD - 4);
        }

        private Rect window() {
            int w = Math.min(width - 2 * Metrics.SCREEN_MARGIN, 220);
            int h = Metrics.PAD * 2 + 12 + lines(w).size() * 10 + Metrics.GAP + Metrics.BUTTON_H;
            return new Rect((width - w) / 2, (height - h) / 2, w, h);
        }

        private Rect yesRect(Rect win) {
            return new Rect(win.x() + win.width() / 2 - BUTTON_W - Metrics.GAP / 2, win.y() + win.height() - Metrics.PAD - Metrics.BUTTON_H,
                    BUTTON_W, Metrics.BUTTON_H);
        }

        private Rect noRect(Rect win) {
            return new Rect(win.x() + win.width() / 2 + Metrics.GAP / 2, win.y() + win.height() - Metrics.PAD - Metrics.BUTTON_H, BUTTON_W,
                    Metrics.BUTTON_H);
        }

        @Override
        public void drawScreen(int mouseX, int mouseY, float partialTicks) {
            if (back != null) {
                back.drawScreen(-1000, -1000, partialTicks);
            }
            drawDefaultBackground();
            Rect win = window();
            Ui.window(win, 0);
            int y = win.y() + Metrics.PAD;
            fontRenderer.drawStringWithShadow(HEADING, win.x() + (win.width() - fontRenderer.getStringWidth(HEADING)) / 2f, y, 0xFFFFFF55);
            y += 12;
            for (String line : lines(win.width())) {
                fontRenderer.drawStringWithShadow(line, win.x() + (win.width() - fontRenderer.getStringWidth(line)) / 2f, y, 0xFFFFFFFF);
                y += 10;
            }
            Rect ok = yesRect(win);
            Rect no = noRect(win);
            Ui.button(ok, "Yes", ok.contains(mouseX, mouseY), true, destructive);
            Ui.button(no, "No", no.contains(mouseX, mouseY));
        }

        private void answer(boolean accepted) {
            mc.displayGuiScreen(back);
            if (accepted) {
                yes.run();
            }
        }

        @Override
        protected void mouseClicked(int mouseX, int mouseY, int button) throws IOException {
            Rect win = window();
            if (button == 0 && yesRect(win).contains(mouseX, mouseY)) {
                answer(true);
            } else if (button == 0 && noRect(win).contains(mouseX, mouseY) || !win.contains(mouseX, mouseY)) {
                answer(false);
            }
        }

        @Override
        protected void keyTyped(char typed, int keyCode) throws IOException {
            if (keyCode == Keyboard.KEY_ESCAPE) {
                answer(false);
            } else if (!destructive && (keyCode == Keyboard.KEY_RETURN || keyCode == Keyboard.KEY_NUMPADENTER)) {
                answer(true);
            }
        }
    }
}
