/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.client;

import java.util.List;
import java.util.HashMap;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import org.lwjgl.opengl.GL11;

import com.levviata.reflib.api.assets.SuppliedAssets;
import com.levviata.reflib.gui.Rect;
import com.levviata.reflibquests.theme.Tok;

@SideOnly(Side.CLIENT)
final class Ui {

    static final String QUESTS = "ftbquests";
    static final String LIBRARY = "ftblibrary";

    /**
     * The separator line of a menu: the bottom line of the hotbar's selection frame, the same line that underlines the chapter
     * panel's header, drawn across {@code width} pixels from {@code x} in the 6 pixel gap whose top is {@code y}.
     */
    private static final ResourceLocation HOTBAR_SHEET = new ResourceLocation("textures/gui/widgets.png");

    private static final Map<String, Boolean> EXISTS = new HashMap<>();

    private Ui() {}

    /**
     * Draws the screen an overlay sits on, then clears the depth buffer so the overlay is never hidden behind items the
     * screen behind it rendered. The screen behind is first given the overlay's size, as a window resize only reaches the
     * screen that is open.
     */
    static void drawBehind(GuiScreen back, GuiScreen front, float partialTicks) {
        if (back == null) {
            return;
        }
        if (back.width != front.width || back.height != front.height) {
            back.setWorldAndResolution(Minecraft.getMinecraft(), front.width, front.height);
        }
        back.drawScreen(-1000, -1000, partialTicks);
        GlStateManager.clear(GL11.GL_DEPTH_BUFFER_BIT);
    }

    static boolean has(String domain, String path) {
        return QuestArt.available() && EXISTS.computeIfAbsent(domain + ":" + path, k -> SuppliedAssets.read(domain, path) != null);
    }

    static boolean icon(String domain, String path, double x, double y, double w, double h, int argb) {
        if (!has(domain, path)) {
            return false;
        }
        QuestArt.quad(new ResourceLocation(domain, path), x, y, w, h, argb);
        return true;
    }

    private static final Map<String, ResourceLocation> PLUS = new HashMap<>();

    /** The library's add icon recoloured as FTB's paste entries show it: "nodeps" is dark green, "link" is the dark one. */
    static boolean plus(String variant, double x, double y, double size) {
        ResourceLocation tex = PLUS.get(variant);
        if (tex == null) {
            byte[] raw = QuestArt.available() ? SuppliedAssets.read(LIBRARY, "textures/icons/add.png") : null;
            if (raw == null) {
                return false;
            }
            try {
                java.awt.image.BufferedImage img = javax.imageio.ImageIO.read(new java.io.ByteArrayInputStream(raw));
                boolean green = variant.equals("nodeps");
                int fill = green ? 0xFF003800 : 0xFF353841;
                int border = green ? 0xFF001C00 : 0xFF1C1C2A;
                for (int py = 0; py < img.getHeight(); py++) {
                    for (int px = 0; px < img.getWidth(); px++) {
                        int argb = img.getRGB(px, py);
                        if ((argb >>> 24) == 0) {
                            continue;
                        }
                        int rgb = argb & 0xFFFFFF;
                        if (rgb == 0x98C600) {
                            img.setRGB(px, py, fill);
                        } else if (rgb == 0x383838) {
                            img.setRGB(px, py, border);
                        }
                    }
                }
                tex = net.minecraft.client.Minecraft.getMinecraft().getTextureManager().getDynamicTextureLocation("reflibquests_plus_" + variant,
                        new net.minecraft.client.renderer.texture.DynamicTexture(img));
            } catch (java.io.IOException ex) {
                return false;
            }
            PLUS.put(variant, tex);
        }
        QuestArt.quad(tex, x, y, size, size, 0xFFFFFFFF);
        return true;
    }

    static boolean questsGui(String name, double x, double y, double w, double h, int argb) {
        return icon(QUESTS, "textures/gui/" + name + ".png", x, y, w, h, argb);
    }

    private static final double[][] TICK = {
        {158.5, 218.5}, {272.5, 332.5}, {550, 55}, {650, 155}, {272.5, 532.5}, {58.5, 318.5}};
    private static final double[][] TICK_INNER = inset(TICK, 18);
    private static final int TICK_BORDER = 0xFF468100;
    private static final int TICK_FILL = 0xFF9BC600;

    static boolean check(double x, double y, double size, int argb) {
        return tickAt(x, y, size, TICK_BORDER, TICK_FILL);
    }

    /** The same tick in gray, for a check that is not earned yet. */
    static boolean checkGray(double x, double y, double size) {
        return tickAt(x, y, size, 0xFF4E4F4A, 0xFF828478);
    }

    private static boolean tickAt(double x, double y, double size, int border, int fill) {
        double k = size / 640.0;
        double ox = x - 40 * k;
        double oy = y + (size - 510 * k) / 2 - 40 * k;
        net.minecraft.client.renderer.GlStateManager.pushMatrix();
        net.minecraft.client.renderer.GlStateManager.translate(0, 0, 400);
        tick(TICK, ox, oy, k, border);
        tick(TICK_INNER, ox, oy, k, fill);
        net.minecraft.client.renderer.GlStateManager.popMatrix();
        return true;
    }

    private static void tick(double[][] p, double ox, double oy, double k, int argb) {
        quad(p, new int[] {5, 0, 1, 4}, ox, oy, k, argb);
        quad(p, new int[] {1, 2, 3, 4}, ox, oy, k, argb);
    }

    private static void quad(double[][] p, int[] idx, double ox, double oy, double k, int argb) {
        net.minecraft.client.renderer.GlStateManager.disableCull();
        net.minecraft.client.renderer.GlStateManager.disableTexture2D();
        net.minecraft.client.renderer.GlStateManager.enableBlend();
        net.minecraft.client.renderer.GlStateManager.color((argb >> 16 & 255) / 255f, (argb >> 8 & 255) / 255f, (argb & 255) / 255f, (argb >>> 24 & 255) / 255f);
        net.minecraft.client.renderer.Tessellator tess = net.minecraft.client.renderer.Tessellator.getInstance();
        net.minecraft.client.renderer.BufferBuilder bb = tess.getBuffer();
        bb.begin(org.lwjgl.opengl.GL11.GL_QUADS, net.minecraft.client.renderer.vertex.DefaultVertexFormats.POSITION);
        for (int i : idx) {
            bb.pos(ox + p[i][0] * k, oy + p[i][1] * k, 0).endVertex();
        }
        tess.draw();
        net.minecraft.client.renderer.GlStateManager.color(1f, 1f, 1f, 1f);
        net.minecraft.client.renderer.GlStateManager.enableTexture2D();
        net.minecraft.client.renderer.GlStateManager.enableCull();
    }

