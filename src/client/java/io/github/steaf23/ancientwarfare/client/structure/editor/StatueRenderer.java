package io.github.steaf23.ancientwarfare.client.structure.editor;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.steaf23.ancientwarfare.structure.block.statue.StatueBlock;
import io.github.steaf23.ancientwarfare.structure.block.statue.StatueBlockEntity;
import io.github.steaf23.ancientwarfare.structure.block.statue.StatueInfo;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.Map;

public class StatueRenderer implements BlockEntityRenderer<StatueBlockEntity, StatueRenderer.State> {
	private final Map<String, StatueModel> models;

	public static class State extends BlockEntityRenderState {
		private StatueInfo info = StatueInfo.DEFAULT;
		private float facing;
	}

	public StatueRenderer(BlockEntityRendererProvider.Context context) {
		models = StatueModel.bakeAll(context.entityModelSet());
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(StatueBlockEntity statue, State state, float partialTick, Vec3 camera, ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
		BlockEntityRenderer.super.extractRenderState(statue, state, partialTick, camera, crumbling);
		state.info = statue.info();
		state.facing = statue.getBlockState().getValue(StatueBlock.FACING).toYRot();
	}

	@Override
	public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
		StatueInfo.Transform overall = state.info.overall();
		StatueModel model = models.get(state.info.model());
		pose.pushPose();
		pose.translate(0.5f + overall.x(), overall.y(), 0.5f + overall.z());
		pose.rotate(Axis.YP.rotationDegrees(180 - overall.rotY() - state.facing));
		pose.rotate(Axis.XP.rotationDegrees(overall.rotX()));
		pose.rotate(Axis.ZP.rotationDegrees(overall.rotZ()));
		pose.scale(overall.scale(), overall.scale(), overall.scale());
		pose.scale(-1, -1, 1);
		pose.translate(0, -1.501f, 0);
		collector.submitModel(model, state.info, pose, model.texture(), state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
		if (state.breakProgress != null) {
			collector.submitCrumblingOverlay(model, state.info, pose, model.renderType(model.texture()), state.lightCoords, OverlayTexture.NO_OVERLAY, -1, state.breakProgress);
		}
		pose.popPose();
	}

	@Override
	public boolean shouldRenderOffScreen() {
		return true;
	}
}
