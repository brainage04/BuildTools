package com.brainage04.buildtools.client.render;

import com.brainage04.buildtools.client.selection.Selection;
import com.mojang.blaze3d.vertex.PoseStack;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/** Draws wireframe outlines around both corner blocks and the box between them. */
public final class SelectionRenderer {
    private static final int POS1_COLOR = 0xFF55FF55;
    private static final int POS2_COLOR = 0xFFFF5555;
    private static final int BOX_COLOR = 0xFFFFFFFF;
    private static final float LINE_WIDTH = 2.0F;

    private final @NotNull Selection selection;
    private final @NotNull PoseStack poseStack = new PoseStack();

    private int boxVersion = -1;
    private @Nullable VoxelShape boxShape;
    private int boxMinX;
    private int boxMinY;
    private int boxMinZ;

    public SelectionRenderer(final @NotNull Selection selection) {
        this.selection = selection;
    }

    public void register() {
        LevelRenderEvents.COLLECT_SUBMITS.register(
                context -> this.submit(context.submitNodeCollector()));
    }

    private void submit(final @NotNull SubmitNodeCollector collector) {
        if (this.selection.isEmpty()) {
            return;
        }
        final Vec3 camera = Minecraft.getInstance().gameRenderer.mainCamera().position();
        final BlockPos pos1 = this.selection.pos1();
        final BlockPos pos2 = this.selection.pos2();
        if (pos1 != null) {
            this.submitShape(
                    collector,
                    camera,
                    Shapes.block(),
                    pos1.getX(),
                    pos1.getY(),
                    pos1.getZ(),
                    POS1_COLOR);
        }
        if (pos2 != null && !pos2.equals(pos1)) {
            this.submitShape(
                    collector,
                    camera,
                    Shapes.block(),
                    pos2.getX(),
                    pos2.getY(),
                    pos2.getZ(),
                    POS2_COLOR);
        }
        if (pos1 != null && pos2 != null && !pos1.equals(pos2)) {
            this.refreshBox(pos1, pos2);
            if (this.boxShape != null) {
                this.submitShape(
                        collector,
                        camera,
                        this.boxShape,
                        this.boxMinX,
                        this.boxMinY,
                        this.boxMinZ,
                        BOX_COLOR);
            }
        }
    }

    /** Rebuilds the box shape only when the selection changed since the last frame. */
    private void refreshBox(final @NotNull BlockPos pos1, final @NotNull BlockPos pos2) {
        if (this.boxVersion == this.selection.version()) {
            return;
        }
        this.boxMinX = Math.min(pos1.getX(), pos2.getX());
        this.boxMinY = Math.min(pos1.getY(), pos2.getY());
        this.boxMinZ = Math.min(pos1.getZ(), pos2.getZ());
        this.boxShape =
                Shapes.box(
                        0.0,
                        0.0,
                        0.0,
                        Math.abs(pos1.getX() - pos2.getX()) + 1.0,
                        Math.abs(pos1.getY() - pos2.getY()) + 1.0,
                        Math.abs(pos1.getZ() - pos2.getZ()) + 1.0);
        this.boxVersion = this.selection.version();
    }

    private void submitShape(
            final @NotNull SubmitNodeCollector collector,
            final @NotNull Vec3 camera,
            final @NotNull VoxelShape shape,
            final int x,
            final int y,
            final int z,
            final int color) {
        this.poseStack.pushPose();
        this.poseStack.translate(x - camera.x, y - camera.y, z - camera.z);
        collector.submitShapeOutline(
                this.poseStack, shape, RenderTypes.linesDepthBias(), color, LINE_WIDTH, false);
        this.poseStack.popPose();
    }
}