    private static double[][] inset(double[][] p, double d) {
        int n = p.length;
        double area = 0;
        for (int i = 0; i < n; i++) {
            double[] a = p[i];
            double[] b = p[(i + 1) % n];
            area += a[0] * b[1] - b[0] * a[1];
        }
        double sign = area > 0 ? 1 : -1;
        double[][] out = new double[n][2];
        for (int i = 0; i < n; i++) {
            double[] prev = p[(i + n - 1) % n];
            double[] cur = p[i];
            double[] next = p[(i + 1) % n];
            double[] n1 = normal(prev, cur, sign);
            double[] n2 = normal(cur, next, sign);
            double dot = n1[0] * n2[0] + n1[1] * n2[1];
            out[i][0] = cur[0] + d * (n1[0] + n2[0]) / (1 + dot);
            out[i][1] = cur[1] + d * (n1[1] + n2[1]) / (1 + dot);
        }
        return out;
    }

    private static double[] normal(double[] a, double[] b, double sign) {
        double dx = b[0] - a[0];
        double dy = b[1] - a[1];
        double len = Math.sqrt(dx * dx + dy * dy);
        return new double[] {-dy / len * sign, dx / len * sign};
    }

    private static final Map<String, ResourceLocation> GRAY = new HashMap<>();

    static boolean mapCheck(double x, double y, double size, boolean done) {
        if (done) {
            return taskCheck(x, y, size, true);
        }
        if (questsGui("check_gray", x, y, size, size, 0xFFFFFFFF)) {
            return true;
        }
        return grayIcon(LIBRARY, "textures/icons/check.png", x, y, size, size, 0xFF828478);
    }

    static boolean taskCheck(double x, double y, double size, boolean done) {
        if (done) {
            return icon(LIBRARY, "textures/icons/check.png", x, y, size, size, 0xFFFFFFFF);
        }
        return grayIcon(LIBRARY, "textures/icons/check.png", x, y, size, size, 0xFFFFFFFF);
    }

    static boolean grayIcon(String domain, String path, double x, double y, double w, double h, int argb) {
        if (!has(domain, path)) {
            return false;
        }
        ResourceLocation loc = GRAY.get(domain + ":" + path);
        if (loc == null) {
            try {
                java.awt.image.BufferedImage src = javax.imageio.ImageIO.read(new java.io.ByteArrayInputStream(SuppliedAssets.read(domain, path)));
                java.awt.image.BufferedImage out = new java.awt.image.BufferedImage(src.getWidth(), src.getHeight(), java.awt.image.BufferedImage.TYPE_INT_ARGB);
                for (int py = 0; py < src.getHeight(); py++) {
                    for (int px = 0; px < src.getWidth(); px++) {
                        int c = src.getRGB(px, py);
                        int lum = (int) (0.30 * (c >> 16 & 255) + 0.59 * (c >> 8 & 255) + 0.11 * (c & 255));
                        out.setRGB(px, py, (c & 0xFF000000) | lum << 16 | lum << 8 | lum);
                    }
                }
                loc = net.minecraft.client.Minecraft.getMinecraft().getTextureManager()
                        .getDynamicTextureLocation("reflibquests_gray", new net.minecraft.client.renderer.texture.DynamicTexture(out));
                GRAY.put(domain + ":" + path, loc);
            } catch (java.io.IOException | RuntimeException ex) {
                return false;
            }
        }
        QuestArt.quad(loc, x, y, w, h, argb);
        return true;
    }

    static boolean alert(double x, double y, double size) {
        net.minecraft.client.renderer.GlStateManager.pushMatrix();
        net.minecraft.client.renderer.GlStateManager.translate(0, 0, 400);
        boolean drawn = questsGui("alert", x, y, size, size, 0xFFFFFFFF);
        net.minecraft.client.renderer.GlStateManager.popMatrix();
        return drawn;
    }

    static boolean missingItem(double x, double y, double size) {
        return icon(LIBRARY, "textures/item/missing_item.png", x, y, size, size, 0xFFFFFFFF);
    }

    static void triangleRight(double x, double y, double h, int argb) {
        net.minecraft.client.renderer.GlStateManager.disableCull();
        net.minecraft.client.renderer.GlStateManager.disableTexture2D();
        net.minecraft.client.renderer.GlStateManager.enableBlend();
        net.minecraft.client.renderer.GlStateManager.color((argb >> 16 & 255) / 255f, (argb >> 8 & 255) / 255f, (argb & 255) / 255f, (argb >>> 24 & 255) / 255f);
        net.minecraft.client.renderer.Tessellator tess = net.minecraft.client.renderer.Tessellator.getInstance();
        net.minecraft.client.renderer.BufferBuilder bb = tess.getBuffer();
        bb.begin(org.lwjgl.opengl.GL11.GL_TRIANGLES, net.minecraft.client.renderer.vertex.DefaultVertexFormats.POSITION);
        bb.pos(x, y, 0).endVertex();
        bb.pos(x, y + h, 0).endVertex();
        bb.pos(x + h * 0.7, y + h / 2, 0).endVertex();
        tess.draw();
        net.minecraft.client.renderer.GlStateManager.color(1f, 1f, 1f, 1f);
        net.minecraft.client.renderer.GlStateManager.enableTexture2D();
        net.minecraft.client.renderer.GlStateManager.enableCull();
    }

    private static final Map<String, ResourceLocation> WHITE = new HashMap<>();

    /**
     * A shape layer ("background" or "outline") repainted white, so it can be tinted to full white. Null
     * when the art is missing or has nothing visible in it.
     */
    static ResourceLocation whiteShape(String shape, String layer) {
        String path = "textures/shapes/" + shape + "/" + layer + ".png";
        if (!has(QUESTS, path)) {
            return null;
        }
        if (WHITE.containsKey(path)) {
            return WHITE.get(path);
        }
        ResourceLocation loc = null;
        try {
            java.awt.image.BufferedImage src = javax.imageio.ImageIO.read(new java.io.ByteArrayInputStream(SuppliedAssets.read(QUESTS, path)));
            java.awt.image.BufferedImage out = new java.awt.image.BufferedImage(src.getWidth(), src.getHeight(), java.awt.image.BufferedImage.TYPE_INT_ARGB);
            boolean visible = false;
            for (int py = 0; py < src.getHeight(); py++) {
                for (int px = 0; px < src.getWidth(); px++) {
                    int a = src.getRGB(px, py) >>> 24;
                    if (a != 0) {
                        // The wash covers the whole shape evenly; the rim keeps the soft edges of its art.
                        out.setRGB(px, py, (layer.equals("outline") ? a : 255) << 24 | 0xFFFFFF);
                        visible = true;
                    }
                }
            }
            if (visible) {
                loc = net.minecraft.client.Minecraft.getMinecraft().getTextureManager().getDynamicTextureLocation(
                        "reflibquests_white_" + shape + "_" + layer, new net.minecraft.client.renderer.texture.DynamicTexture(out));
            }
        } catch (java.io.IOException | RuntimeException ex) {
            // An unreadable shape is highlighted as a square.
        }
        WHITE.put(path, loc);
        return loc;
    }

    private static final Map<String, ResourceLocation> OPAQUE = new HashMap<>();

