package io.github.steaf23.ancientwarfare.client.automation.render;

import com.mojang.math.Axis;
import io.github.steaf23.ancientwarfare.automation.torque.FlywheelControllerBlockEntity;
import io.github.steaf23.ancientwarfare.automation.torque.FlywheelStorageBlockEntity;
import io.github.steaf23.ancientwarfare.automation.torque.HandCrankedGeneratorBlockEntity;
import io.github.steaf23.ancientwarfare.automation.torque.StirlingGeneratorBlockEntity;
import io.github.steaf23.ancientwarfare.automation.torque.TorqueJunctionBlockEntity;
import io.github.steaf23.ancientwarfare.automation.torque.TorqueShaftBlockEntity;
import io.github.steaf23.ancientwarfare.automation.torque.TorqueTier;
import io.github.steaf23.ancientwarfare.automation.torque.WaterwheelGeneratorBlockEntity;
import io.github.steaf23.ancientwarfare.automation.torque.WindmillBladeBlockEntity;
import io.github.steaf23.ancientwarfare.automation.torque.WindmillGeneratorBlockEntity;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/**
 * All machines that have to do with torque. Everything turns clockwise, when it is seen from behind.
 */
public class MachineModels {

	private static final Map<String, MachineModel<?>> BY_NAME = new HashMap<>();

	public static final MachineModel<TorqueShaftBlockEntity> SHAFT = register("torque_shaft", MachineModels::shaft);
	public static final MachineModel<TorqueJunctionBlockEntity> JUNCTION = register("torque_junction", (machine, tier, parts, partialTick) -> transport("torque_junction_", machine, tier, parts, partialTick));
	public static final MachineModel<TorqueJunctionBlockEntity> DISTRIBUTOR = register("torque_distributor", (machine, tier, parts, partialTick) -> transport("torque_distributor_", machine, tier, parts, partialTick));
	public static final MachineModel<FlywheelControllerBlockEntity> FLYWHEEL_CONTROLLER = register("flywheel_controller", MachineModels::flywheelController);
	public static final MachineModel<FlywheelStorageBlockEntity> FLYWHEEL_STORAGE = register("flywheel_storage", MachineModels::flywheelStorage);
	public static final MachineModel<HandCrankedGeneratorBlockEntity> HAND_CRANKED_GENERATOR = register("hand_cranked_generator", MachineModels::handCrankedGenerator);
	public static final MachineModel<StirlingGeneratorBlockEntity> STIRLING_GENERATOR = register("stirling_generator", MachineModels::stirlingGenerator);
	public static final MachineModel<WaterwheelGeneratorBlockEntity> WATERWHEEL_GENERATOR = register("waterwheel_generator", MachineModels::waterwheelGenerator);
	public static final MachineModel<WindmillGeneratorBlockEntity> WINDMILL_GENERATOR = register("windmill_generator", MachineModels::windmillGenerator);
	public static final MachineModel<WindmillBladeBlockEntity> WINDMILL_BLADE = register("windmill_blade", MachineModels::windmillBlade);

	private static <T extends BlockEntity> MachineModel<T> register(String name, MachineModel<T> model) {
		BY_NAME.put(name, model);
		return model;
	}

	public static void collectItem(String name, TorqueTier tier, PartCollector parts) {
		MachineModel<?> model = BY_NAME.get(name);
		if (model != null) {
			model.collect(null, tier, parts, 0);
		}
	}

	private static void shaft(@Nullable TorqueShaftBlockEntity machine, TorqueTier tier, PartCollector parts, float partialTick) {
		ObjModel model = ObjModel.get("torque_shaft");
		Direction facing = machine == null ? Direction.NORTH : machine.getFacing();
		float rotation = machine == null ? 0 : machine.getRotation(facing, partialTick);
		parts.useTexture("torque_shaft_" + tier.id()).face(facing);
		parts.move(0, 0.5, 0);
		parts.turned(Axis.ZP, rotation, 8, 0, 8, () -> {
			parts.add(model.part("shaft"));
			if (machine == null || machine.getNext() == null) {
				parts.add(model.part("northShaft"));
			}
		});
		if (machine == null || machine.getPrevious() == null) {
			parts.add(model.part("gearBox"));
			float inputRotation = machine == null ? 0 : machine.getInputRotation(facing.getOpposite(), partialTick);
			parts.turned(Axis.ZP, inputRotation, 8, 0, 8, () -> parts.add(model.part("southShaft")));
		}
	}

