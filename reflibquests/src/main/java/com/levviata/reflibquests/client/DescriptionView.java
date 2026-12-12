/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.client;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;

import javax.imageio.ImageIO;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.entity.item.EntityPainting;
import net.minecraft.util.ResourceLocation;

import org.lwjgl.opengl.GL11;

import com.levviata.reflibquests.text.RichText;
import com.levviata.reflibquests.text.RichText.Click;
import com.levviata.reflibquests.text.RichText.Element;
import com.levviata.reflibquests.text.RichText.Image;
import com.levviata.reflibquests.text.RichText.Line;
import com.levviata.reflibquests.text.RichText.Page;
import com.levviata.reflibquests.text.RichText.Span;

final class DescriptionView {

    static final int LINE = 10;
    private static final int LINK_COLOR = 0x7FB2FF;
    private static final int TEXT_COLOR = 0xFFFFFF;

    record Op(String text, int x, int y, int width, int color, Click click, boolean rainbow, String hover, Object owner) {}

    interface LinkSink {
        void accept(int[] box, Click click, String hover);
    }

    record Img(String texture, int x, int y, int w, int h) {}

    record Layout(List<Op> ops, List<Img> images, int height, int pages) {}

    private static List<String> cachedEntries;
    private static int cachedPage = -1;
    private static int cachedWidth = -1;
    private static Layout cached;
    private static final Map<String, Boolean> TEXTURE_EXISTS = new HashMap<>();
    private static final Map<String, Frames> FRAMES = new HashMap<>();

    /**
     * How a texture is cut into frames: the picture is {@code imageW x imageH}, one frame {@code frameW x frameH}, and
     * {@code index}/{@code ticks} give the frames in the order they play and how long each one stays (in ticks).
     * A texture that does not animate has a single frame that is the whole picture.
     */
    record Frames(int imageW, int imageH, int frameW, int frameH, int cols, int[] index, int[] ticks, int cycle, boolean interpolate) {}

    private DescriptionView() {}

    static Layout layout(FontRenderer fr, List<String> entries, int page, int width) {
        if (cached != null && entries == cachedEntries && page == cachedPage && width == cachedWidth) {
            return cached;
        }
        List<Page> pages = RichText.parse(entries);
        int index = Math.max(0, Math.min(pages.size() - 1, page));
        List<Op> ops = new ArrayList<>();
        List<Img> images = new ArrayList<>();
        int y = 0;
        List<Line> pageLines = pages.get(index).lines();
        int lastLine = pageLines.size() - 1;
        while (lastLine >= 0 && pageLines.get(lastLine).blank()) {
            lastLine--;
        }
        for (Line line : pageLines.subList(0, lastLine + 1)) {
            if (line.blank()) {
                y += LINE;
                continue;
            }
            if (line.elements().get(0) instanceof Image image) {
                int[] size = imageSize(image, width);
                int x = switch (image.align()) {
                    case LEFT -> 0;
                    case RIGHT -> width - size[0];
                    case CENTER -> (width - size[0]) / 2;
                };
                images.add(new Img(image.texture(), x, y, size[0], size[1]));
                y += size[1] + 4;
                continue;
            }
            int x = 0;
            for (Element element : line.elements()) {
                if (!(element instanceof Span span)) {
                    continue;
                }
                String prefix = prefix(span);
                int color = span.rgb() != RichText.NO_COLOR ? span.rgb() : TEXT_COLOR;
                for (String word : words(span.text())) {
                    String shown = word;
                    int ww = fr.getStringWidth(prefix + shown);
                    if (x > 0 && x + ww > width) {
                        y += LINE;
                        x = 0;
                        shown = stripLeading(word);
                        ww = fr.getStringWidth(prefix + shown);
                    }
                    if (!shown.isEmpty()) {
                        ops.add(new Op(prefix + shown, x, y, ww, color, span.click(), span.rainbow(), span.hover(), span));
                        x += ww;
                    }
                }
            }
            y += LINE;
        }
        cachedEntries = entries;
        cachedPage = page;
        cachedWidth = width;
        cached = new Layout(List.copyOf(ops), List.copyOf(images), y, pages.size());
        return cached;
    }

