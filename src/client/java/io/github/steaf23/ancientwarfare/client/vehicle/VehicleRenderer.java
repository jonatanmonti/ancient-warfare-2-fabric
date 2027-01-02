package io.github.steaf23.ancientwarfare.client.vehicle;

import io.github.steaf23.ancientwarfare.core.AWConfig;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import io.github.steaf23.ancientwarfare.vehicle.VehicleType;
import io.github.steaf23.ancientwarfare.vehicle.WarVehicle;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.world.phys.AABB;

import java.util.EnumMap;
import java.util.Map;

public class VehicleRenderer extends EntityRenderer<WarVehicle, VehicleRenderer.State> {
	private static final float GIANT_SCALE = 2.5f;
	private static final float HURT_TICKS = 20;
	private static final double NAME_DISTANCE = 64;

	private final Map<VehicleType, VehicleModel> models = new EnumMap<>(VehicleType.class);

	public static class State extends EntityRenderState {
		VehicleType type = VehicleType.CATAPULT_STAND;
		int level;
		float yRot;
		float turret;
		float pitch;
		float wheels;
		double speed;
		boolean isRidden;
		boolean isHidden;
		float angle;
		float string;
		float crank;
		float trigger;
		float hurt;
	}

	public VehicleRenderer(EntityRendererProvider.Context context) {
		super(context);
		for (VehicleType type : VehicleType.ALL) {
			models.put(type, new VehicleModel(context.getResourceManager(), modelName(type)));
		}
	}

	private static String modelName(VehicleType type) {
		return switch (type) {
			case BALLISTA_STAND_TURRET -> "ballista_stand";
			case BALLISTA_MOBILE_TURRET -> "ballista_mobile";
			case TREBUCHET_GIANT -> "trebuchet_stand";
			default -> type.getSerializedName();
		};
	}

	private static String textureName(VehicleType type) {
		return switch (type) {
			case CANNON_STAND, CANNON_STAND_TURRET, CANNON_MOBILE -> "cannon";
			case TREBUCHET_STAND, TREBUCHET_MOBILE, TREBUCHET_GIANT -> "trebuchet";
			case TREBUCHET_STAND_TURRET -> "trebuchet_mobile";
			default -> modelName(type);
		};
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(WarVehicle vehicle, State state, float partialTick) {
		super.extractRenderState(vehicle, state, partialTick);
		state.type = vehicle.vehicleType();
		state.level = vehicle.materialLevel();
		state.yRot = vehicle.getYRot(partialTick);
		state.turret = vehicle.turretRotation(partialTick);
		state.pitch = vehicle.turretPitch(partialTick);
		state.wheels = vehicle.wheels(partialTick);
		state.speed = vehicle.visibleSpeed();
		state.isRidden = vehicle.isVehicle();
		Minecraft minecraft = Minecraft.getInstance();
		state.isHidden = !AWConfig.renderOwnVehicle && minecraft.options.getCameraType().isFirstPerson() && minecraft.player != null && vehicle.hasPassenger(minecraft.player);
		state.angle = vehicle.weapon().angle(partialTick);
		state.string = vehicle.weapon().string(partialTick);
		state.crank = vehicle.weapon().crank(partialTick);
		state.trigger = vehicle.weapon().trigger();
		state.hurt = Math.max(0, vehicle.hurtTicks() - partialTick) / HURT_TICKS;
	}

	@Override
	protected boolean shouldShowName(WarVehicle vehicle, double distance) {
		return AWConfig.renderVehicleNames && distance < NAME_DISTANCE * NAME_DISTANCE && !vehicle.hasPassenger(Minecraft.getInstance().player);
	}

	@Override
	protected Component getNameTag(WarVehicle vehicle) {
		if (!AWConfig.renderVehicleHealth) {
			return vehicle.getName();
		}
		return Component.translatable("gui.ancientwarfare.vehicle.name", vehicle.getName(), Math.round(vehicle.getHealth()), Math.round(vehicle.stats().maxHealth()));
	}

	/** The arms and beams go far outside of the box that things bump against. */
	@Override
	protected AABB getBoundingBoxForCulling(WarVehicle vehicle, float partialTick) {
		return vehicle.getBoundingBox().inflate(vehicle.vehicleType() == VehicleType.TREBUCHET_GIANT ? 16 : 6);
	}

	@Override
	public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
		super.submit(state, pose, collector, camera);
		if (state.isHidden) {
			return;
		}
		pose.pushPose();
		pose.rotateDegrees(Axis.YP, 180 - state.yRot);
		float scale = state.type == VehicleType.TREBUCHET_GIANT ? GIANT_SCALE : 1;
		pose.scale(-scale, -scale, scale);
		Identifier texture = AncientWarfare.id("textures/entity/vehicle/" + textureName(state.type) + "_" + (state.level + 1) + ".png");
		int color = ARGB.colorFromFloat(1, 1, 1 - state.hurt, 1 - state.hurt);
		collector.submitModel(models.get(state.type), state, pose, RenderTypes.entityCutout(texture), state.lightCoords, OverlayTexture.NO_OVERLAY, color, null, state.outlineColor);
		pose.popPose();
	}
}