	private static void transport(String texture, @Nullable TorqueJunctionBlockEntity machine, TorqueTier tier, PartCollector parts, float partialTick) {
		ObjModel model = ObjModel.get("torque_transport");
		parts.useTexture(texture + tier.id()).move(0, 0.5, 0);
		parts.add(model.part("gearBox"));
		for (Direction side : Direction.values()) {
			if (machine != null && !machine.isConnected(side)) {
				continue;
			}
			float rotation = 0;
			if (machine != null) {
				// Seen from the other side, so the other way around.
				rotation = machine.canOutputTorque(side) ? -machine.getRotation(side, partialTick) : machine.getInputRotation(side, partialTick);
			}
			parts.turned(Axis.of(side.step()), rotation, 8, 0, 8, () -> parts.add(model.part(side.getName() + "Shaft")));
		}
	}

	private static void flywheelController(@Nullable FlywheelControllerBlockEntity machine, TorqueTier tier, PartCollector parts, float partialTick) {
		ObjModel model = ObjModel.get("flywheel_controller");
		float input = 0;
		float output = 0;
		float spindle = 0;
		if (machine != null) {
			parts.face(machine.getFacing());
			input = machine.getInputRotation(machine.getFacing().getOpposite(), partialTick);
			output = machine.getRotation(machine.getFacing(), partialTick);
			FlywheelStorageBlockEntity flywheel = machine.getFlywheel();
			spindle = flywheel == null ? 0 : flywheel.getRotation(partialTick);
		}
		parts.useTexture("flywheel_controller_" + tier.id()).add(model.part("shroudUpper", "shroudLower", "bars", "gearBox"));
		parts.turned(Axis.ZP, input, () -> parts.add(model.part("inputGear")));
		parts.turned(Axis.ZP, output, () -> parts.add(model.part("outputGear")));
		parts.turned(Axis.YP, spindle, () -> parts.add(model.part("spindle")));
	}

	private static void flywheelStorage(@Nullable FlywheelStorageBlockEntity machine, TorqueTier tier, PartCollector parts, float partialTick) {
		if (machine != null && machine.isFormed() && !machine.isController()) {
			return;
		}
		String size = machine != null && machine.getWidth() > 1 ? "large" : "small";
		int height = machine == null ? 1 : machine.getHeight();
		float rotation = machine == null ? 0 : machine.getRotation(partialTick);
		ObjModel model = ObjModel.get("flywheel_" + size);
		parts.useTexture("flywheel_" + size + "_" + tier.id());
		for (int i = 0; i < height; i++) {
			boolean top = i == height - 1;
			parts.turned(Axis.YP, rotation, () -> parts.add(top ? model.part("spindle", "!spindle.flywheelExtension") : model.part("spindle")));
			parts.add(model.part("caseBars"));
			if (i == 0) {
				parts.add(model.part("shroudLower"));
			}
			parts.addGlass(model.part("windowLower"));
			if (top) {
				parts.add(model.part("shroudUpper"));
			} else {
				parts.addGlass(model.part("windowUpper"));
			}
			parts.move(0, 1, 0);
		}
	}

	private static void handCrankedGenerator(@Nullable HandCrankedGeneratorBlockEntity machine, TorqueTier tier, PartCollector parts, float partialTick) {
		ObjModel model = ObjModel.get("hand_cranked_generator");
		if (machine != null) {
			parts.face(machine.getFacing());
		}
		parts.useTexture("hand_cranked_generator").add(model.part("base", "!base.inputGear", "!base.outputGear"));
		parts.turned(Axis.ZP, machine == null ? 0 : machine.getRotation(machine.getFacing(), partialTick), () -> parts.add(model.part("base.outputGear")));
		parts.turned(Axis.YP, machine == null ? 0 : machine.getCrankRotation(partialTick), 8, 10.5f, 11.5f, () -> parts.add(model.part("base.inputGear")));
	}

	private static void waterwheelGenerator(@Nullable WaterwheelGeneratorBlockEntity machine, TorqueTier tier, PartCollector parts, float partialTick) {
		ObjModel model = ObjModel.get("waterwheel_generator");
		if (machine != null) {
			parts.face(machine.getFacing());
		}
		parts.useTexture("waterwheel_generator").add(model.part("base", "!base.outputGear"));
		parts.turned(Axis.ZP, machine == null ? 0 : machine.getRotation(machine.getFacing(), partialTick), () -> parts.add(model.part("base.outputGear")));
		if (machine != null && machine.hasWheel()) {
			parts.turned(Axis.ZP, machine.getWheelRotation(partialTick), () -> parts.add(model.part("waterwheelBase")));
		}
	}

