package io.github.steaf23.ancientwarfare.gametest;

import io.github.steaf23.ancientwarfare.npc.item.NpcEquipmentFixed;
import net.minecraft.world.entity.ai.attributes.Attributes;
import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import io.github.steaf23.ancientwarfare.core.crafting.EngineeringStationBlockEntity;
import io.github.steaf23.ancientwarfare.core.crafting.ResearchRecipe;
import io.github.steaf23.ancientwarfare.core.crafting.ShapedResearchRecipe;
import io.github.steaf23.ancientwarfare.core.crafting.ShapelessResearchRecipe;
import io.github.steaf23.ancientwarfare.core.registry.AWBlocks;
import io.github.steaf23.ancientwarfare.core.registry.AWComponents;
import io.github.steaf23.ancientwarfare.core.registry.AWItems;
import io.github.steaf23.ancientwarfare.core.registry.AWResources;
import io.github.steaf23.ancientwarfare.core.research.CountedIngredient;
import io.github.steaf23.ancientwarfare.core.research.PlayerResearch;
import io.github.steaf23.ancientwarfare.core.research.ResearchData;
import io.github.steaf23.ancientwarfare.core.research.ResearchGoal;
import io.github.steaf23.ancientwarfare.core.research.ResearchStationBlockEntity;
import io.github.steaf23.ancientwarfare.npc.entity.faction.FactionNpc;
import io.github.steaf23.ancientwarfare.npc.faction.FactionNpcData;
import io.github.steaf23.ancientwarfare.npc.faction.FactionTrade;
import io.github.steaf23.ancientwarfare.structure.template.StructureHeader;
import io.github.steaf23.ancientwarfare.structure.template.StructureLibrary;
import io.github.steaf23.ancientwarfare.structure.template.StructurePlacer;
import io.github.steaf23.ancientwarfare.vehicle.Ammo;
import io.github.steaf23.ancientwarfare.vehicle.VehicleArmor;
import io.github.steaf23.ancientwarfare.vehicle.VehicleItems;
import io.github.steaf23.ancientwarfare.vehicle.VehicleMissile;
import io.github.steaf23.ancientwarfare.vehicle.VehicleType;
import io.github.steaf23.ancientwarfare.vehicle.VehicleUpgrade;
import io.github.steaf23.ancientwarfare.vehicle.WarVehicle;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

import static io.github.steaf23.ancientwarfare.gametest.SmokeTest.check;
import static io.github.steaf23.ancientwarfare.gametest.SmokeTest.player;
import static io.github.steaf23.ancientwarfare.gametest.SmokeTest.useOn;

/** Goes through all of the recipes, research, vehicles, ammunition, npcs, trades, structures and sounds. */
class EverythingTest {
	private final ClientGameTestContext context;
	private final TestSingleplayerContext game;
	private final BlockPos ground;
	private final List<String> problems = new ArrayList<>();
	private final List<String> all = new ArrayList<>();
	/** The original gives nothing for these either. The last one is only for structures that could not be converted. */
	private static final java.util.Set<String> DROP_NOTHING = java.util.Set.of("advanced_spawner", "urn", "invalid_conversion");

	EverythingTest(ClientGameTestContext context, TestSingleplayerContext game, BlockPos ground) {
		this.context = context;
		this.game = game;
		this.ground = ground;
	}

	void run() {
		step("recipes", this::testRecipes);
		step("goals", this::testGoals);
		step("weapons", this::testWeapons);
		step("factions", this::testFactions);
		step("trades", this::testTrades);
		step("sounds", this::testSounds);
		step("drops", this::testDrops);
		step("legacy", this::testLegacyBlocks);
		step("library", this::testLibrary);
		SmokeTest.check(all.isEmpty(), "Everything: " + String.join("\n", all));
	}

	private void step(String name, Runnable test) {
		if (!SmokeTest.shouldRun(name)) {
			return;
		}
		problems.clear();
		game.getServer().runCommand("gamemode creative @a");
		game.getServer().runCommand("kill @e[type=!player]");
		look(0, 8, -14, 0, 30);
		try {
			test.run();
		} catch (AssertionError | RuntimeException e) {
			problems.add(e.toString());
			e.printStackTrace(System.out);
		}
		System.out.println("ALL " + name + ": " + problems.size() + " problems");
		problems.forEach(problem -> System.out.println("ALL - " + problem));
		all.addAll(problems);
	}

