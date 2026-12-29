package io.github.steaf23.ancientwarfare.worksite.core;

import java.util.Set;

public interface UpgradableWorksite {

	Set<WorksiteUpgrade> installedUpgrades();

	Set<? extends WorksiteUpgrade> possibleUpgrades();

	void installUpgrade(WorksiteUpgrade upgrade);

	void removeUpgrade(WorksiteUpgrade upgrade);

	default boolean canInstallUpgrade(WorksiteUpgrade upgrade) {
		return possibleUpgrades().contains(upgrade) && !installedUpgrades().contains(upgrade)
				&& installedUpgrades().stream().noneMatch(installed -> installed.overrides(upgrade));
	}
}