    static ResourceLocation opaqueShape(String shape) {
        String path = "textures/shapes/" + shape + "/background.png";
        if (!has(QUESTS, path)) {
            return null;
        }
        ResourceLocation cached = OPAQUE.get(shape);
        if (cached != null) {
            return cached;
        }
        try {
            java.awt.image.BufferedImage src = javax.imageio.ImageIO.read(new java.io.ByteArrayInputStream(SuppliedAssets.read(QUESTS, path)));
            java.awt.image.BufferedImage out = new java.awt.image.BufferedImage(src.getWidth(), src.getHeight(), java.awt.image.BufferedImage.TYPE_INT_ARGB);
            for (int py = 0; py < src.getHeight(); py++) {
                for (int px = 0; px < src.getWidth(); px++) {
                    int a = src.getRGB(px, py) >>> 24;
                    if (a == 0) {
                        continue;
                    }

                    double t = Math.max(0, Math.min(1, (a - 120) / 135.0));
                    int v = (int) (255 * (0.58 + 0.42 * t));
                    out.setRGB(px, py, 0xFF000000 | v << 16 | v << 8 | v);
                }
            }
            ResourceLocation loc = net.minecraft.client.Minecraft.getMinecraft().getTextureManager()
                    .getDynamicTextureLocation("reflibquests_shape_" + shape, new net.minecraft.client.renderer.texture.DynamicTexture(out));
            OPAQUE.put(shape, loc);
            return loc;
        } catch (java.io.IOException | RuntimeException ex) {
            return null;
        }
    }

    private static final Map<String, java.awt.image.BufferedImage[]> SHAPE_PIXELS = new HashMap<>();

    /** Whether a quest shape's art has a pixel at this point, given as fractions of the node's width and height. */
    static boolean shapeCovers(String shape, double fx, double fy) {
        if (fx < 0 || fx >= 1 || fy < 0 || fy >= 1) {
            return false;
        }
        java.awt.image.BufferedImage[] layers = SHAPE_PIXELS.computeIfAbsent(shape, Ui::shapeLayers);
        if (layers.length == 0) {
            return Math.hypot(fx - 0.5, fy - 0.5) <= 0.5;
        }
        for (java.awt.image.BufferedImage layer : layers) {
            if (layer.getRGB((int) (fx * layer.getWidth()), (int) (fy * layer.getHeight())) >>> 24 != 0) {
                return true;
            }
        }
        return false;
    }

    private static java.awt.image.BufferedImage[] shapeLayers(String shape) {
        java.util.List<java.awt.image.BufferedImage> out = new java.util.ArrayList<>();
        for (String layer : new String[] {"background", "outline"}) {
            String path = "textures/shapes/" + shape + "/" + layer + ".png";
            if (!has(QUESTS, path)) {
                continue;
            }
            try {
                java.awt.image.BufferedImage image = javax.imageio.ImageIO.read(new java.io.ByteArrayInputStream(SuppliedAssets.read(QUESTS, path)));
                if (image != null) {
                    out.add(image);
                }
            } catch (java.io.IOException | RuntimeException ex) {
                // An unreadable shape is treated as a circle.
            }
        }
        return out.toArray(new java.awt.image.BufferedImage[0]);
    }

    private static final ResourceLocation RECIPE_BOOK = new ResourceLocation("textures/gui/recipe_book.png");

    static void vanillaPageArrow(int x, int y, boolean hover, float alpha) {
        net.minecraft.client.Minecraft.getMinecraft().getTextureManager().bindTexture(RECIPE_BOOK);
        net.minecraft.client.renderer.GlStateManager.enableBlend();
        net.minecraft.client.renderer.GlStateManager.tryBlendFuncSeparate(
                net.minecraft.client.renderer.GlStateManager.SourceFactor.SRC_ALPHA,
                net.minecraft.client.renderer.GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                net.minecraft.client.renderer.GlStateManager.SourceFactor.ONE, net.minecraft.client.renderer.GlStateManager.DestFactor.ZERO);
        net.minecraft.client.renderer.GlStateManager.color(1f, 1f, 1f, alpha);
        Gui.drawModalRectWithCustomSizedTexture(x, y, 1, hover ? 226 : 208, 11, 17, 256, 256);
        net.minecraft.client.renderer.GlStateManager.color(1f, 1f, 1f, 1f);
    }

    private static final Gui GUI = new Gui();
    private static final ResourceLocation WIDGETS = HOTBAR_SHEET;

    static void vanillaButton(Rect r, boolean hover) {
        vanillaButton(r, hover, true);
    }

    static void vanillaButton(Rect r, boolean hover, boolean enabled) {
        if (Theme.flatButtons()) {
            com.levviata.reflib.gui.Palette p = palette();
            box(r, !enabled ? p.buttonDisabled() : hover ? p.buttonHover() : p.buttonFill());
            return;
        }
        net.minecraft.client.Minecraft.getMinecraft().getTextureManager().bindTexture(WIDGETS);
        net.minecraft.client.renderer.GlStateManager.color(1f, 1f, 1f, 1f);
        int v = 46 + (!enabled ? 0 : hover ? 2 : 1) * 20;
        int half = r.width() / 2;
        int rest = r.width() - half;
        // Shorter than the sprite: its top rows, then its bottom three rows (the shadow edge), so the edge is never cut off.
        int top = r.height() >= 20 ? r.height() : Math.max(1, r.height() - 3);
        GUI.drawTexturedModalRect(r.x(), r.y(), 0, v, half, top);
        GUI.drawTexturedModalRect(r.x() + half, r.y(), 200 - rest, v, rest, top);
        if (r.height() < 20 && r.height() > 3) {
            GUI.drawTexturedModalRect(r.x(), r.y() + top, 0, v + 17, half, 3);
            GUI.drawTexturedModalRect(r.x() + half, r.y() + top, 200 - rest, v + 17, rest, 3);
        }
    }

    /** The shared controls' palette, filled from the theme so a theme that recolours buttons or text recolours every screen. */
    static com.levviata.reflib.gui.Palette palette() {
        return com.levviata.reflib.gui.Palette.DEFAULT.withButtons(Theme.color(Tok.BUTTON_FILL), Theme.color(Tok.BUTTON_HOVER))
                .withFieldFill(Theme.color(Tok.INPUT_FILL)).withText(0xFFFFFFFF, 0xFF777788);
    }

    /**
     * The one button every screen draws, label included, in the theme's style (vanilla texture or flat fill). {@code enabled}
     * false draws the disabled look: no hover, muted label. {@code destructive} draws the red look for actions that delete.
     */
    static void button(Rect r, String label, boolean hover, boolean enabled, boolean destructive) {
        com.levviata.reflib.gui.Palette p = palette();
        boolean live = hover && enabled;
        if (destructive || Theme.flatButtons()) {
            com.levviata.reflib.gui.Draw.button(r, p, destructive ? com.levviata.reflib.gui.Draw.Look.DESTRUCTIVE : com.levviata.reflib.gui.Draw.Look.NORMAL, live, false,
                    enabled);
        } else {
            vanillaButton(r, live, enabled);
        }
        com.levviata.reflib.gui.Draw.buttonLabel(r, label, p, enabled);
    }

