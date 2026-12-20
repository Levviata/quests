/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.game;

import java.util.ArrayDeque;
import java.util.Collections;
import java.util.Locale;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.gen.structure.template.Template;
import net.minecraftforge.fml.common.Loader;

import com.levviata.reflibquests.io.LearnedGenerators;
import com.levviata.reflibquests.io.RecordedStructures;
import com.levviata.reflibquests.io.RegisteredStructures;

public final class StructureRecorder {

    static final int MIN_BLOCKS = 150;
    static final int MAX_SPAN = 128;

    private static final class Frame {
        final String id;
        World world;
        final boolean generic;
        boolean adopt;
        int[] box;
        int blocks;

        Frame(String id, World world, boolean generic) {
            this.id = id;
            this.world = world;
            this.generic = generic;
        }
    }

    private static final Frame NONE = new Frame(null, null, false);
    private static final ThreadLocal<ArrayDeque<Frame>> STACK = ThreadLocal.withInitial(ArrayDeque::new);
    private static final AtomicInteger OPEN = new AtomicInteger();
    private static final Map<Template, String> TEMPLATE_NAMES = Collections.synchronizedMap(new WeakHashMap<>());
    private static final Map<Class<?>, String> GENERATOR_IDS = new ConcurrentHashMap<>();

    private StructureRecorder() {}

    public static void nameTemplate(Template template, ResourceLocation name) {
        if (template != null && name != null) {
            TEMPLATE_NAMES.put(template, name.toString());
        }
    }

    public static void beginGenerator(String className, World world) {
        String id = RecordedStructures.generatorId(className);
        push(!id.isEmpty() && world instanceof WorldServer ? new Frame(id, world, false) : NONE);
    }

    public static void beginNamed(Object definition) {
        String id = "";
        try {
            id = String.valueOf(definition.getClass().getMethod("id").invoke(definition)).toLowerCase(Locale.ROOT);
        } catch (ReflectiveOperationException | RuntimeException ex) {
            id = "";
        }
        if (id.isEmpty()) {
            push(NONE);
            return;
        }
        Frame f = new Frame(id, null, false);
        f.adopt = true;
        push(f);
    }

    public static void beginForgeGenerator(Class<?> generator, World world) {
        String id = generatorIdOf(generator);
        push(!id.isEmpty() && world instanceof WorldServer ? new Frame(id, world, true) : NONE);
    }

    public static void beginTemplate(Template template, World world) {
        Frame top = STACK.get().peek();
        if (top != null && top.id != null && !top.generic) {
            push(top);
            return;
        }
        String name = TEMPLATE_NAMES.get(template);
        if (name != null && RecordedStructures.templateRecorded(name) && world instanceof WorldServer) {
            push(new Frame(RecordedStructures.group(name), world, false));
            return;
        }
        push(top != null && top.generic ? top : NONE);
    }

    public static void beginPopulate() {
        push(NONE);
    }

    public static void endPopulate() {
        Frame f;
        do {
            f = pop();
        } while (f != null && f != NONE);
    }

    public static void end() {
        Frame f = pop();
        if (f == null || f.id == null || f.box == null || STACK.get().peek() == f) {
            return;
        }
        if (f.adopt) {
            LearnedGenerators.add(f.id);
        }
        if (f.generic) {
            if (!qualifies(f.blocks, f.box)) {
                return;
            }
            LearnedGenerators.add(f.id);
        }
        StructureRecords.of((WorldServer) f.world).add(f.id, f.box);
    }

    public static void block(World world, BlockPos pos) {
        if (OPEN.get() == 0) {
            return;
        }
        Frame f = STACK.get().peek();
        if (f != null && f.adopt && f.world == null && world instanceof WorldServer) {
            f.world = world;
        }
        if (f == null || f.id == null || f.world != world) {
            return;
        }
        int x = pos.getX();
        int y = pos.getY();
        int z = pos.getZ();
        f.blocks++;
        if (f.box == null) {
            f.box = new int[] {x, y, z, x, y, z};
        } else {
            f.box[0] = Math.min(f.box[0], x);
            f.box[1] = Math.min(f.box[1], y);
            f.box[2] = Math.min(f.box[2], z);
            f.box[3] = Math.max(f.box[3], x);
            f.box[4] = Math.max(f.box[4], y);
            f.box[5] = Math.max(f.box[5], z);
        }
    }

    static boolean qualifies(int blocks, int[] box) {
        return blocks >= MIN_BLOCKS && box[3] - box[0] + 1 <= MAX_SPAN && box[5] - box[2] + 1 <= MAX_SPAN;
    }

    static String snake(String simpleName) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < simpleName.length(); i++) {
            char c = simpleName.charAt(i);
            boolean upper = Character.isUpperCase(c);
            boolean boundary = i > 0 && upper && (Character.isLowerCase(simpleName.charAt(i - 1))
                    || i + 1 < simpleName.length() && Character.isLowerCase(simpleName.charAt(i + 1)) && Character.isUpperCase(simpleName.charAt(i - 1)));
            if (boundary) {
                out.append('_');
            }
            out.append(Character.toLowerCase(c));
        }
        return out.toString().replaceAll("[^a-z0-9_]", "_").replaceAll("_+", "_");
    }

    public static String generatorIdOf(Class<?> generator) {
        return GENERATOR_IDS.computeIfAbsent(generator, StructureRecorder::generatorId);
    }

    private static String generatorId(Class<?> generator) {
        String name = generator.getName();
        String simple = generator.getSimpleName();
        if (name.startsWith("net.minecraft.") || simple.isEmpty() || generator.isAnonymousClass() || generator.isSynthetic()) {
            return "";
        }
        String owner = RegisteredStructures.ownerOf(generator, Loader.instance().getActiveModList());
        if (RecordedStructures.GENERATOR_MODS.contains(owner)) {
            return "";
        }
        String id = snake(simple);
        return owner.isEmpty() ? id : owner + ":" + id;
    }

    private static void push(Frame f) {
        STACK.get().push(f);
        OPEN.incrementAndGet();
    }

    private static Frame pop() {
        Frame f = STACK.get().poll();
        if (f != null) {
            OPEN.decrementAndGet();
        }
        return f;
    }
}
