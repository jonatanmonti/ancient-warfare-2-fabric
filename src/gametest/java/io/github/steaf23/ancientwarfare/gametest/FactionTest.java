package io.github.steaf23.ancientwarfare.gametest;

import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import io.github.steaf23.ancientwarfare.core.registry.AWResources;
import io.github.steaf23.ancientwarfare.core.registry.entity.AWEntities;
import io.github.steaf23.ancientwarfare.npc.entity.faction.FactionNpc;
import io.github.steaf23.ancientwarfare.npc.faction.NpcSounds;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownSplashPotion;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Predicate;

import static io.github.steaf23.ancientwarfare.gametest.SmokeTest.check;
import static io.github.steaf23.ancientwarfare.gametest.SmokeTest.player;
import static io.github.steaf23.ancientwarfare.gametest.SmokeTest.useOn;

/** What the npcs of the factions do by themselves. */
class FactionTest {

	private final ClientGameTestContext context;
	private final TestSingleplayerContext game;
	private final BlockPos ground;
	private final List<String> problems = new ArrayList<>();
	private int count;

	FactionTest(ClientGameTestContext context, TestSingleplayerContext game, BlockPos ground) {
		this.context = context;
		this.game = game;
		this.ground = ground;
	}

	void run() {
		if (!SmokeTest.shouldRun("guards")) {
			return;
		}
		game.getServer().runCommand("gamemode creative @a");
		command("difficulty normal");
		command("time set noon");
		command("weather clear");
		command("gamerule spawn_mobs false");
		command("gamerule advance_time false");
		command("tp @a %d %d %d 0 25".formatted(ground.getX(), ground.getY() + 10, ground.getZ() - 22));
		context.waitTicks(40);
		int y = ground.getY();
		command("fill %d %d %d %d %d %d stone".formatted(ground.getX() - 30, y, ground.getZ() - 30, ground.getX() + 30, y, ground.getZ() + 40));
		command("fill %d %d %d %d %d %d air".formatted(ground.getX() - 30, y + 1, ground.getZ() - 30, ground.getX() + 30, y + 5, ground.getZ() + 40));

		step("enemy factions fight", this::testFight);
		step("friends don't hurt each other", this::testFriends);
		step("revenge", this::testRevenge);
		step("peaceful", this::testPeaceful);
		step("monsters attack npcs", this::testMonsters);
		step("targets", this::testTargets);
		step("cavalry", this::testCavalry);
		step("sun", this::testSun);
		step("undead", this::testUndead);
		step("poison", this::testPoison);
		step("commanders", this::testCommanders);
		step("home", this::testHome);
		step("archers", this::testArcher);
		step("priests", this::testPriest);
		step("priests heal", this::testPriestHeals);
		step("gates", this::testGate);
		step("healing", this::testHealing);
		step("far away", this::testFarAway);
		step("saving", this::testSaving);
		step("rewards", this::testRewards);
		step("sounds", this::testSounds);
		command("gamerule spawn_mobs true");
		command("gamerule advance_time true");
		Clicks.log("faction behaviour: " + count + " of 21 tests, " + problems.size() + " problems");
		check(problems.isEmpty() && count == 21, "Faction npcs: " + String.join("\n", problems));
	}

	private void command(String command) {
		game.getServer().runCommand(command);
	}

	private void step(String name, Runnable test) {
		clear();
		try {
			test.run();
			check(game.getServer().computeOnServer(server -> player(server).isAlive()), "The player died");
			Clicks.log("guards: " + name + " ok");
		} catch (Throwable e) {
			context.takeScreenshot("guards_failed_" + name.replaceAll("[^a-z]", "_"));
			problems.add(name + ": " + e.getMessage());
			Clicks.log("guards: " + name + " FAILED: " + e);
		}
		count++;
	}

	private void clear() {
		game.getServer().runOnServer(server -> {
			List<Entity> all = new ArrayList<>();
			server.overworld().getAllEntities().forEach(all::add);
			all.stream().filter(e -> !(e instanceof ServerPlayer)).forEach(Entity::discard);
			player(server).setGameMode(GameType.CREATIVE);
			player(server).removeAllEffects();
		});
		command("time set noon");
		context.waitTicks(2);
	}

	private UUID spawn(String npc, int x, int z) {
		return game.getServer().computeOnServer(server -> spawn(server.overworld(), npc, ground.offset(x, 1, z)).getUUID());
	}

