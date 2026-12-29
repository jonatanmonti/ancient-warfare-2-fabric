package io.github.steaf23.ancientwarfare.client.structure.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.steaf23.ancientwarfare.structure.block.decor.CoffinBlock;
import io.github.steaf23.ancientwarfare.structure.block.decor.CoffinBlockEntity;
import io.github.steaf23.ancientwarfare.structure.block.decor.DecorBlock;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public class CoffinRenderer implements BlockEntityRenderer<CoffinBlockEntity, CoffinRenderer.State> {

	public static class State extends BlockEntityRenderState {
		private CoffinBlock.Kind kind = CoffinBlock.Kind.OAK;
		private boolean upright;
		private float rotation;
		private float lidAngle;
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(CoffinBlockEntity be, State state, float partialTick, Vec3 cameraPos, ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
		BlockEntityRenderer.super.extractRenderState(be, state, partialTick, cameraPos, crumbling);
		state.kind = be.kind();
		state.upright = be.getBlockState().getBlock() instanceof CoffinBlock block && block.isUpright();
		state.rotation = 180 - be.getBlockState().getValue(DecorBlock.FACING).toYRot();
		state.lidAngle = be.lidAngle(partialTick);
	}

	@Override
	public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
		pose.pushPose();
		pose.translate(0.5f, 0, 0.5f);
		pose.rotateDegrees(Axis.YP, state.rotation);
		pose.translate(-0.5f, 0, -0.5f);
		CoffinModel.submit(state.kind, state.upright, state.lidAngle, pose, collector, state.lightCoords, OverlayTexture.NO_OVERLAY);
		pose.popPose();
	}

	/** It is much longer than its block. */
	@Override
	public boolean shouldRenderOffScreen() {
		return true;
	}
}
