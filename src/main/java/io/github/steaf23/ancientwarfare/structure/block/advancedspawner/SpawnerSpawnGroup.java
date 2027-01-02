package io.github.steaf23.ancientwarfare.structure.block.advancedspawner;

import io.github.steaf23.ancientwarfare.npc.entity.faction.FactionNpc;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.Difficulty;
import java.util.Set;
import org.jspecify.annotations.Nullable;
import io.github.steaf23.ancientwarfare.core.registry.AWResources;
import io.github.steaf23.ancientwarfare.core.registry.entity.AWEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.ProblemReporter;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.ValueInput;

import java.util.ArrayList;
import java.util.List;

public class SpawnerSpawnGroup {

	private int groupWeight = 1;
	private final List<Entry> entitiesToSpawn = new ArrayList<>();

	public SpawnerSpawnGroup() {
	}

	public static SpawnerSpawnGroup fromSettings(AdvancedSpawnerSettings.SpawnGroup spawnGroup) {
		SpawnerSpawnGroup group = new SpawnerSpawnGroup();
		group.setWeight(spawnGroup.weight());

		for (AdvancedSpawnerSettings.SpawnEntry e : spawnGroup.entries()) {
			Entry entry = new Entry();
			entry.entityId = e.entity();
			entry.maxToSpawn = e.max();
			entry.minToSpawn = e.min();
			entry.remainingSpawnCount = e.total() <= 0 ? -1 : e.total();
			entry.entityData = e.entityData();

			group.addEntry(entry);
		}
		return group;
	}

	public AdvancedSpawnerSettings.SpawnGroup save() {
		List<AdvancedSpawnerSettings.SpawnEntry> entries = new ArrayList<>();
		for (Entry e : entitiesToSpawn) {
			AdvancedSpawnerSettings.SpawnEntry entry = new AdvancedSpawnerSettings.SpawnEntry(e.minToSpawn, e.maxToSpawn, Math.max(0, e.remainingSpawnCount), e.entityId, e.entityData);
			entries.add(entry);
		}
		return new AdvancedSpawnerSettings.SpawnGroup(groupWeight, entries);
	}

	public void setWeight(int weight) {
		this.groupWeight = weight <= 0 ? 1 : weight;
	}

	public void addEntry(Entry setting) {
		entitiesToSpawn.add(setting);
	}

	public void eraseEntry(int atIndex) {
		entitiesToSpawn.remove(atIndex);
	}

	/** @param respawn what brings the creature back if it disappears because nobody is near, or null */
	public void spawnEntities(ServerLevel world, BlockPos spawnPos, int range, @Nullable SpawnerRespawn respawn) {
		for (Entry entry : List.copyOf(entitiesToSpawn)) {
			entry.spawnEntities(world, spawnPos, range, respawn);
			if (entry.remainingSpawnCount == 0) {
				entitiesToSpawn.remove(entry);
			}
		}
	}

	public boolean shouldRemove() {
		return entitiesToSpawn.isEmpty();
	}

	public List<Entry> getEntitiesToSpawn() {
		return entitiesToSpawn;
	}

	public int getWeight() {
		return groupWeight;
	}


	public static class Entry {

		/** What has to do with where a creature was, when it was taken from the world. */
		private static final Set<String> PLACE = Set.of("id", "UUID", "Pos", "Motion", "Rotation");

		public int minToSpawn = 1;
		public int maxToSpawn = 1;
		public int remainingSpawnCount = 1;
		public Identifier entityId = Identifier.withDefaultNamespace("pig");
		public CompoundTag entityData = new CompoundTag();

		public void spawnEntities(ServerLevel world, BlockPos spawnPos, int range, @Nullable SpawnerRespawn respawn) {
			EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getValue(entityId);
			if (world.getDifficulty() == Difficulty.PEACEFUL && !type.isAllowedInPeaceful()) {
				return;
			}
			int toSpawn = getAmountToSpawn(world.getRandom());
			for (int i = 0; i < toSpawn; i++) {
				if (type == AWEntities.FACTION_NPC && AWResources.npc(Identifier.parse(entityData.getStringOr("npc_data", ""))) == null) {
					if (remainingSpawnCount > 0) {
						remainingSpawnCount--;
					}
					continue;
				}
				Entity entity = type.create(world, EntitySpawnReason.SPAWNER);
				if (entity == null || !findAndSetSpawnLocation(world, spawnPos, range, entity)) {
					continue;
				}
				spawnEntityAt(entity, world);
				if (respawn != null && entity instanceof Mob mob && mob.removeWhenFarAway(Double.MAX_VALUE) && !mob.isPersistenceRequired()) {
					entity.setAttached(SpawnerRespawn.ATTACHMENT, respawn);
				}
				if (remainingSpawnCount > 0) {
					remainingSpawnCount--;
				}
			}
		}

		private void spawnEntityAt(Entity entity, ServerLevel world) {
			// Npcs get what they have on their own.
			if (entity instanceof Mob mob && !(entity instanceof FactionNpc)) {
				mob.finalizeSpawn(world, world.getCurrentDifficultyAt(entity.blockPosition()), EntitySpawnReason.SPAWNER, null);
			}
			TagValueOutput output = TagValueOutput.createWithContext(ProblemReporter.DISCARDING, world.registryAccess());
			entity.saveWithoutId(output);
			CompoundTag tag = output.buildResult();
			entityData.keySet().stream().filter(key -> !PLACE.contains(key)).forEach(key -> tag.put(key, entityData.get(key).copy()));
			entity.load(TagValueInput.create(ProblemReporter.DISCARDING, world.registryAccess(), tag));
			world.addFreshEntity(entity);
			if (entity instanceof Mob mob) {
				mob.spawnAnim();
			}
		}

		private int getAmountToSpawn(RandomSource random) {
			int randRange = maxToSpawn - minToSpawn;
			int toSpawn;
			if (randRange <= 0) {
				toSpawn = minToSpawn;
			} else {
				toSpawn = minToSpawn + random.nextInt(randRange);
			}
			if (remainingSpawnCount >= 0 && toSpawn > remainingSpawnCount) {
				toSpawn = remainingSpawnCount;
			}
			return toSpawn;
		}

		private boolean findAndSetSpawnLocation(ServerLevel world, BlockPos spawnPos, int range, Entity entity) {
			RandomSource random = world.getRandom();
			for (int tries = 0; tries < range + 5; tries++) {
				int x = spawnPos.getX() - range + random.nextInt(range * 2 + 1);
				int z = spawnPos.getZ() - range + random.nextInt(range * 2 + 1);
				float turn = random.nextFloat() * 360;
				for (int y = spawnPos.getY() - range; y <= spawnPos.getY() + range; y++) {
					entity.snapTo(x + 0.5, y, z + 0.5, turn, 0);
					if (range == 0 || world.noCollision(entity) && world.isUnobstructed(entity)) {
						return true;
					}
				}
			}
			return false;
		}
	}

}