    static void button(Rect r, String label, boolean hover) {
        button(r, label, hover, true, false);
    }

    /**
     * The small flat button for controls shorter than a full button (row actions such as Default, +, -). Always flat, so it
     * stays crisp at any height, and always the theme's button fill and hover.
     */
    static void smallButton(Rect r, String label, boolean hover, boolean enabled) {
        com.levviata.reflib.gui.Palette p = palette();
        com.levviata.reflib.gui.Draw.button(r, p, com.levviata.reflib.gui.Draw.Look.NORMAL, hover && enabled, false, enabled);
        com.levviata.reflib.gui.Draw.buttonLabel(r, label, p, enabled);
    }

    /**
     * The one text field every screen draws: the shared field box (its edge turns to the focus colour while focused), the text
     * scrolled to keep the caret in view, a selection highlight, a blinking caret while focused, and a dim placeholder while
     * empty and unfocused. A screen with a single field passes {@code focused} true.
     */
    static void field(Rect r, TextEditor edit, boolean focused, String placeholder) {
        com.levviata.reflib.gui.Palette p = palette();
        com.levviata.reflib.gui.Draw.fieldBox(r, p, focused);
        fieldText(r, edit, focused, placeholder);
    }

    /** The text, selection and caret of {@link #field}, for a field that draws its own box. */
    static void fieldText(Rect r, TextEditor edit, boolean focused, String placeholder) {
        com.levviata.reflib.gui.Palette p = palette();
        net.minecraft.client.gui.FontRenderer fr = net.minecraft.client.Minecraft.getMinecraft().fontRenderer;
        String text = edit.text();
        int x = r.x() + 4;
        int y = r.y() + (r.height() - 8) / 2;
        int room = r.width() - 8;
        if (text.isEmpty() && !focused && placeholder != null) {
            fr.drawStringWithShadow(placeholder, x, y, p.fieldHint());
            return;
        }
        int caret = Math.min(edit.caret(), text.length());
        int first = 0;
        while (first < caret && fr.getStringWidth(text.substring(first, caret)) > room - 2) {
            first++;
        }
        String visible = fr.trimStringToWidth(text.substring(first), room);
        if (edit.hasSelection() && focused) {
            int s0 = Math.max(first, edit.selStart());
            int s1 = Math.min(first + visible.length(), edit.selEnd());
            if (s1 > s0) {
                Gui.drawRect(x + fr.getStringWidth(text.substring(first, s0)), r.y() + 2, x + fr.getStringWidth(text.substring(first, s1)),
                        r.y() + r.height() - 2, p.selection());
            }
        }
        fr.drawStringWithShadow(visible, x, y, p.text());
        if (focused && (System.currentTimeMillis() / 500) % 2 == 0) {
            int cx = x + fr.getStringWidth(text.substring(first, Math.max(first, caret)));
            Gui.drawRect(cx, r.y() + 2, cx + 1, r.y() + r.height() - 2, 0xFFFFFFFF);
        }
    }

    /** The small accept or cancel icon button at the end of a prompt: the icon (a glyph without one), tinted under the mouse. */
    static void promptIcon(Rect r, boolean accept, boolean hover) {
        if (hover) {
            com.levviata.reflib.gui.Draw.hoverOverlay(r);
        }
        String icon = accept ? "textures/icons/accept.png" : "textures/icons/cancel.png";
        if (!icon(LIBRARY, icon, r.x(), r.y(), 16, 16, 0xFFFFFFFF)) {
            net.minecraft.client.Minecraft.getMinecraft().fontRenderer.drawStringWithShadow(accept ? "\u2714" : "\u2718", r.x() + 4, r.y() + 4,
                    accept ? 0xFF98C600 : 0xFFFF3F27);
        }
    }

    /**
     * The scrollbar of a window's list: a recessed track with the shared thumb inside it, two pixels in from the track's edge.
     * Returns the thumb's height, which the screen needs to turn a drag on the track into a scroll offset.
     */
    static int scrollTrack(Rect t, int offset, int view, int content, boolean dragging) {
        com.levviata.reflib.gui.Draw.fill(t, Theme.chrome(0xFF2E3440));
        Rect inner = new Rect(t.x(), t.y() + 2, t.width(), Math.max(0, t.height() - 4));
        com.levviata.reflib.gui.Draw.scrollbar(inner, offset, view, content, palette(), dragging);
        return com.levviata.reflib.gui.Metrics.thumbHeight(view, content, inner.height());
    }

    /** The size of the Accept and Cancel buttons of every window. */
    static final int DIALOG_W = 65;
    static final int DIALOG_H = 20;

    /** The text colour of a hovered menu entry or dialog button label, the same everywhere. */
    static final int HOVER_TEXT = 0xFFFFFF55;

    /**
     * The Accept and Cancel buttons every editing window ends with: the shared button with the library's check or cross icon
     * (a glyph when the jar has none) and the label, which turns {@link #HOVER_TEXT} under the mouse.
     */
    static void dialogButton(Rect r, boolean accept, boolean hover) {
        vanillaButton(r, hover);
        net.minecraft.client.gui.FontRenderer fr = net.minecraft.client.Minecraft.getMinecraft().fontRenderer;
        String icon = accept ? "textures/icons/accept.png" : "textures/icons/cancel.png";
        if (!icon(LIBRARY, icon, r.x() + 4, r.y() + 2, 16, 16, 0xFFFFFFFF)) {
            fr.drawStringWithShadow(accept ? "\u2714" : "\u2718", r.x() + 8, r.y() + (r.height() - 8) / 2, accept ? 0xFF98C600 : 0xFFFF3F27);
        }
        fr.drawStringWithShadow(accept ? "Accept" : "Cancel", r.x() + 22, r.y() + (r.height() - 8) / 2, hover ? HOVER_TEXT : 0xFFFFFFFF);
    }

    /** The arrow between the parts of a heading ("Quest Book → Defaults"), written as a plain character in the labels. */
    static final char HEADING_ARROW = '\u2192';

    /** FTB's heading arrow, pixel for pixel: 7 wide and 5 tall, one pixel of the text scale per cell. */
    private static final String[] HEADING_ARROW_ROWS = {
        "....#..",
        "....##.",
        "#######",
        "....##.",
        "....#..",
    };

    /** The arrow's width plus the one pixel of space the font puts after a character. */
    static final int HEADING_ARROW_ADVANCE = 8;

    private static final int HEADING_ARROW_COLOR = 0xFFFFAA00;

