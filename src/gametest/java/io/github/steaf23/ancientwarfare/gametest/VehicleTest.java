package io.github.steaf23.ancientwarfare.gametest;

import io.github.steaf23.ancientwarfare.client.vehicle.SelectAmmoScreen;
import io.github.steaf23.ancientwarfare.client.vehicle.VehicleScreen;
import io.github.steaf23.ancientwarfare.core.registry.entity.AWEntities;
import io.github.steaf23.ancientwarfare.npc.command.NpcCommand;
import io.github.steaf23.ancientwarfare.npc.entity.faction.FactionNpc;
import io.github.steaf23.ancientwarfare.npc.entity.playerowned.NpcRole;
import io.github.steaf23.ancientwarfare.npc.entity.playerowned.PlayerOwnedNpc;
import io.github.steaf23.ancientwarfare.structure.gate.GateEntity;
import io.github.steaf23.ancientwarfare.structure.gate.GateType;
import io.github.steaf23.ancientwarfare.vehicle.Ammo;
import io.github.steaf23.ancientwarfare.vehicle.VehicleArmor;
import io.github.steaf23.ancientwarfare.vehicle.VehicleItems;
import io.github.steaf23.ancientwarfare.vehicle.VehicleMissile;
import io.github.steaf23.ancientwarfare.vehicle.VehicleType;
import io.github.steaf23.ancientwarfare.vehicle.VehicleUpgrade;
import io.github.steaf23.ancientwarfare.vehicle.WarVehicle;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.client.CameraType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static io.github.steaf23.ancientwarfare.gametest.NpcJobTest.FOOD;
import static io.github.steaf23.ancientwarfare.gametest.SmokeTest.check;
import static io.github.steaf23.ancientwarfare.gametest.SmokeTest.player;

/** Tests the siege engines: how they look, drive and shoot, and the soldiers that use them. */
class VehicleTest {
	private static final int DISTANCE = 45;

	private final ClientGameTestContext context;
	private final TestSingleplayerContext game;
	/** The block that everything stands on. */
	private final BlockPos ground;

	VehicleTest(ClientGameTestContext context, TestSingleplayerContext game, BlockPos ground) {
		this.context = context;
		this.game = game;
		this.ground = ground;
	}

	void run() {
		step("vehicles", this::testLooks);
		step("shooting", this::testShooting);
		step("driving", this::testDriving);
		step("ram", this::testRam);
		step("engineer", this::testEngineers);
		step("tower", this::testTower);
	}

	private void step(String name, Runnable test) {
		if (SmokeTest.shouldRun(name)) {
			game.getServer().runCommand("gamemode creative @a");
			game.getServer().runCommand("ride @p dismount");
			game.getServer().runCommand("kill @e[type=!player]");
			context.waitTicks(5);
			test.run();
		}
	}

	private void look(double x, double y, double z, int yaw, int pitch) {
		game.getServer().runCommand("tp @a %s %s %s %d %d".formatted(ground.getX() + x, ground.getY() + y, ground.getZ() + z, yaw, pitch));
		game.getServer().runOnServer(server -> {
			player(server).getAbilities().flying = true;
			player(server).onUpdateAbilities();
		});
		context.waitTicks(20);
	}

	private Vec3 at(double x, double z) {
		return new Vec3(ground.getX() + 0.5 + x, ground.getY() + 1, ground.getZ() + 0.5 + z);
	}

	private WarVehicle spawn(ServerLevel level, VehicleType type, int materialLevel, double x, double z, float yaw) {
		WarVehicle vehicle = WarVehicle.create(level, type, materialLevel);
		vehicle.snapTo(at(x, z), yaw, 0);
		level.addFreshEntity(vehicle);
		return vehicle;
	}

	private static WarVehicle vehicle(MinecraftServer server, UUID id) {
		return (WarVehicle) server.overworld().getEntity(id);
	}

