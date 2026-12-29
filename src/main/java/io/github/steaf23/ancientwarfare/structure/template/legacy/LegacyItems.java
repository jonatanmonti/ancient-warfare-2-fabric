package io.github.steaf23.ancientwarfare.structure.template.legacy;

import io.github.steaf23.ancientwarfare.vehicle.VehicleItems;
import io.github.steaf23.ancientwarfare.vehicle.VehicleType;
import io.github.steaf23.ancientwarfare.core.registry.AWComponents;
import io.github.steaf23.ancientwarfare.core.registry.AWItems;
import io.github.steaf23.ancientwarfare.core.util.CoinMetal;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.jspecify.annotations.Nullable;

import java.util.List;

/** Turns the items of 1.12 into the current ones. */
public class LegacyItems {
	/** By the number they used to have. */
	private static final List<String> ENCHANTMENTS = List.of("0:protection", "1:fire_protection", "2:feather_falling", "3:blast_protection", "4:projectile_protection",
			"5:respiration", "6:aqua_affinity", "7:thorns", "8:depth_strider", "9:frost_walker", "10:binding_curse", "16:sharpness", "17:smite", "18:bane_of_arthropods",
			"19:knockback", "20:fire_aspect", "21:looting", "22:sweeping_edge", "32:efficiency", "33:silk_touch", "34:unbreaking", "35:fortune", "48:power", "49:punch",
			"50:flame", "51:infinity", "61:luck_of_the_sea", "62:lure", "70:mending", "71:vanishing_curse");
	/** The items don't know their own components yet while this runs. */
	private static final String WEARS_OUT = ".*_(sword|pickaxe|axe|shovel|hoe|helmet|chestplate|leggings|boots)|bow|shears|flint_and_steel|fishing_rod|shield|elytra";
	private static final List<String> OWN_NAMESPACES = List.of("ancientwarfarenpc", "ancientwarfarestructure", "ancientwarfareautomation", "ancientwarfarevehicle", "ancientwarfare");

	public static @Nullable ItemStackTemplate convert(HolderLookup.Provider registries, CompoundTag old) {
		String oldName = old.getStringOr("id", "");
		Identifier oldId = Identifier.tryParse(oldName);
		int count = Math.clamp(old.getIntOr("Count", 1), 1, 64);
		int damage = old.getIntOr("Damage", 0);
		CompoundTag tag = old.getCompoundOrEmpty("tag");
		if (oldName.isEmpty() || oldId == null) {
			return null;
		}

		DataComponentPatch.Builder components = DataComponentPatch.builder();
		Item item;
		if (oldName.equals("ancientwarfarenpc:coin")) {
			item = AWItems.COINS;
			components.set(AWComponents.COIN_METAL, CoinMetal.fromName(tag.getStringOr("metal", "gold")));
		} else if (oldName.equals("ancientwarfarevehicle:spawner")) {
			CompoundTag vehicle = tag.getCompoundOrEmpty("spawnData");
			item = VehicleItems.get(VehicleType.byIndex(damage), vehicle.getIntOr("level", 0));
			vehicle.getFloat("health").ifPresent(health -> components.set(AWComponents.VEHICLE_HEALTH, health));
		} else if (oldId.getNamespace().equals("minecraft")) {
			ItemStackTemplate converted = convertVanilla(oldId, damage);
			if (converted == null) {
				return null;
			}
			item = converted.item().value();
		} else {
			Identifier id = OWN_NAMESPACES.contains(oldId.getNamespace()) ? Identifier.fromNamespaceAndPath("ancientwarfare", oldId.getPath()) : oldId;
			item = BuiltInRegistries.ITEM.getValue(id);
		}
		if (item == Items.AIR) {
			return null;
		}

		if (damage > 0 && BuiltInRegistries.ITEM.getKey(item).getPath().matches(WEARS_OUT)) {
			components.set(DataComponents.DAMAGE, damage);
		}
		String name = tag.getCompoundOrEmpty("display").getStringOr("Name", "");
		if (!name.isEmpty()) {
			components.set(DataComponents.CUSTOM_NAME, Component.literal(name));
		}
		ItemEnchantments enchantments = enchantments(registries, tag.getListOrEmpty("ench"));
		if (!enchantments.isEmpty()) {
			components.set(DataComponents.ENCHANTMENTS, enchantments);
		}
		ItemEnchantments stored = enchantments(registries, tag.getListOrEmpty("StoredEnchantments"));
		if (!stored.isEmpty()) {
			components.set(DataComponents.STORED_ENCHANTMENTS, stored);
		}
		Identifier potion = Identifier.tryParse(tag.getStringOr("Potion", ""));
		if (potion != null) {
			registries.lookupOrThrow(Registries.POTION).get(ResourceKey.create(Registries.POTION, potion))
					.ifPresent(holder -> components.set(DataComponents.POTION_CONTENTS, new PotionContents(holder)));
		}
		boolean single = damage > 0 && BuiltInRegistries.ITEM.getKey(item).getPath().matches(WEARS_OUT) || potion != null;
		return new ItemStackTemplate(BuiltInRegistries.ITEM.wrapAsHolder(item), single ? 1 : count, components.build());
	}