    /**
     * Draws a heading, drawing each arrow in it as FTB's gold pixel arrow instead of a font character, whose shape differs
     * between Minecraft versions. The arrow stands one pixel below the top of the capitals, which centres it on them.
     */
    static void drawHeading(net.minecraft.client.gui.FontRenderer fr, String label, int x, int y, int color) {
        int cx = x;
        int start = 0;
        int at = label.indexOf(HEADING_ARROW);
        while (at >= 0) {
            String part = label.substring(start, at);
            fr.drawStringWithShadow(part, cx, y, color);
            cx += fr.getStringWidth(part);
            for (int row = 0; row < HEADING_ARROW_ROWS.length; row++) {
                String cells = HEADING_ARROW_ROWS[row];
                for (int col = 0; col < cells.length(); col++) {
                    if (cells.charAt(col) == '#') {
                        Gui.drawRect(cx + col, y + 1 + row, cx + col + 1, y + 2 + row, HEADING_ARROW_COLOR);
                    }
                }
            }
            cx += HEADING_ARROW_ADVANCE;
            start = at + 1;
            at = label.indexOf(HEADING_ARROW, start);
        }
        fr.drawStringWithShadow(label.substring(start), cx, y, color);
    }

    static int width(net.minecraft.client.gui.FontRenderer fr, String text) {
        return fr.getStringWidth(text.replace(String.valueOf(com.levviata.reflibquests.text.RichText.RAINBOW_MARK), "")
                .replace(String.valueOf(RAINBOW_END), ""));
    }

    /** Ends the rainbow colouring inside a line; the text after it is drawn normally. */
    static final char RAINBOW_END = '\uE001';

    static int rainbow(int index) {
        float hue = ((System.currentTimeMillis() % 3000L) / 3000f + index * 0.045f) % 1f;
        return java.awt.Color.HSBtoRGB(hue, 0.75f, 1f) & 0xFFFFFF;
    }

    static void drawText(net.minecraft.client.gui.FontRenderer fr, String text, int x, int y, int color, int maxWidth) {
        drawText(fr, text, x, y, color, maxWidth, true);
    }

    static void drawText(net.minecraft.client.gui.FontRenderer fr, String text, int x, int y, int color, int maxWidth, boolean shadow) {
        char mark = com.levviata.reflibquests.text.RichText.RAINBOW_MARK;
        int end = text.indexOf(RAINBOW_END);
        if (end >= 0) {
            String first = text.substring(0, end);
            drawText(fr, first, x, y, color, maxWidth, shadow);
            int used = width(fr, first);
            if (used < maxWidth) {
                drawText(fr, text.substring(end + 1), x + used, y, color, maxWidth - used, shadow);
            }
            return;
        }
        int at = text.indexOf(mark);
        if (at < 0) {
            fr.drawString(fr.trimStringToWidth(text, maxWidth), x, y, color, shadow);
            return;
        }
        String before = fr.trimStringToWidth(text.substring(0, at), maxWidth);
        fr.drawString(before, x, y, color, shadow);
        int cx = x + fr.getStringWidth(before);
        String fmt = "";
        int letter = 0;
        String rest = text.substring(at + 1).replace(String.valueOf(mark), "");
        for (int i = 0; i < rest.length() && cx - x < maxWidth; i++) {
            char c = rest.charAt(i);
            if (c == '\u00a7' && i + 1 < rest.length()) {
                char code = Character.toLowerCase(rest.charAt(i + 1));
                fmt = code == 'r' ? "" : "0123456789abcdef".indexOf(code) >= 0 ? "" : fmt + "\u00a7" + code;
                i++;
                continue;
            }
            String glyph = fmt + c;
            fr.drawString(glyph, cx, y, 0xFF000000 | rainbow(letter++), shadow);
            cx += fr.getStringWidth(glyph);
        }
    }

    static void drawTooltip(net.minecraft.client.gui.FontRenderer fr, java.util.List<String> lines, int mouseX, int mouseY, int screenW, int screenH) {
        if (lines.isEmpty()) {
            return;
        }
        drawTooltip(fr, lines, null, mouseX, mouseY, screenW, screenH);
    }

    /** Sprite size and the room it takes in front of a tooltip line; the line pitch (11) stays as it was. */
    static final int TIP_SPRITE = 9;
    static final int TIP_INDENT = TIP_SPRITE + 2;

    static boolean hasSprite(java.util.List<net.minecraft.item.ItemStack> icons, int i) {
        return icons != null && i < icons.size() && icons.get(i) != null && !icons.get(i).isEmpty();
    }

    /** Draws an item, or the picture standing in for it, at {@code size} pixels. */
    static void sprite(net.minecraft.item.ItemStack stack, float x, float y, float size) {
        if (stack == null || stack.isEmpty()) {
            return;
        }
        net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getMinecraft();
        String image = QuestText.imageOf(stack);
        if (image != null) {
            ImageCatalog.draw(mc, image, x, y, size);
            return;
        }
        if (QuestText.isMissing(stack)) {
            QuestArt.missingno(x, y, size);
            return;
        }
        net.minecraft.client.renderer.GlStateManager.pushMatrix();
        net.minecraft.client.renderer.GlStateManager.translate(x, y, 0);
        net.minecraft.client.renderer.GlStateManager.scale(size / 16f, size / 16f, 1f);
        net.minecraft.client.renderer.GlStateManager.enableDepth();
        net.minecraft.client.renderer.RenderHelper.enableGUIStandardItemLighting();
        mc.getRenderItem().renderItemAndEffectIntoGUI(stack, 0, 0);
        net.minecraft.client.renderer.RenderHelper.disableStandardItemLighting();
        net.minecraft.client.renderer.GlStateManager.disableLighting();
        net.minecraft.client.renderer.GlStateManager.disableDepth();
        net.minecraft.client.renderer.GlStateManager.popMatrix();
    }

    /** A tooltip with an item sprite in front of each line whose entry in {@code icons} is not empty. */
    static void drawTooltip(net.minecraft.client.gui.FontRenderer fr, java.util.List<String> lines, java.util.List<net.minecraft.item.ItemStack> icons,
                            int mouseX, int mouseY, int screenW, int screenH) {
        if (lines.isEmpty()) {
            return;
        }
        int w = 0;
        for (int i = 0; i < lines.size(); i++) {
            w = Math.max(w, width(fr, lines.get(i)) + (hasSprite(icons, i) ? TIP_INDENT : 0));
        }
        drawTooltipBox(fr, lines, icons, w, mouseX, mouseY, screenW, screenH);
    }

    /** A tooltip with a given inner width, which may leave room beside the text. Returns the area the text sits in. */
    static Rect drawTooltipBox(net.minecraft.client.gui.FontRenderer fr, java.util.List<String> lines, int w, int mouseX, int mouseY,
                               int screenW, int screenH) {
        return drawTooltipBox(fr, lines, null, w, mouseX, mouseY, screenW, screenH);
    }

