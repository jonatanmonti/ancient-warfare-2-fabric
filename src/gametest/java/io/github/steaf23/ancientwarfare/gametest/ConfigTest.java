package io.github.steaf23.ancientwarfare.gametest;

import io.github.steaf23.ancientwarfare.automation.mail.MailData;
import io.github.steaf23.ancientwarfare.automation.torque.ForeignEnergy;
import io.github.steaf23.ancientwarfare.automation.torque.SingleCellBlockEntity;
import io.github.steaf23.ancientwarfare.automation.torque.TorqueBlock;
import io.github.steaf23.ancientwarfare.automation.torque.TorqueCell;
import io.github.steaf23.ancientwarfare.automation.torque.TorqueTier;
import io.github.steaf23.ancientwarfare.automation.torque.TorqueTile;
import io.github.steaf23.ancientwarfare.client.npc.render.item.OrderOverlay;
import io.github.steaf23.ancientwarfare.core.AWConfig;
import io.github.steaf23.ancientwarfare.core.registry.AWResources;
import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import io.github.steaf23.ancientwarfare.core.crafting.EngineeringStationBlockEntity;
import io.github.steaf23.ancientwarfare.core.crafting.ResearchRecipe;
import io.github.steaf23.ancientwarfare.core.registry.AWBlocks;
import io.github.steaf23.ancientwarfare.core.registry.AWComponents;
import io.github.steaf23.ancientwarfare.core.registry.AWItems;
import io.github.steaf23.ancientwarfare.core.research.PlayerResearch;
import io.github.steaf23.ancientwarfare.core.research.ResearchData;
import io.github.steaf23.ancientwarfare.core.research.ResearchGoal;
import io.github.steaf23.ancientwarfare.core.research.ResearchStationBlockEntity;
import io.github.steaf23.ancientwarfare.core.work.Workable;
import io.github.steaf23.ancientwarfare.npc.block.entity.TownHallBlockEntity;
import io.github.steaf23.ancientwarfare.npc.entity.faction.FactionNpc;
import io.github.steaf23.ancientwarfare.npc.entity.playerowned.NpcRole;
import io.github.steaf23.ancientwarfare.npc.entity.playerowned.PlayerOwnedNpc;
import io.github.steaf23.ancientwarfare.npc.menu.NpcContainerMenu;
import io.github.steaf23.ancientwarfare.npc.order.CombatOrder;
import io.github.steaf23.ancientwarfare.npc.order.UpkeepOrder;
import io.github.steaf23.ancientwarfare.structure.gate.GateType;
import io.github.steaf23.ancientwarfare.structure.level.StructureMap;
import io.github.steaf23.ancientwarfare.vehicle.Ammo;
import io.github.steaf23.ancientwarfare.vehicle.VehicleItems;
import io.github.steaf23.ancientwarfare.vehicle.VehicleMissile;
import io.github.steaf23.ancientwarfare.vehicle.VehicleType;
import io.github.steaf23.ancientwarfare.vehicle.WarVehicle;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Predicate;

import static io.github.steaf23.ancientwarfare.gametest.SmokeTest.check;
import static io.github.steaf23.ancientwarfare.gametest.SmokeTest.player;
import static io.github.steaf23.ancientwarfare.gametest.SmokeTest.useOn;

/**
 * Changes every option of the config, and looks at what is different. Those that only count when the game starts need a file with
 * changed values, which config.sh writes: then only those are tested.
 */
class ConfigTest {

	private static final String CHANGED = System.getenv().getOrDefault("AW_CONFIG", "");
	/** Only read when the game starts. */
	private static final Set<String> AT_START = Set.of("foodValues", "energyPerWork", "lightTransfer", "mediumTransfer", "heavyTransfer", "lightStorage", "mediumStorage", "heavyStorage",
			"lightEfficiency", "mediumEfficiency", "heavyEfficiency", "foreignEnergyPerTorque", "gateVerticalWoodenHealth", "gateVerticalIronHealth", "gateSingleWoodHealth", "gateSingleIronHealth",
			"gateDoubleWoodHealth", "gateDoubleIronHealth", "drawbridgeHealth", "ammoDamage", "vehicleHealth");

	private final ClientGameTestContext context;
	private final TestSingleplayerContext game;
	private final BlockPos ground;
	private final List<String> problems = new ArrayList<>();
	private final Map<String, Object> usual = new HashMap<>();
	private final Set<String> tested = new HashSet<>();

	ConfigTest(ClientGameTestContext context, TestSingleplayerContext game, BlockPos ground) {
		this.context = context;
		this.game = game;
		this.ground = ground;
	}

	private static List<Field> options() {
		return Arrays.stream(AWConfig.class.getDeclaredFields()).filter(field -> Modifier.isPublic(field.getModifiers()) && !Modifier.isFinal(field.getModifiers())).toList();
	}

	private static Object value(Field field) {
		try {
			return field.get(null);
		} catch (IllegalAccessException e) {
			throw new AssertionError(e);
		}
	}

	private void set(String name, Object value) {
		try {
			Field field = AWConfig.class.getField(name);
			usual.putIfAbsent(name, field.get(null));
			field.set(null, value);
			tested.add(name);
		} catch (ReflectiveOperationException e) {
			throw new AssertionError(e);
		}
	}

	void run() {
		if (!SmokeTest.shouldRun("config")) {
			return;
		}
		command("gamemode creative @a");
		command("weather clear");
		command("gamerule spawn_mobs false");
		command("gamerule advance_time false");
		command("gamerule advance_weather false");
		movePlayer();
		context.waitTicks(40);
		int y = ground.getY();
		command("fill %d %d %d %d %d %d stone".formatted(ground.getX() - 30, y, ground.getZ() - 20, ground.getX() + 30, y, ground.getZ() + 40));
		command("fill %d %d %d %d %d %d air".formatted(ground.getX() - 30, y + 1, ground.getZ() - 20, ground.getX() + 30, y + 5, ground.getZ() + 40));
		if (!CHANGED.isEmpty()) {
			step("file", this::testFile);
			check(problems.isEmpty(), "Config: " + String.join("\n", problems));
			return;
		}
		// To find out about something that only fails now and then.
		String rounds = System.getenv("AW_ROUNDS");
		if (rounds != null) {
			for (int i = 0; i < Integer.parseInt(rounds); i++) {
				step("drops", this::testDrops);
			}
			check(problems.isEmpty(), problems.size() + " of " + rounds + " rounds: " + String.join("\n", problems));
			return;
		}
		step("levels", this::testLevels);
		step("experience", this::testExperience);
		step("work", this::testWork);
		step("town hall", this::testTownHall);
		step("food", this::testFood);
		step("repack", this::testRepack);
		step("archers", this::testArchers);
		step("drops", this::testDrops);
		step("research", this::testResearch);
		step("recipes", this::testRecipes);
		step("mail", this::testMail);
		step("generators", this::testGenerators);
		step("ammunition", this::testAmmo);
		step("shots", this::testShots);
		step("ram", this::testRam);
		step("vehicles", this::testVehicles);
		step("engineer", this::testEngineer);
		step("names", this::testNames);
		step("on a vehicle", this::testOnVehicle);
		step("orders", this::testOrders);
		step("world", this::testWorld);
		command("gamerule spawn_mobs true");
		command("gamerule advance_time true");
		command("gamerule advance_weather true");
		List<String> missing = options().stream().map(Field::getName).filter(name -> !tested.contains(name) && !AT_START.contains(name)).toList();
		Clicks.log("config: " + tested.size() + " of " + options().size() + " options changed, " + AT_START.size() + " need the file, not tested " + missing + ", " + problems.size() + " problems");
		check(problems.isEmpty() && missing.isEmpty(), "Config: " + String.join("\n", problems) + " missing " + missing);
	}

