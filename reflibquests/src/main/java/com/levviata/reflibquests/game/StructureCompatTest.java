/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.game;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.UUID;

import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.GameType;
import net.minecraft.world.WorldServer;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.IChunkProvider;
import net.minecraftforge.common.DimensionManager;
import net.minecraftforge.common.util.ITeleporter;

import com.levviata.reflibquests.ReflibQuestsMod;
import com.levviata.reflibquests.io.Structures;

public final class StructureCompatTest {

    private static final int PER_MOD = 3;
    private static final int DEFAULT_RADIUS = 40;
    private static final long SLICE_NANOS = 30_000_000L;
    private static final double STEP = 0.5;
    private static final int HOLD_TICKS = 240;
    private static final int[] DIMENSIONS = {0, -1, 1};
    private static final String[] SIZES = {"small", "medium", "big"};
    private static final ITeleporter STAY = (world, entity, yaw) -> {};

    private record Found(int dimension, int[] box) {
        long volume() {
            return (long) (box[3] - box[0] + 1) * (box[4] - box[1] + 1) * (box[5] - box[2] + 1);
        }
    }

    private static final class Target {
        final String mod;
        final String id;
        final String size;
        final Found found;
        String questId = "";
        String taskId = "";
        String result = "";
        String proof = "";

        Target(String mod, String id, String size, Found found) {
            this.mod = mod;
            this.id = id;
            this.size = size;
            this.found = found;
        }
    }

    private enum Phase { SCAN, TELEPORT, MOVE, HOLD }

    private static final class Run {
        final UUID player;
        final int radius;
        Collection<String> only = Set.of();
        String worldType = "";
        final Map<String, List<String>> byMod = new TreeMap<>();
        final Map<String, Found> found = new HashMap<>();
        final List<Target> targets = new ArrayList<>();
        Phase phase = Phase.SCAN;
        int dimIndex;
        int cx;
        int cz;
        long generated;
        long startedAt = System.currentTimeMillis();
        int targetIndex;

        GameType gameType;
        int dimension;
        double x;
        double y;
        double z;
        float yaw;
        float pitch;
        boolean allowFlying;
        boolean flying;

        double startX;
        double startY;
        double startZ;
        double endX;
        double endY;
        double endZ;
        boolean startProbe;
        boolean startBox;
        int tick;
        int probeTick = -1;
        int boxTick = -1;
        int taskTick = -1;
        int[] probeAt;
        int[] boxAt;
        int attempts;
        int rad;
        boolean primed;

        Run(UUID player, int radius) {
            this.player = player;
            this.radius = radius;
            this.cx = -radius;
            this.cz = -radius;
        }
    }

    private static Run run;

    private StructureCompatTest() {}

    public static boolean running() {
        return run != null;
    }

    public static String start(MinecraftServer server, QuestServer qs, EntityPlayerMP player, int radius, Collection<String> onlyMods) {
        if (run != null) {
            return "A structure test is already running; use /rquests test_structures stop";
        }
        if (qs.isProgressionPaused(player.getUniqueID())) {
            return "Quest progression is paused for you; unpause it first";
        }
        Run r = new Run(player.getUniqueID(), radius);
        r.only = new HashSet<>(onlyMods);
        for (Structures.Structure s : Structures.all()) {
            String id = s.id().toLowerCase(Locale.ROOT);
            int colon = id.indexOf(':');
            String mod = colon < 0 ? "unknown" : id.substring(0, colon);
            if (mod.equals("hbm") || !onlyMods.isEmpty() && !onlyMods.contains(mod)) {
                continue;
            }
            r.byMod.computeIfAbsent(mod, k -> new ArrayList<>()).add(id);
        }
        if (r.byMod.isEmpty()) {
            return "No structures to test";
        }
        r.worldType = player.world.getWorldType().getName();
        r.gameType = player.interactionManager.getGameType();
        r.dimension = player.dimension;
        r.x = player.posX;
        r.y = player.posY;
        r.z = player.posZ;
        r.yaw = player.rotationYaw;
        r.pitch = player.rotationPitch;
        r.allowFlying = player.capabilities.allowFlying;
        r.flying = player.capabilities.isFlying;
        run = r;
        int total = r.byMod.values().stream().mapToInt(List::size).sum();
        if (!r.worldType.equalsIgnoreCase("default") && !r.worldType.equalsIgnoreCase("largeBiomes")) {
            say(player, "WARNING: the overworld world type is '" + r.worldType + "'. Its terrain generator can replace vanilla and biome-based mod structures, so many overworld ones will not exist. Use a Default world for a full test.");
        }
        say(player, "Structure test started: " + total + " structures in " + r.byMod.size() + " mods, scanning " + (2 * radius + 1) + "x" + (2 * radius + 1) + " chunks per dimension");
        return null;
    }

