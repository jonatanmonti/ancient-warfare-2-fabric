package io.github.steaf23.ancientwarfare.client.structure.builder;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.steaf23.ancientwarfare.client.core.render.RenderHelper;
import io.github.steaf23.ancientwarfare.structure.builder.StructureBuilderBlockEntity;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/** Shows where the structure is going to be. */
public class StructureBuilderRenderer implements BlockEntityRenderer<StructureBuilderBlockEntity, StructureBuilderRenderer.State> {

	public static class State extends BlockEntityRenderState {
		private @Nullable AABB box;
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(StructureBuilderBlockEntity blockEntity, State state, float partialTicks, Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
		BlockEntityRenderer.super.extractRenderState(blockEntity, state, partialTicks, camera, breakProgress);
		BoundingBox bounds = blockEntity.bounds();
		state.box = bounds == null ? null : AABB.of(bounds).move(Vec3.atLowerCornerOf(blockEntity.getBlockPos()).reverse());
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		if (state.box == null) {
			return;
		}
		AABB box = state.box;
		collector.submitCustomGeometry(poseStack, RenderTypes.debugQuads(), (pose, buffer) ->
				RenderHelper.renderBoxOutline(pose.pose(), buffer, box, 1, 1, 1, 0.8f, camera.pos.subtract(Vec3.atLowerCornerOf(state.blockPos)).subtract(box.getCenter()).normalize()));
	}

	@Override
	public boolean shouldRenderOffScreen() {
		return true;
	}
}