	private static void windmillGenerator(@Nullable WindmillGeneratorBlockEntity machine, TorqueTier tier, PartCollector parts, float partialTick) {
		ObjModel model = ObjModel.get("windmill_generator");
		if (machine != null) {
			parts.face(machine.getFacing());
		}
		parts.useTexture("windmill_generator").add(model.part("base", "!base.outputGear"));
		parts.turned(Axis.ZP, machine == null ? 0 : machine.getRotation(machine.getFacing(), partialTick), () -> parts.add(model.part("base.outputGear")));
	}

	private static void windmillBlade(@Nullable WindmillBladeBlockEntity machine, TorqueTier tier, PartCollector parts, float partialTick) {
		if (machine == null || !machine.isFormed()) {
			parts.useTexture("windmill_blade_cube").add(ObjModel.get("windmill_blade_cube").part("cube"));
			return;
		}
		if (!machine.isCenter()) {
			return;
		}
		ObjModel model = ObjModel.get("windmill_blade");
		int length = (machine.getSize() - 1) / 2;
		parts.useTexture("windmill_blade").face(machine.getDirection());
		parts.turned(Axis.ZP, machine.getRotation(partialTick), () -> {
			parts.turned(Axis.ZP, 0, () -> {
				parts.move(0, 0.5, 0);
				parts.add(model.part("windmillShaft"));
			});
			for (int i = 0; i < 4; i++) {
				boolean shaft = i < 2;
				parts.turned(Axis.ZP, 90 * i, () -> {
					if (shaft) {
						parts.add(model.part("bladeShaft"));
					}
					for (int k = 1; k < length; k++) {
						parts.add(model.part("blade"));
						if (k == length - 1) {
							parts.add(model.part("bladeJoint"));
						}
						parts.move(0, 1, 0);
					}
				});
			}
		});
	}

	private static void stirlingGenerator(@Nullable StirlingGeneratorBlockEntity machine, TorqueTier tier, PartCollector parts, float partialTick) {
		ObjModel model = ObjModel.get("stirling_generator");
		if (machine != null) {
			parts.face(machine.getFacing());
		}
		float rotation = machine == null ? 0 : machine.getRotation(machine.getFacing(), partialTick);
		parts.useTexture("stirling_generator").add(model.part("part1", "!part1.flywheel_mount.flywheel2", "!part1.crank_mount.piston_crank", "!part1.piston_crank2"));
		parts.turned(Axis.ZP, rotation, 8, 8, 0, () -> {
			parts.add(model.part("part1.flywheel_mount.flywheel2", "!part1.flywheel_mount.flywheel2.flywheel_arm"));
			parts.turned(Axis.ZP, -rotation, 9, 8, 7.5f, () -> parts.add(model.part("part1.flywheel_mount.flywheel2.flywheel_arm")));
		});
		parts.turned(Axis.ZP, rotation, 12, 11, 0, () -> parts.add(model.part("part1.piston_crank2")));
		parts.turned(Axis.ZP, -rotation, 12, 12, 0, () -> {
			parts.add(model.part("part1.crank_mount.piston_crank", "!part1.crank_mount.piston_crank.piston_arm", "!part1.crank_mount.piston_crank.piston_arm2"));
			parts.turned(Axis.ZP, rotation + getArmAngle(-rotation, 9, 0), 11, 12, 0, () -> parts.add(model.part("part1.crank_mount.piston_crank.piston_arm")));
			parts.turned(Axis.ZP, rotation + getArmAngle(-rotation - 90, 7, -2), 11, 12, 0, () -> parts.add(model.part("part1.crank_mount.piston_crank.piston_arm2")));
		});
	}

	/** Which way an arm on a crank points, when the piston on its other end only goes up and down. */
	private static float getArmAngle(float crankAngle, float length, float pistonX) {
		double x = Math.sin(Math.toRadians(crankAngle));
		double y = Math.cos(Math.toRadians(crankAngle));
		double pistonY = y + Math.sqrt(length * length - x * x);
		return (float) Math.toDegrees(Math.atan2(pistonX - x, pistonY - y));
	}
}
