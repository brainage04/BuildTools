package io.github.brainage04.buildtools;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * Draws wireframe outlines around both corner blocks and the box between them. The box leaves out
 * the edges it shares with a corner block, so each corner keeps its colour all the way round.
 */
public final class SelectionRenderer {
    private static final int POS1_COLOR = 0xFF55FF55;
    private static final int POS2_COLOR = 0xFFFF5555;
    private static final int BOX_COLOR = 0xFFFFFFFF;
    private static final float LINE_WIDTH = 2.0F;

    private final Selection selection;
    private final PoseStack poseStack = new PoseStack();

    private @Nullable BlockPos boxPos1;
    private @Nullable BlockPos boxPos2;
    private BlockPos boxOrigin = BlockPos.ZERO;
    private final List<Edge> boxEdges = new ArrayList<>();

    SelectionRenderer(final Selection selection) {
        this.selection = selection;
    }

    public void submit(final SubmitNodeCollector collector) {
        final BlockPos pos1 = this.selection.pos1();
        final BlockPos pos2 = this.selection.pos2();
        if (pos1 != null) {
            this.submitCorner(collector, pos1, POS1_COLOR);
        }
        if (pos2 != null && !pos2.equals(pos1)) {
            this.submitCorner(collector, pos2, POS2_COLOR);
            if (pos1 != null) {
                this.refreshBox(pos1, pos2);
                this.moveTo(this.boxOrigin);
                collector.submitCustomGeometry(
                        this.poseStack, RenderTypes.linesDepthBias(), this::drawBox);
                this.poseStack.popPose();
            }
        }
    }

    /** Rebuilds the box edges only when a corner changed since the last frame. */
    private void refreshBox(final BlockPos pos1, final BlockPos pos2) {
        if (pos1.equals(this.boxPos1) && pos2.equals(this.boxPos2)) {
            return;
        }
        this.boxPos1 = pos1;
        this.boxPos2 = pos2;
        this.boxOrigin = BlockPos.min(pos1, pos2);
        this.boxEdges.clear();
        final BlockPos corner1 = pos1.subtract(this.boxOrigin);
        final BlockPos corner2 = pos2.subtract(this.boxOrigin);
        for (final Direction.Axis axis : Direction.Axis.values()) {
            final Direction.Axis second =
                    axis == Direction.Axis.X ? Direction.Axis.Y : Direction.Axis.X;
            final Direction.Axis third =
                    axis == Direction.Axis.Z ? Direction.Axis.Y : Direction.Axis.Z;
            final int secondEnd = Math.max(corner1.get(second), corner2.get(second)) + 1;
            final int thirdEnd = Math.max(corner1.get(third), corner2.get(third)) + 1;
            for (final int atSecond : new int[] {0, secondEnd}) {
                for (final int atThird : new int[] {0, thirdEnd}) {
                    int from = 0;
                    int to = Math.max(corner1.get(axis), corner2.get(axis)) + 1;
                    for (final BlockPos corner : new BlockPos[] {corner1, corner2}) {
                        if (touches(corner.get(second), atSecond)
                                && touches(corner.get(third), atThird)) {
                            if (corner.get(axis) == 0) {
                                from = 1;
                            } else {
                                to = corner.get(axis);
                            }
                        }
                    }
                    if (from < to) {
                        this.boxEdges.add(
                                new Edge(
                                        BlockPos.ZERO
                                                .relative(axis, from)
                                                .relative(second, atSecond)
                                                .relative(third, atThird),
                                        axis.getPositive().step(),
                                        to - from));
                    }
                }
            }
        }
    }

    /** Whether the one-block-wide corner that starts at {@code corner} has a side at {@code at}. */
    private static boolean touches(final int corner, final int at) {
        return at == corner || at == corner + 1;
    }

    private void drawBox(final PoseStack.Pose pose, final VertexConsumer buffer) {
        for (final Edge edge : this.boxEdges) {
            drawBoxVertex(pose, buffer, edge, 0);
            drawBoxVertex(pose, buffer, edge, edge.length());
        }
    }

    private static void drawBoxVertex(
            final PoseStack.Pose pose,
            final VertexConsumer buffer,
            final Edge edge,
            final int distance) {
        final BlockPos from = edge.from();
        final Vector3f along = edge.along();
        buffer.addVertex(
                        pose,
                        from.getX() + along.x() * distance,
                        from.getY() + along.y() * distance,
                        from.getZ() + along.z() * distance)
                .setColor(BOX_COLOR)
                .setNormal(pose, along)
                .setLineWidth(LINE_WIDTH);
    }

    private void submitCorner(
            final SubmitNodeCollector collector, final BlockPos corner, final int color) {
        this.moveTo(corner);
        collector.submitShapeOutline(
                this.poseStack,
                Shapes.block(),
                RenderTypes.linesDepthBias(),
                color,
                LINE_WIDTH,
                false);
        this.poseStack.popPose();
    }

    /** Pushes a pose at the block, which the caller pops. */
    private void moveTo(final BlockPos origin) {
        final Vec3 camera = Minecraft.getInstance().gameRenderer.mainCamera().position();
        this.poseStack.pushPose();
        this.poseStack.translate(
                origin.getX() - camera.x, origin.getY() - camera.y, origin.getZ() - camera.z);
    }

    /** A line of the box. {@code from} is relative to the box's origin. */
    private record Edge(BlockPos from, Vector3f along, int length) {}
}