	private void command(String command) {
		game.getServer().runCommand(command);
	}

	private void movePlayer() {
		command("tp @a %d %d %d 0 25".formatted(ground.getX(), ground.getY() + 6, ground.getZ() - 12));
	}

	private void step(String name, Runnable test) {
		clear();
		try {
			test.run();
			check(game.getServer().computeOnServer(server -> player(server).isAlive()), "The player died");
			Clicks.log("config: " + name + " ok");
		} catch (Throwable e) {
			context.takeScreenshot("config_failed_" + name.replaceAll("[^a-z]", "_"));
			problems.add(name + ": " + e);
			Clicks.log("config: " + name + " FAILED: " + e);
		}
		usual.forEach((option, value) -> {
			try {
				AWConfig.class.getField(option).set(null, value);
			} catch (ReflectiveOperationException e) {
				throw new AssertionError(e);
			}
		});
		usual.clear();
	}

	private void clear() {
		command("ride @p dismount");
		onServer(level -> {
			List<Entity> all = new ArrayList<>();
			level.getAllEntities().forEach(all::add);
			all.stream().filter(e -> !(e instanceof ServerPlayer)).forEach(Entity::discard);
			player(level.getServer()).setGameMode(GameType.CREATIVE);
			player(level.getServer()).getInventory().clearContent();
			for (BlockPos pos : BlockPos.betweenClosed(ground.offset(-30, 1, -20), ground.offset(30, 9, 40))) {
				if (!level.getBlockState(pos).isAir()) {
					level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
				}
			}
		});
		command("time set noon");
		command("weather clear");
		movePlayer();
		context.waitTicks(3);
	}

	private void onServer(java.util.function.Consumer<ServerLevel> test) {
		game.getServer().runOnServer(server -> test.accept(server.overworld()));
	}

	private <T> T get(Function<ServerLevel, T> test) {
		return game.getServer().computeOnServer(server -> test.apply(server.overworld()));
	}

	private void waitFor(int ticks, java.util.function.BooleanSupplier condition, String message) {
		for (int i = 0; i < ticks; i += 5) {
			if (condition.getAsBoolean()) {
				return;
			}
			context.waitTicks(5);
		}
		throw new AssertionError(message);
	}

	private PlayerOwnedNpc hire(ServerLevel level, NpcRole role, int x, int z) {
		PlayerOwnedNpc npc = NpcTest.hire(player(level.getServer()), role, ground.offset(x, 0, z));
		npc.upkeep().add(100_000);
		player(level.getServer()).getInventory().clearContent();
		return npc;
	}

	private static int experience(PlayerOwnedNpc npc) {
		// Far from the next level, so that it only gets more.
		try {
			Field levels = PlayerOwnedNpc.class.getDeclaredField("levels");
			levels.setAccessible(true);
			Field base = levels.getType().getDeclaredField("base");
			base.setAccessible(true);
			Object entry = base.get(levels.get(npc));
			Method xp = entry.getClass().getDeclaredMethod("xp");
			xp.setAccessible(true);
			return (int) xp.invoke(entry);
		} catch (ReflectiveOperationException e) {
			throw new AssertionError(e);
		}
	}

	private static BlockState facing(Block block, Direction side) {
		return block.defaultBlockState().setValue(TorqueBlock.FACING, side);
	}

	/** Every option of the file has another value than usual here. */
	private void testFile() {
		Map<String, String> expected = new HashMap<>();
		for (String entry : CHANGED.split(";")) {
			String[] parts = entry.split(":", 2);
			expected.put(parts[0], parts[1]);
		}
		List<String> wrong = options().stream().filter(field -> !String.valueOf(value(field)).equals(expected.get(field.getName())))
				.map(field -> field.getName() + " is " + value(field) + " and not " + expected.get(field.getName())).toList();
		check(wrong.isEmpty() && expected.size() == options().size(), "Not read from the file: " + wrong);
		check(TorqueTier.LIGHT.maxTransfer() == AWConfig.lightTransfer && TorqueTier.MEDIUM.maxTransfer() == AWConfig.mediumTransfer && TorqueTier.HEAVY.maxTransfer() == AWConfig.heavyTransfer, "Wrong transfer");
		check(TorqueTier.LIGHT.maxStorage() == AWConfig.lightStorage && TorqueTier.MEDIUM.maxStorage() == AWConfig.mediumStorage && TorqueTier.HEAVY.maxStorage() == AWConfig.heavyStorage, "Wrong storage");
		check(TorqueTier.LIGHT.efficiency() == AWConfig.lightEfficiency && TorqueTier.MEDIUM.efficiency() == AWConfig.mediumEfficiency && TorqueTier.HEAVY.efficiency() == AWConfig.heavyEfficiency, "Wrong efficiency");
		check(ForeignEnergy.PER_TORQUE == AWConfig.foreignEnergyPerTorque && Workable.ENERGY_PER_USE == AWConfig.energyPerWork, "Wrong energy");
		List<Integer> gates = Arrays.stream(GateType.values()).map(GateType::maxHealth).toList();
		check(gates.equals(List.of(AWConfig.gateVerticalWoodenHealth, AWConfig.gateVerticalIronHealth, AWConfig.gateSingleWoodHealth, AWConfig.gateSingleIronHealth, AWConfig.gateDoubleWoodHealth, AWConfig.gateDoubleIronHealth, AWConfig.drawbridgeHealth))
				&& new HashSet<>(gates).size() == gates.size(), "The gates have the health " + gates);
		check(Ammo.BALLISTA_BOLT.damage == 25 && Ammo.byName("ammo_iron_shot_5").damage == 12 && Ammo.byName("ammo_iron_shot_10").damage == 15, "The damage of the ammunition did not change");
		check(VehicleType.CATAPULT_STAND.health == 150 && VehicleType.TREBUCHET_GIANT.health == 300 && VehicleType.CATAPULT_MOBILE.health == 100, "The health of the vehicles did not change");
		onServer(level -> {
			PlayerOwnedNpc npc = hire(level, NpcRole.WORKER, 0, 0);
			check(npc.upkeep().getValue(new ItemStack(Items.APPLE)) == 1234 && npc.upkeep().getValue(new ItemStack(Items.STICK)) == 77, "The values of the food did not change");
			WarVehicle vehicle = vehicle(level, VehicleType.CATAPULT_STAND, 5, 5);
			check(vehicle.getHealth() == 150 * io.github.steaf23.ancientwarfare.vehicle.VehicleLevel.health(0), "The catapult has " + vehicle.getHealth() + " health");
			// The energy that fits into a shaft.
			BlockPos shaft = ground.offset(-5, 1, 5);
			level.setBlockAndUpdate(shaft, facing(AWBlocks.TORQUE_SHAFTS.get(TorqueTier.LIGHT), Direction.NORTH));
			check(cell((SingleCellBlockEntity) level.getBlockEntity(shaft)).getMax() == AWConfig.lightTransfer, "The shaft holds " + cell((SingleCellBlockEntity) level.getBlockEntity(shaft)).getMax());
		});
		context.takeScreenshot("config_file");
	}

