/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.mixin;

import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.gen.structure.template.Template;
import net.minecraft.world.gen.structure.template.TemplateManager;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import com.levviata.reflibquests.game.StructureRecorder;

@Mixin(value = TemplateManager.class, remap = false)
public abstract class TemplateManagerMixin {

    private static final String ARGS = "(Lnet/minecraft/server/MinecraftServer;Lnet/minecraft/util/ResourceLocation;)"
            + "Lnet/minecraft/world/gen/structure/template/Template;";

    @Inject(method = {"func_189942_b" + ARGS, "get" + ARGS}, at = @At("RETURN"), require = 1)
    private void reflibquests$nameTemplate(MinecraftServer server, ResourceLocation name, CallbackInfoReturnable<Template> cir) {
        StructureRecorder.nameTemplate(cir.getReturnValue(), name);
    }
}