	private void testLooks() {
		look(0, 14, -14, 0, 35);
		game.getServer().runOnServer(server -> {
			for (int i = 0; i < 21; i++) {
				VehicleType type = VehicleType.byIndex(i);
				if (type != VehicleType.TREBUCHET_GIANT) {
					spawn(server.overworld(), type, i % 5, 15 - i % 6 * 6, i / 6 * 9, 180 + 30);
				}
			}
			spawn(server.overworld(), VehicleType.TREBUCHET_GIANT, 2, 0, 50, 180 + 30);
		});
		context.waitTicks(30);
		context.takeScreenshot("vehicles");
		look(12, 5, -7, 0, 25);
		context.takeScreenshot("vehicles_catapults");
		look(-6, 5, 2, 0, 25);
		context.takeScreenshot("vehicles_middle");
		look(0, 8, 13, 0, 25);
		context.takeScreenshot("vehicles_trebuchets");

		// The item puts one in the world, and packing makes it an item again.
		game.getServer().runCommand("kill @e[type=!player]");
		look(0, 1, 0, 0, 45);
		UUID placed = game.getServer().computeOnServer(server -> {
			ServerPlayer player = player(server);
			ItemStack stack = new ItemStack(VehicleItems.get(VehicleType.CHEST_CART, 1));
			player.setItemInHand(InteractionHand.MAIN_HAND, stack);
			stack.use(server.overworld(), player, InteractionHand.MAIN_HAND);
			List<WarVehicle> vehicles = vehicles(server.overworld());
			check(vehicles.size() == 1 && vehicles.getFirst().vehicleType() == VehicleType.CHEST_CART && vehicles.getFirst().materialLevel() == 1, "The cart was not placed: " + vehicles);
			WarVehicle vehicle = vehicles.getFirst();
			check(vehicle.getOwner() != null && vehicle.getOwner().id().equals(player.getUUID()), "The cart has no owner");
			vehicle.storageItems().setItem(100, new ItemStack(Blocks.DIAMOND_BLOCK, 5));
			vehicle.setHealth(30);
			return vehicle.getUUID();
		});
		context.waitTicks(5);
		game.getServer().runOnServer(server -> player(server).openMenu(vehicle(server, placed)));
		context.waitForScreen(VehicleScreen.class);
		context.waitTicks(5);
		context.takeScreenshot("vehicle_storage");
		context.clickScreenButton("gui.ancientwarfare.vehicle.pack");
		context.waitTicks(10);
		game.getServer().runOnServer(server -> {
			check(vehicle(server, placed) == null, "The cart was not packed");
			String items = server.overworld().getEntitiesOfClass(ItemEntity.class, player(server).getBoundingBox().inflate(20)).stream().map(item -> item.getItem().toString()).toList()
					+ player(server).getInventory().getNonEquipmentItems().stream().filter(stack -> !stack.isEmpty()).map(ItemStack::toString).toList().toString();
			check(items.contains("chest_cart_1") && items.contains("diamond_block"), "The cart did not drop everything: " + items);
			player(server).getInventory().clearContent();
		});
	}

	private static List<WarVehicle> vehicles(ServerLevel level) {
		List<WarVehicle> result = new ArrayList<>();
		for (Entity entity : level.getAllEntities()) {
			if (entity instanceof WarVehicle vehicle) {
				result.add(vehicle);
			}
		}
		return result;
	}

