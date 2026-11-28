/*
 * Copyright (c) 2026 Levviata
 * SPDX-License-Identifier: LGPL-2.1-only
 */

package com.levviata.reflibquests.model;

import com.levviata.reflib.api.data.DataNode;
import com.levviata.reflibquests.model.Definitions.Chapter;
import com.levviata.reflibquests.model.Definitions.ChapterImage;
import com.levviata.reflibquests.model.Definitions.Quest;
import com.levviata.reflibquests.model.Definitions.QuestLink;

/** The Z position of pictures, which they share with quests: higher draws on top, and quests win ties. */
public final class ImageDepth {

    public static final double LIMIT = 1000;

    private ImageDepth() {}

    public static double of(ChapterImage image) {
        return image.raw().getDouble("z", 0);
    }

    /**
     * Gives every picture without a Z position one from its old ordering. A chapter's old values are moved down
     * together, just far enough that none is above 0 or above any quest, so they keep their order and stay under the
     * quests. Pictures that already have a Z position keep it. The old ordering is dropped afterwards: only
     * {@link #forExport} writes it.
     */
    public static void upgrade(QuestBook book) {
        for (Chapter c : book.chapters()) {
            double top = Double.NEGATIVE_INFINITY;
            for (ChapterImage image : c.images) {
                if (!image.raw().has("z")) {
                    top = Math.max(top, image.raw().getInt("order", 0));
                }
            }
            double floor = 0;
            for (Quest q : c.quests) {
                floor = Math.min(floor, q.z);
            }
            for (QuestLink link : c.links) {
                Quest q = book.quest(link.linkedQuest());
                floor = q == null ? floor : Math.min(floor, q.z);
            }
            double down = Math.max(0, top - floor);
            for (int i = 0; i < c.images.size(); i++) {
                ChapterImage image = c.images.get(i);
                DataNode.Compound raw = image.raw();
                if (!raw.has("z")) {
                    double z = Math.max(-LIMIT, Math.min(LIMIT, raw.getInt("order", 0) - down));
                    raw = raw.with("z", z);
                }
                if (raw.has("order")) {
                    raw = raw.without("order");
                }
                if (raw != image.raw()) {
                    c.images.set(i, new ChapterImage(image.id(), raw));
                }
            }
        }
    }

    /** What an exported picture holds: the ordering FTB Quests reads follows the Z position, in whole numbers. */
    public static DataNode.Compound forExport(DataNode.Compound raw) {
        return raw.has("z") ? raw.with("order", (int) Math.round(raw.getDouble("z", 0))) : raw;
    }
}
