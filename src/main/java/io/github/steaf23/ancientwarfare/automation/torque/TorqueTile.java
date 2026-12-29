package io.github.steaf23.ancientwarfare.automation.torque;

import net.minecraft.core.Direction;

/**
 * A block entity that takes or gives torque, the energy that machines run on.
 * All sides are the sides of the block entity itself.
 */
public interface TorqueTile {

	double getMaxTorque(Direction side);

	double getTorqueStored(Direction side);

	/** @return how much of the energy was used. */
	double addTorque(Direction side, double energy);

	boolean canInputTorque(Direction side);

	/** How much can be put in per tick. */
	double getMaxTorqueInput(Direction side);

	default boolean canOutputTorque(Direction side) {
		return false;
	}

	/** Whether the shaft of a neighbor on this side turns along with this one. */
	default boolean turnsWithNeighbor(Direction side) {
		return false;
	}

	/** How far the shaft on this side is turned on the client, in degrees. */
	default float getRotation(Direction side, float partialTick) {
		return 0;
	}
}
