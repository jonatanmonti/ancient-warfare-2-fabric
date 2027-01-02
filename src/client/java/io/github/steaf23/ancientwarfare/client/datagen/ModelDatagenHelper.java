package io.github.steaf23.ancientwarfare.client.datagen;

import net.minecraft.core.Registry;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import io.github.steaf23.ancientwarfare.client.structure.render.CoffinItemRenderer;
import io.github.steaf23.ancientwarfare.client.automation.render.MachineItemRenderer;
import io.github.steaf23.ancientwarfare.client.datagen.faction.FactionTintSource;
import io.github.steaf23.ancientwarfare.client.structure.gui.render.block.factionbanner.FactionBannerSpecialRenderer;
import io.github.steaf23.ancientwarfare.core.AncientWarfare;

public class ModelDatagenHelper {

	public static void initialize() {
		Registry.register(BuiltInClientRegistries.ITEM_TINT_SOURCE_TYPE, AncientWarfare.id("coin_metal"), CoinMetalTintSource.CODEC);
		Registry.register(BuiltInClientRegistries.SELECT_ITEM_MODEL_PROPERTY_TYPE, AncientWarfare.id("coin_metal"), CoinMetalSelectProperty.TYPE);
		Registry.register(BuiltInClientRegistries.SELECT_ITEM_MODEL_PROPERTY_TYPE, AncientWarfare.id("npc_icon"), NpcIconSelectProperty.TYPE);
		Registry.register(BuiltInClientRegistries.ITEM_TINT_SOURCE_TYPE, AncientWarfare.id("faction"), FactionTintSource.CODEC);
		Registry.register(BuiltInClientRegistries.SPECIAL_MODEL_RENDERER_TYPE, AncientWarfare.id("faction_banner"), FactionBannerSpecialRenderer.Unbaked.MAP_CODEC);
		Registry.register(BuiltInClientRegistries.SPECIAL_MODEL_RENDERER_TYPE, AncientWarfare.id("machine"), MachineItemRenderer.Unbaked.MAP_CODEC);
		Registry.register(BuiltInClientRegistries.SPECIAL_MODEL_RENDERER_TYPE, AncientWarfare.id("coffin"), CoffinItemRenderer.Unbaked.MAP_CODEC);
	}

}