	/** Every kind of weapon hits near to where it aims, and every kind of ammunition can be shot. */
	private void testShooting() {
		look(-18, 14, -14, -25, 25);
		Map<VehicleType, String> ammo = new HashMap<>(Map.of(VehicleType.CATAPULT_STAND_TURRET, "ammo_stone_shot_10", VehicleType.CATAPULT_MOBILE, "ammo_cluster_shot_10", VehicleType.BALLISTA_STAND_TURRET, "ammo_ballista_bolt",
				VehicleType.BALLISTA_MOBILE_TURRET, "ammo_ballista_bolt_iron", VehicleType.CANNON_STAND_TURRET, "ammo_iron_shot_10", VehicleType.CANNON_MOBILE, "ammo_iron_shot_5", VehicleType.HWACHA, "ammo_hwacha_rocket",
				VehicleType.TREBUCHET_STAND_TURRET, "ammo_stone_shot_10", VehicleType.TREBUCHET_MOBILE, "ammo_flame_shot_10"));
		Map<UUID, VehicleType> types = new HashMap<>();
		Map<UUID, Vec3> starts = new HashMap<>();
		Map<UUID, Vec3> landed = new HashMap<>();
		Map<UUID, UUID> shotBy = new HashMap<>();
		game.getServer().runOnServer(server -> {
			int x = 24;
			for (Map.Entry<VehicleType, String> entry : ammo.entrySet()) {
				WarVehicle vehicle = spawn(server.overworld(), entry.getKey(), 4, x, 0, 0);
				x -= 6;
				check(vehicle.vehicleType() == entry.getKey(), "It has the wrong type");
				vehicle.ammoItems().setItem(0, new ItemStack(VehicleItems.AMMO.get(Ammo.byName(entry.getValue())), 40));
				for (int i = 0; i < entry.getKey().upgradeSlots; i++) {
					vehicle.upgradeItems().setItem(i, new ItemStack(VehicleItems.UPGRADES.get(VehicleUpgrade.AIM)));
				}
				check(vehicle.selectedAmmo() == Ammo.byName(entry.getValue()) && vehicle.ammoCount() == 40, entry.getKey() + " has no ammunition: " + vehicle.selectedAmmo());
				check(vehicle.aimAt(vehicle.position().add(0, 0, DISTANCE)), entry.getKey() + " can't shoot that far, only " + vehicle.range(0));
				types.put(vehicle.getUUID(), entry.getKey());
				starts.put(vehicle.getUUID(), vehicle.position());
			}
		});
		for (int tick = 0; tick < 420; tick++) {
			int now = tick;
			game.getServer().runOnServer(server -> {
				ServerLevel level = server.overworld();
				for (Entity entity : level.getAllEntities()) {
					if (entity instanceof VehicleMissile missile) {
						shotBy.computeIfAbsent(missile.getUUID(), _ -> types.keySet().stream().min((a, b) -> Double.compare(starts.get(a).distanceToSqr(missile.position()), starts.get(b).distanceToSqr(missile.position()))).orElseThrow());
						if (missile.ammo().hasItem()) {
							landed.put(missile.getUUID(), missile.position());
						}
					}
				}
				if (now == 60) {
					types.keySet().forEach(id -> vehicle(server, id).fire());
				}
			});
			context.waitTick();
			if (tick == 60 || tick == 66 || tick == 72 || tick == 85) {
				context.takeScreenshot("shooting_" + tick);
			}
		}
		context.takeScreenshot("shooting_done");
		List<String> report = new ArrayList<>();
		List<String> wrong = new ArrayList<>();
		types.forEach((id, type) -> {
			List<Double> distances = landed.entrySet().stream().filter(entry -> shotBy.get(entry.getKey()).equals(id)).map(entry -> entry.getValue().subtract(starts.get(id)).z).toList();
			double average = distances.stream().mapToDouble(d -> d).average().orElse(0);
			report.add("%s: %d shots, %.1f".formatted(type, distances.size(), average));
			if (distances.isEmpty() || Math.abs(average - DISTANCE) > 8) {
				wrong.add(report.getLast());
			}
		});
		System.out.println("VEHICLE SHOTS " + report);
		check(wrong.isEmpty(), "These don't hit what they aim at: " + wrong);

		// All the rest, straight into the ground.
		game.getServer().runCommand("kill @e[type=!player]");
		game.getServer().runOnServer(server -> {
			int i = 0;
			for (Ammo kind : Ammo.all()) {
				server.overworld().addFreshEntity(VehicleMissile.create(server.overworld(), kind, at(i % 10 * 5 - 25, 40 + i / 10 * 6).add(0, 4, 0), 0, -60, 20, null, null));
				i++;
			}
		});
		context.waitTicks(6);
		context.takeScreenshot("all_ammunition");
		context.waitTicks(60);
	}

