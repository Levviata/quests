/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.client;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.Tessellator;
import net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

import org.lwjgl.opengl.GL11;

import com.levviata.reflib.api.assets.SuppliedAssets;
import com.levviata.reflibquests.ReflibQuestsMod;
import com.levviata.reflibquests.model.Definitions.Quest;

@SideOnly(Side.CLIENT)
final class QuestArt {

    static final String DOMAIN = "ftbquests";

    private static final Map<String, Boolean> EXISTS = new HashMap<>();

    private QuestArt() {}

    static boolean available() {
        return SuppliedAssets.isPresent(ReflibQuestsMod.ID);
    }

    static boolean has(String path) {
        return EXISTS.computeIfAbsent(path, p -> SuppliedAssets.read(DOMAIN, p) != null);
    }

    static String shapeName(com.levviata.reflibquests.model.QuestBook book,
                            com.levviata.reflibquests.model.Definitions.Chapter chapter, Quest q) {
        String s = q.shape == null ? "" : q.shape.toLowerCase(Locale.ROOT);
        String preset = com.levviata.reflibquests.model.Presets.shape(book, q).toLowerCase(Locale.ROOT);
        if (!preset.isEmpty()) {
            s = preset;
        }
        if (s.isEmpty() || s.equals("default")) {
            s = chapter == null || chapter.defaultQuestShape == null ? "" : chapter.defaultQuestShape.toLowerCase(Locale.ROOT);
        }
        if (s.isEmpty() || s.equals("default")) {
            s = book.settings.getString("default_quest_shape", "").toLowerCase(Locale.ROOT);
        }
        return s.isEmpty() || s.equals("default") ? "circle" : s;
    }

    static String shapeName(Quest q) {
        String s = q.shape == null ? "" : q.shape.toLowerCase(Locale.ROOT);
        return s.isEmpty() || s.equals("default") ? "circle" : s;
    }

    static boolean hasShape(String name) {
        return available() && has("textures/shapes/" + name + "/background.png") && has("textures/shapes/" + name + "/outline.png");
    }

    static ResourceLocation shapeTexture(String name, String layer) {
        return new ResourceLocation(DOMAIN, "textures/shapes/" + name + "/" + layer + ".png");
    }

    static boolean hasGui(String name) {
        return available() && has("textures/gui/" + name + ".png");
    }

    static ResourceLocation guiTexture(String name) {
        return new ResourceLocation(DOMAIN, "textures/gui/" + name + ".png");
    }

    private static final ResourceLocation TILES = new ResourceLocation("ftblibrary", "textures/gui/background_squares.png");
    static final ResourceLocation DIRT = new ResourceLocation("textures/gui/options_background.png");
    static final ResourceLocation STONE = new ResourceLocation("textures/blocks/stone.png");
    static final ResourceLocation GRASS = new ResourceLocation("textures/blocks/grass_top.png");
    static final ResourceLocation DIRT_BLOCK = new ResourceLocation("textures/blocks/dirt.png");
    private static Boolean tilesAvailable;

    static void background(com.levviata.reflib.gui.Rect r) {
        if (tilesAvailable == null) {
            tilesAvailable = available() && SuppliedAssets.read("ftblibrary", "textures/gui/background_squares.png") != null;
        }

        ResourceLocation tex = Theme.texture(com.levviata.reflibquests.theme.Tok.MAP_TEXTURE);
        if (tex != null) {
            tile(tex, r.x(), r.y(), r.width(), r.height(), 32, Theme.color(com.levviata.reflibquests.theme.Tok.MAP_TINT));
        } else {
            net.minecraft.client.gui.Gui.drawRect(r.x(), r.y(), r.x() + r.width(), r.y() + r.height(), Theme.color(com.levviata.reflibquests.theme.Tok.MAP_FILL));
        }
    }

