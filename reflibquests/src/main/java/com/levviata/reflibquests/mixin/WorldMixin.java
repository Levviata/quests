/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.mixin;

import net.minecraft.block.state.IBlockState;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.levviata.reflibquests.game.StructureRecorder;

@Mixin(value = World.class, remap = false)
public abstract class WorldMixin {

    @Inject(method = {
            "func_180501_a(Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/block/state/IBlockState;I)Z",
            "setBlockState(Lnet/minecraft/util/math/BlockPos;Lnet/minecraft/block/state/IBlockState;I)Z"},
            at = @At("RETURN"), require = 1)
    private void reflibquests$recordBlock(BlockPos pos, IBlockState state, int flags, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ()) {
            StructureRecorder.block((World) (Object) this, pos);
        }
    }
}