    static Rect drawTooltipBox(net.minecraft.client.gui.FontRenderer fr, java.util.List<String> lines, java.util.List<net.minecraft.item.ItemStack> icons,
                               int w, int mouseX, int mouseY, int screenW, int screenH) {
        int h = 8 + (lines.size() - 1) * 11 + (lines.size() > 1 ? 2 : 0);
        int x = mouseX + 12;
        int y = mouseY - 12;
        if (x + w + 4 > screenW) {
            x = mouseX - 16 - w;
        }
        x = Math.max(4, x);
        if (y + h + 6 > screenH) {
            y = screenH - h - 6;
        }
        y = Math.max(4, y);
        net.minecraft.client.renderer.GlStateManager.disableLighting();
        net.minecraft.client.renderer.GlStateManager.disableDepth();
        net.minecraft.client.renderer.GlStateManager.pushMatrix();
        net.minecraft.client.renderer.GlStateManager.translate(0, 0, 300);
        Gui.drawRect(x - 3, y - 4, x + w + 3, y + h + 4, 0xF0100010);
        Gui.drawRect(x - 3, y - 3, x + w + 3, y - 2, 0x505000FF);
        Gui.drawRect(x - 3, y + h + 2, x + w + 3, y + h + 3, 0x5028007F);
        Gui.drawRect(x - 3, y - 3, x - 2, y + h + 3, 0x505000FF);
        Gui.drawRect(x + w + 2, y - 3, x + w + 3, y + h + 3, 0x5028007F);
        int ly = y;
        for (int i = 0; i < lines.size(); i++) {
            if (hasSprite(icons, i)) {
                sprite(icons.get(i), x, ly - 1, TIP_SPRITE);
                drawText(fr, lines.get(i), x + TIP_INDENT, ly, 0xFFFFFFFF, Integer.MAX_VALUE, true);
            } else {
                drawText(fr, lines.get(i), x, ly, 0xFFFFFFFF, Integer.MAX_VALUE, true);
            }
            ly += i == 0 ? 12 : 11;
        }
        net.minecraft.client.renderer.GlStateManager.popMatrix();
        net.minecraft.client.renderer.GlStateManager.enableDepth();
        return new Rect(x, y, w, h);
    }

    static void box(Rect r, int fill) {
        int t = Math.max(1, Math.min(3, (int) Math.round(Theme.number(Tok.BORDER_THICKNESS))));
        Gui.drawRect(r.x(), r.y(), r.x() + r.width(), r.y() + r.height(), Theme.color(Tok.BOX_BORDER));
        Gui.drawRect(r.x() + t, r.y() + t, r.x() + r.width() - t, r.y() + r.height() - t, fill);
    }

    /**
     * The box that holds the info glyph beside an option: a blue fill (a lighter blue when hovered) inside a darker blue rim as
     * thick as the box border.
     */
    static void infoBox(Rect r, boolean hover) {
        int t = Math.max(1, Math.min(3, (int) Math.round(Theme.number(Tok.BORDER_THICKNESS))));
        Gui.drawRect(r.x(), r.y(), r.x() + r.width(), r.y() + r.height(), chromed(Tok.INFO_RIM));
        Gui.drawRect(r.x() + t, r.y() + t, r.x() + r.width() - t, r.y() + r.height() - t,
                chromed(hover ? Tok.INFO_HOVER : Tok.INFO_FILL));
    }

    /**
     * A window in the theme's look: its texture tinted, with a title bar texture across the top {@code titleBar} pixels, or a
     * flat fill when the theme gives no texture. A window with no title bar passes 0.
     */
    static void window(Rect win, int titleBar) {
        ResourceLocation body = Theme.texture(Tok.WINDOW_TEXTURE);
        if (body != null) {
            QuestArt.tile(body, win.x(), win.y(), win.width(), win.height(), tileSize(), Theme.color(Tok.WINDOW_TINT));
        } else {
            Gui.drawRect(win.x(), win.y(), win.x() + win.width(), win.y() + win.height(), Theme.color(Tok.WINDOW_FILL));
        }
        titleBar(win, titleBar);
        if (!frame(win)) {
            outline(win, Theme.color(Tok.WINDOW_BORDER));
        }
    }

    /** The chapter panel: its own texture, with the same title bar as the windows. */
    static void sidebar(Rect r, int titleBar) {
        ResourceLocation body = Theme.texture(Tok.SIDEBAR_TEXTURE);
        if (body != null) {
            QuestArt.tile(body, r.x(), r.y(), r.width(), r.height(), tileSize(), Theme.color(Tok.SIDEBAR_TINT));
        } else {
            Gui.drawRect(r.x(), r.y(), r.x() + r.width(), r.y() + r.height(), Theme.color(Tok.WINDOW_FILL));
        }
        titleBar(r, titleBar);
    }

    private static void titleBar(Rect r, int titleBar) {
        if (titleBar <= 0) {
            return;
        }
        ResourceLocation head = Theme.texture(Tok.HEADER_TEXTURE);
        if (head != null) {
            QuestArt.tile(head, r.x(), r.y(), r.width(), titleBar, tileSize(), Theme.color(Tok.HEADER_TINT));
        } else {
            Gui.drawRect(r.x(), r.y(), r.x() + r.width(), r.y() + titleBar, Theme.color(Tok.HEADER_FILL));
        }
    }

    /** The inner area of a window that holds lists and grids: its texture, or a flat fill. */
    static void content(Rect r) {
        ResourceLocation tex = Theme.texture(Tok.CONTENT_TEXTURE);
        if (tex != null) {
            QuestArt.tile(tex, r.x(), r.y(), r.width(), r.height(), tileSize(), Theme.color(Tok.CONTENT_TINT));
        } else {
            Gui.drawRect(r.x(), r.y(), r.x() + r.width(), r.y() + r.height(), Theme.color(Tok.PANEL_FILL));
        }
    }

    private static int tileSize() {
        return 32;
    }

    /** The undo or redo button every window uses: a 20 pixel themed button holding the arrow icon, or a character when it is missing. */
    static void historyButton(Rect r, boolean hover, boolean enabled, boolean redo) {
        vanillaButton(r, hover, enabled);
        int tint = enabled ? 0xFFFFFFFF : 0x66FFFFFF;
        if (!icon(LIBRARY, "textures/icons/" + (redo ? "redo" : "undo") + ".png", r.x() + 2, r.y() + 2, 16, 16, tint)) {
            net.minecraft.client.Minecraft.getMinecraft().fontRenderer.drawStringWithShadow(redo ? ">" : "<", r.x() + 7, r.y() + 6,
                    enabled ? 0xFFFFFF : 0x777777);
        }
    }

    /**
     * One inventory slot, as a vanilla inventory draws it: the slot of the chest screen's texture (an 18 pixel square cut out of
     * it), or the whole of another texture the theme names, or a flat bevelled slot when the theme names none.
     */
    static void slot(Rect r) {
        ResourceLocation tex = Theme.texture(Tok.SLOT_TEXTURE);
        if (tex == null) {
            Gui.drawRect(r.x(), r.y(), r.x() + r.width(), r.y() + r.height(), 0xFF8B8B8B);
            bevel(r, 0xFF373737, 0xFFFFFFFF);
            return;
        }
        boolean chest = "textures/gui/container/generic_54.png".equals(tex.getPath()) && "minecraft".equals(tex.getNamespace());
        double u0 = chest ? 7 / 256.0 : 0;
        double v0 = chest ? 17 / 256.0 : 0;
        double u1 = chest ? 25 / 256.0 : 1;
        double v1 = chest ? 35 / 256.0 : 1;
        net.minecraft.client.Minecraft.getMinecraft().getTextureManager().bindTexture(tex);
        net.minecraft.client.renderer.GlStateManager.enableTexture2D();
        net.minecraft.client.renderer.GlStateManager.color(1f, 1f, 1f, 1f);
        slice(r.x(), r.y(), r.width(), r.height(), u0, v0, u1, v1);
    }

