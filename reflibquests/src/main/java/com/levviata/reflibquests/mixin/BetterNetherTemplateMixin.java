/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.mixin;

import net.minecraft.util.ResourceLocation;
import net.minecraft.world.gen.structure.template.Template;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.levviata.reflibquests.game.StructureRecorder;

@Pseudo
@Mixin(targets = "paulevs.betternether.structures.StructureNBT", remap = false)
public abstract class BetterNetherTemplateMixin {

    @Inject(method = "readTemplate(Lnet/minecraft/util/ResourceLocation;)Lnet/minecraft/world/gen/structure/template/Template;",
            at = @At("RETURN"), require = 0)
    private void reflibquests$nameTemplate(ResourceLocation name, CallbackInfoReturnable<Template> cir) {
        StructureRecorder.nameTemplate(cir.getReturnValue(), name);
    }
}