    static void draw(FontRenderer fr, Layout layout, int x, int y, int mouseX, int mouseY, LinkSink links) {
        for (Img img : layout.images()) {
            drawImage(fr, img, x + img.x(), y + img.y());
        }
        Object hoveredLink = null;
        for (Op op : layout.ops()) {
            if (op.click() != null && mouseX >= x + op.x() && mouseX < x + op.x() + op.width()
                    && mouseY >= y + op.y() && mouseY < y + op.y() + LINE) {
                hoveredLink = op.owner();
            }
        }
        for (Op op : layout.ops()) {
            boolean glint = op.click() != null && hoveredLink != null && op.owner() == hoveredLink;
            if (op.rainbow()) {
                Ui.drawText(fr, com.levviata.reflibquests.text.RichText.RAINBOW_MARK + op.text(), x + op.x(), y + op.y(), 0xFFFFFFFF, Integer.MAX_VALUE);
            } else {
                fr.drawString(op.text(), x + op.x(), y + op.y(), 0xFF000000 | (glint ? 0xFFFF6B : op.color()));
            }
            if (op.click() != null || !op.hover().isEmpty()) {
                links.accept(new int[] {x + op.x(), y + op.y(), op.width(), LINE}, op.click(), op.hover());
            }
        }
    }

    private static final ResourceLocation PAINTING_SHEET = new ResourceLocation("textures/painting/paintings_kristoffer_zetterstrand.png");

    /** The painting an image id names, or null when the id is a texture file of its own or names no painting. */
    private static EntityPainting.EnumArt paintingOf(String texture) {
        EntityPainting.EnumArt art = ImageCatalog.paintingOf(texture);
        if (art == null) {
            return null;
        }
        try {
            return textureExists(Minecraft.getMinecraft(), new ResourceLocation(texture)) ? null : art;
        } catch (RuntimeException ex) {
            return art;
        }
    }

    /** The size a picture has when its tag gives no size: a painting's own size, or one frame of the texture. Null when unknown. */
    static int[] originalSize(String texture) {
        EntityPainting.EnumArt art = paintingOf(texture);
        if (art != null) {
            return new int[] {art.sizeX, art.sizeY};
        }
        Frames frames = framesOf(texture);
        return frames == null ? null : new int[] {frames.frameW(), frames.frameH()};
    }

    private static Frames framesOf(String texture) {
        if (!FRAMES.containsKey(texture)) {
            FRAMES.put(texture, readFrames(texture));
        }
        return FRAMES.get(texture);
    }

    private static Frames readFrames(String texture) {
        Minecraft mc = Minecraft.getMinecraft();
        ResourceLocation loc;
        try {
            loc = new ResourceLocation(texture);
        } catch (RuntimeException ex) {
            return null;
        }
        int w;
        int h;
        try (InputStream in = mc.getResourceManager().getResource(loc).getInputStream()) {
            BufferedImage image = ImageIO.read(in);
            if (image == null) {
                return null;
            }
            w = image.getWidth();
            h = image.getHeight();
        } catch (IOException | RuntimeException ex) {
            return null;
        }
        Frames whole = new Frames(w, h, w, h, 1, new int[] {0}, new int[] {1}, 1, false);
        JsonObject anim = readAnimation(mc, loc);
        int frameW = w;
        int frameH = w;
        if (anim != null) {
            try {
                int metaW = intOf(anim, "width", -1);
                int metaH = intOf(anim, "height", -1);
                frameW = metaW > 0 ? metaW : w;
                frameH = metaH > 0 ? metaH : metaW > 0 ? metaW : frameW;
            } catch (RuntimeException ex) {
                anim = null;
            }
        }
        boolean strip = anim != null || h >= 2 * w && h % w == 0;
        if (!strip || frameW < 1 || frameH < 1 || frameW > w || frameH > h) {
            return whole;
        }
        int cols = w / frameW;
        int total = cols * (h / frameH);
        if (total < 2) {
            return whole;
        }
        List<Integer> index = new ArrayList<>();
        List<Integer> ticks = new ArrayList<>();
        boolean interpolate = false;
        try {
            int frameTime = Math.max(1, intOf(anim, "frametime", 1));
            interpolate = anim != null && anim.has("interpolate") && anim.get("interpolate").isJsonPrimitive()
                    && anim.get("interpolate").getAsBoolean();
            if (anim != null && anim.has("frames") && anim.get("frames").isJsonArray()) {
                JsonArray list = anim.getAsJsonArray("frames");
                for (JsonElement e : list) {
                    int i = -1;
                    int t = frameTime;
                    if (e.isJsonPrimitive()) {
                        i = e.getAsInt();
                    } else if (e.isJsonObject()) {
                        i = intOf(e.getAsJsonObject(), "index", -1);
                        t = Math.max(1, intOf(e.getAsJsonObject(), "time", frameTime));
                    }
                    if (i >= 0 && i < total) {
                        index.add(i);
                        ticks.add(t);
                    }
                }
            }
            if (index.isEmpty()) {
                for (int i = 0; i < total; i++) {
                    index.add(i);
                    ticks.add(frameTime);
                }
            }
        } catch (RuntimeException ex) {
            index.clear();
            ticks.clear();
            interpolate = false;
            for (int i = 0; i < total; i++) {
                index.add(i);
                ticks.add(1);
            }
        }
        int[] order = new int[index.size()];
        int[] length = new int[index.size()];
        int cycle = 0;
        for (int i = 0; i < order.length; i++) {
            order[i] = index.get(i);
            length[i] = ticks.get(i);
            cycle += length[i];
        }
        return new Frames(w, h, frameW, frameH, cols, order, length, cycle, interpolate);
    }

