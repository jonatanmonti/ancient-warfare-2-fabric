package io.github.steaf23.ancientwarfare.automation.torque;

import io.github.steaf23.ancientwarfare.core.AWConfig;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;

/** Gives torque to machines of other mods and takes their energy, when there is any mod with energy. */
public final class ForeignEnergy {
	/** How much energy of other mods one unit of torque is worth. */
	public static final double PER_TORQUE = AWConfig.foreignEnergyPerTorque;
	private static final String ENERGY_MOD = "team_reborn_energy";

	private static Output output = (_, _, _, _) -> 0;

	@FunctionalInterface
	interface Output {
		/** Puts torque into the block, through the given side of it, and returns how much was used. */
		double push(ServerLevel level, BlockPos pos, Direction side, double torque);
	}

	private ForeignEnergy() {
	}

	public static void initialize() {
		if (PER_TORQUE > 0 && FabricLoader.getInstance().isModLoaded(ENERGY_MOD)) {
			output = TeamRebornEnergy.register();
		}
	}

	static double push(ServerLevel level, BlockPos pos, Direction side, double torque) {
		return output.push(level, pos, side, torque);
	}
}
