/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.mixin;

import java.util.Random;

import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.levviata.reflibquests.game.StructureRecorder;

@Pseudo
@Mixin(targets = {
        "com.github.alexthe666.iceandfire.world.gen.WorldGenFireDragonRoosts",
        "com.github.alexthe666.iceandfire.world.gen.WorldGenIceDragonRoosts",
        "com.github.alexthe666.iceandfire.world.gen.WorldGenFireDragonCave",
        "com.github.alexthe666.iceandfire.world.gen.WorldGenIceDragonCave",
        "com.github.alexthe666.iceandfire.world.gen.WorldGenCyclopsCave",
        "com.github.alexthe666.iceandfire.world.gen.WorldGenHydraCave",
        "com.github.alexthe666.iceandfire.world.gen.WorldGenGorgonTemple",
        "com.github.alexthe666.iceandfire.world.gen.WorldGenMausoleum",
        "com.github.alexthe666.iceandfire.world.gen.WorldGenMyrmexHive",
        "com.github.alexthe666.iceandfire.world.gen.WorldGenSirenIsland",
        "com.github.alexthe666.iceandfire.world.gen.WorldGenDreadRuin",
        "com.github.alexthe666.iceandfire.world.village.MapGenSnowVillage",
        "com.github.alexthe666.iceandfire.world.village.MapGenPixieVillage",
        "lykrast.defiledlands.common.world.feature.WorldGenConjuringAltar",
        "lykrast.defiledlands.common.world.feature.WorldGenDungeonsDefiled",
        "com.legacy.wasteland.world.biome.decorations.gen.WorldGenOasis",
        "com.legacy.wasteland.world.biome.decorations.gen.ruins.WorldGenSurvivalTent",
        "com.legacy.wasteland.world.biome.decorations.gen.ruins.WorldGenRuinedRuins",
        "com.legacy.wasteland.world.biome.decorations.gen.ruins.WorldGenTreeHouse",
        "com.legacy.wasteland.world.biome.decorations.gen.ruins.WorldGenCivilizationRuins"}, remap = false)
public abstract class FeatureGeneratorMixin {

    private static final String ARGS = "(Lnet/minecraft/world/World;Ljava/util/Random;Lnet/minecraft/util/math/BlockPos;)Z";

    @Inject(method = {"func_180709_b" + ARGS, "generate" + ARGS}, at = @At("HEAD"), require = 0)
    private void reflibquests$generateStarts(World world, Random rand, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        StructureRecorder.beginGenerator(((Object) this).getClass().getName(), world);
    }

    @Inject(method = {"func_180709_b" + ARGS, "generate" + ARGS}, at = @At("RETURN"), require = 0)
    private void reflibquests$generateEnds(World world, Random rand, BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        StructureRecorder.end();
    }
}
