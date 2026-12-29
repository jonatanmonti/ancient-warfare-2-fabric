package io.github.steaf23.ancientwarfare.automation.torque;

/** Holds some energy, and limits how fast it goes in and out. */
public class TorqueCell {

	private final double maxInput;
	private final double maxOutput;
	private final double max;
	private final double efficiency;
	private double energy = 0;

	public TorqueCell(double maxInput, double maxOutput, double max, double efficiency) {
		this.maxInput = maxInput;
		this.maxOutput = maxOutput;
		this.max = max;
		this.efficiency = efficiency;
	}

	public static TorqueCell of(TorqueTier tier) {
		return new TorqueCell(tier.maxTransfer(), tier.maxTransfer(), tier.maxTransfer(), tier.efficiency());
	}

	public double getEnergy() {
		return energy;
	}

	public void setEnergy(double energy) {
		this.energy = Math.clamp(energy, 0, max);
	}

	public double getMax() {
		return max;
	}

	public double getRoom() {
		return max - energy;
	}

	public double getMaxInput() {
		return Math.min(maxInput, getRoom());
	}

	public double getMaxOutput() {
		return Math.min(maxOutput, energy);
	}

	/** How much of what can go out in a single tick goes out, from 0 to 1. */
	public double getOutputPart(double output) {
		return maxOutput > 0 ? output / maxOutput : 0;
	}

	public double getPartFull() {
		return energy / max;
	}

	/** @return how much of it fit. */
	public double add(double amount) {
		double added = Math.clamp(amount, 0, getMaxInput());
		energy += added;
		return added;
	}

	public double drain(double amount) {
		double drained = Math.clamp(amount, 0, getMaxOutput());
		energy -= drained;
		return drained;
	}

	/** Loses the part of the energy that wears away every tick, and returns it. */
	public double lose() {
		double lost = energy * (1 - efficiency);
		energy -= lost;
		return lost;
	}
}
