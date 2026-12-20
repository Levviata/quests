/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.mixin;

import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.gen.IChunkGenerator;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.levviata.reflibquests.game.StructureRecorder;

@Mixin(value = Chunk.class, remap = false)
public abstract class ChunkMixin {

    private static final String POPULATE_SRG = "func_186034_a(Lnet/minecraft/world/gen/IChunkGenerator;)V";
    private static final String POPULATE = "populate(Lnet/minecraft/world/gen/IChunkGenerator;)V";

    @Inject(method = {POPULATE_SRG, POPULATE}, at = @At("HEAD"), require = 1)
    private void reflibquests$populateStarts(IChunkGenerator generator, CallbackInfo ci) {
        StructureRecorder.beginPopulate();
    }

    @Inject(method = {POPULATE_SRG, POPULATE}, at = @At("RETURN"), require = 1)
    private void reflibquests$populateEnds(IChunkGenerator generator, CallbackInfo ci) {
        StructureRecorder.endPopulate();
    }
}
