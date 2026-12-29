package io.github.steaf23.ancientwarfare.client.automation.render;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.steaf23.ancientwarfare.automation.torque.FlywheelStorageBlockEntity;
import io.github.steaf23.ancientwarfare.automation.torque.TorqueBlockEntity;
import io.github.steaf23.ancientwarfare.automation.torque.TorqueTier;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state./*?if >1.21.11 {*/level./*?}*/CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

public class MachineRenderer<T extends BlockEntity> implements BlockEntityRenderer<T, MachineRenderer.State> {

	private static final int BIG_VIEW_DISTANCE = 128;

	private final MachineModel<? super T> model;
	private final boolean big;

	public static class State extends BlockEntityRenderState {
		private PartCollector parts = new PartCollector();
	}

	/** @param big whether it can be seen when the block itself can't. */
	public MachineRenderer(MachineModel<? super T> model, boolean big) {
		this.model = model;
		this.big = big;
	}

	public static <T extends BlockEntity> BlockEntityRendererProvider<T, State> of(MachineModel<? super T> model, boolean big) {
		return _ -> new MachineRenderer<>(model, big);
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(T machine, State state, float partialTick, Vec3 cameraPos, ModelFeatureRenderer.@Nullable CrumblingOverlay crumblingOverlay) {
		BlockEntityRenderer.super.extractRenderState(machine, state, partialTick, cameraPos, crumblingOverlay);
		state.parts = new PartCollector();
		TorqueTier tier = switch (machine) {
			case TorqueBlockEntity torque -> torque.getTier();
			case FlywheelStorageBlockEntity flywheel -> flywheel.getTier();
			default -> TorqueTier.LIGHT;
		};
		model.collect(machine, tier, state.parts, partialTick);
	}

	@Override
	public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
		state.parts.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY);
		if (state.breakProgress != null) {
			state.parts.submitCracks(poseStack, collector, state.breakProgress);
		}
	}

	@Override
	public boolean shouldRenderOffScreen() {
		return big;
	}

	@Override
	public int getViewDistance() {
		return big ? BIG_VIEW_DISTANCE : BlockEntityRenderer.super.getViewDistance();
	}
}