    public static String stop(MinecraftServer server) {
        if (run == null) {
            return "No structure test is running";
        }
        restore(server, run);
        run = null;
        return null;
    }

    public static void tick(MinecraftServer server) {
        Run r = run;
        if (r == null) {
            return;
        }
        QuestServer qs = QuestServer.get();
        EntityPlayerMP player = server.getPlayerList().getPlayerByUUID(r.player);
        if (qs == null || player == null) {
            ReflibQuestsMod.LOGGER.warn("Structure test stopped: the player or the quests are gone");
            run = null;
            return;
        }
        try {
            switch (r.phase) {
                case SCAN -> scan(server, qs, r, player);
                case TELEPORT -> teleport(server, qs, r, player);
                case MOVE -> move(server, qs, r, player);
                case HOLD -> hold(server, qs, r, player);
            }
        } catch (RuntimeException | LinkageError ex) {
            ReflibQuestsMod.LOGGER.error("Structure test failed", ex);
            say(player, "Structure test crashed: " + ex);
            restore(server, r);
            run = null;
        }
    }

    private static WorldServer world(MinecraftServer server, int dimension) {
        try {
            if (DimensionManager.getWorld(dimension) == null) {
                DimensionManager.initDimension(dimension);
            }
            return DimensionManager.getWorld(dimension);
        } catch (RuntimeException ex) {
            return null;
        }
    }

    private static void scan(MinecraftServer server, QuestServer qs, Run r, EntityPlayerMP player) {
        if (r.dimIndex >= DIMENSIONS.length) {
            build(qs, r, player);
            return;
        }
        WorldServer w = world(server, DIMENSIONS[r.dimIndex]);
        if (w == null) {
            r.dimIndex++;
            r.primed = false;
            r.cx = -r.rad;
            r.cz = -r.rad;
            return;
        }
        if (!r.primed) {
            r.primed = true;
            r.rad = w.provider.getDimension() == 0 ? r.radius : Math.min(200, r.radius * 3);
            r.cx = -r.rad;
            r.cz = -r.rad;
            merge(r);
            prime(r, w);
            if (satisfied(r)) {
                r.dimIndex = DIMENSIONS.length;
                return;
            }
        }
        long end = System.nanoTime() + SLICE_NANOS;
        while (System.nanoTime() < end) {
            if (r.cz > r.rad) {
                evaluate(r, w);
                r.dimIndex = satisfied(r) ? DIMENSIONS.length : r.dimIndex + 1;
                r.primed = false;
                r.cx = -r.rad;
                r.cz = -r.rad;
                say(player, "Scanned dimension " + w.provider.getDimension() + ": " + r.found.size() + " structures found so far");
                return;
            }
            w.getChunk(r.cx, r.cz);
            r.generated++;
            if (++r.cx > r.rad) {
                r.cx = -r.rad;
                endRow(w, r, player);
                r.cz++;
                if (r.cz % 10 == 0) {
                    say(player, "dimension " + w.provider.getDimension() + " row " + (r.cz + r.rad) + "/" + (2 * r.rad + 1) + ", found " + r.found.size());
                }
                break;
            }
        }
    }

    private static void merge(Run r) {
        for (Structures.Structure st : Structures.all()) {
            String id = st.id().toLowerCase(Locale.ROOT);
            int colon = id.indexOf(':');
            String mod = colon < 0 ? "unknown" : id.substring(0, colon);
            if (mod.equals("hbm") || !r.only.isEmpty() && !r.only.contains(mod)) {
                continue;
            }
            List<String> list = r.byMod.computeIfAbsent(mod, k -> new ArrayList<>());
            if (!list.contains(id)) {
                list.add(id);
            }
        }
    }