	private static FactionNpc spawn(ServerLevel level, String npc, BlockPos pos) {
		var data = AWResources.npc(AncientWarfare.id(npc));
		check(data != null, "There is no " + npc);
		List<UUID> before = all(level).stream().map(Entity::getUUID).toList();
		useOn(player(level.getServer()), FactionNpc.itemFromNpcData(level.registryAccess(), data), pos.below());
		return all(level).stream().filter(e -> !before.contains(e.getUUID())).findFirst().orElseThrow(() -> new AssertionError(npc + " was not placed"));
	}

	private static List<FactionNpc> all(ServerLevel level) {
		List<FactionNpc> result = new ArrayList<>();
		level.getAllEntities().forEach(e -> {
			if (e instanceof FactionNpc npc && npc.isAlive()) {
				result.add(npc);
			}
		});
		return result;
	}

	private UUID spawnMob(EntityType<? extends Mob> type, int x, int z) {
		return game.getServer().computeOnServer(server -> type.spawn(server.overworld(), ground.offset(x, 1, z), EntitySpawnReason.COMMAND).getUUID());
	}

	private void with(UUID id, Consumer<FactionNpc> test) {
		game.getServer().runOnServer(server -> test.accept((FactionNpc) server.overworld().getEntity(id)));
	}

	private boolean is(UUID id, Predicate<LivingEntity> test) {
		return game.getServer().computeOnServer(server -> server.overworld().getEntity(id) instanceof LivingEntity entity && test.test(entity));
	}

	private void waitFor(int ticks, java.util.function.BooleanSupplier condition, String message) {
		for (int i = 0; i < ticks; i += 5) {
			if (condition.getAsBoolean()) {
				return;
			}
			context.waitTicks(5);
		}
		String state = game.getServer().computeOnServer(server -> all(server.overworld()).stream().map(npc -> npc.getFullNpcId() + " " + npc.position() + " health " + npc.getHealth() + " target " + npc.getTarget() + " home " + npc.getHome().getPosition()).toList().toString());
		throw new AssertionError(message + ": " + state);
	}

	private boolean isGone(UUID id) {
		return !is(id, LivingEntity::isAlive);
	}

	private void testFight() {
		UUID good = spawn("empire/soldier", 0, 0);
		UUID bad = spawn("orc/soldier", 0, 10);
		waitFor(800, () -> isGone(good) || isGone(bad), "The empire and the orcs don't fight");
	}

