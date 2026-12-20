/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.mixin;

import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.gen.structure.template.ITemplateProcessor;
import net.minecraft.world.gen.structure.template.PlacementSettings;
import net.minecraft.world.gen.structure.template.Template;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import com.levviata.reflibquests.game.StructureRecorder;

@Mixin(value = Template.class, remap = false)
public abstract class TemplateMixin {

    private static final String ARGS = "(Lnet/minecraft/world/World;Lnet/minecraft/util/math/BlockPos;"
            + "Lnet/minecraft/world/gen/structure/template/ITemplateProcessor;Lnet/minecraft/world/gen/structure/template/PlacementSettings;I)V";

    @Inject(method = {"func_189960_a" + ARGS, "addBlocksToWorld" + ARGS}, at = @At("HEAD"), require = 1)
    private void reflibquests$placeStarts(World world, BlockPos pos, ITemplateProcessor processor, PlacementSettings settings, int flags, CallbackInfo ci) {
        StructureRecorder.beginTemplate((Template) (Object) this, world);
    }

    @Inject(method = {"func_189960_a" + ARGS, "addBlocksToWorld" + ARGS}, at = @At("RETURN"), require = 1)
    private void reflibquests$placeEnds(World world, BlockPos pos, ITemplateProcessor processor, PlacementSettings settings, int flags, CallbackInfo ci) {
        StructureRecorder.end();
    }
}