	private void testDriving() {
		look(0, 1, 0, 0, 10);
		UUID id = game.getServer().computeOnServer(server -> {
			WarVehicle vehicle = spawn(server.overworld(), VehicleType.CATAPULT_MOBILE_TURRET, 2, 0, 3, 0);
			vehicle.ammoItems().setItem(0, new ItemStack(VehicleItems.AMMO.get(Ammo.byName("ammo_stone_shot_10")), 20));
			vehicle.ammoItems().setItem(1, new ItemStack(VehicleItems.AMMO.get(Ammo.byName("ammo_explosive_shot_10")), 7));
			vehicle.armorItems().setItem(0, new ItemStack(VehicleItems.ARMOR.get(VehicleArmor.IRON)));
			check(vehicle.interact(player(server), InteractionHand.MAIN_HAND, Vec3.ZERO).consumesAction() && player(server).getVehicle() == vehicle, "The player can't ride it");
			return vehicle.getUUID();
		});
		context.waitTicks(40);
		context.takeScreenshot("driving_first_person");
		context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));
		Vec3 start = game.getServer().computeOnServer(server -> vehicle(server, id).position());
		context.getInput().holdKey(options -> options.keyUp);
		context.waitTicks(60);
		context.takeScreenshot("driving");
		context.getInput().holdKey(options -> options.keyRight);
		context.waitTicks(40);
		context.getInput().releaseKey(options -> options.keyRight);
		context.getInput().releaseKey(options -> options.keyUp);
		game.getServer().runOnServer(server -> {
			WarVehicle vehicle = vehicle(server, id);
			check(vehicle.position().subtract(start).z > 4, "It did not drive: " + start + " to " + vehicle.position());
			check(vehicle.getYRot() > 5, "It did not turn right: " + vehicle.getYRot());
		});
		// Jumping shoots.
		context.getInput().holdKeyFor(options -> options.keyJump, 5);
		context.waitTicks(16);
		context.takeScreenshot("driving_shot");
		context.waitTicks(20);
		game.getServer().runOnServer(server -> {
			WarVehicle vehicle = vehicle(server, id);
			check(vehicle.ammoCount() < 20, "The player did not shoot");
			check(vehicle.stats().armor() > 0 && vehicle.stats().weight() > 1000, "The armor does nothing");
		});
		context.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_V);
		context.waitForScreen(SelectAmmoScreen.class);
		context.waitTicks(5);
		context.takeScreenshot("select_ammo");
		context.setScreen(() -> null);
		context.getInput().pressKey(com.mojang.blaze3d.platform.InputConstants.KEY_H);
		context.waitTicks(10);
		game.getServer().runOnServer(server -> {
			WarVehicle vehicle = vehicle(server, id);
			check(vehicle.selectedAmmo() == Ammo.byName("ammo_explosive_shot_10") && vehicle.ammoCount() == 7, "The ammunition was not changed: " + vehicle.selectedAmmo());
			vehicle.openCustomInventoryScreen(player(server));
		});
		context.waitForScreen(VehicleScreen.class);
		context.waitTicks(5);
		context.takeScreenshot("vehicle_inventory");
		context.setScreen(() -> null);
		context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));

		// Boats float.
		game.getServer().runCommand("ride @p dismount");
		game.getServer().runCommand("kill @e[type=!player]");
		game.getServer().runCommand("fill %d %d %d %d %d %d water".formatted(ground.getX() - 6, ground.getY() - 1, ground.getZ() + 4, ground.getX() + 6, ground.getY(), ground.getZ() + 20));
		UUID boat = game.getServer().computeOnServer(server -> {
			WarVehicle vehicle = spawn(server.overworld(), VehicleType.BOAT_BALLISTA, 1, 0, 12, 90);
			player(server).startRiding(vehicle);
			return vehicle.getUUID();
		});
		context.runOnClient(client -> client.options.setCameraType(CameraType.THIRD_PERSON_BACK));
		context.waitTicks(80);
		context.takeScreenshot("boat");
		context.runOnClient(client -> client.options.setCameraType(CameraType.FIRST_PERSON));
		game.getServer().runOnServer(server -> {
			double height = vehicle(server, boat).getY() - ground.getY();
			check(height > -0.8 && height < 1.2, "The boat does not float: " + height);
			player(server).stopRiding();
		});
		game.getServer().runCommand("fill %d %d %d %d %d %d grass_block".formatted(ground.getX() - 6, ground.getY() - 1, ground.getZ() + 4, ground.getX() + 6, ground.getY(), ground.getZ() + 20));
	}

	/** A structure that has a ballista on its roof. */
	private void testTower() {
		look(-22, 38, -14, -50, 20);
		game.getServer().runCommand("awstructure build ancientwarfare:mohawkypacktweaked1_12_2v75/normal/awnationdwarf/dwarfballistaetower %d %d %d east".formatted(ground.getX(), ground.getY() + 1, ground.getZ()));
		context.waitTicks(60);
		context.takeScreenshot("ballista_tower");
		game.getServer().runOnServer(server -> {
			List<WarVehicle> found = vehicles(server.overworld());
			check(found.size() == 1 && found.getFirst().vehicleType() == VehicleType.BALLISTA_STAND_TURRET && found.getFirst().getY() > ground.getY() + 20, "There is no ballista on the tower: " + found);
		});
	}

	private void testRam() {
		look(-9, 4, 3, -90, 20);
		UUID[] ids = new UUID[2];
		float health = game.getServer().computeOnServer(server -> {
			ServerLevel level = server.overworld();
			BlockPos first = BlockPos.containing(at(-2, 6));
			GateEntity gate = GateEntity.create(level, GateType.VERTICAL_WOODEN, first, first.offset(4, 3, 0), Direction.SOUTH, null);
			level.addFreshEntity(gate);
			ids[0] = gate.getUUID();
			WarVehicle ram = spawn(level, VehicleType.BATTERING_RAM, 3, 0, 3.4, 0);
			ids[1] = ram.getUUID();
			return (float) gate.getHealth();
		});
		context.waitTicks(10);
		game.getServer().runOnServer(server -> vehicle(server, ids[1]).fire());
		context.waitTicks(25);
		context.takeScreenshot("ram");
		context.waitTicks(50);
		game.getServer().runOnServer(server -> {
			GateEntity gate = (GateEntity) server.overworld().getEntity(ids[0]);
			check(gate == null || gate.getHealth() < health, "The ram did not hurt the gate");
		});
		game.getServer().runCommand("fill %d %d %d %d %d %d air".formatted(ground.getX() - 6, ground.getY() + 1, ground.getZ() + 4, ground.getX() + 6, ground.getY() + 6, ground.getZ() + 9));
	}

	/** One of the player and one of a faction, both have to find their engine and shoot at what is near to them. */
	private void testEngineers() {
		look(-10, 6, -7, -40, 25);
		UUID[] ids = new UUID[5];
		game.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			PlayerOwnedNpc engineer = NpcTest.hire(player(server), NpcRole.SIEGE_ENGINEER, ground.offset(-4, 0, -2));
			engineer.upkeep().add(FOOD);
			ids[0] = engineer.getUUID();
			WarVehicle ballista = spawn(level, VehicleType.BALLISTA_MOBILE, 2, -4, 2, 0);
			ballista.ammoItems().setItem(0, new ItemStack(VehicleItems.AMMO.get(Ammo.BALLISTA_BOLT), 30));
			ids[1] = ballista.getUUID();
			LivingEntity golem = EntityTypes.HUSK.create(level, EntitySpawnReason.MOB_SUMMONED);
			golem.snapTo(at(-12, 30), 180, 0);
			golem.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED).setBaseValue(0);
			level.addFreshEntity(golem);
			ids[2] = golem.getUUID();
		});
		for (int i = 0; i < 30; i++) {
			context.waitTicks(20);
			if (i == 8) {
				context.takeScreenshot("engineer");
			}
			if (game.getServer().computeOnServer(server -> server.overworld().getEntity(ids[2]) == null)) {
				break;
			}
		}
		context.takeScreenshot("engineer_later");
		game.getServer().runOnServer(server -> {
			PlayerOwnedNpc engineer = (PlayerOwnedNpc) server.overworld().getEntity(ids[0]);
			WarVehicle ballista = vehicle(server, ids[1]);
			check(engineer.getVehicle() == ballista, "The engineer is not on the ballista");
			check(ballista.ammoCount() < 30, "The engineer did not shoot");
			check(server.overworld().getEntity(ids[2]) == null, "The engineer did not hit the husk with " + (30 - ballista.ammoCount()) + " bolts");
			engineer.handlePlayerCommand(new NpcCommand(NpcCommand.Type.MOVE, Optional.of(ground.offset(-4, 0, 20)), Optional.empty()));
		});
		context.waitTicks(200);
		game.getServer().runOnServer(server -> {
			WarVehicle ballista = vehicle(server, ids[1]);
			check(ballista.position().subtract(at(-4, 20)).horizontalDistance() < 7, "The engineer did not drive there, only to " + ballista.position().subtract(at(0, 0)));
			// It leaves this one for the one that it has to guard.
			PlayerOwnedNpc engineer = (PlayerOwnedNpc) server.overworld().getEntity(ids[0]);
			WarVehicle other = spawn(server.overworld(), VehicleType.CATAPULT_MOBILE, 2, -12, 20, 0);
			ids[1] = other.getUUID();
			engineer.handlePlayerCommand(new NpcCommand(NpcCommand.Type.GUARD, Optional.empty(), Optional.of(other.getUUID())));
			check(engineer.getVehicle() == ballista, "The engineer got off already");
		});
		context.waitTicks(160);
		game.getServer().runOnServer(server -> {
			check(server.overworld().getEntity(ids[0]).getVehicle() == vehicle(server, ids[1]), "The engineer is not on the vehicle that it guards");
			server.overworld().getEntitiesOfClass(WarVehicle.class, new AABB(ground).inflate(60)).forEach(Entity::discard);
			server.overworld().getEntity(ids[0]).discard();
			// The other one has no ammunition, and shoots at everybody that is not in its faction.
			PlayerOwnedNpc enemy = NpcTest.hire(player(server), NpcRole.WORKER, ground.offset(0, 0, 35));
			enemy.setNoAi(true);
			ids[3] = enemy.getUUID();
			spawn(server.overworld(), VehicleType.CANNON_STAND_TURRET, 4, 4, 0, 0);
			CompoundTag tag = new CompoundTag();
			tag.putString("npc_data", "ancientwarfare:brigand/siege_engineer");
			Entity bandit = EntityType.loadEntityRecursive(AWEntities.FACTION_NPC, tag, server.overworld(), EntitySpawnReason.STRUCTURE, npc -> {
				npc.snapTo(at(7, -3), 0, 0);
				return npc;
			});
			server.overworld().addFreshEntity(bandit);
			ids[4] = bandit.getUUID();
		});
		for (int i = 0; i < 40; i++) {
			context.waitTicks(20);
			if (i == 8) {
				context.takeScreenshot("engineer_of_faction");
			}
			if (game.getServer().computeOnServer(server -> server.overworld().getEntity(ids[3]) == null)) {
				break;
			}
		}
		game.getServer().runOnServer(server -> {
			FactionNpc bandit = (FactionNpc) server.overworld().getEntity(ids[4]);
			check(bandit.getVehicle() instanceof WarVehicle, "The bandit is not on the cannon");
			check(server.overworld().getEntity(ids[3]) == null, "The bandit did not hit the worker");
			bandit.hurtServer(server.overworld(), server.overworld().damageSources().playerAttack(player(server)), 1000);
		});
		context.waitTicks(30);
		game.getServer().runOnServer(server -> {
			List<String> loot = server.overworld().getEntitiesOfClass(ItemEntity.class, new AABB(ground).inflate(20)).stream().map(item -> item.getItem().toString()).toList();
			System.out.println("ENGINEER LOOT " + loot);
			check(loot.stream().anyMatch(item -> item.contains("iron_shot") || item.contains("canister") || item.contains("grape")), "The bandit had no cannonballs: " + loot);
		});
	}
}
