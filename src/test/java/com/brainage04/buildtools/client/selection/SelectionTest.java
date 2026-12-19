package com.brainage04.buildtools.client.selection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.BlockPos;
import org.junit.jupiter.api.Test;

final class SelectionTest {
    @Test
    void emptySelectionCopiesNothing() {
        final Selection selection = new Selection();

        assertTrue(selection.isEmpty());
        assertNull(selection.clipboardText());
    }

    @Test
    void singleCornerCopiesOneBlock() {
        final Selection pos1Only = new Selection();
        pos1Only.setPos1(new BlockPos(-21, 92, -476));
        final Selection pos2Only = new Selection();
        pos2Only.setPos2(new BlockPos(4, -60, 7));

        assertEquals("-21 92 -476", pos1Only.clipboardText());
        assertEquals("4 -60 7", pos2Only.clipboardText());
        assertFalse(pos1Only.hasBothCorners());
    }

    @Test
    void sameBlockCopiesOneBlock() {
        final Selection selection = new Selection();
        selection.setPos1(new BlockPos(1, 2, 3));
        selection.setPos2(new BlockPos(1, 2, 3));

        assertTrue(selection.hasBothCorners());
        assertEquals("1 2 3", selection.clipboardText());
    }

    @Test
    void twoBlocksCopyRangeInClickOrder() {
        final Selection selection = new Selection();
        selection.setPos1(new BlockPos(10, 64, -5));
        selection.setPos2(new BlockPos(-3, 70, -20));

        assertEquals("10 64 -5 to -3 70 -20", selection.clipboardText());
    }

    @Test
    void replacingACornerUpdatesTheRange() {
        final Selection selection = new Selection();
        selection.setPos1(new BlockPos(0, 0, 0));
        selection.setPos2(new BlockPos(5, 5, 5));
        selection.setPos1(new BlockPos(5, 5, 5));

        assertEquals("5 5 5", selection.clipboardText());
    }

    @Test
    void clearRemovesBothCornersAndChangesVersion() {
        final Selection selection = new Selection();
        selection.setPos1(new BlockPos(0, 0, 0));
        selection.setPos2(new BlockPos(5, 5, 5));
        final int versionBeforeClear = selection.version();

        selection.clear();

        assertTrue(selection.isEmpty());
        assertNull(selection.pos1());
        assertNull(selection.pos2());
        assertNull(selection.clipboardText());
        assertNotEquals(versionBeforeClear, selection.version());
    }

    @Test
    void storedCornersDoNotFollowAMutableSource() {
        final BlockPos.MutableBlockPos source = new BlockPos.MutableBlockPos(1, 2, 3);
        final Selection selection = new Selection();
        selection.setPos1(source);
        source.set(9, 9, 9);

        assertEquals("1 2 3", selection.clipboardText());
    }
}
