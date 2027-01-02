package io.github.steaf23.ancientwarfare.client.vehicle;

import io.github.steaf23.ancientwarfare.core.AWConfig;
import io.github.steaf23.ancientwarfare.client.core.render.RenderHelper;
import io.github.steaf23.ancientwarfare.vehicle.Ammo;
import io.github.steaf23.ancientwarfare.vehicle.Ballistics;
import io.github.steaf23.ancientwarfare.vehicle.VehicleType;
import io.github.steaf23.ancientwarfare.vehicle.WarVehicle;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/** Shows whoever drives a vehicle where it would shoot, or what the ram would hit. */
public final class VehicleOverlay {
	private static final int MAX_TICKS = 400;
	private static final float LINE_WIDTH = 0.06f;

	private VehicleOverlay() {
	}

	public static void draw(LevelRenderContext context) {
		Minecraft minecraft = Minecraft.getInstance();
		LocalPlayer player = minecraft.player;
		if (!AWConfig.renderVehiclePath || player == null || !(player.getVehicle() instanceof WarVehicle vehicle)) {
			return;
		}
		float partialTick = minecraft.getDeltaTracker().getGameTimeDeltaPartialTick(false);
		Vec3 moved = vehicle.getPosition(partialTick).subtract(vehicle.position());
		if (vehicle.vehicleType().weapon == VehicleType.Weapon.RAM) {
			for (BlockPos pos : vehicle.ramTargets()) {
				if (!player.level().getBlockState(pos).isAir()) {
					drawBox(context, new AABB(pos), 1, 0.4f, 0.4f);
				}
			}
		} else if (vehicle.vehicleType().weapon.usesAmmo()) {
			List<Vec3> path = path(vehicle, player);
			drawPath(context, path, moved);
			drawBox(context, AABB.ofSize(path.getLast(), 0.6, 0.6, 0.6), 1, 0.4f, 0.4f);
		}
	}

	/** The positions of a missile without the spread, until it hits a block. */
	private static List<Vec3> path(WarVehicle vehicle, LocalPlayer player) {
		Vec3 pos = vehicle.position().add(vehicle.missileOffset());
		Vec3 direction = Ballistics.direction(vehicle.turretYaw(), vehicle.turretPitch());
		Ammo ammo = vehicle.selectedAmmo();
		boolean rocket = ammo == null ? vehicle.vehicleType().weapon == VehicleType.Weapon.HWACHA : ammo.isRocket();
		int burnTicks = rocket ? Ballistics.rocketBurnTicks(vehicle.power()) : 0;
		Vec3 motion = direction.scale(rocket ? Ballistics.ROCKET_ACCELERATION : vehicle.power() * 0.05);
		List<Vec3> path = new ArrayList<>();
		path.add(pos);
		for (int i = 0; i < MAX_TICKS; i++) {
			Vec3 next = pos.add(motion);
			BlockHitResult hit = player.level().clip(new ClipContext(pos, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
			if (hit.getType() != HitResult.Type.MISS) {
				path.add(hit.getLocation());
				break;
			}
			path.add(next);
			pos = next;
			motion = i + 1 < burnTicks ? motion.add(direction.scale(Ballistics.ROCKET_ACCELERATION)) : motion.add(0, -Ballistics.GRAVITY_PER_TICK, 0);
		}
		return path;
	}

	private static void drawPath(LevelRenderContext context, List<Vec3> path, Vec3 moved) {
		RenderHelper.customGeometry(context, RenderTypes.debugQuads(), (consumer, poses, cameraPos) -> {
			for (int i = 1; i < path.size(); i++) {
				Vec3 from = path.get(i - 1).add(moved).subtract(cameraPos);
				Vec3 to = path.get(i).add(moved).subtract(cameraPos);
				RenderHelper.drawThickLine(consumer, poses.last().pose(), from.x, from.y, from.z, to.x, to.y, to.z, LINE_WIDTH, from.reverse().normalize(), 1, 1, 1, 0.5f);
			}
		});
	}

	private static void drawBox(LevelRenderContext context, AABB box, float red, float green, float blue) {
		RenderHelper.customGeometry(context, RenderTypes.debugQuads(), (consumer, poses, cameraPos) -> {
			Vec3 direction = cameraPos.subtract(box.getCenter()).normalize();
			RenderHelper.renderBoxOutline(poses.last().pose(), consumer, box.move(cameraPos.reverse()), red, green, blue, 0.6f, direction);
		});
	}
}
