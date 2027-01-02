package io.github.steaf23.ancientwarfare.structure.template.legacy;

import io.github.steaf23.ancientwarfare.structure.block.decor.StakeBlockEntity;
import io.github.steaf23.ancientwarfare.structure.loot.RolledLoot;
import io.github.steaf23.ancientwarfare.core.util.DyeColors;
import net.fabricmc.loader.api.FabricLoader;
import com.mojang.serialization.Codec;
import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import io.github.steaf23.ancientwarfare.core.registry.AWBlocks;
import io.github.steaf23.ancientwarfare.core.registry.AWComponents;
import io.github.steaf23.ancientwarfare.core.registry.Factions;
import io.github.steaf23.ancientwarfare.structure.block.advancedspawner.AdvancedSpawnerSettings;
import io.github.steaf23.ancientwarfare.structure.block.decor.AWDecorBlocks;
import io.github.steaf23.ancientwarfare.structure.block.decor.BenchBlock;
import io.github.steaf23.ancientwarfare.structure.block.decor.CoffinBlock;
import io.github.steaf23.ancientwarfare.structure.block.decor.DecorBlock;
import io.github.steaf23.ancientwarfare.structure.block.decor.FireDecorBlock;
import io.github.steaf23.ancientwarfare.structure.block.sound.SoundSettings;
import io.github.steaf23.ancientwarfare.structure.block.statue.StatueBlock;
import io.github.steaf23.ancientwarfare.structure.block.statue.StatueInfo;
import io.github.steaf23.ancientwarfare.structure.component.CapturedBlockInfo;
import io.github.steaf23.ancientwarfare.structure.loot.LootSettings;
import io.github.steaf23.ancientwarfare.structure.template.StructureData;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Property;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import java.util.UUID;

/** Turns the rules of the original structures into current blocks. */
public class LegacyBlocks {
	private static final String[] TOTEMS = {"base", "mid", "mid_alt", "top", "wings", "irminsul_base", "irminsul_mid", "irminsul_top", "irminsul_side", "elephant", "xoltec_idol"};
	private static final Identifier FALLBACK_LOOT = Identifier.withDefaultNamespace("chests/simple_dungeon");

	private final HolderLookup.Provider registries;
	/** What could not be converted, and how many rules used it. */
	public final Map<String, Integer> missing = new TreeMap<>();

	public LegacyBlocks(HolderLookup.Provider registries) {
		this.registries = registries;
	}

	private void miss(String what) {
		missing.merge(what, 1, Integer::sum);
	}

	public StructureData.Entry convert(TemplateRuleBlock rule) {
		CompoundTag tag = rule.tag;
		CompoundTag blockTag = tag.getCompoundOrEmpty("blockState");
		Identifier id = Identifier.tryParse(blockTag.getStringOr("blockName", "minecraft:air"));
		if (id == null) {
			return StructureData.Entry.AIR;
		}
		if (id.getNamespace().startsWith("ancientwarfare")) {
			StructureData.Entry entry = convertOwn(id.getPath(), blockTag.getCompoundOrEmpty("properties"), tag, tag.getCompoundOrEmpty("teData"));
			if (entry == null) {
				miss(id.toString());
				return StructureData.Entry.AIR;
			}
			return entry;
		}
		BlockState state = rule.getState();
		if (state.is(AWBlocks.INVALID_CONVERSION)) {
			miss(id.toString());
			state = substitute(id.getPath());
		}
		return new StructureData.Entry(state, state.isAir() ? null : convertVanillaData(id.getPath(), state, tag, tag.getCompoundOrEmpty("teData")));
	}

