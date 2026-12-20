/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.mixin;

import net.minecraft.world.World;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraft.world.gen.IChunkGenerator;
import net.minecraftforge.fml.common.IWorldGenerator;
import net.minecraftforge.fml.common.registry.GameRegistry;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.levviata.reflibquests.game.StructureRecorder;
import com.levviata.reflibquests.io.GeneratorScan;

@Mixin(value = GameRegistry.class, remap = false)
public abstract class GameRegistryMixin {

    private static final String METHOD = "generateWorld(IILnet/minecraft/world/World;Lnet/minecraft/world/gen/IChunkGenerator;Lnet/minecraft/world/chunk/IChunkProvider;)V";
    private static final String CALL = "Lnet/minecraftforge/fml/common/IWorldGenerator;generate"
            + "(Ljava/util/Random;IILnet/minecraft/world/World;Lnet/minecraft/world/gen/IChunkGenerator;Lnet/minecraft/world/chunk/IChunkProvider;)V";

    @Inject(method = "registerWorldGenerator(Lnet/minecraftforge/fml/common/IWorldGenerator;I)V", at = @At("HEAD"), require = 1)
    private static void reflibquests$registered(IWorldGenerator generator, int weight, CallbackInfo ci) {
        GeneratorScan.registered(generator);
    }

    @ModifyVariable(method = METHOD, at = @At(value = "INVOKE", target = CALL, shift = At.Shift.BEFORE), ordinal = 0, require = 1)
    private static IWorldGenerator reflibquests$begin(IWorldGenerator generator, int chunkX, int chunkZ, World world,
            IChunkGenerator chunkGenerator, IChunkProvider chunkProvider) {
        StructureRecorder.beginForgeGenerator(generator.getClass(), world);
        return generator;
    }

    @Inject(method = METHOD, at = @At(value = "INVOKE", target = CALL, shift = At.Shift.AFTER), require = 1)
    private static void reflibquests$end(int chunkX, int chunkZ, World world, IChunkGenerator chunkGenerator,
            IChunkProvider chunkProvider, CallbackInfo ci) {
        StructureRecorder.end();
    }
}