	private static @Nullable ItemStackTemplate convertVanilla(Identifier oldId, int damage) {
		String direct = switch (oldId.getPath()) {
			case "stained_glass", "stained_glass_pane", "carpet", "concrete", "concrete_powder", "banner", "bed" ->
					(oldId.getPath().equals("banner") ? TemplateRuleItem.colorNameFromMeta(15 - damage) : TemplateRuleItem.colorNameFromMeta(damage)) + "_" + oldId.getPath();
			case "stained_hardened_clay" -> TemplateRuleItem.colorNameFromMeta(damage) + "_terracotta";
			case "hardened_clay" -> "terracotta";
			case "coal" -> damage == 1 ? "charcoal" : "coal";
			case "golden_apple" -> damage == 1 ? "enchanted_golden_apple" : "golden_apple";
			case "melon" -> "melon_slice";
			case "melon_block" -> "melon";
			case "speckled_melon" -> "glistering_melon_slice";
			case "netherbrick" -> "nether_brick";
			case "nether_brick" -> "nether_bricks";
			case "brick_block" -> "bricks";
			case "grass" -> "grass_block";
			case "waterlily" -> "lily_pad";
			case "deadbush" -> "dead_bush";
			case "stone_stairs" -> "cobblestone_stairs";
			case "trapdoor" -> "oak_trapdoor";
			case "fence_gate" -> "oak_fence_gate";
			case "wooden_button" -> "oak_button";
			case "snow_layer" -> "snow";
			case "snow" -> "snow_block";
			case "slime" -> "slime_block";
			case "magma" -> "magma_block";
			case "noteblock" -> "note_block";
			case "lit_pumpkin" -> "jack_o_lantern";
			case "boat" -> "oak_boat";
			case "stone" -> switch (damage) {
				case 1 -> "granite";
				case 2 -> "polished_granite";
				case 3 -> "diorite";
				case 4 -> "polished_diorite";
				case 5 -> "andesite";
				case 6 -> "polished_andesite";
				default -> "stone";
			};
			case "dirt" -> damage == 1 ? "coarse_dirt" : damage == 2 ? "podzol" : "dirt";
			case "leaves" -> List.of("oak", "spruce", "birch", "jungle").get(damage & 3) + "_leaves";
			case "leaves2" -> (damage & 1) == 0 ? "acacia_leaves" : "dark_oak_leaves";
			case "sapling" -> TemplateRuleItem.saplingNameFromMeta(damage);
			case "double_plant" -> List.of("sunflower", "lilac", "tall_grass", "large_fern", "rose_bush", "peony").get(Math.min(damage & 7, 5));
			case "tallgrass" -> damage == 2 ? "fern" : damage == 1 ? "short_grass" : "dead_bush";
			case "dye" -> damage == 15 ? "bone_meal" : damage == 3 ? "cocoa_beans" : damage == 4 ? "lapis_lazuli" : damage == 0 ? "ink_sac"
					: TemplateRuleItem.colorNameFromMeta(15 - damage) + "_dye";
			case "spawn_egg" -> "egg";
			default -> null;
		};
		if (direct == null) {
			ItemStackTemplate converted = TemplateRuleItem.fromOldId(oldId, damage, 1, new CompoundTag());
			return converted.item().value() == Items.AIR ? null : converted;
		}
		Item item = BuiltInRegistries.ITEM.getValue(Identifier.withDefaultNamespace(direct));
		if (item == Items.AIR) {
			System.out.println("Unknown item with id: " + direct + " (" + oldId + ")");
			return null;
		}
		return new ItemStackTemplate(item);
	}

	private static ItemEnchantments enchantments(HolderLookup.Provider registries, ListTag list) {
		ItemEnchantments.Mutable result = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
		HolderLookup.RegistryLookup<Enchantment> lookup = registries.lookupOrThrow(Registries.ENCHANTMENT);
		for (int i = 0; i < list.size(); i++) {
			CompoundTag entry = list.getCompoundOrEmpty(i);
			String prefix = entry.getIntOr("id", -1) + ":";
			ENCHANTMENTS.stream().filter(name -> name.startsWith(prefix)).findFirst()
					.flatMap(name -> lookup.get(ResourceKey.create(Registries.ENCHANTMENT, Identifier.withDefaultNamespace(name.substring(prefix.length())))))
					.ifPresent(enchantment -> result.set(enchantment, Math.clamp(entry.getIntOr("lvl", 1), 1, 255)));
		}
		return result.toImmutable();
	}
}
