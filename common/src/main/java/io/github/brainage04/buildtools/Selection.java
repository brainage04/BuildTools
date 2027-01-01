package io.github.brainage04.buildtools;

import net.minecraft.core.BlockPos;
import org.jetbrains.annotations.Nullable;

/** The two corner blocks the wand has picked, and the clipboard text they produce. */
public final class Selection {
    private @Nullable BlockPos pos1;
    private @Nullable BlockPos pos2;

    public void setPos1(final BlockPos pos) {
        this.pos1 = pos.immutable();
    }

    public void setPos2(final BlockPos pos) {
        this.pos2 = pos.immutable();
    }

    public void clear() {
        this.pos1 = null;
        this.pos2 = null;
    }

    public @Nullable BlockPos pos1() {
        return this.pos1;
    }

    public @Nullable BlockPos pos2() {
        return this.pos2;
    }

    public boolean hasBothCorners() {
        return this.pos1 != null && this.pos2 != null;
    }

    /**
     * The text to copy: {@code "X Y Z"} for one block (a single corner, or both corners on the same
     * block) and {@code "X1 Y1 Z1 to X2 Y2 Z2"} for two different blocks. Null when nothing is
     * selected.
     */
    public @Nullable String clipboardText() {
        if (this.pos1 == null) {
            return this.pos2 == null ? null : formatBlock(this.pos2);
        }
        if (this.pos2 == null || this.pos1.equals(this.pos2)) {
            return formatBlock(this.pos1);
        }
        return formatBlock(this.pos1) + " to " + formatBlock(this.pos2);
    }

    private static String formatBlock(final BlockPos pos) {
        return pos.getX() + " " + pos.getY() + " " + pos.getZ();
    }
}
