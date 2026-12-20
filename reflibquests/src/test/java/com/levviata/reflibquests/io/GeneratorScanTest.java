/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.io;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;

import org.junit.jupiter.api.Test;

class GeneratorScanTest {

    private static byte[] bytes(String internalName) {
        try (InputStream in = GeneratorScanTest.class.getResourceAsStream("/" + internalName + ".class")) {
            return in == null ? null : in.readAllBytes();
        } catch (IOException ex) {
            return null;
        }
    }

    private static boolean looks(Class<?> c) {
        return GeneratorScan.looksLikeStructure(GeneratorScanTest::bytes, c.getName().replace('.', '/'));
    }

    @Test
    void templateUsersAreStructures() {
        assertTrue(looks(TemplateFixture.class));
        assertTrue(looks(PlacementFixture.class));
        assertTrue(looks(StartFixture.class));
    }

    @Test
    void nbtFileNamesCount() {
        assertTrue(looks(NbtFixture.class));
    }

    @Test
    void plainWorldCodeIsNot() {
        assertFalse(looks(OreFixture.class));
    }

    @Test
    void helpersInTheSameModAreFollowedTwoLevelsDown() {
        assertTrue(looks(ChainOne.class));
        assertFalse(looks(DeepOne.class));
    }

    @Test
    void missingClassesAreNotStructures() {
        assertFalse(GeneratorScan.looksLikeStructure(name -> null, "com/example/Nothing"));
        assertFalse(GeneratorScan.scan(new byte[] {1, 2, 3}).structural);
    }

    @Test
    void resourceGeneratorsAreLeftOut() {
        assertTrue(GeneratorScan.resourceName("WorldGenOreVeins"));
        assertTrue(GeneratorScan.resourceName("GenericOreGenerator"));
        assertTrue(GeneratorScan.resourceName("WorldGenFruitTrees"));
        assertTrue(GeneratorScan.resourceName("WorldGenLargeRocks"));
        assertTrue(GeneratorScan.resourceName("WorldGenSoilPits"));
        assertTrue(GeneratorScan.resourceName("WorldGenPixelmonTrees"));
        assertFalse(GeneratorScan.resourceName("WorldGenCustomStructures"));
        assertFalse(GeneratorScan.resourceName("WorldGenSubmarine"));
        assertFalse(GeneratorScan.resourceName("WorldGenGorgonTemple"));
        assertFalse(GeneratorScan.resourceName("ArchaeologistHouseGenerator"));
        assertFalse(GeneratorScan.resourceName("WorldGenStoreHouse"));
    }

    @Test
    void resourceTemplatesAreHiddenButBuildingsAreNot() {
        assertTrue(GeneratorScan.resourceTemplate("af_tree4"));
        assertTrue(GeneratorScan.resourceTemplate("alliumbush"));
        assertTrue(GeneratorScan.resourceTemplate("forest/Oak_Trees_2"));
        assertTrue(GeneratorScan.resourceTemplate("ore_vein"));
        assertFalse(GeneratorScan.resourceTemplate("tree_house"));
        assertFalse(GeneratorScan.resourceTemplate("treehouse"));
        assertFalse(GeneratorScan.resourceTemplate("rock_castle_2"));
        assertFalse(GeneratorScan.resourceTemplate("store"));
        assertFalse(GeneratorScan.resourceTemplate("nether_arena/arena_1"));
        assertFalse(GeneratorScan.resourceTemplate("altar1"));
    }

    @Test
    void jammedTogetherNamesAndSpeciesAreHidden() {
        assertTrue(GeneratorScan.resourceTemplate("generictreehuge"));
        assertTrue(GeneratorScan.resourceTemplate("deadtreelarge2"));
        assertTrue(GeneratorScan.resourceTemplate("birchtreebig1"));
        assertTrue(GeneratorScan.resourceTemplate("quakingaspen"));
        assertTrue(GeneratorScan.resourceTemplate("lodgepolepine"));
        assertTrue(GeneratorScan.resourceTemplate("fiberpalm"));
        assertTrue(GeneratorScan.resourceTemplate("big_cactus"));
        assertTrue(GeneratorScan.resourceTemplate("world_generator_trees"));
        assertTrue(GeneratorScan.resourceTemplate("sakura_tree_generator"));
        assertTrue(GeneratorScan.resourceTemplate("world_gen_custom_ores"));
        assertTrue(GeneratorScan.resourceTemplate("bomd_ore_gen"));
        assertTrue(GeneratorScan.resourceTemplate("jungle_log"));
        assertTrue(GeneratorScan.resourceTemplate("deadleaf"));
        assertTrue(GeneratorScan.resourceTemplate("ancient_glowshroom1"));
        assertTrue(GeneratorScan.resourceTemplate("spoul_shroom"));
        assertFalse(GeneratorScan.resourceTemplate("log_cabin"));
        assertFalse(GeneratorScan.resourceTemplate("treehouse"));
        assertFalse(GeneratorScan.resourceTemplate("treehousehuge"));
        assertFalse(GeneratorScan.resourceTemplate("streetlamp"));
        assertFalse(GeneratorScan.resourceTemplate("oak_manor"));
        assertFalse(GeneratorScan.resourceTemplate("pine_lodge_tower"));
        assertFalse(GeneratorScan.resourceTemplate("pyramidmazepath"));
        assertFalse(GeneratorScan.resourceTemplate("brickhenge"));
        assertFalse(GeneratorScan.resourceTemplate("world_gen_scattered_feature"));
    }

    @Test
    void helpersAreOnlyFollowedInsideTheModPackage() {
        assertEquals("com/bobmowzie/mowziesmobs/", GeneratorScan.prefix("com/bobmowzie/mowziesmobs/server/world/Foo"));
        assertEquals("a/b/", GeneratorScan.prefix("a/b/Foo"));
        assertEquals("", GeneratorScan.prefix("Foo"));
    }
}

class TemplateFixture {
    Object a(net.minecraft.world.gen.structure.template.Template t) {
        return t;
    }
}

class PlacementFixture {
    Object a(net.minecraft.world.gen.structure.template.PlacementSettings p) {
        return p;
    }
}

class StartFixture {
    Object a(net.minecraft.world.gen.structure.StructureStart s) {
        return s;
    }
}

class NbtFixture {
    String a() {
        return "structures/castle.nbt";
    }
}

class OreFixture {
    Object a(net.minecraft.world.World w) {
        return w;
    }
}

class ChainOne {
    Object a() {
        return new ChainTwo();
    }
}

class ChainTwo {
    Object a(net.minecraft.world.gen.structure.StructureStart s) {
        return s;
    }
}

class DeepOne {
    Object a() {
        return new DeepTwo();
    }
}

class DeepTwo {
    Object a() {
        return new DeepThree();
    }
}

class DeepThree {
    Object a() {
        return new DeepFour();
    }
}

class DeepFour {
    Object a(net.minecraft.world.gen.structure.StructureStart s) {
        return s;
    }
}
