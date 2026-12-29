package io.github.steaf23.ancientwarfare.client.structure.scanner;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.steaf23.ancientwarfare.client.core.render.RenderHelper;
import io.github.steaf23.ancientwarfare.structure.scanner.ScannerBlockEntity;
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

/** Shows what is going to be saved. */
public class ScannerRenderer implements BlockEntityRenderer<ScannerBlockEntity, ScannerRenderer.State> {
	public static class State extends BlockEntityRenderState {
		private @Nullable AABB box;
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(ScannerBlockEntity scanner, State state, float partialTicks, Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
		BlockEntityRenderer.super.extractRenderState(scanner, state, partialTicks, camera, breakProgress);
		BoundingBox bounds = scanner.showsBox() ? scanner.bounds() : null;
		state.box = bounds == null ? null : AABB.of(bounds).move(Vec3.atLowerCornerOf(scanner.getBlockPos()).reverse());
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
