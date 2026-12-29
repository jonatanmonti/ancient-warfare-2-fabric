package io.github.steaf23.ancientwarfare.worksite.upgrade;

import io.github.steaf23.ancientwarfare.core.registry.AWItems;
import io.github.steaf23.ancientwarfare.core.work.WorkTool;
import io.github.steaf23.ancientwarfare.worksite.core.UpgradableWorksite;
import io.github.steaf23.ancientwarfare.worksite.core.WorksiteUpgrade;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

import java.util.List;

/**
 * Improves the worksite it is used on.
 */
public class WorksiteUpgradeItem extends Item implements WorkTool {

	private final StandardUpgrade upgrade;

	public WorksiteUpgradeItem(StandardUpgrade upgrade, Properties properties) {
		super(properties);
		this.upgrade = upgrade;
	}

	public static ItemStack getStack(WorksiteUpgrade upgrade) {
		return upgrade instanceof StandardUpgrade standard ? new ItemStack(AWItems.WORKSITE_UPGRADES.get(standard)) : ItemStack.EMPTY;
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		Level level = context.getLevel();
		if (!(level.getBlockEntity(context.getClickedPos()) instanceof UpgradableWorksite site)) {
			return InteractionResult.PASS;
		}
		if (level.isClientSide()) {
			return InteractionResult.SUCCESS;
		}
		if (!site.canInstallUpgrade(upgrade)) {
			return InteractionResult.FAIL;
		}
		for (WorksiteUpgrade installed : List.copyOf(site.installedUpgrades())) {
			if (upgrade.overrides(installed)) {
				site.removeUpgrade(installed);
				Block.popResource(level, context.getClickedPos().above(), getStack(installed));
			}
		}
		site.installUpgrade(upgrade);
		context.getItemInHand().consume(1, context.getPlayer());
		return InteractionResult.SUCCESS;
	}
}