    private static void prime(Run r, WorldServer w) {
        evaluate(r, w);
        boolean located = false;
        for (List<String> ids : r.byMod.values()) {
            for (String id : ids) {
                String name = TaskTracker.structureName(id);
                if (name.isEmpty() || r.found.containsKey(id)) {
                    continue;
                }
                BlockPos at;
                try {
                    at = w.findNearestStructure(name, BlockPos.ORIGIN, false);
                } catch (RuntimeException ex) {
                    at = null;
                }
                if (at == null) {
                    continue;
                }
                for (int dx = -3; dx <= 3; dx++) {
                    for (int dz = -3; dz <= 3; dz++) {
                        w.getChunk((at.getX() >> 4) + dx, (at.getZ() >> 4) + dz);
                    }
                }
                located = true;
            }
        }
        if (located) {
            evaluate(r, w);
        }
    }

    private static void writeMap(MinecraftServer server, Run r) {
        StringBuilder out = new StringBuilder();
        for (Map.Entry<String, Found> e : new TreeMap<>(r.found).entrySet()) {
            int[] b = e.getValue().box();
            out.append(e.getKey()).append('\t').append(e.getValue().dimension()).append('\t')
                    .append(b[0]).append(',').append(b[1]).append(',').append(b[2]).append(" -> ")
                    .append(b[3]).append(',').append(b[4]).append(',').append(b[5]).append('\t').append(e.getValue().volume()).append('\n');
        }
        File file = new File(server.getDataDirectory(), "reflibquests_structure_map.txt");
        try {
            Files.writeString(file.toPath(), out.toString(), StandardCharsets.UTF_8);
        } catch (IOException ex) {
            ReflibQuestsMod.LOGGER.warn("Could not write {}: {}", file, ex.toString());
        }
    }

    private static void endRow(WorldServer w, Run r, EntityPlayerMP player) {
        IChunkProvider provider = w.getChunkProvider();
        int behind = r.cz - 3;
        if (w.provider.getDimension() == player.dimension) {
            int pcx = player.chunkCoordX;
            int pcz = player.chunkCoordZ;
            for (int x = -r.rad; x <= r.rad; x++) {
                if (Math.abs(x - pcx) > 12 || Math.abs(behind - pcz) > 12) {
                    Chunk c = ((net.minecraft.world.gen.ChunkProviderServer) provider).getLoadedChunk(x, behind);
                    if (c != null) {
                        ((net.minecraft.world.gen.ChunkProviderServer) provider).queueUnload(c);
                    }
                }
            }
        } else {
            for (int x = -r.rad; x <= r.rad; x++) {
                Chunk c = ((net.minecraft.world.gen.ChunkProviderServer) provider).getLoadedChunk(x, behind);
                if (c != null) {
                    ((net.minecraft.world.gen.ChunkProviderServer) provider).queueUnload(c);
                }
            }
        }
        evaluate(r, w);
        if (satisfied(r)) {
            r.cz = r.rad;
        }
    }

    private static void evaluate(Run r, WorldServer w) {
        com.levviata.reflibquests.game.RecurrentComplexData.learn(w);
        for (List<String> ids : r.byMod.values()) {
            if (modFound(r, ids) >= Math.min(PER_MOD, ids.size())) {
                continue;
            }
            for (String id : ids) {
                if (r.found.containsKey(id)) {
                    continue;
                }
                List<int[]> boxes = StructureProbe.boxes(w, id);
                if (!boxes.isEmpty()) {
                    r.found.put(id, new Found(w.provider.getDimension(), boxes.get(0)));
                }
            }
        }
    }

    private static int modFound(Run r, List<String> ids) {
        int n = 0;
        for (String id : ids) {
            if (r.found.containsKey(id)) {
                n++;
            }
        }
        return n;
    }

    private static boolean satisfied(Run r) {
        for (List<String> ids : r.byMod.values()) {
            if (modFound(r, ids) < Math.min(PER_MOD, ids.size())) {
                return false;
            }
        }
        return true;
    }