	/** Something that looks alike, for the blocks of other mods. */
	private static BlockState substitute(String name) {
		String[][] similar = {
				{"barrel", "barrel"}, {"cabinet", "barrel"}, {"leaves", "oak_leaves"}, {"silverpile", "gold_block"}, {"arcane_workbench", "enchanting_table"},
				{"advanced_table", "enchanting_table"}, {"altar", "enchanting_table"}, {"workbench", "crafting_table"}, {"lantern", "lantern"}, {"candle", "candle"},
				{"bookshelf", "bookshelf"}, {"torch", "wall_torch"}, {"dread_stone_slab", "deepslate_brick_slab"}, {"dread_stone_stairs", "deepslate_brick_stairs"},
				{"dread_stone", "deepslate_bricks"}, {"dreadwood", "dark_oak_planks"}, {"dragonforge", "deepslate_bricks"}, {"dragon_ice", "packed_ice"},
				{"dragon_bone", "bone_block"}, {"frozen_", "packed_ice"}, {"chared_cobblestone", "blackstone"}, {"chared_stone", "blackstone"}, {"chared_", "gravel"},
				{"ash", "gravel"}, {"silver_ore", "iron_ore"}, {"sapphire_ore", "lapis_ore"}, {"sapphire_block", "lapis_block"}, {"crystal_ore", "diamond_ore"},
				{"ore", "iron_ore"}, {"spawner", "air"}, {"crystal_flower", "blue_orchid"}, {"flower", "allium"}, {"mushroom", "brown_mushroom"}, {"vase", "flower_pot"},
				{"beehive", "beehive"}, {"apiary", "beehive"}, {"nest", "bee_nest"}, {"rope", "iron_chain"}, {"chain", "iron_chain"}, {"basalt", "basalt"},
				{"slate", "deepslate_tiles"}, {"marble", "polished_diorite"}, {"limestone", "polished_andesite"}, {"jasper", "polished_granite"}, {"lectern", "lectern"},
				{"mud", "mud"}, {"grindstone", "grindstone"}, {"smoker", "smoker"}, {"crop", "wheat"}, {"pam", "wheat"}, {"trunk", "oak_log"}, {"log", "oak_log"},
				{"planks", "oak_planks"}, {"stone_bricks", "stone_bricks"}, {"bricks", "stone_bricks"}, {"pavement", "cobblestone"}, {"gargoyle", "stone_brick_wall"},
				{"slab", "oak_slab"}, {"glass_pane", "glass_pane"}, {"sapling", "oak_sapling"}, {"head", "skeleton_skull"}, {"skull", "skeleton_skull"}};
		if (name.contains("goldpile")) {
			return AWBlocks.COIN_STACK.defaultBlockState();
		} else if (name.startsWith("chair_")) {
			return AWDecorBlocks.CHAIRS.get(name.endsWith("birch") ? "birch" : "oak").defaultBlockState();
		} else if (name.startsWith("table_")) {
			return AWDecorBlocks.TABLES.get(name.endsWith("birch") ? "birch" : name.endsWith("spruce") ? "spruce" : "oak").defaultBlockState();
		}
		for (String[] pair : similar) {
			if (name.contains(pair[0])) {
				return BuiltInRegistries.BLOCK.getValue(Identifier.withDefaultNamespace(pair[1])).defaultBlockState();
			}
		}
		return Blocks.AIR.defaultBlockState();
	}

