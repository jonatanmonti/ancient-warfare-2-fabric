package io.github.steaf23.ancientwarfare.client.automation.render;

import io.github.steaf23.ancientwarfare.automation.torque.TorqueTier;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jspecify.annotations.Nullable;

/**
 * Knows what a machine looks like.
 */
@FunctionalInterface
public interface MachineModel<T extends BlockEntity> {

	/** @param machine null for items. */
	void collect(@Nullable T machine, TorqueTier tier, PartCollector parts, float partialTick);
}
