package io.github.steaf23.ancientwarfare.client.vehicle;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import io.github.steaf23.ancientwarfare.vehicle.Ammo;
import io.github.steaf23.ancientwarfare.vehicle.VehicleMissile;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;

public class VehicleMissileRenderer extends EntityRenderer<VehicleMissile, VehicleMissileRenderer.State> {
	private final PartsModel<State> arrow;
	private final PartsModel<State> shot;

	public static class State extends EntityRenderState {
		private Ammo ammo = Ammo.BALL_SHOT;
		private float yRot;
		private float xRot;
	}

	public VehicleMissileRenderer(EntityRendererProvider.Context context) {
		super(context);
		arrow = new PartsModel<>(context.getResourceManager(), "arrow");
		shot = new PartsModel<>(context.getResourceManager(), "shot");
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(VehicleMissile missile, State state, float partialTick) {
		super.extractRenderState(missile, state, partialTick);
		state.ammo = missile.ammo();
		state.yRot = missile.getYRot(partialTick);
		state.xRot = missile.getXRot(partialTick);
	}

	@Override
	public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
		super.submit(state, pose, collector, camera);
		pose.pushPose();
		pose.rotateDegrees(Axis.YP, -state.yRot - 90);
		pose.rotateDegrees(Axis.ZP, -state.xRot);
		float scale = state.ammo.scale;
		// The head of the arrow is at the left of its model.
		pose.scale(-scale, -scale, scale);
		Ammo.Model look = state.ammo.model;
		collector.submitModel(look.isArrow() ? arrow : shot, state, pose, RenderTypes.entityCutout(AncientWarfare.id("textures/entity/vehicle/" + look.texture + ".png")),
				state.lightCoords, OverlayTexture.NO_OVERLAY, -1, null, state.outlineColor);
		pose.popPose();
	}
}
