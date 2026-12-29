package io.github.steaf23.ancientwarfare.core.work;

/**
 * A block entity that players and npcs can put work into.
 */
public interface Workable {

	/** How much energy a single use of a tool gives. */
	int ENERGY_PER_USE = 50;

	enum WorkType {
		RESEARCH,
		CRAFTING,
		FARMING,
		FORESTRY,
		MINING,
	}

	WorkType getWorkType();

	/** Whether it can use more energy right now. */
	boolean hasWork();

	void addEnergy(double energy);
}
