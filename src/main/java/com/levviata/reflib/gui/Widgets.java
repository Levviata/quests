/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflib.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import org.lwjgl.input.Keyboard;

@SideOnly(Side.CLIENT)
public final class Widgets {

    private Widgets() {}

    public static class Panel extends Widget {
        private int color;

        public Panel(Rect bounds, int argbColor) {
            super(bounds);
            this.color = argbColor;
        }

        public void setColor(int argbColor) {
            this.color = argbColor;
        }

        @Override
        protected void drawSelf(int mouseX, int mouseY, float partialTicks) {
            if ((color >>> 24) != 0) {
                Draw.fill(bounds, color);
            }
        }
    }

    public static class Label extends Widget {
        private String text;
        private int color;

        public Label(Rect bounds, String text, int rgbColor) {
            super(bounds);
            this.text = text;
            this.color = rgbColor;
        }

        public void setText(String text) {
            this.text = text;
        }

        @Override
        protected void drawSelf(int mouseX, int mouseY, float partialTicks) {
            Minecraft.getMinecraft().fontRenderer.drawString(text, bounds.x(), bounds.y(), color);
        }
    }

    /**
     * A button in every state of the shared standard: normal, hover, pressed (while the mouse button is held on it), disabled
     * (no hover, no click, muted text) and, with {@link #setDestructive}, the red look for actions that delete or discard.
     */
    public static class Button extends Widget {
        private String text;
        private final Runnable action;
        private Palette palette = Palette.DEFAULT;
        private boolean enabled = true;
        private boolean destructive;
        private boolean pressed;

        public Button(Rect bounds, String text, Runnable action) {
            super(bounds);
            this.text = text;
            this.action = action;
        }

        public void setText(String text) {
            this.text = text;
        }

        public void setPalette(Palette palette) {
            this.palette = palette;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
            if (!enabled) {
                pressed = false;
            }
        }

        public boolean isEnabled() {
            return enabled;
        }

        public void setDestructive(boolean destructive) {
            this.destructive = destructive;
        }

        @Override
        protected void drawSelf(int mouseX, int mouseY, float partialTicks) {
            boolean hover = enabled && bounds.contains(mouseX, mouseY);
            Draw.button(bounds, palette, destructive ? Draw.Look.DESTRUCTIVE : Draw.Look.NORMAL, hover, pressed && hover, enabled);
            Draw.buttonLabel(bounds, text, palette, enabled);
        }

        @Override
        protected boolean onClick(int mouseX, int mouseY, int button) {
            if (button == 0 && enabled) {
                pressed = true;
                action.run();
                return true;
            }
            return false;
        }

        @Override
        protected boolean onRelease(int mouseX, int mouseY, int button) {
            pressed = false;
            return false;
        }
    }

    public static class ScrollPanel extends Widget {
        private final ScrollModel model;

        public ScrollPanel(Rect bounds, int contentHeight) {
            super(bounds);
            this.model = new ScrollModel(contentHeight, bounds.height());
        }

        public ScrollModel model() {
            return model;
        }

        @Override
        public void setBounds(Rect bounds) {
            super.setBounds(bounds);
            model.resize(model.maxOffset() + bounds.height(), bounds.height());
        }

        @Override
        public void draw(int mouseX, int mouseY, float partialTicks) {
            if (!visible) {
                return;
            }
            Draw.scissor(bounds);
            for (Widget child : children()) {
                Rect original = child.bounds();
                child.setBounds(original.translate(bounds.x(), bounds.y() - model.offset()));
                child.draw(mouseX, mouseY, partialTicks);
                child.setBounds(original);
            }
            Draw.unscissor();
            int content = model.maxOffset() + bounds.height();
            Rect track = new Rect(bounds.x() + bounds.width() - Metrics.SCROLL_W, bounds.y(), Metrics.SCROLL_W, bounds.height());
            Draw.scrollbar(track, model.offset(), bounds.height(), content, Palette.DEFAULT, track.contains(mouseX, mouseY));
        }

        @Override
        public boolean mouseClicked(int mouseX, int mouseY, int button) {
            if (!visible || !bounds.contains(mouseX, mouseY)) {
                return false;
            }

            int cx = mouseX - bounds.x();
            int cy = mouseY - bounds.y() + model.offset();
            for (int i = children().size() - 1; i >= 0; i--) {
                if (children().get(i).mouseClicked(cx, cy, button)) {
                    return true;
                }
            }
            return false;
        }

        @Override
        protected boolean onScroll(int mouseX, int mouseY, int delta) {
            model.scrollBy(-Integer.signum(delta) * Metrics.WHEEL_STEP);
            return true;
        }
    }

    public static class TextField extends Widget {
        private final TextModel model;
        private final String label;
        private boolean focused;

        public TextField(Rect bounds, String label, String initial, int maxLength) {
            super(bounds);
            this.label = label;
            this.model = new TextModel(initial, maxLength);
        }

        public String text() {
            return model.text();
        }

        public void setText(String value) {
            model.set(value);
        }

        public boolean isFocused() {
            return focused;
        }

        public void setFocused(boolean focused) {
            this.focused = focused;
        }

        @Override
        protected void drawSelf(int mouseX, int mouseY, float partialTicks) {
            var fr = Minecraft.getMinecraft().fontRenderer;
            Draw.fieldBox(bounds, Palette.DEFAULT, focused);
            String shown = model.text();
            int textX = bounds.x() + 4;
            int textY = bounds.y() + (bounds.height() - 8) / 2;
            if (shown.isEmpty() && !focused) {
                fr.drawStringWithShadow(label, textX, textY, Palette.DEFAULT.textHint());
                return;
            }

            int start = 0;
            while (start < model.caret() && fr.getStringWidth(shown.substring(start, model.caret())) > bounds.width() - 10) {
                start++;
            }
            String visible = fr.trimStringToWidth(shown.substring(start), bounds.width() - 8);
            fr.drawStringWithShadow(visible, textX, textY, Palette.DEFAULT.text());
            if (focused && (System.currentTimeMillis() / 500) % 2 == 0) {
                int cx = textX + fr.getStringWidth(shown.substring(start, model.caret()));
                Gui.drawRect(cx, textY - 1, cx + 1, textY + 9, 0xFFFFFFFF);
            }
        }

        @Override
        protected boolean onClick(int mouseX, int mouseY, int button) {
            focused = true;
            var fr = Minecraft.getMinecraft().fontRenderer;
            model.caretAtOffset(mouseX - bounds.x() - 4, i -> fr.getStringWidth(model.text().substring(0, i)));
            return true;
        }

        @Override
        protected boolean onKey(char typed, int keyCode) {
            if (!focused) {
                return false;
            }
            switch (keyCode) {
                case Keyboard.KEY_RETURN:
                case Keyboard.KEY_NUMPADENTER:
                case Keyboard.KEY_TAB:
                case Keyboard.KEY_ESCAPE:
                    return false;
                case Keyboard.KEY_BACK:
                    model.backspace();
                    return true;
                case Keyboard.KEY_DELETE:
                    model.delete();
                    return true;
                case Keyboard.KEY_LEFT:
                    model.left();
                    return true;
                case Keyboard.KEY_RIGHT:
                    model.right();
                    return true;
                case Keyboard.KEY_HOME:
                    model.home();
                    return true;
                case Keyboard.KEY_END:
                    model.end();
                    return true;
                default:
                    return model.insert(typed);
            }
        }
    }
}
