package io.github.steaf23.ancientwarfare.structure.block.advancedspawner;

import io.github.steaf23.ancientwarfare.npc.faction.Faction;
import io.github.steaf23.ancientwarfare.core.registry.AWResources;
import io.github.steaf23.ancientwarfare.npc.faction.FactionReputation;
import io.github.steaf23.ancientwarfare.npc.faction.FactionNpcData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class AdvancedSpawnerLogic {

	private static final int MIN_DELAY = 10;
	private static final int TOO_BRIGHT = 8;

	public int ticksUntilNextAttempt;

	public boolean powered = false;

	private AdvancedSpawnerSettings settings = null;
	private List<SpawnerSpawnGroup> groupsToSpawn = new ArrayList<>();

	public AdvancedSpawnerLogic() {
		setSettings(AdvancedSpawnerSettings.builder().build());

		ticksUntilNextAttempt = settings.maxDelayTicks();
	}

	public void setSettings(@NotNull AdvancedSpawnerSettings settings) {
		this.settings = settings;
		// clear groups
		groupsToSpawn = new ArrayList<>();

		for (AdvancedSpawnerSettings.SpawnGroup group : settings.groups()) {
			groupsToSpawn.add(SpawnerSpawnGroup.fromSettings(group));
		}

		ticksUntilNextAttempt = settings.maxDelayTicks();
	}

	public AdvancedSpawnerSettings settings() {
		return settings;
	}

	/** The settings with what is left to spawn. */
	public AdvancedSpawnerSettings remaining() {
		return AdvancedSpawnerSettings.builderOf(settings).groups(groupsToSpawn.stream().map(SpawnerSpawnGroup::save).toList()).build();
	}

	void update(ServerLevel world, BlockPos pos, BlockState state) {
		if (!settings.redstoneSensitive()) {
			updateNormally(world, pos);
		} else {
			boolean wasPowered = powered;
			powered = world.hasNeighborSignal(pos);
			if (settings.redstonePulse()) {
				if (!wasPowered && powered) {
					trySpawnEntities(world, pos);
				}
			} else if (powered) {
				updateNormally(world, pos);
			}
		}
		if (groupsToSpawn.isEmpty()) {
			world.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
		}
	}

	private void updateNormally(ServerLevel level, BlockPos pos) {
		if (ticksUntilNextAttempt > 0) {
			ticksUntilNextAttempt--;
		}
		if (ticksUntilNextAttempt <= 0) {
			ticksUntilNextAttempt = getNewSpawnDelay(level);
			trySpawnEntities(level, pos);
		}
	}

	private int getNewSpawnDelay(ServerLevel level) {
		int shortest = Math.max(MIN_DELAY, settings.minDelayTicks());
		int delayRange = settings.maxDelayTicks() - shortest;
		return shortest + (delayRange <= 0 ? 0 : level.getRandom().nextInt(delayRange));
	}

	private void trySpawnEntities(ServerLevel world, BlockPos pos) {
		if (groupsToSpawn.isEmpty() || !canSpawnEntities(world, pos)) {
			return;
		}
		int totalWeight = groupsToSpawn.stream().mapToInt(SpawnerSpawnGroup::getWeight).sum();
		int chosen = world.getRandom().nextInt(totalWeight);
		SpawnerSpawnGroup toSpawn = groupsToSpawn.getLast();
		for (SpawnerSpawnGroup group : groupsToSpawn) {
			chosen -= group.getWeight();
			if (chosen < 0) {
				toSpawn = group;
				break;
			}
		}
		toSpawn.spawnEntities(world, pos.above(settings.spawnYOffset()), settings.spawnRange(), settings.isOneShot() ? new SpawnerRespawn(pos, settings) : null);
		if (toSpawn.shouldRemove()) {
			groupsToSpawn.remove(toSpawn);
		}
		// How many are left has to be known the next time that the world is opened.
		world.blockEntityChanged(pos);
	}

	private boolean canSpawnEntities(ServerLevel world, BlockPos spawnerPos) {
		if (settings.lightSensitive() && world.getMaxLocalRawBrightness(spawnerPos) >= TOO_BRIGHT) {
			return false;
		}
		return checkPlayerConditions(world, spawnerPos) && checkNearbyMobs(world, spawnerPos);
	}

	/**
	 * @return true when there is a player to fight near the given position. The guards of a faction don't keep coming for its friends.
	 */
	private boolean checkPlayerConditions(ServerLevel world, BlockPos pos) {
		if (settings.playerRange() <= 0) {
			return false;
		}
		AABB area = new AABB(pos).inflate(settings.playerRange());
		for (ServerPlayer player : world.players()) {
			if (player.getBoundingBox().intersects(area) && (settings.debugMode() || !player.isCreative() && !player.isSpectator()) && !isFriend(world, player)) {
				return true;
			}
		}
		return false;
	}

	private boolean isFriend(ServerLevel world, ServerPlayer player) {
		if (settings.isOneShot()) {
			return false;
		}
		FactionNpcData npc = settings.onlyNpc().map(AWResources::npc).orElse(null);
		Faction faction = npc == null || npc.faction() == null ? null : AWResources.faction(npc.faction().identifier());
		return faction != null && FactionReputation.getWithTeam(world.getServer(), player.getUUID(), faction) >= 0;
	}

	private boolean checkNearbyMobs(ServerLevel world, BlockPos pos) {
		if (settings.maximumAllowedNearbyEntities() <= 0 || settings.mobRange() <= 0) {
			return true;
		}
		return world.getEntitiesOfClass(LivingEntity.class, new AABB(pos).inflate(settings.mobRange())).size() < settings.maximumAllowedNearbyEntities();
	}

	public void readData(ValueInput reader) {
		setSettings(reader.read("settings", AdvancedSpawnerSettings.CODEC).orElse(AdvancedSpawnerSettings.builder().build()));
		ticksUntilNextAttempt = reader.getIntOr("ticks_until_next_attempt", ticksUntilNextAttempt);
		powered = reader.getBooleanOr("powered", false);
	}

	public void writeData(ValueOutput writer) {
		writer.store("settings", AdvancedSpawnerSettings.CODEC, remaining());
		writer.putBoolean("powered", powered);
		writer.putInt("ticks_until_next_attempt", ticksUntilNextAttempt);
	}

}
