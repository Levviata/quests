/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.client;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import javax.imageio.ImageIO;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.ModContainer;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

@SideOnly(Side.CLIENT)
final class ModLogos {

    static final int SIZE = 32;

    private static final Map<String, ResourceLocation> LOADED = new HashMap<>();
    private static Map<String, ModContainer> mods;

    private ModLogos() {}

    /** The logo of a mod as a texture of {@link #SIZE} square, or null when the mod declares none that can be read. */
    static ResourceLocation of(String modId) {
        if (modId == null || modId.isEmpty()) {
            return null;
        }
        String key = modId.toLowerCase(Locale.ROOT);
        if (LOADED.containsKey(key)) {
            return LOADED.get(key);
        }
        ResourceLocation texture = null;
        try {
            ModContainer mod = container(key);
            BufferedImage image = mod == null ? null : read(mod.getSource(), mod.getMetadata().logoFile);
            if (image != null) {
                texture = Minecraft.getMinecraft().getTextureManager()
                        .getDynamicTextureLocation("reflibquests_modlogo_" + key.replaceAll("[^a-z0-9_]", "_"), new DynamicTexture(fit(image)));
            }
        } catch (RuntimeException | LinkageError ex) {
            texture = null;
        }
        LOADED.put(key, texture);
        return texture;
    }

    private static synchronized ModContainer container(String lowerId) {
        if (mods == null) {
            mods = new HashMap<>();
            for (Map.Entry<String, ModContainer> e : Loader.instance().getIndexedModList().entrySet()) {
                mods.put(e.getKey().toLowerCase(Locale.ROOT), e.getValue());
            }
        }
        return mods.get(lowerId);
    }

    static BufferedImage read(File source, String logoFile) {
        if (source == null || logoFile == null) {
            return null;
        }
        String path = logoFile.replace('\\', '/');
        while (path.startsWith("/")) {
            path = path.substring(1);
        }
        if (path.isEmpty() || path.contains("..")) {
            return null;
        }
        try {
            byte[] data = null;
            if (source.isDirectory()) {
                File file = new File(source, path);
                data = file.isFile() ? Files.readAllBytes(file.toPath()) : null;
            } else if (source.isFile()) {
                try (ZipFile zip = new ZipFile(source)) {
                    ZipEntry entry = zip.getEntry(path);
                    if (entry != null) {
                        try (InputStream in = zip.getInputStream(entry)) {
                            data = in.readAllBytes();
                        }
                    }
                }
            }
            return data == null ? null : ImageIO.read(new ByteArrayInputStream(data));
        } catch (IOException | RuntimeException ex) {
            return null;
        }
    }

    static BufferedImage fit(BufferedImage image) {
        BufferedImage out = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
        double scale = Math.min((double) SIZE / image.getWidth(), (double) SIZE / image.getHeight());
        int w = Math.max(1, (int) Math.round(image.getWidth() * scale));
        int h = Math.max(1, (int) Math.round(image.getHeight() * scale));
        BufferedImage source = image;
        while (source.getWidth() > w * 2 || source.getHeight() > h * 2) {
            source = scaled(source, Math.max(w, source.getWidth() / 2), Math.max(h, source.getHeight() / 2));
        }
        Graphics2D g = out.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g.drawImage(source, (SIZE - w) / 2, (SIZE - h) / 2, w, h, null);
        } finally {
            g.dispose();
        }
        return out;
    }

    private static BufferedImage scaled(BufferedImage image, int w, int h) {
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        try {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.drawImage(image, 0, 0, w, h, null);
        } finally {
            g.dispose();
        }
        return out;
    }
}
