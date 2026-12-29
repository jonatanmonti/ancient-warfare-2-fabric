package io.github.steaf23.ancientwarfare.structure.protection;

import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import io.github.steaf23.ancientwarfare.core.registry.AWBlocks;
import io.github.steaf23.ancientwarfare.npc.entity.faction.FactionNpc;
import io.github.steaf23.ancientwarfare.structure.block.sound.SoundBlockEntity;
import io.github.steaf23.ancientwarfare.structure.block.advancedspawner.AdvancedSpawnerBlockEntity;
import io.github.steaf23.ancientwarfare.structure.block.decor.LootDecorBlockEntity;
import io.github.steaf23.ancientwarfare.structure.block.wardedblock.WardedBlockEntity;
import io.github.steaf23.ancientwarfare.structure.editor.EditorPayloads;
import io.github.steaf23.ancientwarfare.structure.level.StructureMap;
import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerBlockEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/** What can't be done in a structure while its flag wasn't claimed. */
public final class StructureProtection {
	private static final float DIG_SPEED = 0.01f;
	/** Players know about the structures that are this near. */
	private static final int SYNC_DISTANCE = 16;

	/** The places that the player of this game can't dig in. Only on clients. */
	public static volatile List<BoundingBox> clientBoxes = List.of();
	private static final Map<UUID, List<BoundingBox>> SENT = new HashMap<>();

	private StructureProtection() {
	}

