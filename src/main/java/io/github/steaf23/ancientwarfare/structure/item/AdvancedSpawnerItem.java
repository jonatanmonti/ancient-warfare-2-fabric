package io.github.steaf23.ancientwarfare.structure.item;

import io.github.steaf23.ancientwarfare.core.registry.AWComponents;
import io.github.steaf23.ancientwarfare.structure.block.advancedspawner.AdvancedSpawnerSettings;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.block.Block;

import java.util.function.Consumer;

/** A spawner that says what it makes. */
public class AdvancedSpawnerItem extends BlockItem {
	private static final int SHOWN_ENTRIES = 12;

	public AdvancedSpawnerItem(Block block, Properties properties) {
		super(block, properties);
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
		super.appendHoverText(stack, context, display, lines, flag);
		AdvancedSpawnerSettings settings = stack.getOrDefault(AWComponents.SPAWNER_SETTINGS, AdvancedSpawnerSettings.builder().build());
		int group = 0;
		int shown = 0;
		for (AdvancedSpawnerSettings.SpawnGroup each : settings.groups()) {
			group++;
			if (shown >= SHOWN_ENTRIES) {
				return;
			}
			lines.accept(Component.translatable("tooltip.ancientwarfare.spawner.group", group, each.weight()).withStyle(ChatFormatting.GRAY));
			for (AdvancedSpawnerSettings.SpawnEntry entry : each.entries()) {
				shown++;
				lines.accept(Component.literal("  ").append(entry.total() <= 0 ? Component.translatable("tooltip.ancientwarfare.spawner.entry", entry.displayName(), entry.min(), entry.max())
						: Component.translatable("tooltip.ancientwarfare.spawner.entry.total", entry.displayName(), entry.min(), entry.max(), entry.total())).withStyle(ChatFormatting.DARK_GRAY));
			}
		}
	}
}