	private void look(double x, double y, double z, int yaw, int pitch) {
		game.getServer().runCommand(String.format(Locale.ROOT, "tp @a %.2f %.2f %.2f %d %d", ground.getX() + 0.5 + x, ground.getY() + 1 + y, ground.getZ() + 0.5 + z, yaw, pitch));
		context.waitTicks(10);
	}

	private void log(String text) {
		System.out.println("ALL   " + text);
	}

	// ---- Recipes

	private static ItemStack first(CountedIngredient ingredient, ServerLevel level) {
		return ingredient.ingredient().display().resolveForStacks(net.minecraft.world.item.crafting.display.SlotDisplayContext.fromLevel(level)).stream().filter(ingredient::test).findFirst()
				.map(stack -> stack.copyWithCount(ingredient.count())).orElse(ItemStack.EMPTY);
	}

	private static Object field(Object object, String name) {
		try {
			var field = object.getClass().getDeclaredField(name);
			field.setAccessible(true);
			return field.get(object);
		} catch (ReflectiveOperationException e) {
			throw new AssertionError(e);
		}
	}

	/** Puts the ingredients in the engineering station, and looks what it makes. */
	@SuppressWarnings("unchecked")
	private void testRecipes() {
		game.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			Registry<ResearchGoal> goals = ResearchGoal.registry(level.registryAccess());
			List<Identifier> everything = goals.keySet().stream().toList();
			int count = 0;
			int vanilla = 0;
			List<String> chosen = new ArrayList<>();
			Set<Item> made = new HashSet<>();
			for (RecipeHolder<?> holder : level.recipeAccess().getRecipes()) {
				if (!holder.id().identifier().getNamespace().equals(AncientWarfare.MOD_ID)) {
					continue;
				}
				String id = holder.id().identifier().getPath();
				Recipe<?> any = holder.value();
				if (!(any instanceof ResearchRecipe recipe)) {
					vanilla++;
					if (any.placementInfo().isImpossibleToPlace()) {
						problems.add(id + " needs something that does not exist");
					}
					any.display().forEach(display -> display.result().resolveForStacks(net.minecraft.world.item.crafting.display.SlotDisplayContext.fromLevel(level)).forEach(stack -> made.add(stack.getItem())));
					continue;
				}
				count++;
				made.add(recipe.result().create().getItem());
				if (goals.getValue(recipe.research()) == null) {
					problems.add(id + " needs the unknown research " + recipe.research());
				}
				List<ItemStack> stacks = grid(recipe, level);
				for (List<Identifier> known : List.of(List.of(recipe.research()), everything)) {
					var options = EngineeringStationBlockEntity.findOptions(level, stacks, new PlayerResearch(known, List.of(), Optional.empty(), 0), true).affordable();
					var craft = options.craft(holder.id().identifier());
					ItemStack wanted = recipe.result().create();
					if (known.size() > 1 && !options.craft(null).map(c -> ItemStack.matches(c.result(), wanted)).orElse(false)) {
						chosen.add(id);
					}
					if (craft.isEmpty() || !ItemStack.matches(craft.get().result(), wanted)) {
						problems.add(id + (known.size() == 1 ? "" : " with all research") + " makes " + craft.map(c -> c.result().toString()).orElse("nothing") + " and not " + wanted + " of " + stacks.stream().filter(stack -> !stack.isEmpty()).toList());
						break;
					}
				}
				if (EngineeringStationBlockEntity.findOptions(level, stacks, PlayerResearch.EMPTY, true).craft(null).filter(craft -> ItemStack.isSameItem(craft.result(), recipe.result().create())).isPresent()) {
					problems.add(id + " can be made without its research");
				}
			}
			log("have to be chosen with the buttons: " + chosen);
			log(count + " recipes with research and " + vanilla + " without");
			log("without a recipe: " + new TreeSet<>(BuiltInRegistries.ITEM.stream().filter(item -> BuiltInRegistries.ITEM.getKey(item).getNamespace().equals(AncientWarfare.MOD_ID) && !made.contains(item)).map(item -> BuiltInRegistries.ITEM.getKey(item).getPath()).toList()));
		});
	}

	/** Researches everything in a station, in the order of what it needs. */
	private void testGoals() {
		BlockPos pos = ground.above();
		game.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			UUID id = player(server).getUUID();
			ResearchData data = ResearchData.get(server);
			data.update(id, _ -> PlayerResearch.EMPTY);
			level.setBlockAndUpdate(pos, AWBlocks.RESEARCH_STATION.defaultBlockState());
			ResearchStationBlockEntity station = (ResearchStationBlockEntity) level.getBlockEntity(pos);
			ItemStack book = new ItemStack(AWItems.RESEARCH_BOOK);
			book.set(AWComponents.RESEARCHER, player(server).nameAndId());
			station.setItem(0, book);
			Registry<ResearchGoal> goals = ResearchGoal.registry(level.registryAccess());
			for (int round = 0; round < goals.size() && data.of(id).completed().size() < goals.size(); round++) {
				for (Identifier goal : goals.keySet()) {
					if (data.of(id).hasCompleted(goal) || !goals.getValue(goal).dependencies().stream().allMatch(data.of(id)::hasCompleted)) {
						continue;
					}
					List<CountedIngredient> resources = goals.getValue(goal).resources();
					for (int i = 0; i < 9; i++) {
						ItemStack stack = i < resources.size() ? first(resources.get(i), level) : ItemStack.EMPTY;
						if (i < resources.size() && stack.isEmpty()) {
							problems.add(goal + " needs an item that does not exist");
						}
						if (stack.getCount() > stack.getMaxStackSize()) {
							problems.add(goal + " needs " + stack + ", which does not fit in a slot");
						}
						station.setItem(ResearchStationBlockEntity.FIRST_RESOURCE_SLOT + i, stack);
					}
					data.update(id, research -> research.enqueue(goal, goals));
					for (int tick = 0; tick < 60 + goals.getValue(goal).time() && !data.of(id).hasCompleted(goal); tick++) {
						station.addEnergy(1);
						ResearchStationBlockEntity.serverTick(level, pos, level.getBlockState(pos), station);
					}
					if (!data.of(id).hasCompleted(goal)) {
						problems.add(goal + " was not researched: " + data.of(id));
						data.update(id, research -> new PlayerResearch(new ArrayList<>(research.completed()) {{ add(goal); }}, List.of(), Optional.empty(), 0));
					}
				}
			}
			log(data.of(id).completed().size() + " of " + goals.size() + " goals researched, " + goals.keySet().stream().mapToInt(goal -> goals.getValue(goal).time()).sum() / 1200 + " minutes in all");
			check(data.of(id).completed().size() == goals.size(), "Some goals can't be reached");
			level.removeBlock(pos, false);
		});
	}

	// ---- Vehicles

	/** Every vehicle shoots everything that fits in it, with all of the armor and upgrades that it takes. */
	private void testWeapons() {
		int shots = 0;
		for (VehicleType type : VehicleType.ALL) {
			List<Ammo> kinds = type.weapon.usesAmmo() ? Ammo.all().stream().filter(ammo -> ammo.isFor(type.weapon) && ammo.weight <= type.maxAmmoWeight).toList() : java.util.Collections.singletonList(null);
			if (kinds.isEmpty()) {
				problems.add(type + " has no ammunition");
			}
			UUID id = game.getServer().computeOnServer(server -> {
				WarVehicle vehicle = WarVehicle.create(server.overworld(), type, 4);
				vehicle.snapTo(new Vec3(ground.getX() + 0.5, ground.getY() + 1, ground.getZ() + 0.5), 0, 0);
				server.overworld().addFreshEntity(vehicle);
				List<VehicleUpgrade> upgrades = java.util.Arrays.stream(VehicleUpgrade.values()).filter(type::accepts).toList();
				for (int i = 0; i < type.upgradeSlots && !upgrades.isEmpty(); i++) {
					vehicle.upgradeItems().setItem(i, new ItemStack(VehicleItems.UPGRADES.get(upgrades.get(i % upgrades.size()))));
				}
				VehicleArmor[] armors = VehicleArmor.values();
				for (int i = 0; i < type.armorSlots; i++) {
					vehicle.armorItems().setItem(i, new ItemStack(VehicleItems.ARMOR.get(armors[i % armors.length])));
				}
				return vehicle.getUUID();
			});
			context.waitTicks(5);
			for (Ammo ammo : kinds) {
				if (ammo == null) {
					game.getServer().runOnServer(server -> vehicle(server.overworld(), id).fire());
					context.waitTicks(40);
					continue;
				}
				shots++;
				boolean ready = false;
				for (int i = 0; i < 400 && !ready; i += 5) {
					ready = game.getServer().computeOnServer(server -> vehicle(server.overworld(), id).weapon().isReady());
					context.waitTicks(ready ? 0 : 5);
				}
				boolean loaded = ready;
				game.getServer().runOnServer(server -> {
					WarVehicle vehicle = vehicle(server.overworld(), id);
					vehicle.ammoItems().clearContent();
					vehicle.ammoItems().setItem(0, new ItemStack(VehicleItems.AMMO.get(ammo), 64));
					vehicle.selectAmmo(ammo);
					if (!loaded || !vehicle.canFire()) {
						problems.add(type + " can't shoot " + ammo.name());
					}
					vehicle.fire();
				});
				boolean seen = false;
				for (int i = 0; i < 150 && !seen; i++) {
					context.waitTick();
					seen = game.getServer().computeOnServer(server -> {
						for (Entity entity : server.overworld().getAllEntities()) {
							if (entity instanceof VehicleMissile missile && missile.ammo() == ammo.projectile()) {
								return true;
							}
						}
						return false;
					});
				}
				if (!seen) {
					problems.add(type + " shot nothing with " + ammo.name());
				}
				game.getServer().runCommand("kill @e[type=ancientwarfare:vehicle_missile]");
				game.getServer().runOnServer(server -> {
					List<Entity> entities = new ArrayList<>();
					server.overworld().getAllEntities().forEach(entities::add);
					for (Entity entity : entities) {
						if (entity instanceof VehicleMissile) {
							entity.discard();
						}
					}
					if (vehicle(server.overworld(), id) == null) {
						problems.add(type + " broke itself with " + ammo.name());
					}
				});
				if (game.getServer().computeOnServer(server -> vehicle(server.overworld(), id) == null)) {
					break;
				}
			}
			game.getServer().runOnServer(server -> {
				WarVehicle vehicle = vehicle(server.overworld(), id);
				if (vehicle != null) {
					vehicle.discard();
				}
			});
		}
		log(VehicleType.ALL.size() + " vehicles with " + shots + " combinations of ammunition");
	}

	private static WarVehicle vehicle(ServerLevel level, UUID id) {
		return (WarVehicle) level.getEntity(id);
	}

	// ---- Npcs

	/** Every npc of every faction is placed with its item, lives for a while and says who it is. */
	private void testFactions() {
		look(0, 4, -13, 0, 12);
		List<Identifier> factions = game.getServer().computeOnServer(_ -> new ArrayList<>(AWResources.factionIds()));
		int count = 0;
		for (Identifier faction : factions) {
			List<FactionNpcData> npcs = game.getServer().computeOnServer(_ -> List.copyOf(AWResources.npcsInFaction(faction)));
			if (npcs.isEmpty()) {
				problems.add(faction + " has nobody");
			}
			game.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				for (int i = 0; i < npcs.size(); i++) {
					FactionNpcData data = npcs.get(i);
					int before = faction(level).size();
					try {
						useOn(player(server), FactionNpc.itemFromNpcData(level.registryAccess(), data), ground.offset(i % 8 * 3 - 10, 0, i / 8 * 4 - 4));
					} catch (RuntimeException e) {
						problems.add(data.id() + ": " + e);
						continue;
					}
					if (faction(level).size() <= before) {
						problems.add(data.id() + " was not placed");
					}
				}
			});
			game.getServer().runCommand("clear @a");
			context.waitTicks(30);
			context.takeScreenshot("faction_" + faction.getPath());
			count += npcs.size();
			game.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				for (FactionNpc npc : faction(level)) {
					String path = String.valueOf(npc.getFullNpcId());
					if (npc.getName().getString().contains("ancientwarfare") || npc.getName().getString().contains("entity.")) {
						problems.add(path + " has no name: " + npc.getName().getString());
					}
					FactionNpcData data = AWResources.npc(npc.getFullNpcId());
					data.defaultAttributes().forEach((id, value) -> {
						double actual = npc.getAttributeBaseValue(BuiltInRegistries.ATTRIBUTE.get(id).orElseThrow());
						if (Math.abs(actual - value) > 1e-6) {
							problems.add(path + " has " + actual + " " + id + " instead of " + value);
						}
					});
					// These keep their place.
					boolean stands = path.endsWith("/trader") || path.endsWith("/elite_archer");
					if (npc.getMaxHealth() < 5 || (npc.getAttributeValue(Attributes.MOVEMENT_SPEED) <= 0) != stands) {
						problems.add(path + " can't live or walk, or walks and shouldn't");
					}
					double height = npc.getBbHeight();
					if (height < data.size().minHeight() - 0.01 || height > data.size().maxHeight() + 0.01 || Math.abs(npc.getBbWidth() - height / 3 * data.size().thinness()) > 0.01) {
						problems.add(path + " is " + npc.getBbWidth() + " x " + height + " instead of " + data.size());
					}
					if (data.equipment() instanceof NpcEquipmentFixed fixed && fixed.mainHandItemId() != null && !BuiltInRegistries.ITEM.getKey(npc.getMainHandItem().getItem()).equals(fixed.mainHandItemId())) {
						problems.add(path + " holds " + npc.getMainHandItem() + " instead of " + fixed.mainHandItemId());
					}
					if (npc.getName().getString().equals("Faction Npc")) {
						problems.add(path + " has the name of its entity type");
					}
					if (data.mount().isPresent() && (npc.getVehicle() == null || npc.getVehicle().getType() != data.mount().get().type())) {
						problems.add(path + " rides " + npc.getVehicle() + " instead of " + data.mount().get().type());
					}
					if (path.endsWith("/trader") && npc.getOffers().isEmpty()) {
						problems.add(path + " sells nothing");
					}
				}
			});
			game.getServer().runCommand("kill @e[type=!player]");
			game.getServer().runCommand("kill @e[type=!player]");
			context.waitTicks(2);
		}
		log(factions.size() + " factions with " + count + " npcs");
	}

	private static List<FactionNpc> faction(ServerLevel level) {
		List<FactionNpc> result = new ArrayList<>();
		for (Entity entity : level.getAllEntities()) {
			if (entity instanceof FactionNpc npc) {
				result.add(npc);
			}
		}
		return result;
	}

	private void testTrades() {
		game.getServer().runOnServer(server -> {
			Set<String> seen = new HashSet<>();
			for (Identifier faction : AWResources.factionIds()) {
				boolean sells = AWResources.npcsInFaction(faction).stream().anyMatch(npc -> npc.id().getPath().endsWith("/trader"));
				for (int i = 0; i < 200 && sells; i++) {
					List<FactionTrade> trades = AWResources.randomTradeList(faction, server.overworld().getRandom());
					if (trades.isEmpty()) {
						problems.add(faction + " has a trader without anything to sell");
						break;
					}
					for (FactionTrade trade : trades) {
						if (seen.add(trade.toString()) && !trade.trade().isValid()) {
							problems.add(faction + " has a wrong trade: " + trade);
						}
					}
				}
			}
			log(seen.size() + " different trades");
		});
	}

	// ---- Sounds

	private void testSounds() {
		context.runOnClient(client -> {
			int count = 0;
			for (Identifier id : BuiltInRegistries.SOUND_EVENT.keySet()) {
				if (!id.getNamespace().equals(AncientWarfare.MOD_ID)) {
					continue;
				}
				count++;
				var event = client.getSoundManager().getSoundEvent(id);
				if (event == null) {
					problems.add("The sound " + id + " is not in sounds.json");
					continue;
				}
				for (int i = 0; i < 30; i++) {
					var sound = event.getSound(net.minecraft.util.RandomSource.create(i));
					if (client.getResourceManager().getResource(sound.getPath()).isEmpty()) {
						problems.add("The sound " + id + " has no file " + sound.getPath());
						break;
					}
				}
			}
			System.out.println("ALL   " + count + " sounds");
		});
		// Placing and breaking them plays what their set says.
		Set<String> played = java.util.concurrent.ConcurrentHashMap.newKeySet();
		context.runOnClient(client -> client.getSoundManager().addListener((sound, _, _, _) -> played.add(sound.getIdentifier().toString())));
		for (String block : List.of("coin_stack", "urn")) {
			var found = BuiltInRegistries.BLOCK.keySet().stream().filter(id -> id.getNamespace().equals(AncientWarfare.MOD_ID) && id.getPath().contains(block)).findFirst();
			if (found.isEmpty()) {
				problems.add("There is no block " + block);
				continue;
			}
			look(0, 0, -2, 0, block.equals("urn") ? 39 : 45);
			played.clear();
			game.getServer().runCommand("setblock %d %d %d %s".formatted(ground.getX(), ground.getY() + 1, ground.getZ(), found.get()));
			context.waitTicks(5);
			context.getInput().holdKeyFor(options -> options.keyAttack, 3);
			context.waitTicks(10);
			log(found.get() + " breaks with " + played);
			if (played.stream().noneMatch(sound -> sound.equals("ancientwarfare:" + block + "_break"))) {
				problems.add(found.get() + " does not play its sound");
			}
		}
	}

	// ---- Structures

	/** Places every item of the creative inventory that is a block, and breaks it like a player. The same item has to come back. */
	private void testDrops() {
		List<ItemStack> stacks = context.computeOnClient(client -> {
			net.minecraft.world.item.CreativeModeTabs.tryRebuildTabContents(client.player.connection.enabledFeatures(), true, client.level.registryAccess());
			return BuiltInRegistries.CREATIVE_MODE_TAB.stream().filter(tab -> BuiltInRegistries.CREATIVE_MODE_TAB.getKey(tab).getNamespace().equals(AncientWarfare.MOD_ID))
					.flatMap(tab -> tab.getDisplayItems().stream()).filter(stack -> stack.getItem() instanceof net.minecraft.world.item.BlockItem).map(ItemStack::copy).toList();
		});
		game.getServer().runCommand("gamemode survival @a");
		Set<net.minecraft.world.level.block.Block> placed = new java.util.HashSet<>();
		game.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			var player = SmokeTest.player(server);
			BlockPos floor = ground.offset(0, 0, 8);
			for (ItemStack stack : stacks) {
				for (BlockPos pos : BlockPos.betweenClosed(floor.offset(-4, 1, -4), floor.offset(4, 6, 4))) {
					level.setBlock(pos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2 | 16 | 32);
				}
				String path = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
				if (path.equals("coins")) {
					// The test of the details places these.
					continue;
				}
				String name = stack.getHoverName().getString() + " (" + BuiltInRegistries.ITEM.getKey(stack.getItem()) + ")";
				player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, stack.copyWithCount(1));
				var hit = new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(floor).add(0, 0.5, 0), net.minecraft.core.Direction.UP, floor, false);
				player.getMainHandItem().useOn(new net.minecraft.world.item.context.UseOnContext(player, net.minecraft.world.InteractionHand.MAIN_HAND, hit));
				BlockPos pos = floor.above();
				var state = level.getBlockState(pos);
				if (state.isAir()) {
					problems.add(name + " can't be placed");
					continue;
				}
				placed.add(state.getBlock());
				if (!player.getMainHandItem().isEmpty()) {
					problems.add(name + " is not used up");
				}
				player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(net.minecraft.world.item.Items.DIAMOND_PICKAXE));
				level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(floor).inflate(9)).forEach(net.minecraft.world.entity.Entity::discard);
				player.gameMode.destroyBlock(pos);
				List<ItemStack> drops = level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, new net.minecraft.world.phys.AABB(floor).inflate(9)).stream().map(net.minecraft.world.entity.item.ItemEntity::getItem).toList();
				if (DROP_NOTHING.contains(path) ? !drops.isEmpty() : drops.size() != 1 || !ItemStack.isSameItemSameComponents(drops.getFirst(), stack)) {
					problems.add(name + " drops " + drops + (drops.size() == 1 ? " " + drops.getFirst().getComponentsPatch() + " instead of " + stack.getComponentsPatch() : ""));
				}
				if (!level.getBlockState(pos).isAir()) {
					problems.add(name + " is still there");
				}
			}
			log(stacks.size() + " items placed and broken, " + placed.size() + " blocks. Not placed from the creative inventory: " + BuiltInRegistries.BLOCK.stream()
					.filter(block -> BuiltInRegistries.BLOCK.getKey(block).getNamespace().equals(AncientWarfare.MOD_ID) && !placed.contains(block)).map(block -> BuiltInRegistries.BLOCK.getKey(block).getPath()).toList());
		});
		game.getServer().runCommand("gamemode creative @a");
	}

	/** Compares how the original structures were converted with how the game itself upgrades the blocks of old worlds. */
	private void testLegacyBlocks() {
		java.util.Map<String, Integer> rules = new java.util.TreeMap<>();
		try (var files = java.nio.file.Files.walk(java.nio.file.Path.of(System.getenv("AW_LEGACY")))) {
			for (var file : files.filter(path -> path.toString().endsWith(".aws")).toList()) {
				java.nio.file.Files.readAllLines(file, java.nio.charset.StandardCharsets.ISO_8859_1).stream()
						.filter(line -> line.startsWith("JSON:{blockState:{blockName:\"minecraft:")).distinct().forEach(line -> rules.merge(line.substring(5), 1, Integer::sum));
			}
		} catch (java.io.IOException e) {
			throw new java.io.UncheckedIOException(e);
		}
		game.getServer().runOnServer(server -> {
			java.util.Map<String, Integer> different = new java.util.TreeMap<>();
			int same = 0;
			int unknown = 0;
			for (var rule : rules.entrySet()) {
				try {
					var tag = net.minecraft.nbt.TagParser.parseCompoundFully(rule.getKey());
					var old = new net.minecraft.nbt.CompoundTag();
					var state = tag.getCompoundOrEmpty("blockState");
					old.putString("Name", state.getStringOr("blockName", ""));
					state.getCompound("properties").ifPresent(properties -> old.put("Properties", properties));
					var upgraded = net.minecraft.util.datafix.DataFixers.getDataFixer().update(net.minecraft.util.datafix.fixes.References.BLOCK_STATE, new com.mojang.serialization.Dynamic<>(net.minecraft.nbt.NbtOps.INSTANCE, old), 1343, net.minecraft.SharedConstants.getCurrentVersion().dataVersion().version());
					var expected = net.minecraft.world.level.block.state.BlockState.CODEC.parse(upgraded).result().orElse(null);
					var converter = new io.github.steaf23.ancientwarfare.structure.template.legacy.TemplateRuleBlock();
					converter.parseRule(net.minecraft.world.level.storage.TagValueInput.create(net.minecraft.util.ProblemReporter.DISCARDING, server.registryAccess(), tag));
					if (expected == null || upgraded.getValue().equals(old) && old.contains("Properties") && expected.isAir()) {
						unknown++;
						different.merge("? " + old + " => " + converter.getState(), rule.getValue(), Integer::sum);
					} else if (expected != converter.getState()) {
						different.merge(old + " => " + converter.getState() + " instead of " + expected, rule.getValue(), Integer::sum);
					} else {
						same++;
					}
				} catch (Exception e) {
					different.merge(rule.getKey().substring(0, Math.min(150, rule.getKey().length())) + " " + e, rule.getValue(), Integer::sum);
				}
			}
			log(same + " old blocks are the same, " + different.size() + " are not, " + unknown + " unknown");
			different.forEach((text, count) -> System.out.println("LEGACY " + count + " " + text));
		});
	}

	private void testLibrary() {
		BlockPos far = ground.offset(0, 10, 300);
		look(0, 60, 250, 0, 40);
		context.waitTicks(60);
		List<StructureHeader> all = game.getServer().computeOnServer(_ -> List.copyOf(StructureLibrary.all()));
		int done = 0;
		int big = 0;
		int[] hardened = new int[1];
		int[] rails = new int[2];
		int[] signals = new int[1];
		int[] liquids = new int[1];
		for (int i = 0; i < all.size(); i++) {
			StructureHeader header = all.get(i);
			String only = System.getenv().getOrDefault("AW_LIB", "");
			boolean large = (long) header.size().getX() * header.size().getY() * header.size().getZ() > 60000;
			if (only.isEmpty() ? large : only.equals("big") ? !large : !List.of(only.split(",")).contains(header.id().getPath().substring(header.id().getPath().lastIndexOf('/') + 1))) {
				big++;
				continue;
			}
			done++;
			int index = i;
			game.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				try {
					StructurePlacer placer = new StructurePlacer(StructureLibrary.get(header.id()), far, Rotation.values()[index % 4]);
					// Mines go deeper than this flat world and towers higher, so everything starts at the same height.
					int lift = Math.max(level.getMinY() + 1 - placer.bounds().minY(), Math.min(0, level.getMaxY() - placer.bounds().maxY()));
					placer = new StructurePlacer(StructureLibrary.get(header.id()), far.above(lift), Rotation.values()[index % 4]);
					// Without what is left of the previous one, water would change lava.
					for (BlockPos pos : BlockPos.betweenClosed(placer.bounds().minX() - 1, placer.bounds().minY(), placer.bounds().minZ() - 1, placer.bounds().maxX() + 1, placer.bounds().maxY() + 1, placer.bounds().maxZ() + 1)) {
						level.setBlock(pos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2 | 16 | 32);
					}
					placer.place(level, placer.bounds());
					int wrong = 0;
					var box = placer.bounds();
					java.util.Map<String, Integer> kinds = new java.util.TreeMap<>();
					for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
						BlockState now = level.getBlockState(pos);
						if (placer.stateAt(pos).is(net.minecraft.world.level.block.Blocks.LAVA) && (now.is(net.minecraft.world.level.block.Blocks.COBBLESTONE) || now.is(net.minecraft.world.level.block.Blocks.OBSIDIAN))
								&& net.minecraft.core.Direction.stream().anyMatch(side -> level.getFluidState(pos.relative(side)).is(net.minecraft.tags.FluidTags.WATER))) {
							// Lava next to water, the original put it there in the same way.
							hardened[0]++;
							continue;
						}
						if (now == placer.stateAt(pos) && now.isSignalSource()) {
							signals[0]++;
							if (!level.getBlockTicks().hasScheduledTick(pos, now.getBlock())) {
								kinds.merge("asleep " + BuiltInRegistries.BLOCK.getKey(now.getBlock()).getPath(), 1, Integer::sum);
								wrong++;
							}
						}
						if (now.getBlock() instanceof net.minecraft.world.level.block.BaseRailBlock) {
							rails[0]++;
							if (now != placer.stateAt(pos)) {
								rails[1]++;
							}
						}
						if (!placer.stateAt(pos).isAir() && !level.getBlockState(pos).is(placer.stateAt(pos).getBlock())) {
							if (wrong < 3) {
								System.out.println("LIBRARY " + header.id() + " at " + pos.toShortString() + " light " + level.getRawBrightness(pos, 0) + " " + placer.stateAt(pos) + " over " + level.getBlockState(pos.below()) + " next to "
										+ net.minecraft.core.Direction.stream().map(side -> level.getBlockState(pos.relative(side))).toList());
							}
							wrong++;
							kinds.merge(BuiltInRegistries.BLOCK.getKey(placer.stateAt(pos).getBlock()).getPath() + (level.isOutsideBuildHeight(pos) ? ">outside" : ">" + BuiltInRegistries.BLOCK.getKey(level.getBlockState(pos).getBlock()).getPath()), 1, Integer::sum);
						}
					}
					// A flame with nothing to burn on goes out at once, in the original one tick later.
					if (wrong > 0 && !kinds.equals(java.util.Map.of("fire>air", wrong))) {
						problems.add(header.id() + " " + header.size() + " misses " + wrong + " blocks " + kinds);
					}
					// The sea around an island has millions of blocks, only its edge may wait to flow.
					int waiting = level.getFluidTicks().count();
					liquids[0] = Math.max(liquids[0], waiting);
					if (waiting > 400000) {
						problems.add(header.id() + " leaves " + waiting + " liquids waiting");
					}
					if (large) {
						System.out.println("LIBRARY " + header.id() + " " + waiting + " liquids waiting");
					}
					if (System.getenv("AW_KEEP_LIQUIDS") == null) {
						level.getFluidTicks().clearArea(box);
					}
				} catch (RuntimeException e) {
					problems.add(header.id() + ": " + e);
				}
				List<Entity> entities = new ArrayList<>();
				level.getAllEntities().forEach(entities::add);
				for (Entity entity : entities) {
					if (entity != null && !(entity instanceof net.minecraft.world.entity.player.Player)) {
						entity.discard();
					}
				}
			});
			if (large) {
				context.waitTicks(2);
			}
			if (i % 100 == 0) {
				context.waitTicks(5);
				context.takeScreenshot("library_" + i);
			}
		}
		if (rails[1] > 0) {
			problems.add(rails[1] + " rails have another shape");
		}
		log(done + " structures built, " + big + " are too big for this, " + hardened[0] + " blocks of lava became stone, " + rails[1] + " of " + rails[0] + " rails have another shape, " + signals[0] + " sources of redstone, at most " + liquids[0] + " liquids waiting");
	}

	/** What has to be in the engineering station for a recipe. */
	@SuppressWarnings("unchecked")
	static List<ItemStack> grid(ResearchRecipe recipe, ServerLevel level) {
		List<ItemStack> stacks = new ArrayList<>();
		for (int i = 0; i < EngineeringStationBlockEntity.SIZE; i++) {
			stacks.add(ItemStack.EMPTY);
		}
		if (recipe instanceof ShapelessResearchRecipe) {
			List<CountedIngredient> ingredients = (List<CountedIngredient>) field(recipe, "ingredients");
			for (int i = 0; i < ingredients.size(); i++) {
				stacks.set(i, first(ingredients.get(i), level));
			}
		} else {
			ShapedResearchRecipe.Pattern pattern = (ShapedResearchRecipe.Pattern) field(recipe, "pattern");
			for (int y = 0; y < pattern.height(); y++) {
				for (int x = 0; x < pattern.width(); x++) {
					CountedIngredient ingredient = pattern.key().get(String.valueOf(pattern.rows().get(y).charAt(x)));
					if (ingredient != null) {
						stacks.set(y * 3 + x, first(ingredient, level));
					}
				}
			}
		}
		if (stacks.stream().anyMatch(stack -> stack.getCount() > stack.getMaxStackSize())) {
			// More than fits on one slot, the rest comes out of the storage.
			int slot = 10;
			for (int i = 0; i < 9; i++) {
				ItemStack stack = stacks.get(i);
				while (stack.getCount() > stack.getMaxStackSize() && slot < stacks.size()) {
					stacks.set(slot++, stack.split(stack.getMaxStackSize()));
				}
			}
		}
		return stacks;
	}
}