    /** The highlight of the slot under the mouse, as a vanilla inventory draws it: the 16 pixels inside the slot go translucent white. */
    static void slotHover(Rect r) {
        Gui.drawRect(r.x() + 1, r.y() + 1, r.x() + r.width() - 1, r.y() + r.height() - 1, 0x80FFFFFF);
    }

    /** The highlight of a box that is hovered whole: the translucent white covers the entire rectangle, border included. */
    static void slotHoverFull(Rect r) {
        Gui.drawRect(r.x(), r.y(), r.x() + r.width(), r.y() + r.height(), 0x80FFFFFF);
    }

    /** The 16 pixel square every closing control is: the themed button with the close icon in it. */
    static final int CLOSE_SIZE = 16;

    /**
     * The X every closing or removing control uses, as a button in the theme's button style with the close icon centred in it.
     * Where the jar has no close icon the icon is an "x" character.
     */
    static void closeButton(Rect r, boolean hover) {
        vanillaButton(r, hover);
        int s = Math.max(6, Math.min(12, Math.min(r.width(), r.height()) - 4));
        xIcon(r.x() + (r.width() - s) / 2, r.y() + (r.height() - s) / 2, s);
    }

    /** The close icon alone, {@code size} pixels, or an "x" character in its place. */
    static void xIcon(int x, int y, int size) {
        if (!questsGui("close", x, y, size, size, 0xFFFFFFFF)) {
            net.minecraft.client.gui.FontRenderer fr = net.minecraft.client.Minecraft.getMinecraft().fontRenderer;
            fr.drawStringWithShadow("x", x + (size - fr.getStringWidth("x")) / 2f, y + (size - 8) / 2f, 0xFFFF5555);
        }
    }

    /**
     * The close icon at the size of the pin icon drawn in the same {@code size} box. The cross of close.png covers 12 of its 16
     * pixels and the pin of pin.png covers 14 of 16, so the close texture is drawn 14/12 larger, centred on the box.
     */
    static void xIconLikePin(int x, int y, int size) {
        double s = size * 14.0 / 12.0;
        double off = (size - s) / 2;
        if (!questsGui("close", x + off, y + off, s, s, 0xFFFFFFFF)) {
            xIcon(x, y, size);
        }
    }

    /** The mark on the keyboard-highlighted cell or row: a glass pane that is rolled again when the highlight moves, and the themed rim. */
    static void keyHighlight(Rect r, Glass.Pick pick, int index, int rim) {
        Glass.fill(r, pick.forIndex(index), com.levviata.reflib.gui.Palette.HOVER_OVERLAY);
        com.levviata.reflib.gui.Draw.selectionRim(r, Theme.color(Tok.SELECTION_RIM), rim);
    }

    /** A frame drawn on the inside edge of {@code r}, for a panel that sits inside a window and has no room outside it. */
    static boolean frameInside(Rect r) {
        if (r.width() <= 2 * FRAME || r.height() <= 2 * FRAME) {
            return false;
        }
        return frame(new Rect(r.x() + FRAME, r.y() + FRAME, r.width() - 2 * FRAME, r.height() - 2 * FRAME));
    }

    /** A panel inside a window: a glass pane for its background and the hotbar frame on its inside edge. */
    static void glassPanel(Rect r, Glass.Pick pick) {
        Glass.fill(r, pick.pane(), Theme.color(Tok.PANEL_FILL));
        if (!frameInside(r)) {
            outline(r, Theme.color(Tok.WINDOW_BORDER));
        }
    }

    /** A right-click menu background: one glass pane stretched over the whole menu, with the same edge as a glass panel. */
    static void glassMenu(Rect r, Glass.Pick pick) {
        Glass.stretch(r, pick.pane(), Theme.color(Tok.PANEL_FILL));
        if (!frameInside(r)) {
            outline(r, Theme.color(Tok.WINDOW_BORDER));
        }
    }

    /**
     * A right-click menu background. {@code bands} are the vertical bands of the rows (a row's band also holds the separator above
     * it). A header row ({@code header[i]}) gets a pane of its own stretched over its band; the rows below a header, up to the next
     * one, share one pane tiled at its original size, the way the whole menu used to look. A menu with no header is one tiled
     * pane. The first and last band reach the top and bottom of {@code box}. The edge is the same as {@link #glassMenu}.
     */
    static void glassMenuRows(Rect box, List<int[]> bands, boolean[] header, List<Glass.Pick> picks) {
        int n = bands.size();
        int i = 0;
        while (i < n) {
            int j = i;
            if (!header[i]) {
                while (j + 1 < n && !header[j + 1]) {
                    j++;
                }
            }
            int top = i == 0 ? box.y() : bands.get(i)[0];
            int bottom = j == n - 1 ? box.y() + box.height() : bands.get(j)[1];
            Rect band = new Rect(box.x(), top, box.width(), bottom - top);
            if (header[i]) {
                Glass.stretch(band, picks.get(i).pane(), Theme.color(Tok.PANEL_FILL));
            } else {
                Glass.fill(band, picks.get(i).pane(), Theme.color(Tok.PANEL_FILL));
            }
            i = j + 1;
        }
        if (!frameInside(box)) {
            outline(box, Theme.color(Tok.WINDOW_BORDER));
        }
    }

    static void hotbarLine(int x, int y, int width, float alpha) {
        int c = 3;
        net.minecraft.client.Minecraft.getMinecraft().getTextureManager().bindTexture(new ResourceLocation("textures/gui/widgets.png"));
        net.minecraft.client.renderer.GlStateManager.enableBlend();
        net.minecraft.client.renderer.GlStateManager.color(1f, 1f, 1f, alpha);
        Gui.drawScaledCustomSizeModalRect(x, y + 1, c, 22 + 24 - c, 24 - 2 * c, c, width, c, 256, 256);
        net.minecraft.client.renderer.GlStateManager.color(1f, 1f, 1f, 1f);
    }

    /** The box of a menu or popup in the theme's look: the window texture with the box border, or the theme's popup fill. */
    static void popup(Rect r) {
        ResourceLocation body = Theme.texture(Tok.WINDOW_TEXTURE);
        if (body == null) {
            box(r, Theme.color(Tok.POPUP_FILL));
            return;
        }
        QuestArt.tile(body, r.x(), r.y(), r.width(), r.height(), tileSize(), Theme.color(Tok.WINDOW_TINT));
        outline(r, Theme.color(Tok.BOX_BORDER));
    }

    /** The side of an icon in a menu row of {@code rowHeight}: one pixel of the row stays free above and below it. */
    static int rowIcon(int rowHeight) {
        return rowHeight - 2;
    }

    static void shadow(Rect r) {
        Gui.drawRect(r.x() + 3, r.y() + 3, r.x() + r.width() + 3, r.y() + r.height() + 3, 0x2A000000);
    }

