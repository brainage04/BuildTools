package io.github.brainage04.buildtools;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/** Draws wireframe outlines around both corner blocks and the box between them. */
public final class SelectionRenderer {
    private static final int POS1_COLOR = 0xFF55FF55;
    private static final int POS2_COLOR = 0xFFFF5555;
    private static final int BOX_COLOR = 0xFFFFFFFF;
    private static final float LINE_WIDTH = 2.0F;

    private final Selection selection;
    private final PoseStack poseStack = new PoseStack();

    /** The corners {@link #boxShape} was built for. */
    private @Nullable BlockPos boxPos1;

    private @Nullable BlockPos boxPos2;
    private BlockPos boxOrigin = BlockPos.ZERO;
    private VoxelShape boxShape = Shapes.empty();

    SelectionRenderer(final Selection selection) {
        this.selection = selection;
    }

    public void submit(final SubmitNodeCollector collector) {
        final BlockPos pos1 = this.selection.pos1();
        final BlockPos pos2 = this.selection.pos2();
        if (pos1 != null) {
            this.submitOutline(collector, Shapes.block(), pos1, POS1_COLOR);
        }
        if (pos2 != null && !pos2.equals(pos1)) {
            this.submitOutline(collector, Shapes.block(), pos2, POS2_COLOR);
            if (pos1 != null) {
                this.refreshBox(pos1, pos2);
                this.submitOutline(collector, this.boxShape, this.boxOrigin, BOX_COLOR);
            }
        }
    }

    /** Rebuilds the box shape only when a corner changed since the last frame. */
    private void refreshBox(final BlockPos pos1, final BlockPos pos2) {
        if (pos1.equals(this.boxPos1) && pos2.equals(this.boxPos2)) {
            return;
        }
        this.boxPos1 = pos1;
        this.boxPos2 = pos2;
        this.boxOrigin = BlockPos.min(pos1, pos2);
        this.boxShape =
                Shapes.box(
                        0.0,
                        0.0,
                        0.0,
                        Math.abs(pos1.getX() - pos2.getX()) + 1.0,
                        Math.abs(pos1.getY() - pos2.getY()) + 1.0,
                        Math.abs(pos1.getZ() - pos2.getZ()) + 1.0);
    }

    private void submitOutline(
            final SubmitNodeCollector collector,
            final VoxelShape shape,
            final BlockPos origin,
            final int color) {
        final Vec3 camera = Minecraft.getInstance().gameRenderer.mainCamera().position();
        this.poseStack.pushPose();
        this.poseStack.translate(
                origin.getX() - camera.x, origin.getY() - camera.y, origin.getZ() - camera.z);
        collector.submitShapeOutline(
                this.poseStack, shape, RenderTypes.linesDepthBias(), color, LINE_WIDTH, false);
        this.poseStack.popPose();
    }
}