    static void tile(ResourceLocation texture, double x, double y, double w, double h, int tileSize, int argb) {
        Minecraft.getMinecraft().getTextureManager().bindTexture(texture);
        GlStateManager.enableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        GlStateManager.color((argb >> 16 & 255) / 255f, (argb >> 8 & 255) / 255f, (argb & 255) / 255f, (argb >>> 24 & 255) / 255f);
        double u = w / tileSize;
        double v = h / tileSize;
        Tessellator tess = Tessellator.getInstance();
        BufferBuilder bb = tess.getBuffer();
        bb.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);
        bb.pos(x, y + h, 0).tex(0, v).endVertex();
        bb.pos(x + w, y + h, 0).tex(u, v).endVertex();
        bb.pos(x + w, y, 0).tex(u, 0).endVertex();
        bb.pos(x, y, 0).tex(0, 0).endVertex();
        tess.draw();
        GlStateManager.color(1f, 1f, 1f, 1f);
    }

    static void quad(ResourceLocation texture, double x, double y, double w, double h, int argb) {
        quad(texture, x, y, w, h, argb, false);
    }

    static void quad(ResourceLocation texture, double x, double y, double w, double h, int argb, boolean smooth) {
        Minecraft.getMinecraft().getTextureManager().bindTexture(texture);
        if (smooth) {
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        }
        GlStateManager.enableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        GlStateManager.color((argb >> 16 & 255) / 255f, (argb >> 8 & 255) / 255f, (argb & 255) / 255f, (argb >>> 24 & 255) / 255f);
        Tessellator tess = Tessellator.getInstance();
        BufferBuilder bb = tess.getBuffer();
        bb.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);
        bb.pos(x, y + h, 0).tex(0, 1).endVertex();
        bb.pos(x + w, y + h, 0).tex(1, 1).endVertex();
        bb.pos(x + w, y, 0).tex(1, 0).endVertex();
        bb.pos(x, y, 0).tex(0, 0).endVertex();
        tess.draw();
        GlStateManager.color(1f, 1f, 1f, 1f);
    }

    static boolean taskFluid(net.minecraftforge.fluids.Fluid fluid, double x, double y, double size) {
        if (fluid == QuestText.ENERGY_ICON && energy(x, y, size, 0xFFFFFFFF)) {
            return true;
        }
        if (fluid == null || !fluid(fluid.getStill(), x, y, size, fluid.getColor())) {
            return false;
        }
        if (fluid != QuestText.ENERGY_ICON) {
            tank(x, y, size);
        }
        return true;
    }

    /** The Forge Energy icon from the FTB Quests assets: the empty bar texture with the full one over it. False when the assets are not supplied. */
    static boolean energy(double x, double y, double size, int argb) {
        if (!Ui.has(Ui.QUESTS, "textures/tasks/fe_empty.png") || !Ui.has(Ui.QUESTS, "textures/tasks/fe_full.png")) {
            return false;
        }
        Ui.icon(Ui.QUESTS, "textures/tasks/fe_empty.png", x, y, size, size, argb);
        Ui.icon(Ui.QUESTS, "textures/tasks/fe_full.png", x, y, size, size, argb);
        return true;
    }

    static boolean tank(double x, double y, double size) {
        return Ui.icon(Ui.QUESTS, "textures/tasks/tank.png", x, y, size, size, 0xFFFFFFFF);
    }

    static boolean fluid(ResourceLocation still, double x, double y, double size, int argb) {
        if (still == null) {
            return false;
        }
        net.minecraft.client.renderer.texture.TextureMap map = Minecraft.getMinecraft().getTextureMapBlocks();
        net.minecraft.client.renderer.texture.TextureAtlasSprite sprite = map.getAtlasSprite(still.toString());
        if (sprite == null || sprite == map.getMissingSprite()) {
            return false;
        }
        Minecraft.getMinecraft().getTextureManager().bindTexture(net.minecraft.client.renderer.texture.TextureMap.LOCATION_BLOCKS_TEXTURE);
        GlStateManager.enableTexture2D();
        GlStateManager.enableBlend();
        GlStateManager.tryBlendFuncSeparate(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE_MINUS_SRC_ALPHA,
                GlStateManager.SourceFactor.ONE, GlStateManager.DestFactor.ZERO);
        GlStateManager.color((argb >> 16 & 255) / 255f, (argb >> 8 & 255) / 255f, (argb & 255) / 255f, (argb >>> 24 & 255) / 255f);
        Tessellator tess = Tessellator.getInstance();
        BufferBuilder bb = tess.getBuffer();
        bb.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);
        bb.pos(x, y + size, 0).tex(sprite.getMinU(), sprite.getMaxV()).endVertex();
        bb.pos(x + size, y + size, 0).tex(sprite.getMaxU(), sprite.getMaxV()).endVertex();
        bb.pos(x + size, y, 0).tex(sprite.getMaxU(), sprite.getMinV()).endVertex();
        bb.pos(x, y, 0).tex(sprite.getMinU(), sprite.getMinV()).endVertex();
        tess.draw();
        GlStateManager.color(1f, 1f, 1f, 1f);
        return true;
    }

    /** Draws the game's missing texture, the one a model without a texture gets. */
    static void missingno(double x, double y, double size) {
        net.minecraft.client.renderer.texture.TextureAtlasSprite sprite = Minecraft.getMinecraft().getTextureMapBlocks().getMissingSprite();
        Minecraft.getMinecraft().getTextureManager().bindTexture(net.minecraft.client.renderer.texture.TextureMap.LOCATION_BLOCKS_TEXTURE);
        GlStateManager.disableLighting();
        GlStateManager.enableTexture2D();
        GlStateManager.color(1f, 1f, 1f, 1f);
        Tessellator tess = Tessellator.getInstance();
        BufferBuilder bb = tess.getBuffer();
        bb.begin(GL11.GL_QUADS, DefaultVertexFormats.POSITION_TEX);
        bb.pos(x, y + size, 0).tex(sprite.getMinU(), sprite.getMaxV()).endVertex();
        bb.pos(x + size, y + size, 0).tex(sprite.getMaxU(), sprite.getMaxV()).endVertex();
        bb.pos(x + size, y, 0).tex(sprite.getMaxU(), sprite.getMinV()).endVertex();
        bb.pos(x, y, 0).tex(sprite.getMinU(), sprite.getMinV()).endVertex();
        tess.draw();
    }
}
