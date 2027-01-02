package io.github.brainage04.buildtools;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import io.github.brainage04.buildtools.feedback.FeedbackHandler;
import net.minecraft.core.BlockPos;
import org.jetbrains.annotations.Nullable;
import org.junit.jupiter.api.Test;

final class SelectionTest {
    @Test
    void copiesTheSelectedBlocksInClickOrder() {
        final BlockPos a = new BlockPos(10, 64, -5);
        final BlockPos b = new BlockPos(-3, 70, -20);

        assertCopied(null, null, null);
        assertCopied("10 64 -5", a, null);
        assertCopied("-3 70 -20", null, b);
        assertCopied("10 64 -5", a, a);
        assertCopied("-3 70 -20 to 10 64 -5", b, a);
    }

    @Test
    void movingACornerOntoTheOtherCopiesOneBlock() {
        final Selection selection = new Selection();
        selection.setPos1(new BlockPos(0, 0, 0));
        selection.setPos2(new BlockPos(5, 5, 5));
        selection.setPos1(new BlockPos(5, 5, 5));

        assertEquals("5 5 5", selection.clipboardText());
    }

    @Test
    void clearingTheSelectionOnDisconnectLeavesNoCorners() {
        final Selection selection = new Selection();
        selection.setPos1(new BlockPos(1, 2, 3));
        selection.setPos2(new BlockPos(4, 5, 6));
        final WandHandler wand = new WandHandler(selection, new FeedbackHandler());

        wand.reset();

        assertNull(selection.pos1());
        assertNull(selection.pos2());
        assertNull(selection.clipboardText());
    }

    @Test
    void storedCornersDoNotFollowAMutableSource() {
        final BlockPos.MutableBlockPos source = new BlockPos.MutableBlockPos(1, 2, 3);
        final Selection selection = new Selection();
        selection.setPos1(source);
        source.set(9, 9, 9);

        assertEquals("1 2 3", selection.clipboardText());
    }

    private static void assertCopied(
            final @Nullable String expected,
            final @Nullable BlockPos pos1,
            final @Nullable BlockPos pos2) {
        final Selection selection = new Selection();
        if (pos1 != null) {
            selection.setPos1(pos1);
        }
        if (pos2 != null) {
            selection.setPos2(pos2);
        }
        assertEquals(expected, selection.clipboardText());
        assertEquals(pos1 != null && pos2 != null, selection.hasBothCorners());
    }
}