	private void testLevels() {
		set("npcWorkerMaxLevel", 3);
		set("npcCombatMaxLevel", 5);
		set("npcDamagePerLevel", 0.5);
		onServer(level -> {
			PlayerOwnedNpc worker = hire(level, NpcRole.WORKER, 0, 0);
			PlayerOwnedNpc soldier = hire(level, NpcRole.COMBAT, 3, 0);
			worker.addExperience(1_000_000);
			soldier.addExperience(1_000_000);
			check(worker.getLevel() == 3 && soldier.getLevel() == 5, "The levels are " + worker.getLevel() + " and " + soldier.getLevel());
			check(soldier.getAttributeBaseValue(Attributes.ATTACK_DAMAGE) == 3.5, "The damage is " + soldier.getAttributeBaseValue(Attributes.ATTACK_DAMAGE));
		});
	}

	private void testExperience() {
		set("npcXpPerAttack", 3);
		set("npcXpPerKill", 5);
		onServer(level -> {
			PlayerOwnedNpc soldier = hire(level, NpcRole.COMBAT, 0, 0);
			Mob husk = EntityTypes.HUSK.spawn(level, ground.offset(1, 1, 0), EntitySpawnReason.COMMAND);
			soldier.doHurtTarget(level, husk);
			check(experience(soldier) == 3, "A hit gives " + experience(soldier));
			AWConfig.npcXpPerKill = 4;
			husk.hurtServer(level, level.damageSources().mobAttack(soldier), 1000);
			check(experience(soldier) == 7, "A hit and a kill give " + experience(soldier));
		});
		// What the courier and the trader get is counted in their own tests, with other numbers.
		set("npcXpPerItemMoved", 6);
		set("npcXpPerTrade", 6);
	}

