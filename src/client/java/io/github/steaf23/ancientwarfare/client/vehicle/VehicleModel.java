package io.github.steaf23.ancientwarfare.client.vehicle;

import io.github.steaf23.ancientwarfare.vehicle.VehicleType;
import net.minecraft.server.packs.resources.ResourceManager;

/** Moves the wheels, the turret and the weapon. Which of the parts there are depends on the vehicle. */
public class VehicleModel extends PartsModel<VehicleRenderer.State> {
	private static final float MOVING = 0.02f;
	private static final String[] WHEELS = {"FRWheelPivot", "FLWheelPivot", "RRWheelPivot", "RLWheelPivot", "padleAxle"};
	private static final String[] RAM_ROPES = {"ramRopeFL", "ramRopeFR", "ramRopeRR", "ramRopeRL"};
	private static final String[] CART_HITCHES = {"cartHitchLeft", "cartHitchRight", "cartHitchFront"};

	public VehicleModel(ResourceManager resources, String name) {
		super(resources, name);
	}

	@Override
	public void setupAnim(VehicleRenderer.State state) {
		super.setupAnim(state);
		for (String wheel : WHEELS) {
			pitch(wheel, state.wheels);
		}
		boolean moving = Math.abs(state.speed) > MOVING;
		if (state.type == VehicleType.CHEST_CART) {
			for (String hitch : CART_HITCHES) {
				pitch(hitch, moving || state.isRidden ? 0 : 25);
			}
		}
		switch (state.type.weapon) {
			case BALLISTA -> {
				yaw("armMain", state.turret);
				pitch("armMain", -state.pitch);
				pitch("crankAxle", state.crank);
				pitch("trigger1", state.trigger);
				yaw("armLeftMain", -state.angle);
				yaw("armRightMain", state.angle);
				yaw("stringLeft", -state.string);
				yaw("stringRight", state.string);
			}
			case CATAPULT -> {
				yaw("turretMidBeam", state.turret);
				pitch("armMain", state.angle);
				pitch("pulleyAxle", state.crank);
			}
			case TREBUCHET -> {
				yaw("turretMidBeam", state.turret);
				pitch("trebuchetAxle", state.angle);
				pitch("trebuchetWeightAxle", -state.angle);
				pitch("trebuchetSlingString", state.string);
			}
			case CANNON -> {
				if (state.type.canAimTurret()) {
					yaw("cannonBaseMid", state.turret + 180);
				}
				pitch("axleRight", state.pitch);
			}
			case RAM -> {
				for (String rope : RAM_ROPES) {
					pitch(rope, state.angle);
				}
				pitch("ramLog", -state.angle);
			}
			case HWACHA -> pitch("frontAxle", moving ? -8 : -39);
			case NONE -> {
			}
		}
	}
}