    private static JsonObject readAnimation(Minecraft mc, ResourceLocation loc) {
        ResourceLocation meta = new ResourceLocation(loc.getResourceDomain(), loc.getResourcePath() + ".mcmeta");
        try (InputStream in = mc.getResourceManager().getResource(meta).getInputStream();
                Reader reader = new InputStreamReader(in, StandardCharsets.UTF_8)) {
            JsonElement root = new JsonParser().parse(reader);
            if (root.isJsonObject() && root.getAsJsonObject().has("animation") && root.getAsJsonObject().get("animation").isJsonObject()) {
                return root.getAsJsonObject().getAsJsonObject("animation");
            }
        } catch (IOException | RuntimeException ex) {
            return null;
        }
        return null;
    }

    private static int intOf(JsonObject o, String key, int fallback) {
        return o != null && o.has(key) && o.get(key).isJsonPrimitive() ? o.get(key).getAsInt() : fallback;
    }

    /** Draws the frame that is showing now, and for an interpolated animation the next one fading in over it. */
    private static void drawFrames(Minecraft mc, ResourceLocation loc, Frames f, int x, int y, int w, int h) {
        mc.getTextureManager().bindTexture(loc);
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        double pos = (System.currentTimeMillis() / 50.0) % f.cycle();
        int k = 0;
        double start = 0;
        while (k < f.index().length - 1 && pos >= start + f.ticks()[k]) {
            start += f.ticks()[k];
            k++;
        }
        drawFrame(f, f.index()[k], x, y, w, h, 1f);
        if (f.interpolate() && f.index().length > 1) {
            drawFrame(f, f.index()[(k + 1) % f.index().length], x, y, w, h, (float) ((pos - start) / f.ticks()[k]));
        }
        GlStateManager.color(1f, 1f, 1f, 1f);
        GlStateManager.disableBlend();
    }

    private static void drawFrame(Frames f, int frame, int x, int y, int w, int h, float alpha) {
        GlStateManager.color(1f, 1f, 1f, alpha);
        Gui.drawScaledCustomSizeModalRect(x, y, (frame % f.cols()) * f.frameW(), (frame / f.cols()) * f.frameH(), f.frameW(), f.frameH(),
                w, h, f.imageW(), f.imageH());
    }

