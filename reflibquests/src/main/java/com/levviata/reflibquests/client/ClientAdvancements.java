/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.client;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.annotation.Nullable;

import com.levviata.reflibquests.ReflibQuestsMod;
import com.levviata.reflibquests.io.AdvancementList;
import com.levviata.reflibquests.io.Gz;
import com.levviata.reflibquests.net.QuestNet;

/** The server's advancement list as last received. Asked for again each time a selector opens. */
public final class ClientAdvancements {

    private static List<AdvancementList.Info> list = List.of();
    private static final Map<String, AdvancementList.Info> BY_ID = new HashMap<>();
    private static int version;

    private ClientAdvancements() {}

    public static void onList(byte[] packed) {
        try {
            set(AdvancementList.read(Gz.unpack(packed)));
        } catch (IllegalArgumentException ex) {
            ReflibQuestsMod.LOGGER.error("Could not read the advancement list from the server: {}", ex.getMessage());
        }
    }

    static void request() {
        QuestNet.requestAdvancements();
    }

    private static long lastAutoRequest;

    /** Asks for the list when none has arrived yet, at most every few seconds. The server only sends it to players who can edit. */
    static void requestIfMissing() {
        if (!list.isEmpty() || !ClientQuests.canEdit()) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now - lastAutoRequest < 5000) {
            return;
        }
        lastAutoRequest = now;
        request();
    }

    static List<AdvancementList.Info> list() {
        return list;
    }

    /** A stored id as the server writes it: {@code minecraft:} is added when there is no namespace. */
    static String fullId(String id) {
        return id.isEmpty() || id.contains(":") ? id : "minecraft:" + id;
    }

    @Nullable
    static AdvancementList.Info get(String id) {
        return BY_ID.get(fullId(id));
    }

    /** Changes whenever a new list arrives. */
    static int version() {
        return version;
    }

    static void clear() {
        set(List.of());
    }

    private static void set(List<AdvancementList.Info> received) {
        list = List.copyOf(received);
        BY_ID.clear();
        for (AdvancementList.Info a : list) {
            BY_ID.put(a.id(), a);
        }
        version++;
    }
}