	/** An engineer at a hand cranked generator. */
	private void testWork() {
		set("npcWorkTicks", 10);
		set("npcXpPerWork", 2);
		set("handCrankOutput", 0.5);
		BlockPos crank = ground.offset(0, 1, 3);
		UUID id = get(level -> {
			level.setBlockAndUpdate(crank, facing(AWBlocks.HAND_CRANKED_GENERATOR, Direction.NORTH));
			PlayerOwnedNpc npc = hire(level, NpcRole.WORKER, 0, 1);
			npc.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(AWItems.IRON_HAMMER));
			return npc.getUUID();
		});
		waitFor(400, () -> get(level -> experience(NpcTest.find(level.getServer(), id)) > 0), "The engineer does not work");
		int before = get(level -> experience(NpcTest.find(level.getServer(), id)));
		check(before == 2, "Working once gives " + before);
		long start = get(ServerLevel::getGameTime);
		waitFor(200, () -> get(level -> experience(NpcTest.find(level.getServer(), id)) >= 8), "The engineer stopped");
		long ticks = get(ServerLevel::getGameTime) - start;
		check(ticks <= 40, "It needed " + ticks + " ticks to work 3 times");
		onServer(level -> NpcTest.find(level.getServer(), id).discard());
		// Nobody works here any more: all of what goes in comes out, but only half of it.
		onServer(level -> level.setBlockAndUpdate(crank, Blocks.AIR.defaultBlockState()));
		onServer(level -> {
			level.setBlockAndUpdate(crank, facing(AWBlocks.HAND_CRANKED_GENERATOR, Direction.NORTH));
			((Workable) level.getBlockEntity(crank)).addEnergy(20);
		});
		context.waitTicks(60);
		double energy = get(level -> ((TorqueTile) level.getBlockEntity(crank)).getTorqueStored(Direction.NORTH));
		check(Math.abs(energy - 10) < 0.5, "Of 20 there is " + energy);
	}

	private void testTownHall() {
		set("townHallTicks", 7);
		set("townHallMaxRange", 12);
		set("npcKeepsOrdersOnDeath", false);
		BlockPos hall = ground.offset(0, 1, 6);
		UUID[] ids = new UUID[2];
		onServer(level -> {
			PlayerOwnedNpc near = hire(level, NpcRole.COMBAT, 0, 0);
			PlayerOwnedNpc far = hire(level, NpcRole.WORKER, 0, 30);
			near.setNoAi(true);
			far.setNoAi(true);
			ItemStack order = new ItemStack(AWItems.COMBAT_ORDER);
			order.set(AWComponents.COMBAT_ORDER, new CombatOrder(List.of(GlobalPos.of(level.dimension(), ground))));
			near.getItems().setItem(PlayerOwnedNpc.ORDER_SLOT, order);
			ids[0] = near.getUUID();
			ids[1] = far.getUUID();
			useOn(player(level.getServer()), new ItemStack(AWBlocks.TOWN_HALL), hall.below());
			TownHallBlockEntity townHall = (TownHallBlockEntity) level.getBlockEntity(hall);
			townHall.setRange(100);
			check(townHall.getRange() == 12, "The range is " + townHall.getRange());
		});
		context.waitTicks(12);
		onServer(level -> {
			check(hall.equals(NpcTest.find(level.getServer(), ids[0]).getTownHallPos()), "The town hall takes longer than 12 ticks");
			check(NpcTest.find(level.getServer(), ids[1]).getTownHallPos() == null, "The town hall reaches too far");
			NpcTest.find(level.getServer(), ids[0]).kill(level);
		});
		context.waitTicks(3);
		check(get(level -> items(level, item -> item.is(AWItems.COMBAT_ORDER))) == 1, "The order was not dropped");
	}

	private int items(ServerLevel level, Predicate<ItemStack> test) {
		return level.getEntitiesOfClass(ItemEntity.class, new AABB(ground).inflate(40)).stream().map(ItemEntity::getItem).filter(test).mapToInt(ItemStack::getCount).sum();
	}

	private void testFood() {
		set("foodMultiplier", 10);
		set("npcEatsOnlyAtTownHalls", true);
		BlockPos chest = ground.offset(4, 1, 0);
		BlockPos hall = ground.offset(-4, 1, 0);
		onServer(level -> {
			PlayerOwnedNpc npc = hire(level, NpcRole.WORKER, 0, 0);
			int beef = npc.upkeep().getValue(new ItemStack(Items.COOKED_BEEF));
			check(beef >= 80 && beef <= 300, "Beef is worth " + beef);
			level.setBlockAndUpdate(chest, Blocks.CHEST.defaultBlockState());
			level.setBlockAndUpdate(hall, AWBlocks.TOWN_HALL.defaultBlockState());
			check(!UpkeepOrder.canEatAt(level, chest) && UpkeepOrder.canEatAt(level, hall), "Npcs eat at a chest");
			AWConfig.npcEatsOnlyAtTownHalls = false;
			check(UpkeepOrder.canEatAt(level, chest), "Npcs don't eat at a chest");
		});
	}

	private void testRepack() {
		set("npcRepackCreativeOnly", true);
		onServer(level -> {
			ServerPlayer player = player(level.getServer());
			check(NpcContainerMenu.canRecall(player), "A player in creative mode can't pick npcs up");
			player.setGameMode(GameType.SURVIVAL);
			check(!NpcContainerMenu.canRecall(player), "A player in survival mode can pick npcs up");
			AWConfig.npcRepackCreativeOnly = false;
			check(NpcContainerMenu.canRecall(player), "A player can't pick npcs up");
			AWConfig.npcRepackCreativeOnly = true;
			PlayerOwnedNpc npc = hire(level, NpcRole.WORKER, 0, 0);
			player.setGameMode(GameType.SURVIVAL);
			player.teleportTo(npc.getX() + 1, npc.getY(), npc.getZ() - 1);
			player.openMenu(npc);
		});
		context.waitTicks(10);
		context.takeScreenshot("config_no_repack");
		check(context.computeOnClient(client -> client.player.containerMenu instanceof NpcContainerMenu menu && !menu.canRecall()), "The screen still has the button");
		context.runOnClient(client -> client.player.closeContainer());
		context.waitTicks(3);
	}

	private void testArchers() {
		set("archerRange", 8.0);
		UUID[] ids = new UUID[2];
		onServer(level -> {
			PlayerOwnedNpc archer = hire(level, NpcRole.COMBAT, 0, 0);
			archer.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.BOW));
			Mob husk = EntityTypes.HUSK.spawn(level, ground.offset(0, 1, 20), EntitySpawnReason.COMMAND);
			husk.setNoAi(true);
			husk.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
			husk.setHealth(1000);
			ids[0] = archer.getUUID();
			ids[1] = husk.getUUID();
		});
		waitFor(400, () -> get(level -> ((Mob) level.getEntity(ids[1])).getHealth() < 1000), "The archer does not hit");
		double distance = get(level -> level.getEntity(ids[0]).distanceTo(level.getEntity(ids[1])));
		check(distance < 10, "The archer shot from " + distance);
	}

	private void testDrops() {
		set("factionNpcsDropAllEquipment", true);
		onServer(level -> {
			for (int i = 0; i < 20; i++) {
				useOn(player(level.getServer()), FactionNpc.itemFromNpcData(level.registryAccess(), AWResources.npc(AncientWarfare.id("empire/soldier"))), ground.offset(i - 10, 0, 4));
			}
			player(level.getServer()).getInventory().clearContent();
			int swords = 0;
			List<FactionNpc> all = level.getEntitiesOfClass(FactionNpc.class, new AABB(ground).inflate(30));
			for (FactionNpc npc : all) {
				npc.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.TURTLE_HELMET));
				int before = items(level, item -> item.is(Items.TURTLE_HELMET));
				npc.hurtServer(level, level.damageSources().playerAttack(player(level.getServer())), 10_000);
				if (items(level, item -> item.is(Items.TURTLE_HELMET)) == before) {
					System.out.println("NO HELMET from " + npc + " at " + npc.position() + ", dying " + npc.isDeadOrDying() + ", chance " + npc.getDropChances() + ", near it "
							+ level.getEntitiesOfClass(ItemEntity.class, npc.getBoundingBox().inflate(3)).stream().map(item -> item.getItem() + " " + item.position() + " " + item.isRemoved()).toList());
				}
				swords++;
			}
			check(swords == 20, "There are " + swords + " soldiers");
			check(all.stream().allMatch(npc -> npc.isDeadOrDying()), "Some are alive: " + all.stream().filter(npc -> !npc.isDeadOrDying()).map(npc -> npc.getHealth() + " " + npc.position()).toList());
			int now = items(level, item -> item.is(Items.TURTLE_HELMET));
			check(now == 20, "Only " + now + " helmets, those are left: " + all.stream().filter(npc -> !npc.getItemBySlot(EquipmentSlot.HEAD).isEmpty()).map(npc -> npc.position()).toList());
		});
		// Things that are already broken are the ones that got lost.
		onServer(level -> {
			int before = items(level, item -> item.is(Items.IRON_HELMET));
			FactionNpc npc = level.getEntitiesOfClass(FactionNpc.class, new AABB(ground).inflate(30)).getFirst();
			ItemStack broken = new ItemStack(Items.IRON_HELMET);
			broken.setDamageValue(broken.getMaxDamage());
			npc.spawnAtLocation(level, broken);
			check(items(level, item -> item.is(Items.IRON_HELMET) && !item.isBroken()) == before + 1, "A broken helmet was not dropped");
		});
		context.waitTicks(5);
		check(get(level -> items(level, item -> item.is(Items.TURTLE_HELMET))) == 20, "Not all of the equipment was dropped, only " + get(level -> items(level, item -> item.is(Items.TURTLE_HELMET))));
	}

	private void testResearch() {
		set("researchNeedsItems", false);
		set("energyPerResearchTick", 5.0);
		BlockPos pos = ground.offset(0, 1, 3);
		Identifier invention = AncientWarfare.id("invention");
		onServer(level -> {
			ServerPlayer player = player(level.getServer());
			ResearchData data = ResearchData.get(level.getServer());
			data.update(player.getUUID(), _ -> PlayerResearch.EMPTY);
			level.setBlockAndUpdate(pos, AWBlocks.RESEARCH_STATION.defaultBlockState());
			ItemStack book = new ItemStack(AWItems.RESEARCH_BOOK);
			book.set(AWComponents.RESEARCHER, player.nameAndId());
			((ResearchStationBlockEntity) level.getBlockEntity(pos)).setItem(ResearchStationBlockEntity.BOOK_SLOT, book);
			Registry<ResearchGoal> goals = ResearchGoal.registry(level.registryAccess());
			data.update(player.getUUID(), research -> research.enqueue(invention, goals));
		});
		waitFor(100, () -> get(level -> ResearchData.get(level.getServer()).of(player(level.getServer()).getUUID()).current().isPresent()), "The research did not start without items");
		onServer(level -> ((ResearchStationBlockEntity) level.getBlockEntity(pos)).addEnergy(52));
		context.waitTicks(30);
		int progress = get(level -> ResearchData.get(level.getServer()).of(player(level.getServer()).getUUID()).progress());
		check(progress == 10, "An energy of 52 gave " + progress + " ticks of research");
	}

	private void testRecipes() {
		set("useResearch", false);
		onServer(level -> {
			boolean[] found = new boolean[2];
			for (var holder : level.recipeAccess().getRecipes()) {
				if (holder.value() instanceof ResearchRecipe recipe) {
					for (int i = 0; i < 2; i++) {
						AWConfig.useResearch = i == 1;
						found[i] |= EngineeringStationBlockEntity.findOptions(level, EverythingTest.grid(recipe, level), PlayerResearch.EMPTY, true).all().stream().anyMatch(option -> option.recipe().equals(holder.id().identifier()));
					}
				}
			}
			check(found[0] && !found[1], "Without research there " + (found[0] ? "are" : "are no") + " recipes, with it there " + (found[1] ? "are" : "are none"));
		});
	}

	private void testMail() {
		set("mailTicksPerBlock", 2.0);
		set("mailTicksBetweenDimensions", 30);
		onServer(level -> {
			MailData mail = MailData.get(level.getServer());
			GlobalPos target = GlobalPos.of(level.dimension(), ground);
			mail.addName(null, "Config");
			int[] got = new int[1];
			mail.send(null, "Config", new ItemStack(Items.BREAD), GlobalPos.of(level.dimension(), ground.offset(50, 0, 0)), 1000);
			mail.receive(null, "Config", target, 1099, stack -> {
				got[0]++;
				return ItemStack.EMPTY;
			});
			check(got[0] == 0, "The mail was too fast");
			mail.receive(null, "Config", target, 1100, _ -> {
				got[0]++;
				return ItemStack.EMPTY;
			});
			check(got[0] == 1, "The mail was too slow");
			mail.send(null, "Config", new ItemStack(Items.BREAD), GlobalPos.of(Level.NETHER, ground), 1000);
			mail.receive(null, "Config", target, 1029, _ -> {
				got[0]++;
				return ItemStack.EMPTY;
			});
			check(got[0] == 1, "The mail from the nether was too fast");
			mail.receive(null, "Config", target, 1030, _ -> {
				got[0]++;
				return ItemStack.EMPTY;
			});
			check(got[0] == 2, "The mail from the nether was too slow");
			mail.removeName(null, "Config");
		});
	}

	private static TorqueCell cell(SingleCellBlockEntity part) {
		try {
			Field cell = SingleCellBlockEntity.class.getDeclaredField("cell");
			cell.setAccessible(true);
			return (TorqueCell) cell.get(part);
		} catch (ReflectiveOperationException e) {
			throw new AssertionError(e);
		}
	}

	private void testGenerators() {
		set("stirlingOutput", 3.0);
		set("waterwheelOutput", 0.5);
		set("windmillOutput", 0.25);
		BlockPos stirling = ground.offset(8, 1, 3);
		BlockPos wheel = ground.offset(-8, 3, 4);
		BlockPos windmill = ground.offset(0, 4, 6);
		onServer(level -> {
			level.setBlockAndUpdate(stirling, facing(AWBlocks.STIRLING_GENERATOR, Direction.NORTH));
			((net.minecraft.world.Container) level.getBlockEntity(stirling)).setItem(0, new ItemStack(Items.COAL, 4));
			level.setBlockAndUpdate(wheel, facing(AWBlocks.WATERWHEEL_GENERATOR, Direction.NORTH));
			BlockPos source = wheel.south().east().above(2);
			for (Direction side : Direction.Plane.HORIZONTAL) {
				level.setBlockAndUpdate(source.relative(side), Blocks.GLASS.defaultBlockState());
			}
			level.setBlockAndUpdate(source, Blocks.WATER.defaultBlockState());
			for (BlockPos pos : BlockPos.betweenClosed(windmill.offset(-3, -3, 1), windmill.offset(3, 3, 1))) {
				level.setBlockAndUpdate(pos, AWBlocks.WINDMILL_BLADE.defaultBlockState());
			}
			level.setBlockAndUpdate(windmill, facing(AWBlocks.WINDMILL_GENERATOR, Direction.NORTH));
		});
		context.waitTicks(100);
		Map<BlockPos, Double> perTick = Map.of(stirling, 3.0, wheel, 0.5, windmill, 7 * 0.25);
		perTick.forEach((pos, output) -> {
			double[] energy = new double[2];
			long[] time = new long[2];
			onServer(level -> {
				cell((SingleCellBlockEntity) level.getBlockEntity(pos)).setEnergy(0);
				energy[0] = ((TorqueTile) level.getBlockEntity(pos)).getTorqueStored(Direction.NORTH);
				time[0] = level.getGameTime();
			});
			context.waitTicks(6);
			onServer(level -> {
				energy[1] = ((TorqueTile) level.getBlockEntity(pos)).getTorqueStored(Direction.NORTH);
				time[1] = level.getGameTime();
			});
			double made = (energy[1] - energy[0]) / (time[1] - time[0]);
			check(Math.abs(made - output) < 0.05 + output * 0.02, get(level -> level.getBlockState(pos).toString()) + " makes " + made + " and not " + output);
		});
	}

	// Vehicles

	private Vec3 at(double x, double y, double z) {
		return new Vec3(ground.getX() + 0.5 + x, ground.getY() + 1 + y, ground.getZ() + 0.5 + z);
	}

	private WarVehicle vehicle(ServerLevel level, VehicleType type, double x, double z) {
		WarVehicle vehicle = WarVehicle.create(level, type, 0);
		vehicle.snapTo(at(x, 0, z), 0, 0);
		level.addFreshEntity(vehicle);
		return vehicle;
	}

	private void testAmmo() {
		set("oversizeAmmo", false);
		for (Ammo ammo : Ammo.all()) {
			boolean heavyShot = ammo.name().endsWith("_30") || ammo.name().endsWith("_45") || ammo.name().endsWith("_30_big") || ammo.name().endsWith("_45_big");
			boolean heavyBall = ammo.name().endsWith("_15") && ammo.isFor(VehicleType.Weapon.CANNON) || ammo.name().endsWith("_25");
			for (VehicleType type : VehicleType.values()) {
				boolean expected = ammo.isFor(type.weapon) && (type == VehicleType.TREBUCHET_GIANT || !heavyShot && !heavyBall);
				check(ammo.isFor(type) == expected, ammo.name() + " for " + type + " is " + ammo.isFor(type));
			}
		}
		onServer(level -> {
			WarVehicle vehicle = vehicle(level, VehicleType.CATAPULT_STAND, 0, 3);
			player(level.getServer()).snapTo(at(1, 0, 0));
			player(level.getServer()).openMenu(vehicle);
			var slot = player(level.getServer()).containerMenu.getSlot(0);
			ItemStack heavy = new ItemStack(VehicleItems.AMMO.get(Ammo.byName("ammo_stone_shot_30")));
			check(!slot.mayPlace(heavy) && slot.mayPlace(new ItemStack(VehicleItems.AMMO.get(Ammo.byName("ammo_stone_shot_10")))), "The wrong ammunition fits");
			AWConfig.oversizeAmmo = true;
			check(slot.mayPlace(heavy), "Heavy ammunition does not fit");
			player(level.getServer()).closeContainer();
		});
	}

	/** Shoots everything at a wall of planks. */
	private int[] damageOf(List<String> names) {
		clear();
		onServer(level -> {
			BlockPos.betweenClosed(ground.offset(-20, 1, 10), ground.offset(20, 2, 14)).forEach(pos -> level.setBlockAndUpdate(pos, Blocks.OAK_PLANKS.defaultBlockState()));
			for (int i = 0; i < names.size(); i++) {
				level.addFreshEntity(VehicleMissile.create(level, Ammo.byName(names.get(i)), at(i * 8 - 16, 4, 12), 0, -90, 20, null, null));
			}
		});
		context.waitTicks(12);
		return get(level -> {
			int[] counts = new int[2];
			for (BlockPos pos : BlockPos.betweenClosed(ground.offset(-24, 1, 6), ground.offset(24, 6, 18))) {
				BlockState state = level.getBlockState(pos);
				counts[0] += state.is(Blocks.OAK_PLANKS) ? 1 : 0;
				counts[1] += state.is(Blocks.FIRE) || state.is(Blocks.LAVA) ? 1 : 0;
			}
			return counts;
		});
	}

	private void testShots() {
		int whole = 41 * 2 * 5;
		List<String> breaking = List.of("ammo_stone_shot_45", "ammo_iron_shot_25", "ammo_explosive_shot_45", "ammo_ballista_bolt_explosive", "ammo_cluster_shot_10");
		List<String> burning = List.of("ammo_flame_shot_45", "ammo_napalm_shot_45", "ammo_ballista_bolt_flame", "ammo_explosive_shot_45_big", "ammo_hwacha_rocket_flame");
		command("gamerule fire_spread_radius_around_player 0");
		check(damageOf(breaking)[0] < whole - 20 && damageOf(burning)[1] > 10, "Shots do nothing with the usual options");
		set("shotsDestroyBlocks", false);
		set("shotsStartFires", false);
		int left = damageOf(breaking)[0];
		check(left == whole, "Shots broke " + (whole - left) + " blocks");
		int[] burned = damageOf(burning);
		check(burned[1] == 0 && burned[0] == whole, "Shots started " + burned[1] + " fires");
		command("gamerule fire_spread_radius_around_player 128");

		// Without the spread all of them go the same way.
		for (boolean spread : new boolean[]{true, false}) {
			clear();
			set("inaccurateShots", spread);
			int ways = get(level -> {
				Set<Vec3> motions = new HashSet<>();
				WarVehicle ballista = vehicle(level, VehicleType.BALLISTA_STAND, 0, 0);
				ballista.ammoItems().setItem(0, new ItemStack(VehicleItems.AMMO.get(Ammo.BALLISTA_BOLT), 20));
				for (int i = 0; i < 8; i++) {
					invoke(ballista, "shoot", new Class[]{float.class, float.class}, 0f, 0f);
				}
				level.getAllEntities().forEach(entity -> {
					if (entity instanceof VehicleMissile) {
						motions.add(entity.getDeltaMovement());
					}
				});
				return motions.size();
			});
			check(spread ? ways == 8 : ways == 1, "8 bolts fly " + ways + " ways, with spread " + spread);
		}
	}

	private static void invoke(Object object, String name, Class<?>[] types, Object... arguments) {
		try {
			Method method = object.getClass().getDeclaredMethod(name, types);
			method.setAccessible(true);
			method.invoke(object, arguments);
		} catch (ReflectiveOperationException e) {
			throw new AssertionError(e);
		}
	}

	private void testRam() {
		for (int i = 0; i < 2; i++) {
			boolean breaks = i == 0;
			clear();
			set("ramBreaksBlocks", breaks);
			set("ramBreakChance", 1.0);
			UUID id = get(level -> {
				WarVehicle ram = vehicle(level, VehicleType.BATTERING_RAM, 0, 0);
				ram.ramTargets().forEach(pos -> {
					if (pos.getY() > ground.getY()) {
						level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
					}
				});
				ram.fire();
				return ram.getUUID();
			});
			context.waitTicks(80);
			long left = get(level -> ((WarVehicle) level.getEntity(id)).ramTargets().stream().filter(pos -> level.getBlockState(pos).is(Blocks.STONE)).count());
			long all = get(level -> ((WarVehicle) level.getEntity(id)).ramTargets().stream().filter(pos -> pos.getY() >= ground.getY()).count());
			check(breaks ? left == 0 : left == all, "The ram left " + left + " of " + all + " blocks, breaking " + breaks);
			onServer(level -> BlockPos.betweenClosed(ground.offset(-5, 0, -5), ground.offset(5, 0, 8)).forEach(pos -> level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState())));
		}
	}

	private void testVehicles() {
		set("vehiclesTearUpGrass", false);
		set("vehicleSetupTime", false);
		BlockPos grass = ground.offset(0, 0, 5);
		onServer(level -> {
			BlockPos.betweenClosed(grass.offset(-2, 0, -2), grass.offset(2, 0, 2)).forEach(pos -> level.setBlockAndUpdate(pos, Blocks.GRASS_BLOCK.defaultBlockState()));
			WarVehicle cart = vehicle(level, VehicleType.CATAPULT_MOBILE, 0, 5);
			invoke(cart, "tearUpGround", new Class[0]);
			check(count(level, grass, Blocks.DIRT) == 0, "The grass was torn up");
			AWConfig.vehiclesTearUpGrass = true;
			invoke(cart, "tearUpGround", new Class[0]);
			check(count(level, grass, Blocks.DIRT) > 0, "The grass was not torn up");
			BlockPos.betweenClosed(grass.offset(-2, 0, -2), grass.offset(2, 0, 2)).forEach(pos -> level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState()));
			cart.discard();
		});
		for (boolean setup : new boolean[]{false, true}) {
			clear();
			AWConfig.vehicleSetupTime = setup;
			onServer(level -> player(level.getServer()).getInventory().setItem(0, new ItemStack(VehicleItems.VEHICLES.get(VehicleType.CATAPULT_STAND).getFirst())));
			command("gamemode survival @a");
			command("tp @a %d %d %d 0 40".formatted(ground.getX(), ground.getY() + 1, ground.getZ()));
			context.waitTicks(5);
			context.getInput().pressMouse(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_RIGHT);
			context.waitTicks(3);
			List<Integer> ticks = get(level -> level.getEntitiesOfClass(WarVehicle.class, new AABB(ground).inflate(20)).stream().map(WarVehicle::setupTicks).toList());
			check(ticks.size() == 1 && ticks.getFirst() > 0 == setup, "The setup takes " + ticks + " with " + setup);
		}
		set("friendlyFire", true);
		onServer(level -> {
			PlayerOwnedNpc engineer = hire(level, NpcRole.SIEGE_ENGINEER, -5, 0);
			PlayerOwnedNpc friend = hire(level, NpcRole.WORKER, -8, 0);
			VehicleMissile missile = VehicleMissile.create(level, Ammo.BALLISTA_BOLT, at(0, 3, 0), 0, 0, 10, engineer, null);
			check(missile.canHit(friend) && missile.canHit(player(level.getServer())), "Friends are safe");
			AWConfig.friendlyFire = false;
			check(!missile.canHit(friend) && !missile.canHit(player(level.getServer())), "Friends get hurt");
		});
	}

	private int count(ServerLevel level, BlockPos middle, Block block) {
		int count = 0;
		for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-2, 0, -2), middle.offset(2, 0, 2))) {
			count += level.getBlockState(pos).is(block) ? 1 : 0;
		}
		return count;
	}

	private void testEngineer() {
		set("ownedSoldiersUseAmmo", false);
		UUID[] ids = new UUID[2];
		onServer(level -> {
			hire(level, NpcRole.SIEGE_ENGINEER, -3, 0);
			ids[0] = vehicle(level, VehicleType.BALLISTA_STAND_TURRET, 0, 2).getUUID();
			Mob husk = EntityTypes.HUSK.spawn(level, ground.offset(0, 1, 30), EntitySpawnReason.COMMAND);
			husk.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0);
			ids[1] = husk.getUUID();
		});
		try {
			waitFor(900, () -> get(level -> level.getEntity(ids[1]) == null), "The engineer does not shoot without ammunition");
		} catch (AssertionError e) {
			throw new AssertionError(e.getMessage() + ": " + get(level -> level.getEntitiesOfClass(net.minecraft.world.entity.Mob.class, new AABB(ground).inflate(60)).stream()
					.map(mob -> mob.typeHolder().getRegisteredName() + " " + mob.position() + " health " + mob.getHealth() + " target " + mob.getTarget() + " riding " + mob.getVehicle() + (mob instanceof PlayerOwnedNpc npc ? " tasks " + npc.getTasks() : "")).toList()
					+ " vehicle " + level.getEntity(ids[0])));
		}
		check(get(level -> ((WarVehicle) level.getEntity(ids[0])).ammoItems().isEmpty()), "There is ammunition in it");
	}

	// What is on the screen

	private String tag(UUID id) {
		return context.computeOnClient(client -> {
			Entity entity = client.level.getEntity(id);
			var state = client.getEntityRenderDispatcher().extractEntity(entity, 0);
			return state.nameTag == null ? "" : state.nameTag.getString();
		});
	}

	private void testNames() {
		UUID[] ids = new UUID[3];
		onServer(level -> {
			PlayerOwnedNpc friend = hire(level, NpcRole.WORKER, -4, -4);
			friend.setNpcName("Pippin");
			friend.setNoAi(true);
			useOn(player(level.getServer()), FactionNpc.itemFromNpcData(level.registryAccess(), AWResources.npc(AncientWarfare.id("orc/soldier"))), ground.offset(4, 0, -4));
			FactionNpc enemy = level.getEntitiesOfClass(FactionNpc.class, new AABB(ground).inflate(30)).getFirst();
			enemy.setNoAi(true);
			ids[0] = friend.getUUID();
			ids[1] = enemy.getUUID();
			ids[2] = vehicle(level, VehicleType.CATAPULT_STAND, 0, 2).getUUID();
		});
		command("tp @a %d %d %d 0 90".formatted(ground.getX(), ground.getY() + 6, ground.getZ() - 8));
		context.waitTicks(20);
		check(tag(ids[0]).isEmpty() && tag(ids[1]).isEmpty(), "Names are shown always: " + tag(ids[0]) + tag(ids[1]));
		set("renderFriendlyNames", true);
		check(tag(ids[0]).startsWith("Pippin 2") && tag(ids[1]).isEmpty(), "The name of the friend is " + tag(ids[0]) + " and of the enemy " + tag(ids[1]));
		set("renderFriendlyHealth", false);
		check(tag(ids[0]).equals("Pippin"), "The name of the friend is " + tag(ids[0]));
		set("renderFriendlyNames", false);
		set("renderHostileNames", true);
		String withHealth = tag(ids[1]);
		check(tag(ids[0]).isEmpty() && withHealth.matches(".*\\d"), "The name of the enemy is " + withHealth);
		set("renderHostileHealth", false);
		check(!tag(ids[1]).isEmpty() && withHealth.startsWith(tag(ids[1])) && !withHealth.equals(tag(ids[1])), "The name of the enemy is " + tag(ids[1]));
		String vehicle = tag(ids[2]);
		check(vehicle.contains("75/75"), "The name of the vehicle is " + vehicle);
		context.takeScreenshot("config_names");
		set("renderVehicleHealth", false);
		check(!tag(ids[2]).isEmpty() && !tag(ids[2]).contains("75"), "The name of the vehicle is " + tag(ids[2]));
		set("renderVehicleNames", false);
		check(tag(ids[2]).isEmpty(), "The name of the vehicle is still " + tag(ids[2]));
	}

	private void testOnVehicle() {
		onServer(level -> {
			WarVehicle vehicle = vehicle(level, VehicleType.CATAPULT_STAND_TURRET, 0, 2);
			vehicle.ammoItems().setItem(0, new ItemStack(VehicleItems.AMMO.get(Ammo.byName("ammo_stone_shot_10")), 8));
			player(level.getServer()).startRiding(vehicle, true, true);
		});
		command("rotate @p 0 20");
		context.waitTicks(20);
		context.takeScreenshot("config_vehicle_usual");
		set("renderVehicleHud", false);
		context.waitTicks(3);
		context.takeScreenshot("config_vehicle_no_hud");
		set("renderVehiclePath", false);
		context.waitTicks(3);
		context.takeScreenshot("config_vehicle_no_path");
		set("renderOwnVehicle", false);
		context.waitTicks(3);
		context.takeScreenshot("config_vehicle_hidden");
	}

	private void testOrders() {
		UUID id = get(level -> {
			ItemStack order = new ItemStack(AWItems.COMBAT_ORDER);
			order.set(AWComponents.COMBAT_ORDER, new CombatOrder(List.of(GlobalPos.of(level.dimension(), ground))));
			player(level.getServer()).setItemInHand(InteractionHand.OFF_HAND, order);
			level.setBlockAndUpdate(ground.offset(5, 1, 5), AWBlocks.QUARRY.defaultBlockState());
			PlayerOwnedNpc npc = hire(level, NpcRole.WORKER, 0, -4);
			player(level.getServer()).setItemInHand(InteractionHand.OFF_HAND, order);
			npc.upkeep().add(-npc.upkeep().getTicksRemaining());
			return npc.getUUID();
		});
		context.waitTicks(30);
		check(context.computeOnClient(client -> OrderOverlay.getPoints(client.player)).size() == 1 && tasks(id) > 0, "Nothing is shown with the usual options, tasks " + tasks(id));
		context.takeScreenshot("config_orders_usual");
		set("renderWorkPoints", false);
		set("renderNpcTasks", false);
		set("renderWorkBounds", false);
		context.waitTicks(3);
		check(context.computeOnClient(client -> OrderOverlay.getPoints(client.player)).isEmpty() && tasks(id) == 0, "Something is still shown");
		context.takeScreenshot("config_orders_hidden");
	}

	private int tasks(UUID id) {
		return context.computeOnClient(client -> ((io.github.steaf23.ancientwarfare.client.npc.render.entity.NpcRenderState) client.getEntityRenderDispatcher().extractEntity(client.level.getEntity(id), 0)).tasks.size());
	}

	// New land

	/** Structures and towns in a new part of the world. */
	private int[] explore(TestSingleplayerContext world, int x, int z) {
		int[] before = world.getServer().computeOnServer(server -> new int[]{StructureMap.get(server.overworld()).all().size(), StructureMap.get(server.overworld()).towns().size()});
		world.getServer().runCommand("tp @a %d 200 %d".formatted(x, z));
		context.waitTicks(100);
		return world.getServer().computeOnServer(server -> new int[]{StructureMap.get(server.overworld()).all().size() - before[0], StructureMap.get(server.overworld()).towns().size() - before[1]});
	}

	private void testWorld() {
		set("generateStructures", true);
		set("generateTowns", true);
		set("structureChance", 0.075);
		set("structureFreeSpawn", 400);
		set("townDistance", 1440);
		// Another world follows this one, see testLand.
	}

	static void testLand(ClientGameTestContext context) {
		if (!SmokeTest.shouldRun("config") || !CHANGED.isEmpty()) {
			return;
		}
		try (TestSingleplayerContext world = context.worldBuilder().setUseConsistentSettings(false).create()) {
			ConfigTest test = new ConfigTest(context, world, BlockPos.ZERO);
			world.getServer().runCommand("gamemode spectator @a");
			context.waitTicks(40);
			List<String> report = new ArrayList<>();
			AWConfig.townDistance = 0;
			report.add("usual " + Arrays.toString(test.explore(world, 3000, 0)) + Arrays.toString(test.explore(world, 6000, 0)));
			AWConfig.generateStructures = false;
			AWConfig.generateTowns = false;
			int[] none = test.explore(world, 9000, 0);
			int[] none2 = test.explore(world, 12000, 0);
			report.add("nothing " + Arrays.toString(none) + Arrays.toString(none2));
			AWConfig.generateStructures = true;
			AWConfig.structureChance = 0;
			int[] never = test.explore(world, 15000, 0);
			AWConfig.structureChance = 1;
			int[] many = test.explore(world, 18000, 0);
			int[] many2 = test.explore(world, 18000, 3000);
			report.add("never " + Arrays.toString(never) + " many " + Arrays.toString(many) + Arrays.toString(many2));
			AWConfig.structureFreeSpawn = 100_000;
			int[] free = test.explore(world, 21000, 0);
			AWConfig.structureFreeSpawn = 400;
			AWConfig.generateTowns = true;
			AWConfig.structureChance = 0;
			int[] towns = new int[2];
			// How many find a flat place depends on the world.
			for (int i = 0; i < 24 && towns[0] == 0; i++) {
				towns[0] += test.explore(world, 24000, i * 2000)[1];
			}
			AWConfig.townDistance = 1_000_000;
			for (int i = 0; i < 6; i++) {
				towns[1] += test.explore(world, 30000, i * 2000)[1];
			}
			AWConfig.townDistance = 1440;
			AWConfig.structureChance = 0.075;
			report.add("free " + Arrays.toString(free) + " towns " + Arrays.toString(towns));
			Clicks.log("config: new land " + report);
			check(none[0] + none[1] + none2[0] + none2[1] == 0, "There are structures without them: " + report);
			check(never[0] == 0 && many[0] + many2[0] > 10, "The chance does nothing: " + report);
			check(free[0] == 0, "There are structures near the middle: " + report);
			check(towns[0] > 0 && towns[1] <= (world.getServer().computeOnServer(server -> StructureMap.get(server.overworld()).towns().size()) > towns[1] ? 0 : 1), "The distance of towns does nothing: " + report);
		}
	}
}