    /** Thickness of the window frame: the edge of the hotbar's selection frame. */
    static final int FRAME = 3;

    /**
     * The frame around a window, drawn just outside it: the border texture (by default the hotbar's selection frame, 24 by 24
     * with a 3 pixel edge) cut into a nine-slice. Returns false when the theme has no border texture, so the caller draws its
     * flat outline instead.
     */
    static boolean frame(Rect r) {
        ResourceLocation tex = Theme.texture(Tok.BORDER_TEXTURE);
        if (tex == null) {
            return false;
        }
        boolean widgets = "textures/gui/widgets.png".equals(tex.getPath()) && "minecraft".equals(tex.getNamespace());
        double u0 = 0;
        double v0 = widgets ? 22 / 256.0 : 0;
        double u1 = widgets ? 24 / 256.0 : 1;
        double v1 = widgets ? 46 / 256.0 : 1;
        double eu = (u1 - u0) * FRAME / 24.0;
        double ev = (v1 - v0) * FRAME / 24.0;
        int argb = Theme.color(Tok.BORDER_TINT);
        net.minecraft.client.Minecraft.getMinecraft().getTextureManager().bindTexture(tex);
        net.minecraft.client.renderer.GlStateManager.enableTexture2D();
        net.minecraft.client.renderer.GlStateManager.enableBlend();
        net.minecraft.client.renderer.GlStateManager.tryBlendFuncSeparate(
                net.minecraft.client.renderer.GlStateManager.SourceFactor.SRC_ALPHA,
                net.minecraft.client.renderer.GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                net.minecraft.client.renderer.GlStateManager.SourceFactor.ONE, net.minecraft.client.renderer.GlStateManager.DestFactor.ZERO);
        net.minecraft.client.renderer.GlStateManager.color((argb >> 16 & 255) / 255f, (argb >> 8 & 255) / 255f, (argb & 255) / 255f,
                (argb >>> 24 & 255) / 255f);
        double x = r.x();
        double y = r.y();
        double w = r.width();
        double h = r.height();
        int f = FRAME;
        slice(x - f, y - f, f, f, u0, v0, u0 + eu, v0 + ev);
        slice(x + w, y - f, f, f, u1 - eu, v0, u1, v0 + ev);
        slice(x - f, y + h, f, f, u0, v1 - ev, u0 + eu, v1);
        slice(x + w, y + h, f, f, u1 - eu, v1 - ev, u1, v1);
        slice(x, y - f, w, f, u0 + eu, v0, u1 - eu, v0 + ev);
        slice(x, y + h, w, f, u0 + eu, v1 - ev, u1 - eu, v1);
        slice(x - f, y, f, h, u0, v0 + ev, u0 + eu, v1 - ev);
        slice(x + w, y, f, h, u1 - eu, v0 + ev, u1, v1 - ev);
        net.minecraft.client.renderer.GlStateManager.color(1f, 1f, 1f, 1f);
        return true;
    }

    private static void slice(double x, double y, double w, double h, double u0, double v0, double u1, double v1) {
        net.minecraft.client.renderer.Tessellator tess = net.minecraft.client.renderer.Tessellator.getInstance();
        net.minecraft.client.renderer.BufferBuilder bb = tess.getBuffer();
        bb.begin(org.lwjgl.opengl.GL11.GL_QUADS, net.minecraft.client.renderer.vertex.DefaultVertexFormats.POSITION_TEX);
        bb.pos(x, y + h, 0).tex(u0, v1).endVertex();
        bb.pos(x + w, y + h, 0).tex(u1, v1).endVertex();
        bb.pos(x + w, y, 0).tex(u1, v0).endVertex();
        bb.pos(x, y, 0).tex(u0, v0).endVertex();
        tess.draw();
    }

    /** A theme color that, when the theme sets none, is the Minecraft theme's value moved by the theme's base color. */
    private static int chromed(Tok t) {
        return Theme.has(t.key) ? Theme.color(t) : Theme.chrome(Theme.parseColor(t.fallback, 0xFF000000));
    }

    /** The row of a category heading: the separator texture tiled behind it, or the flat fill with its border. */
    static void separator(Rect r) {
        ResourceLocation tex = Theme.texture(Tok.SEPARATOR_TEXTURE);
        if (tex != null) {
            QuestArt.tile(tex, r.x(), r.y(), r.width(), r.height(), 16, Theme.color(Tok.SEPARATOR_TINT));
            return;
        }
        Gui.drawRect(r.x(), r.y(), r.x() + r.width(), r.y() + r.height(), chromed(Tok.SEPARATOR_BORDER));
        Gui.drawRect(r.x() + 1, r.y() + 1, r.x() + r.width() - 1, r.y() + r.height() - 1, chromed(Tok.SEPARATOR_FILL));
    }

    /** The 1 pixel line under a list entry: the entry line texture, or a flat line without one. */
    static void entryLine(int x, int y, int width) {
        ResourceLocation tex = Theme.texture(Tok.ENTRY_LINE_TEXTURE);
        if (tex != null) {
            QuestArt.tile(tex, x, y, width, 1, 16, Theme.color(Tok.SEPARATOR_TINT));
            return;
        }
        Gui.drawRect(x, y, x + width, y + 1, Theme.chrome(0xFF3A3F4B));
    }

    /** A 1 pixel frame inside {@code r}: {@code light} on the top and left, {@code dark} on the bottom and right. */
    static void bevel(Rect r, int light, int dark) {
        Gui.drawRect(r.x(), r.y(), r.x() + r.width(), r.y() + 1, light);
        Gui.drawRect(r.x(), r.y(), r.x() + 1, r.y() + r.height(), light);
        Gui.drawRect(r.x(), r.y() + r.height() - 1, r.x() + r.width(), r.y() + r.height(), dark);
        Gui.drawRect(r.x() + r.width() - 1, r.y(), r.x() + r.width(), r.y() + r.height(), dark);
    }

    /** The width of a heading as {@link #drawHeading} draws it, each arrow being the pixel arrow rather than a font character. */
    static int headingWidth(net.minecraft.client.gui.FontRenderer fr, String label) {
        int w = 0;
        int start = 0;
        int at = label.indexOf(HEADING_ARROW);
        while (at >= 0) {
            w += fr.getStringWidth(label.substring(start, at)) + HEADING_ARROW_ADVANCE;
            start = at + 1;
            at = label.indexOf(HEADING_ARROW, start);
        }
        return w + fr.getStringWidth(label.substring(start));
    }

    static void outline(Rect r, int argb) {
        Gui.drawRect(r.x(), r.y(), r.x() + r.width(), r.y() + 1, argb);
        Gui.drawRect(r.x(), r.y() + r.height() - 1, r.x() + r.width(), r.y() + r.height(), argb);
        Gui.drawRect(r.x(), r.y(), r.x() + 1, r.y() + r.height(), argb);
        Gui.drawRect(r.x() + r.width() - 1, r.y(), r.x() + r.width(), r.y() + r.height(), argb);
    }
}