	private @Nullable CompoundTag convertVanillaData(String name, BlockState state, CompoundTag rule, CompoundTag old) {
		CompoundTag out = new CompoundTag();
		switch (name) {
			case "wall_sign", "standing_sign" -> {
				out.putString("id", "minecraft:sign");
				ListTag messages = new ListTag();
				boolean hasText = false;
				for (int i = 0; i < 4; i++) {
					// The original keeps the text with its old color codes.
					String line = rule.getStringOr("signContents" + i, "").replaceAll("\u00a7.", "");
					hasText |= !line.isEmpty();
					messages.add(net.minecraft.nbt.StringTag.valueOf(line));
				}
				if (hasText) {
					CompoundTag text = new CompoundTag();
					text.put("messages", messages);
					out.put("front_text", text);
				}
			}
			case "skull" -> {
				CompoundTag owner = old.getCompoundOrEmpty("Owner");
				String texture = owner.getCompoundOrEmpty("Properties").getListOrEmpty("textures").getCompoundOrEmpty(0).getStringOr("Value", "");
				if (texture.isEmpty()) {
					return null;
				}
				out.putString("id", "minecraft:skull");
				CompoundTag profile = new CompoundTag();
				try {
					profile.putIntArray("id", UUIDUtil.uuidToIntArray(UUID.fromString(owner.getStringOr("Id", ""))));
				} catch (IllegalArgumentException ignored) {
					profile.putIntArray("id", UUIDUtil.uuidToIntArray(UUID.nameUUIDFromBytes(texture.getBytes())));
				}
				CompoundTag property = new CompoundTag();
				property.putString("name", "textures");
				property.putString("value", texture);
				ListTag properties = new ListTag();
				properties.add(property);
				profile.put("properties", properties);
				out.put("profile", profile);
			}
			case "wall_banner", "standing_banner" -> {
				out.putString("id", "minecraft:banner");
				ListTag patterns = new ListTag();
				for (int i = 0; i < old.getListOrEmpty("Patterns").size(); i++) {
					CompoundTag pattern = old.getListOrEmpty("Patterns").getCompoundOrEmpty(i);
					String patternId = TemplateBlockEntityDataParser.bannerPattern(pattern.getStringOr("Pattern", ""));
					if (!patternId.isEmpty()) {
						CompoundTag layer = new CompoundTag();
						layer.putString("pattern", "minecraft:" + patternId);
						layer.putString("color", DyeColor.byId(15 - pattern.getIntOr("Color", 0)).getSerializedName());
						patterns.add(layer);
					}
				}
				if (patterns.isEmpty()) {
					return null;
				}
				out.put("patterns", patterns);
			}
			case "mob_spawner" -> {
				Identifier mob = LegacyMobs.convertId(old.getCompoundOrEmpty("SpawnData").getStringOr("id", ""));
				out.putString("id", "minecraft:mob_spawner");
				CompoundTag entity = new CompoundTag();
				entity.putString("id", mob == null ? "minecraft:zombie" : mob.toString());
				CompoundTag spawnData = new CompoundTag();
				spawnData.put("entity", entity);
				out.put("SpawnData", spawnData);
				for (String key : List.of("MaxNearbyEntities", "RequiredPlayerRange", "SpawnCount", "MaxSpawnDelay", "MinSpawnDelay", "SpawnRange")) {
					if (old.get(key) != null) {
						out.put(key, old.get(key).copy());
					}
				}
			}
			default -> {
				if (!name.contains("shulker_box") && !List.of("chest", "trapped_chest", "furnace", "lit_furnace", "dispenser", "dropper", "hopper", "brewing_stand").contains(name)) {
					return null;
				}
				if (!writeItems(rule, old, out)) {
					return null;
				}
				out.putString("id", "minecraft:" + (name.contains("shulker_box") ? "shulker_box" : name.replace("lit_", "")));
			}
		}
		return out;
	}

	/** @return whether there is something inside */
	private boolean writeItems(CompoundTag rule, CompoundTag old, CompoundTag out) {
		String table = old.getStringOr("LootTable", "");
		int level = rule.getIntOr("lootLevel", 0);
		if (!table.isEmpty() || level > 0) {
			out.putString("LootTable", lootTable(table).orElse(level > 1 ? Identifier.withDefaultNamespace("chests/stronghold_corridor") : FALLBACK_LOOT).toString());
			return true;
		}
		ListTag items = old.getListOrEmpty("Items");
		String slotKey = "Slot";
		if (items.isEmpty() && !old.contains("Items")) {
			items = rule.getCompoundOrEmpty("inventoryData").getListOrEmpty("inventoryContents");
			slotKey = "slot";
		}
		ListTag converted = new ListTag();
		for (int i = 0; i < items.size(); i++) {
			CompoundTag item = items.getCompoundOrEmpty(i);
			ItemStackTemplate stack = LegacyItems.convert(registries, item);
			if (stack != null) {
				CompoundTag slot = (CompoundTag) ItemStackTemplate.CODEC.encodeStart(LegacyMobs.ops(registries), stack).getOrThrow();
				slot.putByte("Slot", (byte) item.getIntOr(slotKey, 0));
				converted.add(slot);
			}
		}
		if (converted.isEmpty()) {
			return false;
		}
		out.put("Items", converted);
		return true;
	}

	private Optional<Identifier> lootTable(String name) {
		if (name.isEmpty() || name.equals("minecraft:")) {
			return Optional.empty();
		}
		Identifier id = Identifier.tryParse(name);
		if (id == null || !id.getNamespace().equals("minecraft") && !id.getNamespace().equals("ancientwarfare")) {
			miss("loot table " + name);
			return Optional.of(FALLBACK_LOOT);
		}
		return Optional.of(renamedLootTable(id));
	}

	/** Some tables were moved in the game, and others in the mod after the structures were made. */
	private static Identifier renamedLootTable(Identifier id) {
		String path = id.getPath();
		if (id.getNamespace().equals("minecraft")) {
			return path.equals("chests/village_blacksmith") ? id.withPath("chests/village/village_weaponsmith") : id;
		}
		if (path.startsWith("inject/chests/")) {
			return id.withPath("chests/inject/" + path.substring("inject/chests/".length()));
		}
		if (path.startsWith("chests/rustic_")) {
			return id.withPath("chests/compat/rustic/" + path.substring("chests/".length()));
		}
		if (path.startsWith("chests/bap_")) {
			return id.withPath("chests/compat/betteranimalsplus/betteranimalsplus_" + path.substring("chests/bap_".length()));
		}
		return id;
	}

