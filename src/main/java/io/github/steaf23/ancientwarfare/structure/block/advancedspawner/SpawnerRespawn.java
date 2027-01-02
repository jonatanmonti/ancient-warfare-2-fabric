package io.github.steaf23.ancientwarfare.structure.block.advancedspawner;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import io.github.steaf23.ancientwarfare.core.registry.AWBlocks;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;

import java.util.ArrayList;
import java.util.List;

/** The creatures of a structure are still there after a player went away and the game took them out of the world: their spawner comes back. */
public record SpawnerRespawn(BlockPos pos, AdvancedSpawnerSettings settings) {
	public static final AttachmentType<SpawnerRespawn> ATTACHMENT = AttachmentRegistry.createPersistent(AncientWarfare.id("spawner_respawn"),
			RecordCodecBuilder.<SpawnerRespawn>create(i -> i.group(
					BlockPos.CODEC.fieldOf("pos").forGetter(SpawnerRespawn::pos),
					AdvancedSpawnerSettings.CODEC.fieldOf("settings").forGetter(SpawnerRespawn::settings)
			).apply(i, SpawnerRespawn::new)));

	private record Waiting(ServerLevel level, SpawnerRespawn respawn) {
	}

	/** Nothing can be placed while the world goes over its entities. */
	private static final List<Waiting> WAITING = new ArrayList<>();

	public static void initialize() {
		ServerEntityEvents.ENTITY_UNLOAD.register((entity, level) -> {
			SpawnerRespawn respawn = entity.getAttached(ATTACHMENT);
			if (respawn != null && entity.getRemovalReason() == Entity.RemovalReason.DISCARDED && entity instanceof LivingEntity living && living.getHealth() > 0) {
				WAITING.add(new Waiting(level, respawn));
			}
		});
		ServerTickEvents.END_SERVER_TICK.register(_ -> {
			List<Waiting> waiting = List.copyOf(WAITING);
			WAITING.clear();
			waiting.forEach(each -> each.respawn.place(each.level));
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(_ -> WAITING.clear());
	}

	private void place(ServerLevel level) {
		if (!level.isEmptyBlock(pos)) {
			return;
		}
		level.setBlock(pos, AWBlocks.ADVANCED_SPAWNER.defaultBlockState().setValue(AdvancedSpawnerBlock.TRANSPARENT, settings.transparent()), Block.UPDATE_ALL);
		if (level.getBlockEntity(pos) instanceof AdvancedSpawnerBlockEntity spawner) {
			AdvancedSpawnerBlockEntity.updateSettings(level, pos, level.getBlockState(pos), spawner, settings);
		}
	}
}