	private void testFriends() {
		UUID first = spawn("orc/soldier", 0, 0);
		UUID second = spawn("orc/soldier", 0, 3);
		game.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			FactionNpc a = (FactionNpc) level.getEntity(first);
			FactionNpc b = (FactionNpc) level.getEntity(second);
			check(!a.isHostileTowards(b), "Two orcs are enemies");
			check(!b.hurtServer(level, level.damageSources().mobAttack(a), 5) && b.getHealth() == b.getMaxHealth(), "An orc hurt another one");
		});
	}

	private void testRevenge() {
		command("awfaction set @a ancientwarfare:guild 100");
		UUID victim = spawn("guild/soldier", 0, 0);
		UUID friend = spawn("guild/soldier", 0, 20);
		UUID other = spawn("hobbit/soldier", 6, 0);
		game.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			ServerPlayer player = player(server);
			FactionNpc npc = (FactionNpc) level.getEntity(victim);
			check(!npc.isHostileTowards(player), "The guild does not like the player");
			npc.hurtServer(level, level.damageSources().playerAttack(player), 1);
			check(npc.isHostileTowards(player), "It does not take revenge for a hit");
			check(!((FactionNpc) level.getEntity(friend)).isHostileTowards(player), "A hit makes others angry");
		});
		context.waitTicks(400);
		with(victim, npc -> check(!npc.isHostileTowards(player(npc.level().getServer())) && npc.getTarget() == null, "It never forgets a hit"));
		game.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			ServerPlayer player = player(server);
			level.getEntity(victim).hurtServer(level, level.damageSources().playerAttack(player), 10000);
			check(((FactionNpc) level.getEntity(friend)).isHostileTowards(player), "The others don't take revenge for a death");
			check(!((FactionNpc) level.getEntity(other)).isHostileTowards(player), "Another faction takes revenge");
		});
		command("awfaction set @a ancientwarfare:empire 100");
		UUID soldier = spawn("empire/soldier", -6, 0);
		with(soldier, npc -> check(npc.isHostileTowards(player(npc.level().getServer())), "What the empire thinks can be changed"));
	}

	private void testPeaceful() {
		for (String type : List.of("male_civilian", "female_civilian", "trader", "bard")) {
			clear();
			UUID civilian = spawn("empire/" + type, 0, 0);
			UUID orc = spawn("orc/soldier", 0, 8);
			with(orc, npc -> npc.setNoAi(true));
			context.waitTicks(100);
			with(civilian, npc -> check(npc.getTarget() == null, "The " + type + " attacks"));
			if (type.endsWith("civilian")) {
				Vec3 before = game.getServer().computeOnServer(server -> {
					ServerLevel level = server.overworld();
					FactionNpc npc = (FactionNpc) level.getEntity(civilian);
					npc.hurtServer(level, level.damageSources().mobAttack((LivingEntity) level.getEntity(orc)), 1);
					return npc.position();
				});
				waitFor(100, () -> is(civilian, npc -> npc.position().distanceTo(before) > 3), "The " + type + " does not run away");
			}
		}
	}

	private void testMonsters() {
		UUID zombie = spawnMob(EntityTypes.HUSK, 0, 6);
		UUID soldier = spawn("empire/soldier", 0, 0);
		with(soldier, npc -> npc.setNoAi(true));
		waitFor(400, () -> is(soldier, npc -> npc.getHealth() < npc.getMaxHealth()), "The husk does not attack a soldier");
		check(is(zombie, e -> ((Mob) e).getTarget() instanceof FactionNpc), "The husk has another target");
	}

	private void testTargets() {
		UUID soldier = spawn("empire/soldier", 0, 0);
		UUID orc = spawn("orc/soldier", 20, 0);
		game.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			FactionNpc good = (FactionNpc) level.getEntity(soldier);
			FactionNpc bad = (FactionNpc) level.getEntity(orc);
			good.setNoAi(true);
			bad.setNoAi(true);
			for (EntityType<? extends Mob> type : List.of(EntityTypes.HUSK, EntityTypes.SPIDER, EntityTypes.PILLAGER, EntityTypes.VILLAGER, EntityTypes.COW, EntityTypes.IRON_GOLEM, EntityTypes.CREEPER)) {
				Mob mob = type.create(level, EntitySpawnReason.COMMAND);
				boolean monster = type == EntityTypes.HUSK || type == EntityTypes.SPIDER || type == EntityTypes.PILLAGER;
				boolean friend = type == EntityTypes.VILLAGER || type == EntityTypes.IRON_GOLEM;
				check(good.isHostileTowards(mob) == monster, "The empire and " + type);
				check(bad.isHostileTowards(mob) == friend, "The orcs and " + type);
			}
		});
	}

	private void testSun() {
		UUID vampire = game.getServer().computeOnServer(server -> AWResources.npcs().stream().filter(d -> d.additional().burnsInSun() && d.npcType().getPath().endsWith("soldier")).findFirst().orElseThrow().id().getPath()).transform(npc -> spawn(npc, 0, 0));
		UUID soldier = spawn("empire/soldier", 0, 20);
		game.getServer().runOnServer(server -> {
			((FactionNpc) server.overworld().getEntity(vampire)).setNoAi(false);
			((FactionNpc) server.overworld().getEntity(soldier)).setNoAi(true);
		});
		waitFor(300, () -> isGone(vampire) || is(vampire, LivingEntity::isOnFire), "It does not burn in the sun");
		check(is(soldier, e -> !e.isOnFire()), "The soldier burns too");
	}

	private void testCavalry() {
		// Some mounts would be too young, that happens to one of twenty.
		game.getServer().runOnServer(server -> {
			for (int i = 0; i < 150; i++) {
				FactionNpc npc = spawn(server.overworld(), "empire/cavalry", ground.offset(0, 1, 0));
				check(npc.getVehicle() instanceof net.minecraft.world.entity.animal.equine.AbstractHorse horse && !horse.isBaby() && horse.isTamed(), "Knight " + i + " rides " + npc.getVehicle());
				npc.getVehicle().discard();
				npc.discard();
			}
		});
		// One for each kind of mount.
		List<String> riders = game.getServer().computeOnServer(_ -> {
			java.util.Map<Object, String> result = new java.util.LinkedHashMap<>();
			AWResources.npcs().stream().filter(d -> d.mount().isPresent() && d.id().getPath().endsWith("/cavalry") && !d.additional().burnsInSun()).forEach(d -> result.putIfAbsent(d.mount().get().type(), d.id().getPath()));
			return List.copyOf(result.values());
		});
		Clicks.log("guards: riders " + riders);
		for (String type : riders) {
			clear();
			UUID rider = spawn(type, 0, -10);
			String[] enemies = {"orc/soldier", "empire/soldier"};
			String hated = game.getServer().computeOnServer(server -> {
				FactionNpc npc = (FactionNpc) server.overworld().getEntity(rider);
				return java.util.Arrays.stream(enemies).filter(other -> AWResources.faction(npc.getFactionKey().identifier()).hostileTowards().contains(AncientWarfare.id(other.split("/")[0]))).findFirst().orElseThrow();
			});
			UUID enemy = spawn(hated, 0, 12);
			with(enemy, npc -> npc.setNoAi(true));
			waitFor(400, () -> isGone(enemy) || is(enemy, npc -> npc.getHealth() < npc.getMaxHealth()), type + " does not reach its enemy");
			check(is(rider, LivingEntity::isPassenger), type + " got off");
		}
	}

	private void testUndead() {
		String type = game.getServer().computeOnServer(_ -> AWResources.npcs().stream().filter(d -> d.additional().undead() && d.npcType().getPath().endsWith("soldier")).findFirst().orElseThrow().id().getPath());
		UUID undead = spawn(type, 0, 0);
		with(undead, npc -> {
			npc.setHealth(5);
			MobEffects.INSTANT_DAMAGE.value().applyInstantaneousEffect((ServerLevel) npc.level(), null, null, npc, 0, 1);
			check(npc.getHealth() == 9, "Harming does not heal an undead npc: " + npc.getHealth());
			MobEffects.INSTANT_HEALTH.value().applyInstantaneousEffect((ServerLevel) npc.level(), null, null, npc, 0, 1);
			check(npc.getHealth() < 9, "Healing does not hurt an undead npc: " + npc.getHealth());
			npc.addEffect(new MobEffectInstance(MobEffects.REGENERATION, 100));
			check(!npc.hasEffect(MobEffects.REGENERATION) && npc.canBreatheUnderwater(), "An undead npc breathes or regenerates");
		});
	}

	private void testPoison() {
		for (String type : List.of("lizardman/soldier", "coven/soldier", "empire/priest", "empire/soldier")) {
			with(spawn(type, 0, 0), npc -> {
				npc.addEffect(new MobEffectInstance(MobEffects.POISON, 100));
				check(npc.hasEffect(MobEffects.POISON) == type.equals("empire/soldier"), "Poison and " + type);
				npc.discard();
			});
		}
	}

	private void testCommanders() {
		for (String type : List.of("leader", "elite_leader")) {
			clear();
			UUID soldier = spawn("empire/soldier", 0, 6);
			UUID stranger = spawn("reiksgard/soldier", 12, 6);
			with(stranger, npc -> npc.setNoAi(true));
			with(soldier, npc -> npc.setNoAi(true));
			UUID leader = spawn("empire/" + type, 0, 0);
			waitFor(100, () -> is(soldier, npc -> npc.hasEffect(MobEffects.STRENGTH)), "The " + type + " does not help its soldiers");
			int level = type.equals("leader") ? 0 : 1;
			check(is(soldier, npc -> npc.getEffect(MobEffects.STRENGTH).getAmplifier() == level), "The strength of a " + type + " is wrong");
			check(is(stranger, npc -> !npc.hasEffect(MobEffects.STRENGTH)) && is(leader, npc -> !npc.hasEffect(MobEffects.STRENGTH)), "The " + type + " helps somebody else");
		}
	}

	private void testHome() {
		UUID soldier = spawn("empire/soldier", 0, -20);
		context.waitTicks(5);
		with(soldier, npc -> {
			check(npc.getHome().exists(), "It has no home");
			npc.teleportTo(ground.getX(), ground.getY() + 1, ground.getZ() + 35);
		});
		waitFor(600, () -> is(soldier, npc -> npc.position().distanceTo(Vec3.atBottomCenterOf(ground.offset(0, 1, -20))) < 32), "The soldier does not go home");
		clear();
		UUID civilian = spawn("empire/male_civilian", 0, -10);
		context.waitTicks(5);
		with(civilian, npc -> npc.teleportTo(ground.getX(), ground.getY() + 1, ground.getZ() + 10));
		context.waitTicks(40);
		command("time set midnight");
		waitFor(600, () -> is(civilian, npc -> npc.position().distanceTo(Vec3.atBottomCenterOf(ground.offset(0, 1, -10))) < 6), "The civilian does not go home at night");
	}

	private void testArcher() {
		UUID archer = spawn("empire/archer", 0, 0);
		UUID orc = spawn("orc/soldier", 0, 15);
		with(orc, npc -> npc.setNoAi(true));
		waitFor(300, () -> game.getServer().computeOnServer(server -> !server.overworld().getEntitiesOfClass(AbstractArrow.class, new AABB(ground).inflate(40)).isEmpty()), "The archer does not shoot");
		waitFor(600, () -> is(orc, npc -> npc.getHealth() < npc.getMaxHealth()) || isGone(orc), "The archer never hits");
		clear();
		UUID guard = spawn("empire/archer", 0, -25);
		UUID far = spawn("orc/soldier", 0, 9);
		with(far, npc -> npc.setNoAi(true));
		context.waitTicks(100);
		with(guard, npc -> check(npc.getTarget() == null, "The archer attacks what is too far from its home"));
	}

	private void testPriest() {
		UUID priest = spawn("empire/priest", 0, 0);
		UUID orc = spawn("orc/soldier", 0, 6);
		UUID friend = spawn("empire/soldier", 1, 6);
		with(orc, npc -> npc.setNoAi(true));
		with(friend, npc -> npc.setNoAi(true));
		waitFor(400, () -> game.getServer().computeOnServer(server -> !server.overworld().getEntitiesOfClass(ThrownSplashPotion.class, new AABB(ground).inflate(40)).isEmpty()), "The priest does not throw potions");
		waitFor(400, () -> isGone(orc) || is(orc, npc -> !npc.getActiveEffects().isEmpty() || npc.getHealth() < npc.getMaxHealth()), "The potions do nothing");
		check(is(friend, npc -> npc.getActiveEffects().isEmpty() && npc.getHealth() == npc.getMaxHealth()), "The potions hurt a friend");
		check(is(priest, LivingEntity::isAlive), "The priest died");
	}

	private void testPriestHeals() {
		spawn("empire/priest", 0, 0);
		UUID friend = spawn("empire/soldier", 0, 6);
		with(friend, npc -> {
			npc.setNoAi(true);
			npc.setHealth(npc.getMaxHealth() - 3);
		});
		// Without help it takes 600 ticks.
		waitFor(300, () -> is(friend, npc -> npc.getHealth() == npc.getMaxHealth()), "The priest does not heal");
	}

	private void testGate() {
		int y = ground.getY() + 1;
		command("fill %d %d %d %d %d %d oak_fence".formatted(ground.getX() - 5, y, ground.getZ() - 5, ground.getX() + 5, y, ground.getZ() + 5));
		command("fill %d %d %d %d %d %d air".formatted(ground.getX() - 4, y, ground.getZ() - 4, ground.getX() + 4, y, ground.getZ() + 4));
		command("setblock %d %d %d oak_fence_gate[facing=south]".formatted(ground.getX(), y, ground.getZ() + 5));
		UUID soldier = spawn("empire/soldier", 0, 0);
		UUID orc = spawn("orc/soldier", 0, 12);
		with(orc, npc -> npc.setNoAi(true));
		waitFor(400, () -> is(soldier, npc -> npc.getZ() > ground.getZ() + 6.5), "The soldier does not get through the gate");
		waitFor(100, () -> game.getServer().computeOnServer(server -> !server.overworld().getBlockState(ground.offset(0, 1, 5)).getValue(net.minecraft.world.level.block.FenceGateBlock.OPEN)), "The gate stays open");
		command("fill %d %d %d %d %d %d air".formatted(ground.getX() - 5, y, ground.getZ() - 5, ground.getX() + 5, y, ground.getZ() + 5));
	}

	private void testHealing() {
		UUID soldier = spawn("empire/soldier", 0, 0);
		with(soldier, npc -> npc.setHealth(5));
		context.waitTicks(410);
		check(is(soldier, npc -> npc.getHealth() == 7), "It should heal 2 in 400 ticks");
	}

	private void testFarAway() {
		UUID soldier = spawn("empire/soldier", 0, 0);
		game.getServer().runOnServer(server -> server.overworld().setChunkForced(ground.getX() >> 4, ground.getZ() >> 4, true));
		command("tp @a %d %d %d".formatted(ground.getX() + 180, ground.getY() + 40, ground.getZ()));
		context.waitTicks(100);
		boolean there = is(soldier, LivingEntity::isAlive);
		command("tp @a %d %d %d 0 25".formatted(ground.getX(), ground.getY() + 10, ground.getZ() - 22));
		context.waitTicks(40);
		game.getServer().runOnServer(server -> server.overworld().setChunkForced(ground.getX() >> 4, ground.getZ() >> 4, false));
		check(there, "It disappeared because the player was far away");
	}

	private void testSaving() {
		command("awfaction set @a ancientwarfare:guild 100");
		UUID id = spawn("guild/soldier", 0, 0);
		UUID rider = spawn("empire/cavalry", 10, 0);
		context.waitTicks(5);
		game.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			FactionNpc npc = (FactionNpc) level.getEntity(id);
			npc.hurtServer(level, level.damageSources().playerAttack(player(server)), 1);
			FactionNpc copy = copy(npc, _ -> {
			});
			check(copy.isHostileTowards(player(server)) && copy.getScale() == npc.getScale() && copy.getHome().getPosition().equals(npc.getHome().getPosition()) && copy.getHealth() == npc.getHealth()
					&& copy.skinVariant() == npc.skinVariant(), "It changed when it was saved");
			// What 0.1.2 saved: a knight with the wrong health.
			FactionNpc old = copy((FactionNpc) level.getEntity(rider), tag -> {
				tag.remove("has_size");
				tag.remove("attributes");
				tag.putFloat("Health", 2);
			});
			check(old.getMaxHealth() == 65 && old.getHealth() == 65, "A knight of an old world has " + old.getHealth() + " of " + old.getMaxHealth() + " health");
			check(level.getEntity(rider).getVehicle() != null, "The knight has no horse, near it are " + level.getEntities(null, new AABB(ground).inflate(30)));
		});
	}

	private static FactionNpc copy(FactionNpc npc, Consumer<CompoundTag> change) {
		TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, npc.registryAccess());
		npc.saveWithoutId(output);
		CompoundTag tag = output.buildResult();
		change.accept(tag);
		FactionNpc copy = new FactionNpc(AWEntities.FACTION_NPC, npc.level());
		copy.load(TagValueInput.create(ProblemReporter.DISCARDING, npc.registryAccess(), tag));
		return copy;
	}

	private void testRewards() {
		UUID soldier = spawn("empire/elite_soldier", 0, 0);
		game.getServer().runOnServer(server -> {
			ServerLevel level = server.overworld();
			FactionNpc npc = (FactionNpc) level.getEntity(soldier);
			int data = AWResources.npc(npc.getFullNpcId()).experienceDropped();
			int xp = npc.getExperienceReward(level, player(server));
			check(xp >= data && data == 30, "It gives " + xp + " experience instead of " + data);
			check(npc.getAttributeValue(Attributes.MOVEMENT_SPEED) > 0 && !npc.canBeLeashed(), "It can be leashed");
			check(npc.getName().getString().equals("Empire Greatsword") || !npc.getName().getString().contains("Npc"), "Its name is " + npc.getName().getString());
		});
	}

	private void testSounds() {
		List<String> silent = context.computeOnClient(client -> {
			List<String> result = new ArrayList<>();
			for (var data : AWResources.npcs()) {
				NpcSounds sounds = NpcSounds.get(data.additional().soundSet());
				if (data.additional().soundSet().equals(NpcSounds.NONE)) {
					continue;
				}
				if (sounds.attack() == null) {
					result.add(data.id() + " has no sounds");
					continue;
				}
				for (var sound : List.of(sounds.hurt(), sounds.death(), sounds.attack())) {
					var events = client.getSoundManager().getSoundEvent(sound.location());
					if (events == null || events.getWeight() == 0) {
						result.add(sound.location().toString());
					}
				}
			}
			return result;
		});
		check(silent.isEmpty(), "Missing sounds: " + silent);
	}
}