	private LootSettings loot(CompoundTag settings) {
		Optional<Identifier> table = settings.getBooleanOr("hasLoot", false) ? lootTable(settings.getStringOr("lootTableName", "")) : Optional.empty();
		Optional<EntityType<?>> entity = Optional.empty();
		CompoundTag entityData = new CompoundTag();
		if (settings.getBooleanOr("spawnEntity", false)) {
			String name = settings.getStringOr("entity", "");
			CompoundTag converted = LegacyMobs.convert(registries, name, settings.getCompoundOrEmpty("entityNBT"));
			if (converted != null) {
				entity = Optional.of(BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse(converted.getStringOr("id", ""))));
				converted.remove("id");
				entityData = converted;
			} else {
				miss("trap entity " + name);
			}
		}
		List<MobEffectInstance> effects = new ArrayList<>();
		if (settings.getBooleanOr("splashPotion", false)) {
			ListTag list = settings.getListOrEmpty("effects");
			for (int i = 0; i < list.size(); i++) {
				CompoundTag effect = list.getCompoundOrEmpty(i);
				Identifier id = Identifier.tryParse(effect.getStringOr("RegistryName", ""));
				if (id != null) {
					BuiltInRegistries.MOB_EFFECT.get(id).ifPresent(holder -> effects.add(new MobEffectInstance(holder, effect.getIntOr("Duration", 200), Math.clamp(effect.getIntOr("Amplifier", 0), 0, 255))));
				}
			}
		}
		String message = settings.getBooleanOr("hasMessage", false) ? settings.getStringOr("playerMessage", "") : "";
		return new LootSettings(table, Math.clamp(settings.getIntOr("lootRolls", 1), 1, 20), entity, entityData, effects, message);
	}

	private StructureData.@Nullable Entry convertOwn(String name, CompoundTag properties, CompoundTag rule, CompoundTag old) {
		String variant = properties.getStringOr("variant", "oak");
		// The rule knows how the block was turned when it was scanned, its data does not.
		Direction facing = Direction.byName(rule.getStringOr("facing", properties.getStringOr("facing", "north")));
		if (facing == null || facing.getAxis().isVertical()) {
			facing = Direction.NORTH;
		}
		if (rule.contains("orientation")) {
			facing = Direction.from3DDataValue(rule.getIntOr("orientation", 2));
		}
		if (properties.getStringOr("visible", "true").equals("false") || properties.getStringOr("invisible", "false").equals("true")) {
			return StructureData.Entry.AIR;
		}
		return switch (name) {
			// The gates bring these with them, the others only make sense where they were scanned.
			case "gate_proxy", "structure_scanner_block" -> StructureData.Entry.AIR;
			case "statue" -> statue(old, facing);
			case "chair" -> decor(AWDecorBlocks.CHAIRS.get(variant), facing);
			case "stool" -> plain(AWDecorBlocks.STOOLS.get(variant));
			case "table" -> plain(AWDecorBlocks.TABLES.get(variant));
			case "bench" -> new StructureData.Entry(AWDecorBlocks.BENCHES.get(variant).defaultBlockState()
					.setValue(BenchBlock.AXIS, properties.getStringOr("axis", "x").equals("z") ? Direction.Axis.Z : Direction.Axis.X), null);
			case "altar_candle" -> plain(AWDecorBlocks.ALTAR_CANDLES.get(color(old)));
			case "altar_long_cloth" -> plain(AWDecorBlocks.ALTAR_LONG_CLOTHS.get(color(old)));
			case "altar_short_cloth" -> plain(AWDecorBlocks.ALTAR_SHORT_CLOTHS.get(color(old)));
			case "fire_pit" -> lit(switch (variant) {
				case "log" -> AWDecorBlocks.FIRE_PIT_LOG;
				case "square" -> AWDecorBlocks.FIRE_PIT_SQUARE;
				default -> AWDecorBlocks.FIRE_PIT;
			}, properties);
			case "brazier_ember" -> lit(AWDecorBlocks.BRAZIER_EMBER, properties);
			case "brazier_flame" -> lit(AWDecorBlocks.BRAZIER_FLAME, properties);
			case "stake" -> isFirstPart(properties) ? stake(old, properties, facing) : StructureData.Entry.AIR;
			case "gravestone" -> withLoot(decor(AWDecorBlocks.GRAVESTONES.get(Math.clamp(old.getIntOr("variant", 1), 1, 8) - 1), facing), old);
			case "urn" -> withLoot(plain(AWDecorBlocks.URN), old);
			case "loot_basket" -> withLoot(decor(AWDecorBlocks.LOOT_BASKET, facing), old);
			case "wooden_coffin", "stone_coffin" -> coffin(name, rule, old);
			case "totem_part" -> rule.getBooleanOr("mainBlock", false)
					? decor(AWDecorBlocks.TOTEMS.get(TOTEMS[Math.clamp(rule.getIntOr("variant", 0), 0, TOTEMS.length - 1)]), facing) : StructureData.Entry.AIR;
			case "golden_idol" -> properties.getStringOr("bottom_part", "true").equals("true") ? decor(AWDecorBlocks.GOLDEN_IDOL, facing) : StructureData.Entry.AIR;
			case "advanced_loot_chest" -> chest(rule, old, facing);
			case "advanced_spawner" -> spawner(old);
			case "sound_block" -> soundBlock(old);
			case "decorative_flag" -> flag(AWBlocks.FACTION_BANNER, properties, old);
			case "coin_stack_gold", "coin_stack_copper", "coin_stack_silver", "coin_stack_ancient" -> {
				BlockState state = AWBlocks.COIN_STACK.defaultBlockState()
						.setValue(io.github.steaf23.ancientwarfare.structure.block.CoinStackBlock.STACK_SIZE,
								io.github.steaf23.ancientwarfare.structure.block.CoinStackBlock.StackSize.byAmount(Integer.parseInt(properties.getStringOr("size", "8"))))
						.setValue(io.github.steaf23.ancientwarfare.structure.block.CoinStackBlock.METAL,
								io.github.steaf23.ancientwarfare.core.util.CoinMetal.fromName(name.substring("coin_stack_".length())));
				yield new StructureData.Entry(state, null);
			}
			default -> {
				Block block = BuiltInRegistries.BLOCK.getValue(AncientWarfare.id(name));
				if (block == Blocks.AIR) {
					yield null;
				}
				if (block instanceof DecorBlock decor && decor.spec().size() > 1 && !isFirstPart(properties)) {
					yield StructureData.Entry.AIR;
				}
				if (name.equals("protection_flag")) {
					yield flag(block, properties, old);
				}
				yield new StructureData.Entry(withFacing(block.defaultBlockState(), facing), null);
			}
		};
	}

	private static boolean isFirstPart(CompoundTag properties) {
		String part = properties.getStringOr("part", "bottom");
		return part.equals("bottom") || part.equals("south");
	}

	private static BlockState withFacing(BlockState state, Direction facing) {
		for (Property<?> property : state.getProperties()) {
			if (property.getName().equals("facing")) {
				return withValue(state, property, facing.getSerializedName());
			}
		}
		return state;
	}

	private static <T extends Comparable<T>> BlockState withValue(BlockState state, Property<T> property, String value) {
		return property.getValue(value).map(v -> state.setValue(property, v)).orElse(state);
	}

	private static StructureData.Entry plain(@Nullable Block block) {
		return block == null ? StructureData.Entry.AIR : new StructureData.Entry(block.defaultBlockState(), null);
	}

	private static StructureData.Entry decor(@Nullable Block block, Direction facing) {
		return block == null ? StructureData.Entry.AIR : new StructureData.Entry(block.defaultBlockState().setValue(DecorBlock.FACING, facing), null);
	}

	private static StructureData.Entry lit(Block block, CompoundTag properties) {
		return new StructureData.Entry(block.defaultBlockState().setValue(FireDecorBlock.LIT, properties.getStringOr("lit", "true").equals("true")), null);
	}

	private StructureData.Entry withLoot(StructureData.Entry entry, CompoundTag old) {
		return new StructureData.Entry(entry.state(), lootData("ancientwarfare:loot_decor", loot(old.getCompoundOrEmpty("lootSettings"))));
	}

	private @Nullable CompoundTag lootData(String id, LootSettings loot) {
		if (loot.isEmpty()) {
			return null;
		}
		CompoundTag data = new CompoundTag();
		data.putString("id", id);
		data.store("loot_settings", LootSettings.CODEC, LegacyMobs.ops(registries), loot);
		return data;
	}

	private StructureData.Entry coffin(String name, CompoundTag rule, CompoundTag old) {
		if (!rule.getBooleanOr("mainBlock", false)) {
			return StructureData.Entry.AIR;
		}
		CoffinBlock.Kind kind;
		try {
			kind = CoffinBlock.Kind.valueOf(old.getStringOr("variant", "").toUpperCase(Locale.ROOT));
		} catch (IllegalArgumentException e) {
			kind = name.equals("stone_coffin") ? CoffinBlock.Kind.STONE : CoffinBlock.Kind.OAK;
		}
		String direction = old.getStringOr("direction", "north");
		Direction facing = Direction.byName(direction.contains("_") ? direction.substring(0, direction.indexOf('_')) : direction);
		boolean upright = old.getBooleanOr("upright", false) && !kind.isStone();
		BlockState state = (upright ? AWDecorBlocks.UPRIGHT_COFFINS : AWDecorBlocks.COFFINS).get(kind).defaultBlockState()
				.setValue(DecorBlock.FACING, facing == null ? Direction.NORTH : facing);
		return new StructureData.Entry(state, lootData("ancientwarfare:coffin", loot(old.getCompoundOrEmpty("lootSettings"))));
	}

	private StructureData.Entry chest(CompoundTag rule, CompoundTag old, Direction facing) {
		BlockState chest = Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, facing);
		LootSettings loot = loot(old.getCompoundOrEmpty("lootSettings"));
		CompoundTag data = new CompoundTag();
		if (loot.lootTable().isPresent()) {
			data.putString("LootTable", new RolledLoot(loot.lootTable().get(), loot.rolls()).id().toString());
		} else {
			writeItems(rule, old, data);
		}
		if (!data.isEmpty()) {
			data.putString("id", "minecraft:chest");
		}
		LootSettings trap = new LootSettings(Optional.empty(), 1, loot.entity(), loot.entityData(), loot.effects(), loot.message());
		if (trap.isEmpty()) {
			return new StructureData.Entry(chest, data.isEmpty() ? null : data);
		}
		data.putString("id", "minecraft:chest");
		CompoundTag ward = new CompoundTag();
		ward.putString("id", "ancientwarfare:warded_block");
		ward.store("block_capture", CapturedBlockInfo.CODEC, new CapturedBlockInfo(chest, data));
		ward.store("trap", LootSettings.CODEC, LegacyMobs.ops(registries), trap);
		return new StructureData.Entry(AWBlocks.WARDED_BLOCK.defaultBlockState(), ward);
	}

	private StructureData.Entry spawner(CompoundTag old) {
		CompoundTag settings = old.getCompoundOrEmpty("spawnerSettings");
		List<AdvancedSpawnerSettings.SpawnGroup> groups = new ArrayList<>();
		ListTag oldGroups = settings.getListOrEmpty("spawnGroups");
		for (int i = 0; i < oldGroups.size(); i++) {
			CompoundTag group = oldGroups.getCompoundOrEmpty(i);
			List<AdvancedSpawnerSettings.SpawnEntry> entries = new ArrayList<>();
			ListTag oldEntries = group.getListOrEmpty("settingsList");
			for (int j = 0; j < oldEntries.size(); j++) {
				CompoundTag entry = oldEntries.getCompoundOrEmpty(j);
				String mobName = entry.getStringOr("entityId", "");
				if (entry.getIntOr("remainingSpawnCount", -1) == 0) {
					continue;
				}
				CompoundTag mob = LegacyMobs.convert(registries, mobName, entry.getCompoundOrEmpty("customTag"));
				if (mob == null) {
					miss("spawner entity " + mobName);
					continue;
				}
				Identifier id = Identifier.parse(mob.getStringOr("id", ""));
				mob.remove("id");
				entries.add(new AdvancedSpawnerSettings.SpawnEntry(entry.getIntOr("minToSpawn", 1), entry.getIntOr("maxToSpawn", 4), entry.getIntOr("remainingSpawnCount", -1), id, mob));
			}
			if (!entries.isEmpty()) {
				groups.add(new AdvancedSpawnerSettings.SpawnGroup(Math.max(1, group.getIntOr("groupWeight", 1)), entries));
			}
		}
		if (groups.isEmpty()) {
			return StructureData.Entry.AIR;
		}
		boolean transparent = settings.getBooleanOr("transparent", false);
		AdvancedSpawnerSettings converted = AdvancedSpawnerSettings.builder()
				.groups(groups)
				.minDelayTicks(settings.getIntOr("minDelay", 100))
				.maxDelayTicks(settings.getIntOr("maxDelay", 200))
				.lightSensitive(settings.getBooleanOr("lightSensitive", false))
				.playerRange(settings.getIntOr("playerRange", 8))
				.redstoneSensitive(settings.getBooleanOr("respondToRedstone", false))
				.redstonePulse(settings.getBooleanOr("redstoneMode", false))
				.spawnRange(settings.getIntOr("spawnRange", 0))
				.transparent(transparent)
				.spawnYOffset(settings.getIntOr("spawnYOffset", 0))
				.xpToDrop(settings.getIntOr("xpToDrop", 0))
				.mobRange(settings.getIntOr("mobRange", 1))
				.debugMode(settings.getBooleanOr("debugMode", false))
				.maximumAllowedNearbyEntities(settings.getIntOr("maxNearbyMonsters", 0))
				.build();
		CompoundTag data = new CompoundTag();
		data.putString("id", "ancientwarfare:advanced_spawner");
		data.store("settings", AdvancedSpawnerSettings.CODEC, LegacyMobs.ops(registries), converted);
		data.putInt("ticks_until_next_attempt", settings.getIntOr("spawnDelay", converted.maxDelayTicks()));
		BlockState state = AWBlocks.ADVANCED_SPAWNER.defaultBlockState()
				.setValue(io.github.steaf23.ancientwarfare.structure.block.advancedspawner.AdvancedSpawnerBlock.TRANSPARENT, transparent);
		return new StructureData.Entry(state, data);
	}

	private static StructureData.Entry stake(CompoundTag old, CompoundTag properties, Direction facing) {
		Identifier entity = Identifier.tryParse(old.getStringOr("entityName", ""));
		boolean known = entity != null && !entity.getPath().isEmpty() && BuiltInRegistries.ENTITY_TYPE.containsKey(entity);
		CompoundTag data = new CompoundTag();
		data.putString("id", "ancientwarfare:stake");
		data.store("victim", StakeBlockEntity.Victim.CODEC, new StakeBlockEntity.Victim(known ? Optional.of(entity) : Optional.empty(), known && old.getBooleanOr("entityOnFire", false)));
		boolean lit = old.getBooleanOr("burns", properties.getStringOr("on_fire", "false").equals("true"));
		return new StructureData.Entry(AWDecorBlocks.STAKE.defaultBlockState().setValue(DecorBlock.FACING, facing).setValue(FireDecorBlock.LIT, lit), data);
	}

	private static StructureData.Entry statue(CompoundTag old, Direction facing) {
		CompoundTag info = old.getCompoundOrEmpty("entityStatueInfo");
		if (!info.contains("statueEntityName")) {
			// Nobody could see these.
			return StructureData.Entry.AIR;
		}
		Map<String, StatueInfo.Transform> parts = new HashMap<>();
		ListTag oldParts = info.getListOrEmpty("partTransforms");
		for (int i = 0; i < oldParts.size(); i++) {
			CompoundTag part = oldParts.getCompoundOrEmpty(i);
			parts.put(part.getStringOr("name", ""), transform(part.getCompoundOrEmpty("transform")));
		}
		CompoundTag data = new CompoundTag();
		data.putString("id", "ancientwarfare:statue");
		data.store("statue", StatueInfo.CODEC, new StatueInfo(info.getStringOr("statueEntityName", "Zombie"), transform(info.getCompoundOrEmpty("overallTransform")), parts));
		return new StructureData.Entry(AWBlocks.STATUE.defaultBlockState().setValue(StatueBlock.FACING, facing), data);
	}

	private static StatueInfo.Transform transform(CompoundTag old) {
		return new StatueInfo.Transform(old.getFloatOr("offsetX", 0), old.getFloatOr("offsetY", 0), old.getFloatOr("offsetZ", 0),
				old.getFloatOr("rotationX", 0), old.getFloatOr("rotationY", 0), old.getFloatOr("rotationZ", 0), old.getFloatOr("scale", 1));
	}

	/** Sounds that belong to somebody else were left out, see tools/convert_sounds.py. */
	private static boolean comesWithTheMod(Identifier sound) {
		if (!sound.getNamespace().equals(AncientWarfare.MOD_ID) || !sound.getPath().startsWith("structure.")) {
			return true;
		}
		String file = "assets/ancientwarfare/sounds/" + sound.getPath().replace('.', '/') + ".ogg";
		return FabricLoader.getInstance().getModContainer(AncientWarfare.MOD_ID).flatMap(mod -> mod.findPath(file)).isPresent();
	}

	private StructureData.Entry soundBlock(CompoundTag old) {
		CompoundTag tune = old.getCompoundOrEmpty("tuneData");
		List<SoundSettings.Entry> sounds = new ArrayList<>();
		ListTag entries = tune.getListOrEmpty("entries");
		for (int i = 0; i < entries.size(); i++) {
			CompoundTag entry = entries.getCompoundOrEmpty(i);
			String name = entry.getStringOr("name", "");
			Identifier id = Identifier.tryParse(name.replace("ancientwarfarestructure:structures/", "ancientwarfare:structure.").replace("entity.evocation_illager", "entity.evoker"));
			if (id != null && !id.getPath().isEmpty() && comesWithTheMod(id)) {
				sounds.add(new SoundSettings.Entry(id, entry.getFloatOr("length", 5), entry.getIntOr("volume", 100)));
			}
		}
		BlockState disguise = Blocks.AIR.defaultBlockState();
		Identifier block = Identifier.tryParse(old.getStringOr("block", ""));
		if (block != null && BuiltInRegistries.BLOCK.containsKey(block)) {
			disguise = BuiltInRegistries.BLOCK.getValue(block).defaultBlockState();
		}
		int time = tune.getIntOr("timeOfDay", 0);
		SoundSettings settings = new SoundSettings(sounds, tune.getIntOr("minDelay", 0), tune.getIntOr("maxDelay", 0), tune.getBooleanOr("random", false),
				tune.getBooleanOr("playerEntry", false), tune.getBooleanOr("playOnce", false), tune.getBooleanOr("whenInRange", false), tune.getIntOr("playerRange", 20),
				tune.getIntOr("soundRange", 64), tune.getBooleanOr("limitedRepetitions", false) ? tune.getIntOr("repetitions", 1) : 0,
				SoundSettings.Time.values()[Math.clamp(time, 0, 2)], tune.getBooleanOr("protectionFlagTurnOff", false));
		CompoundTag data = new CompoundTag();
		data.putString("id", "ancientwarfare:sound_block");
		data.store("sound_settings", SoundSettings.CODEC, settings);
		if (!disguise.isAir()) {
			data.store("disguise", BlockState.CODEC, disguise);
		}
		return new StructureData.Entry(AWBlocks.SOUND_BLOCK.defaultBlockState(), data);
	}

	private StructureData.Entry flag(Block block, CompoundTag properties, CompoundTag old) {
		BlockState state = block.defaultBlockState();
		if (state.hasProperty(BlockStateProperties.ROTATION_16)) {
			state = state.setValue(BlockStateProperties.ROTATION_16, Integer.parseInt(properties.getStringOr("rotation", "0")) & 15);
		}
		String faction = old.getStringOr("name", "neutral");
		CompoundTag data = new CompoundTag();
		data.putString("id", BuiltInRegistries.BLOCK.getKey(block).toString());
		DataComponentMap.Builder components = DataComponentMap.builder()
				.set(AWComponents.FACTION_ITEM, ResourceKey.create(Factions.FACTION_REGISTRY_KEY, AncientWarfare.id(faction)));
		data.store("components", DataComponentMap.CODEC, LegacyMobs.ops(registries), components.build());
		return new StructureData.Entry(state, data);
	}

	/** Any color could be chosen in the original, here it is the closest dye. */
	private static DyeColor color(CompoundTag old) {
		if (!old.getBooleanOr("customColor", false)) {
			return DyeColor.byId(15 - Math.clamp(old.getIntOr("dyeColor", 0), 0, 15));
		}
		int color = old.getIntOr("color", 0xffffff);
		DyeColor best = DyeColor.WHITE;
		int bestDistance = Integer.MAX_VALUE;
		for (DyeColor dye : DyeColor.values()) {
			int distance = 0;
			for (int shift = 0; shift <= 16; shift += 8) {
				int difference = (DyeColors.of(dye) >> shift & 0xff) - (color >> shift & 0xff);
				distance += difference * difference;
			}
			if (distance < bestDistance) {
				bestDistance = distance;
				best = dye;
			}
		}
		return best;
	}
}
