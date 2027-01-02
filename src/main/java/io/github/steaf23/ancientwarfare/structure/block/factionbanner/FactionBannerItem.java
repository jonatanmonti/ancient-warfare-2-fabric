package io.github.steaf23.ancientwarfare.structure.block.factionbanner;

import io.github.steaf23.ancientwarfare.npc.faction.Faction;
import io.github.steaf23.ancientwarfare.core.registry.Factions;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.StandingAndWallBlockItem;
import net.minecraft.world.level.block.Block;

/** Banners and flags are called after their faction. */
public class FactionBannerItem extends StandingAndWallBlockItem {
	private static final String BANNER = "item.ancientwarfare.faction_banner";

	public FactionBannerItem(Block block, Block wallBlock, Properties properties) {
		super(block, wallBlock, Direction.DOWN, properties);
	}

	@Override
	public Component getName(ItemStack stack) {
		Component faction = factionName(stack);
		return faction == null ? Component.translatable("block.ancientwarfare.faction_banner") : Component.translatable(BANNER, faction);
	}

	private static Component factionName(ItemStack stack) {
		ResourceKey<Faction> key = Faction.factionKeyFromItem(stack);
		return key == null || key.equals(Factions.NEUTRAL_KEY) ? null : Component.translatable("faction." + key.identifier().toLanguageKey().replace('/', '.'));
	}

	public static class Flag extends BlockItem {
		public Flag(Block block, Properties properties) {
			super(block, properties);
		}

		@Override
		public Component getName(ItemStack stack) {
			Component faction = factionName(stack);
			return faction == null ? super.getName(stack) : Component.translatable("block.ancientwarfare.protection_flag.of", faction);
		}
	}
}
