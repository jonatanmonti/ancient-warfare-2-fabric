package io.github.steaf23.ancientwarfare.worksite.core;

import io.github.steaf23.ancientwarfare.worksite.core.BoundedWorksiteBlockEntity.MachineSide;
import net.minecraft.core.Direction;

import java.util.List;

/** A block with several inventories, where players choose which one is used from every side. */
public interface SidedSections {

	int NO_SECTION = -1;

	Direction getFront();

	List<String> getSectionNames();

	/** The number of the inventory, or {@link #NO_SECTION}. */
	int getSection(MachineSide side);

	void cycleSection(MachineSide side);
}