    private static void build(QuestServer qs, Run r, EntityPlayerMP player) {
        for (Map.Entry<String, List<String>> e : r.byMod.entrySet()) {
            List<String> foundIds = new ArrayList<>();
            List<String> missing = new ArrayList<>();
            for (String id : e.getValue()) {
                (r.found.containsKey(id) ? foundIds : missing).add(id);
            }
            foundIds.sort(Comparator.comparingLong(id -> r.found.get(id).volume()));
            List<String> picked = new ArrayList<>();
            if (foundIds.size() <= PER_MOD) {
                picked.addAll(foundIds);
            } else {
                picked.add(foundIds.get(0));
                picked.add(foundIds.get(foundIds.size() / 2));
                picked.add(foundIds.get(foundIds.size() - 1));
            }
            for (int i = 0; i < picked.size(); i++) {
                String size = picked.size() == 1 ? "small" : SIZES[Math.min(2, i * 2 / Math.max(1, picked.size() - 1))];
                r.targets.add(new Target(e.getKey(), picked.get(i), size, r.found.get(picked.get(i))));
            }
            missing.sort(Comparator.naturalOrder());
            for (int i = 0; i < missing.size() && picked.size() + i < PER_MOD; i++) {
                r.targets.add(new Target(e.getKey(), missing.get(i), "unknown", null));
            }
        }
        List<String> ids = new ArrayList<>();
        for (Target t : r.targets) {
            ids.add(t.id);
        }
        Map<String, String[]> made = qs.generateStructureTests(ids);
        for (Target t : r.targets) {
            String[] q = made.get(t.id);
            if (q != null) {
                t.questId = q[0];
                t.taskId = q[1];
            }
        }
        writeMap(player.getServer(), r);
        say(player, "Quests generated for " + made.size() + " structures; walking in now");
        r.phase = Phase.TELEPORT;
    }

    private static boolean contains(int[] box, int x, int y, int z) {
        return x >= box[0] && x <= box[3] && y >= box[1] && y <= box[4] && z >= box[2] && z <= box[5];
    }

    private static Target current(Run r) {
        return r.targetIndex < r.targets.size() ? r.targets.get(r.targetIndex) : null;
    }

    private static void teleport(MinecraftServer server, QuestServer qs, Run r, EntityPlayerMP player) {
        Target t = current(r);
        if (t == null) {
            finish(server, qs, r, player);
            return;
        }
        if (t.found == null) {
            t.result = "NOT_FOUND";
            t.proof = "no instance generated in the scanned area (" + r.radius + " chunks overworld, " + Math.min(200, r.radius * 3) + " nether and end) of world type " + r.worldType + diagnose(server, r, t);
            r.targetIndex++;
            return;
        }
        if (t.taskId.isEmpty()) {
            t.result = "SETUP_FAILED";
            t.proof = "the quest could not be created";
            r.targetIndex++;
            return;
        }
        WorldServer w = world(server, t.found.dimension());
        if (w == null) {
            t.result = "SETUP_FAILED";
            t.proof = "dimension " + t.found.dimension() + " is not available";
            r.targetIndex++;
            return;
        }
        int[] b = t.found.box();
        double cx = (b[0] + b[3] + 1) / 2.0;
        double cz = (b[2] + b[5] + 1) / 2.0;
        double cy = b[1] + (b[4] - b[1]) / 2.0 + 0.5;
        double width = b[3] - b[0] + 1;
        double depth = b[5] - b[2] + 1;
        double reach = Math.sqrt(width * width + depth * depth) / 2 + 16 + 24 * (r.attempts / 8);
        double[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {0.7071, 0.7071}, {-0.7071, 0.7071}, {0.7071, -0.7071}, {-0.7071, -0.7071}};
        double[] d = dirs[r.attempts % dirs.length];
        double sx = cx + d[0] * reach;
        double sz = cz + d[1] * reach;
        BlockPos start = new BlockPos(Math.floor(sx), Math.floor(cy), Math.floor(sz));
        boolean probe = StructureProbe.inside(w, t.id, start);
        boolean box = contains(b, start.getX(), start.getY(), start.getZ());
        if ((probe || box) && r.attempts < 40) {
            r.attempts++;
            return;
        }
        r.attempts = 0;
        r.startX = sx;
        r.startY = cy;
        r.startZ = sz;
        r.endX = cx;
        r.endY = cy;
        r.endZ = cz;
        r.startProbe = probe;
        r.startBox = box;
        r.tick = 0;
        r.probeTick = -1;
        r.boxTick = -1;
        r.taskTick = -1;
        r.probeAt = null;
        r.boxAt = null;
        if (player.dimension != t.found.dimension()) {
            player.changeDimension(t.found.dimension(), STAY);
            player = server.getPlayerList().getPlayerByUUID(r.player);
            if (player == null) {
                return;
            }
        }
        player.setGameType(GameType.CREATIVE);
        player.capabilities.allowFlying = true;
        player.capabilities.isFlying = true;
        player.sendPlayerAbilities();
        w.getChunk(start.getX() >> 4, start.getZ() >> 4);
        w.getChunk((int) Math.floor(cx) >> 4, (int) Math.floor(cz) >> 4);
        float yaw = (float) (Math.toDegrees(Math.atan2(-(cx - sx), cz - sz)));
        player.connection.setPlayerLocation(sx, cy, sz, yaw, 0);
        r.phase = Phase.MOVE;
    }

