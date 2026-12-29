package io.github.steaf23.ancientwarfare.worksite.core;

public interface WorksiteUpgrade {

	/** Whether installing this one takes the other one out. */
	boolean overrides(WorksiteUpgrade other);
}
