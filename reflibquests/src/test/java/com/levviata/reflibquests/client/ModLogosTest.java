/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ModLogosTest {

    private static byte[] png(int w, int h, Color color) throws IOException {
        BufferedImage image = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int x = 0; x < w; x++) {
            for (int y = 0; y < h; y++) {
                image.setRGB(x, y, color.getRGB());
            }
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(image, "png", out);
        return out.toByteArray();
    }

    @Test
    void readsLogoFromJarWithOrWithoutLeadingSlash(@TempDir Path dir) throws IOException {
        File jar = dir.resolve("mod.jar").toFile();
        try (OutputStream file = Files.newOutputStream(jar.toPath()); ZipOutputStream zip = new ZipOutputStream(file)) {
            zip.putNextEntry(new ZipEntry("assets/mod/logo.png"));
            zip.write(png(8, 8, Color.RED));
            zip.closeEntry();
        }
        assertNotNull(ModLogos.read(jar, "assets/mod/logo.png"));
        assertNotNull(ModLogos.read(jar, "/assets/mod/logo.png"));
        assertNull(ModLogos.read(jar, "assets/mod/other.png"));
        assertNull(ModLogos.read(jar, ""));
        assertNull(ModLogos.read(jar, "../logo.png"));
    }

    @Test
    void readsLogoFromFolder(@TempDir Path dir) throws IOException {
        Files.write(dir.resolve("logo.png"), png(4, 4, Color.BLUE));
        assertNotNull(ModLogos.read(dir.toFile(), "logo.png"));
        assertNull(ModLogos.read(dir.toFile(), "missing.png"));
        assertNull(ModLogos.read(null, "logo.png"));
    }

    @Test
    void wideLogosAreCenteredAndKeepTheirShape() {
        BufferedImage wide = new BufferedImage(64, 16, BufferedImage.TYPE_INT_ARGB);
        for (int x = 0; x < 64; x++) {
            for (int y = 0; y < 16; y++) {
                wide.setRGB(x, y, 0xFFFF0000);
            }
        }
        BufferedImage out = ModLogos.fit(wide);
        assertEquals(ModLogos.SIZE, out.getWidth());
        assertEquals(ModLogos.SIZE, out.getHeight());
        assertEquals(0xFF, out.getRGB(16, 16) >>> 24);
        assertEquals(0, out.getRGB(16, 2) >>> 24);
        assertEquals(0, out.getRGB(16, 29) >>> 24);
    }

    @Test
    void hugeLogosShrinkToTheSameSize() {
        BufferedImage huge = new BufferedImage(1024, 1024, BufferedImage.TYPE_INT_ARGB);
        BufferedImage out = ModLogos.fit(huge);
        assertEquals(ModLogos.SIZE, out.getWidth());
        assertEquals(ModLogos.SIZE, out.getHeight());
    }
}