    private static void move(MinecraftServer server, QuestServer qs, Run r, EntityPlayerMP player) {
        Target t = current(r);
        r.tick++;
        double dx = r.endX - player.posX;
        double dy = r.endY - player.posY;
        double dz = r.endZ - player.posZ;
        double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (dist <= STEP) {
            player.setPositionAndUpdate(r.endX, r.endY, r.endZ);
            r.phase = Phase.HOLD;
            r.tick = 0;
        } else {
            player.setPositionAndUpdate(player.posX + dx / dist * STEP, player.posY + dy / dist * STEP, player.posZ + dz / dist * STEP);
        }
        observe(qs, r, player, t);
    }

    private static void hold(MinecraftServer server, QuestServer qs, Run r, EntityPlayerMP player) {
        Target t = current(r);
        r.tick++;
        observe(qs, r, player, t);
        if (r.taskTick >= 0 || r.tick >= HOLD_TICKS) {
            conclude(qs, r, player, t);
            r.targetIndex++;
            r.phase = Phase.TELEPORT;
        }
    }

    private static void observe(QuestServer qs, Run r, EntityPlayerMP player, Target t) {
        int x = (int) Math.floor(player.posX);
        int y = (int) Math.floor(player.posY);
        int z = (int) Math.floor(player.posZ);
        if (r.probeTick < 0 && StructureProbe.inside((WorldServer) player.world, t.id, new BlockPos(x, y, z))) {
            r.probeTick = r.tick;
            r.probeAt = new int[] {x, y, z};
        }
        if (r.boxTick < 0 && contains(t.found.box(), x, y, z)) {
            r.boxTick = r.tick;
            r.boxAt = new int[] {x, y, z};
        }
        if (r.taskTick < 0 && qs.progressOf(player).taskProgress(t.taskId) > 0) {
            r.taskTick = r.tick;
        }
    }

    private static void conclude(QuestServer qs, Run r, EntityPlayerMP player, Target t) {
        int x = (int) Math.floor(player.posX);
        int y = (int) Math.floor(player.posY);
        int z = (int) Math.floor(player.posZ);
        boolean centerBox = contains(t.found.box(), x, y, z);
        boolean questDone = qs.progressOf(player).completedQuests().contains(t.questId);
        boolean taskDone = r.taskTick >= 0;
        boolean outsideStart = !r.startProbe && !r.startBox;
        String edge = r.probeAt != null && r.boxAt != null && r.probeTick < r.boxTick ? " (the task counted " + (r.boxTick - r.probeTick) + " ticks before the player crossed the box; it checks a circle around the box)" : "";
        if (!outsideStart) {
            t.result = "SETUP_FAILED";
        } else if (r.probeTick < 0) {
            t.result = "FAIL_PROBE_NEVER_INSIDE";
        } else if (!taskDone) {
            t.result = "FAIL_TASK_NOT_COMPLETED";
        } else if (!centerBox) {
            t.result = "FAIL_END_OUTSIDE_BOX";
        } else {
            t.result = "PASS";
        }
        int[] b = t.found.box();
        t.proof = "dim=" + t.found.dimension()
                + " box=[" + b[0] + "," + b[1] + "," + b[2] + " -> " + b[3] + "," + b[4] + "," + b[5] + "]"
                + " start=(" + (int) r.startX + "," + (int) r.startY + "," + (int) r.startZ + ") startOutside(probe=" + !r.startProbe + ", box=" + !r.startBox + ")"
                + " probeEntry=" + at(r.probeAt, r.probeTick) + " boxEntry=" + at(r.boxAt, r.boxTick)
                + " taskTick=" + (r.taskTick < 0 ? "never" : String.valueOf(r.taskTick)) + " questComplete=" + questDone
                + " endInBox=" + centerBox + edge + (t.result.equals("PASS") ? "" : live(qs, player, t));
        ReflibQuestsMod.LOGGER.info("[structure test] {} {} {}: {}", t.result, t.mod, t.id, t.proof);
        say(player, t.result + "  " + t.id + " (" + t.size + ")");
    }