	public record ProtectedBoxes(List<BoundingBox> boxes) implements CustomPacketPayload {
		public static final Type<ProtectedBoxes> ID = new Type<>(AncientWarfare.id("protected_boxes"));
		private static final StreamCodec<ByteBuf, BoundingBox> BOX_CODEC = StreamCodec.composite(
				BlockPos.STREAM_CODEC, box -> new BlockPos(box.minX(), box.minY(), box.minZ()),
				BlockPos.STREAM_CODEC, box -> new BlockPos(box.maxX(), box.maxY(), box.maxZ()),
				BoundingBox::fromCorners);
		public static final StreamCodec<ByteBuf, ProtectedBoxes> CODEC = BOX_CODEC.apply(ByteBufCodecs.list()).map(ProtectedBoxes::new, ProtectedBoxes::boxes);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return ID;
		}
	}

	public static void initialize() {
		PayloadTypeRegistry.clientboundPlay().register(ProtectedBoxes.ID, ProtectedBoxes.CODEC);
		ServerPlayConnectionEvents.DISCONNECT.register((listener, _) -> SENT.remove(listener.player.getUUID()));
		ServerBlockEntityEvents.BLOCK_ENTITY_LOAD.register((blockEntity, level) -> {
			if (blockEntity instanceof ProtectionFlagBlockEntity) {
				StructureMap.get(level).foundFlag(blockEntity.getBlockPos());
			}
		});
		ServerTickEvents.END_LEVEL_TICK.register(level -> {
			if (level.getGameTime() % 10 == 0) {
				level.players().forEach(player -> sync(level, player));
			}
		});
		UseBlockCallback.EVENT.register((player, level, _, hit) -> {
			if (level instanceof ServerLevel serverLevel && !player.isCreative() && !player.isSpectator() && isUntouched(level, hit.getBlockPos())
					&& !mayLoot(serverLevel, hit.getBlockPos(), player)) {
				return InteractionResult.FAIL;
			}
			return InteractionResult.PASS;
		});
	}

	private static void sync(ServerLevel level, ServerPlayer player) {
		List<BoundingBox> boxes = StructureMap.get(level).all().stream()
				.filter(structure -> structure.flag().isPresent() && structure.bounds().inflatedBy(SYNC_DISTANCE).isInside(player.blockPosition()) && isProtected(level, structure, player))
				.map(StructureMap.Placed::bounds)
				.toList();
		if (!boxes.equals(SENT.getOrDefault(player.getUUID(), List.of()))) {
			SENT.put(player.getUUID(), boxes);
			ServerPlayNetworking.send(player, new ProtectedBoxes(boxes));
		}
	}

	private static boolean isProtected(ServerLevel level, StructureMap.Placed structure, Player player) {
		if (structure.flag().isEmpty()) {
			return false;
		}
		BlockPos pos = structure.flag().get();
		if (!level.isLoaded(pos)) {
			return !structure.conquered();
		}
		return level.getBlockEntity(pos) instanceof ProtectionFlagBlockEntity flag && flag.isProtectedFrom(player);
	}

	/** How much slower a block is broken, for {@link io.github.steaf23.ancientwarfare.mixin.BlockStateBaseMixin}. */
	public static float digSpeed(Player player, BlockGetter getter, BlockPos pos, BlockState state) {
		if (player.isCreative() || !(player.level() instanceof Level level) || !slowsDigging(level, pos, state)) {
			return 1;
		}
		boolean inside;
		if (level instanceof ServerLevel serverLevel) {
			StructureMap.Placed structure = StructureMap.get(serverLevel).structureAt(pos);
			inside = structure != null && isProtected(serverLevel, structure, player);
		} else {
			inside = clientBoxes.stream().anyMatch(box -> box.isInside(pos));
		}
		return inside ? DIG_SPEED : 1;
	}

	/** Spawners can always be broken, and so can things like torches and plants. */
	private static boolean slowsDigging(Level level, BlockPos pos, BlockState state) {
		if (state.is(Blocks.SPAWNER) || state.is(AWBlocks.ADVANCED_SPAWNER)) {
			return false;
		}
		return state.isCollisionShapeFullBlock(level, pos) || level.getBlockEntity(pos) instanceof RandomizableContainer || isUntouched(level, pos);
	}

	/** Whether there is something with loot that nobody took yet. */
	private static boolean isUntouched(Level level, BlockPos pos) {
		BlockEntity blockEntity = level.getBlockEntity(pos);
		return switch (blockEntity) {
			case WardedBlockEntity _ -> true;
			case LootDecorBlockEntity decor -> !decor.loot().isEmpty();
			case RandomizableContainer container -> container.getLootTable() != null;
			case null, default -> false;
		};
	}

	private static boolean mayLoot(ServerLevel level, BlockPos pos, Player player) {
		StructureMap.Placed structure = StructureMap.get(level).structureAt(pos);
		if (structure == null || structure.conquered() && !isProtected(level, structure, player)) {
			return true;
		}
		if (isProtected(level, structure, player)) {
			player.sendOverlayMessage(Component.translatable("message.ancientwarfare.flag.not_claimed"));
			return false;
		}
		FactionNpc defender = findDefender(level, structure.bounds());
		if (defender == null) {
			return true;
		}
		defender.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200));
		player.sendOverlayMessage(Component.translatable("message.ancientwarfare.flag.defended", Component.translatable(defender.getFaction().getDescription())));
		return false;
	}

	private static @Nullable FactionNpc findDefender(ServerLevel level, BoundingBox box) {
		List<FactionNpc> found = level.getEntitiesOfClass(FactionNpc.class, AABB.of(box), npc -> npc.isAlive() && !npc.isPeaceful());
		return found.isEmpty() ? null : found.getFirst();
	}

	/** Tells the player what is left to defeat, if anything. */
	static boolean checkConquered(ServerLevel level, BoundingBox box, ServerPlayer player) {
		FactionNpc defender = findDefender(level, box);
		if (defender != null) {
			defender.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200));
			player.sendOverlayMessage(Component.translatable("message.ancientwarfare.flag.hostile", defender.blockPosition().toShortString()));
			return false;
		}
		BlockPos[] spawner = new BlockPos[1];
		boolean loaded = forEachBlockEntity(level, box, blockEntity -> {
			if (blockEntity instanceof AdvancedSpawnerBlockEntity advanced && advanced.spawnsFactionNpcs()) {
				spawner[0] = blockEntity.getBlockPos();
			}
		});
		if (spawner[0] != null) {
			player.sendOverlayMessage(Component.translatable("message.ancientwarfare.flag.spawner", spawner[0].toShortString()));
			ServerPlayNetworking.send(player, new EditorPayloads.Highlight(spawner[0]));
			return false;
		}
		if (!loaded) {
			player.sendOverlayMessage(Component.translatable("message.ancientwarfare.flag.not_loaded"));
		}
		return loaded;
	}

	static void silence(ServerLevel level, BoundingBox box) {
		forEachBlockEntity(level, box, blockEntity -> {
			if (blockEntity instanceof SoundBlockEntity sound) {
				sound.onClaimed();
			}
		});
	}

	/** @return whether all of the box is loaded */
	private static boolean forEachBlockEntity(ServerLevel level, BoundingBox box, Consumer<BlockEntity> action) {
		boolean loaded = true;
		for (int x = SectionPos.blockToSectionCoord(box.minX()); x <= SectionPos.blockToSectionCoord(box.maxX()); x++) {
			for (int z = SectionPos.blockToSectionCoord(box.minZ()); z <= SectionPos.blockToSectionCoord(box.maxZ()); z++) {
				if (!level.hasChunk(x, z)) {
					loaded = false;
					continue;
				}
				List.copyOf(level.getChunk(x, z).getBlockEntities().values()).stream().filter(blockEntity -> box.isInside(blockEntity.getBlockPos())).forEach(action);
			}
		}
		return loaded;
	}
}
