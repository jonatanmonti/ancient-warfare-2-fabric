package io.github.steaf23.ancientwarfare.structure.editor;

import io.github.steaf23.ancientwarfare.structure.block.decor.StakeBlockEntity;
import net.minecraft.nbt.NbtAccounter;
import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import io.github.steaf23.ancientwarfare.structure.block.sound.SoundBlockEntity;
import io.github.steaf23.ancientwarfare.structure.block.sound.SoundSettings;
import io.github.steaf23.ancientwarfare.structure.block.statue.StatueBlockEntity;
import io.github.steaf23.ancientwarfare.structure.block.statue.StatueInfo;
import io.netty.buffer.ByteBuf;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jspecify.annotations.Nullable;

/** For the blocks that only builders in creative mode can change. Their clients already know what is in them. */
public final class EditorPayloads {
	private EditorPayloads() {
	}

	/** Shows the screen of the block at the position. */
	public record Open(BlockPos pos) implements CustomPacketPayload {
		public static final Type<Open> ID = new Type<>(AncientWarfare.id("open_editor"));
		public static final StreamCodec<ByteBuf, Open> CODEC = BlockPos.STREAM_CODEC.map(Open::new, Open::pos);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return ID;
		}
	}

	/** Shows a block through the walls for a while. */
	public record Highlight(BlockPos pos) implements CustomPacketPayload {
		public static final Type<Highlight> ID = new Type<>(AncientWarfare.id("highlight_block"));
		public static final StreamCodec<ByteBuf, Highlight> CODEC = BlockPos.STREAM_CODEC.map(Highlight::new, Highlight::pos);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return ID;
		}
	}

	public record SetSounds(BlockPos pos, SoundSettings settings) implements CustomPacketPayload {
		public static final Type<SetSounds> ID = new Type<>(AncientWarfare.id("set_sounds"));
		public static final StreamCodec<ByteBuf, SetSounds> CODEC = StreamCodec.composite(
				BlockPos.STREAM_CODEC, SetSounds::pos,
				ByteBufCodecs.fromCodec(SoundSettings.CODEC, NbtAccounter::defaultQuota), SetSounds::settings,
				SetSounds::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return ID;
		}
	}

	public record SetStatue(BlockPos pos, StatueInfo info) implements CustomPacketPayload {
		public static final Type<SetStatue> ID = new Type<>(AncientWarfare.id("set_statue"));
		public static final StreamCodec<ByteBuf, SetStatue> CODEC = StreamCodec.composite(
				BlockPos.STREAM_CODEC, SetStatue::pos,
				ByteBufCodecs.fromCodec(StatueInfo.CODEC, NbtAccounter::defaultQuota), SetStatue::info,
				SetStatue::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return ID;
		}
	}

	/** @param lit whether the wood burns */
	public record SetStake(BlockPos pos, StakeBlockEntity.Victim victim, boolean lit) implements CustomPacketPayload {
		public static final Type<SetStake> ID = new Type<>(AncientWarfare.id("set_stake"));
		public static final StreamCodec<ByteBuf, SetStake> CODEC = StreamCodec.composite(
				BlockPos.STREAM_CODEC, SetStake::pos,
				ByteBufCodecs.fromCodec(StakeBlockEntity.Victim.CODEC, NbtAccounter::defaultQuota), SetStake::victim,
				ByteBufCodecs.BOOL, SetStake::lit,
				SetStake::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return ID;
		}
	}

	public static void initialize() {
		PayloadTypeRegistry.clientboundPlay().register(Open.ID, Open.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(Highlight.ID, Highlight.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(SetSounds.ID, SetSounds.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(SetStatue.ID, SetStatue.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(SetStake.ID, SetStake.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(SetStake.ID, (payload, context) -> {
			if (editable(context.player(), payload.pos()) instanceof StakeBlockEntity stake) {
				stake.set(payload.victim(), payload.lit());
			}
		});
		ServerPlayNetworking.registerGlobalReceiver(SetSounds.ID, (payload, context) -> {
			if (editable(context.player(), payload.pos()) instanceof SoundBlockEntity sounds) {
				sounds.edit(payload.settings());
			}
		});
		ServerPlayNetworking.registerGlobalReceiver(SetStatue.ID, (payload, context) -> {
			if (editable(context.player(), payload.pos()) instanceof StatueBlockEntity statue) {
				statue.setInfo(payload.info());
			}
		});
	}

	/** The block entity, as long as the player is allowed to change it. */
	public static @Nullable BlockEntity editable(ServerPlayer player, BlockPos pos) {
		return player.isCreative() && player.level().isLoaded(pos) && player.isWithinBlockInteractionRange(pos, 4) ? player.level().getBlockEntity(pos) : null;
	}

	public static InteractionResult open(Level level, BlockPos pos, Player player) {
		if (!player.isCreative()) {
			return InteractionResult.PASS;
		}
		if (player instanceof ServerPlayer serverPlayer) {
			ServerPlayNetworking.send(serverPlayer, new Open(pos));
		}
		return InteractionResult.SUCCESS;
	}
}