    private static String live(QuestServer qs, EntityPlayerMP player, Target t) {
        WorldServer w = (WorldServer) player.world;
        com.levviata.reflibquests.model.Definitions.Quest quest = qs.book().quest(t.questId);
        boolean can = quest != null && com.levviata.reflibquests.model.QuestRules.canProgress(qs.book(), qs.progressOf(player), quest);
        return " live(probeNow=" + StructureProbe.inside(w, t.id, player.getPosition()) + ", boxes=" + StructureProbe.boxes(w, t.id).size()
                + ", dim=" + w.provider.getDimension() + ", canProgress=" + can + ", paused=" + qs.isProgressionPaused(player.getUniqueID()) + ")";
    }

    private static String diagnose(MinecraftServer server, Run r, Target t) {
        String mod = t.mod;
        boolean loaded = net.minecraftforge.fml.common.Loader.isModLoaded(mod);
        Set<String> recorded = new java.util.TreeSet<>();
        for (int dim : DIMENSIONS) {
            WorldServer w = DimensionManager.getWorld(dim);
            if (w != null) {
                for (String id : StructureRecords.of(w).ids()) {
                    if (id.startsWith(mod + ":")) {
                        recorded.add(id);
                    }
                }
            }
        }
        return "; modLoaded=" + loaded + " recordedForMod=" + recorded.size() + (recorded.isEmpty() ? "" : " " + recorded.stream().limit(5).toList());
    }

    private static String at(int[] pos, int tick) {
        return pos == null ? "never" : "(" + pos[0] + "," + pos[1] + "," + pos[2] + ")@" + tick;
    }

    private static void finish(MinecraftServer server, QuestServer qs, Run r, EntityPlayerMP player) {
        restore(server, r);
        Map<String, int[]> perMod = new TreeMap<>();
        Set<String> failing = new HashSet<>();
        StringBuilder file = new StringBuilder();
        file.append("Structure compatibility test, world type ").append(r.worldType).append(", ").append(r.generated).append(" chunks generated, ")
                .append((System.currentTimeMillis() - r.startedAt) / 1000).append(" s\n\n");
        for (Target t : r.targets) {
            int[] c = perMod.computeIfAbsent(t.mod, k -> new int[2]);
            c[1]++;
            if (t.result.equals("PASS")) {
                c[0]++;
            } else {
                failing.add(t.mod);
            }
            file.append(t.result).append('\t').append(t.mod).append('\t').append(t.id).append('\t').append(t.size).append('\t').append(t.proof).append('\n');
        }
        int pass = 0;
        for (Target t : r.targets) {
            if (t.result.equals("PASS")) {
                pass++;
            }
        }
        file.append("\n").append(pass).append('/').append(r.targets.size()).append(" passed\n");
        File out = new File(server.getDataDirectory(), "reflibquests_structure_test.txt");
        try {
            Files.writeString(out.toPath(), file.toString(), StandardCharsets.UTF_8);
        } catch (IOException ex) {
            ReflibQuestsMod.LOGGER.warn("Could not write {}: {}", out, ex.toString());
        }
        say(player, "Structure test done: " + pass + "/" + r.targets.size() + " passed. Full proof in " + out.getName());
        for (Map.Entry<String, int[]> e : perMod.entrySet()) {
            say(player, (e.getValue()[0] == e.getValue()[1] ? "OK    " : "FAIL  ") + e.getKey() + " " + e.getValue()[0] + "/" + e.getValue()[1]);
        }
        for (Target t : r.targets) {
            if (!t.result.equals("PASS")) {
                say(player, t.result + "  " + t.id + (t.proof.isEmpty() ? "" : "  " + t.proof));
            }
        }
        run = null;
    }

    private static void restore(MinecraftServer server, Run r) {
        EntityPlayerMP player = server.getPlayerList().getPlayerByUUID(r.player);
        if (player == null) {
            return;
        }
        if (player.dimension != r.dimension) {
            player.changeDimension(r.dimension, STAY);
            player = server.getPlayerList().getPlayerByUUID(r.player);
            if (player == null) {
                return;
            }
        }
        player.setGameType(r.gameType);
        player.capabilities.allowFlying = r.allowFlying;
        player.capabilities.isFlying = r.flying;
        player.sendPlayerAbilities();
        player.connection.setPlayerLocation(r.x, r.y, r.z, r.yaw, r.pitch);
    }

    private static void say(EntityPlayerMP player, String text) {
        player.sendMessage(new TextComponentString(text));
        ReflibQuestsMod.LOGGER.info("[structure test] {}", text);
    }
}