    private static void drawImage(FontRenderer fr, Img img, int x, int y) {
        Minecraft mc = Minecraft.getMinecraft();
        ResourceLocation loc;
        try {
            loc = new ResourceLocation(img.texture());
        } catch (RuntimeException ex) {
            loc = null;
        }
        EntityPainting.EnumArt art = paintingOf(img.texture());
        Frames frames = art == null && loc != null ? framesOf(img.texture()) : null;
        if (art != null) {
            mc.getTextureManager().bindTexture(PAINTING_SHEET);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
            GlStateManager.enableBlend();
            GlStateManager.color(1f, 1f, 1f, 1f);
            Gui.drawScaledCustomSizeModalRect(x, y, art.offsetX, art.offsetY, art.sizeX, art.sizeY, img.w(), img.h(), 256, 256);
            GlStateManager.disableBlend();
        } else if (frames != null) {
            drawFrames(mc, loc, frames, x, y, img.w(), img.h());
        } else if (loc != null && textureExists(mc, loc)) {
            mc.getTextureManager().bindTexture(loc);
            GlStateManager.enableBlend();
            GlStateManager.color(1f, 1f, 1f, 1f);
            Gui.drawScaledCustomSizeModalRect(x, y, 0, 0, 1, 1, img.w(), img.h(), 1, 1);
            GlStateManager.disableBlend();
        } else {
            Gui.drawRect(x, y, x + img.w(), y + img.h(), 0x66000000);
            Gui.drawRect(x, y, x + img.w(), y + 1, Theme.chrome(0xFF555566));
            Gui.drawRect(x, y + img.h() - 1, x + img.w(), y + img.h(), Theme.chrome(0xFF555566));
            Gui.drawRect(x, y, x + 1, y + img.h(), Theme.chrome(0xFF555566));
            Gui.drawRect(x + img.w() - 1, y, x + img.w(), y + img.h(), Theme.chrome(0xFF555566));
            String name = img.texture().substring(img.texture().lastIndexOf('/') + 1);
            fr.drawString(fr.trimStringToWidth(name, img.w() - 6), x + 3, y + img.h() / 2 - 4, 0x888899);
        }
    }

    static boolean textureExists(Minecraft mc, ResourceLocation loc) {
        return TEXTURE_EXISTS.computeIfAbsent(loc.toString(), k -> {
            try (java.io.Closeable ignored = mc.getResourceManager().getResource(loc).getInputStream()) {
                return true;
            } catch (java.io.IOException | RuntimeException ex) {
                return false;
            }
        });
    }

    static void clearCaches() {
        TEXTURE_EXISTS.clear();
        FRAMES.clear();
        cached = null;
    }

    /** The tag's size, with whatever it leaves out taken from the texture's original size (or its proportions); 100 when that is unknown. */
    private static int[] imageSize(Image image, int panelWidth) {
        int[] original = image.width() > 0 && image.height() > 0 ? null : originalSize(image.texture());
        double w = image.width();
        double h = image.height();
        if (w <= 0 && h <= 0) {
            w = original == null ? 100 : original[0];
            h = original == null ? 100 : original[1];
        } else if (w <= 0) {
            w = original == null ? 100 : h * original[0] / original[1];
        } else if (h <= 0) {
            h = original == null ? 100 : w * original[1] / original[0];
        }
        if (image.fit() || w > panelWidth) {
            h = h * panelWidth / w;
            w = panelWidth;
        }
        return new int[] {Math.max(1, (int) Math.round(w)), Math.max(1, (int) Math.round(h))};
    }

    static String prefix(Span s) {
        StringBuilder sb = new StringBuilder();
        if (s.bold()) sb.append("§l");
        if (s.italic()) sb.append("§o");
        if (s.underline() || s.click() != null) sb.append("§n");
        if (s.strike()) sb.append("§m");
        if (s.obfuscated()) sb.append("§k");
        return sb.toString();
    }

    private static List<String> words(String text) {
        List<String> out = new ArrayList<>();
        int start = 0;
        for (int i = 0; i < text.length(); i++) {
            if (text.charAt(i) == ' ') {
                int end = i + 1;
                while (end < text.length() && text.charAt(end) == ' ') {
                    end++;
                }
                out.add(text.substring(start, end));
                start = end;
                i = end - 1;
            }
        }
        if (start < text.length()) {
            out.add(text.substring(start));
        }
        return out;
    }

    private static String stripLeading(String s) {
        int i = 0;
        while (i < s.length() && s.charAt(i) == ' ') {
            i++;
        }
        return s.substring(i);
    }
}
