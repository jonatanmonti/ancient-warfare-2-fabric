package io.github.steaf23.ancientwarfare.structure.builder;

import io.github.steaf23.ancientwarfare.core.AncientWarfare;
import io.github.steaf23.ancientwarfare.core.registry.AWComponents;
import io.github.steaf23.ancientwarfare.structure.template.StructureData;
import io.github.steaf23.ancientwarfare.structure.template.StructureLibrary;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.Vec3i;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import java.io.ByteArrayOutputStream;
import java.util.List;
import java.util.zip.DataFormatException;
import java.util.zip.Deflater;
import java.util.zip.Inflater;

/** The blocks of a structure for whoever is about to build it, without what is in them. */
public final class StructurePreview {
	/** More than this isn't sent, then only the box is shown. */
	private static final int MAX_CELLS = 4_000_000;
	private static final int MAX_BYTES = 900_000;

	private StructurePreview() {
	}

	public record Request(Identifier id) implements CustomPacketPayload {
		public static final Type<Request> ID = new Type<>(AncientWarfare.id("request_preview"));
		public static final StreamCodec<ByteBuf, Request> CODEC = Identifier.STREAM_CODEC.map(Request::new, Request::id);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return ID;
		}
	}

	/** @param cells for every block two bytes with its place in the list of states, compressed. Nothing when it is too big */
	public record Blocks(Identifier id, Vec3i size, List<BlockState> states, byte[] cells) implements CustomPacketPayload {
		public static final Type<Blocks> ID = new Type<>(AncientWarfare.id("preview"));
		private static final StreamCodec<ByteBuf, Vec3i> SIZE_CODEC = StreamCodec.composite(
				ByteBufCodecs.VAR_INT, Vec3i::getX,
				ByteBufCodecs.VAR_INT, Vec3i::getY,
				ByteBufCodecs.VAR_INT, Vec3i::getZ,
				Vec3i::new);
		public static final StreamCodec<ByteBuf, Blocks> CODEC = StreamCodec.composite(
				Identifier.STREAM_CODEC, Blocks::id,
				SIZE_CODEC, Blocks::size,
				ByteBufCodecs.idMapper(Block.BLOCK_STATE_REGISTRY::byIdOrThrow, Block.BLOCK_STATE_REGISTRY::getId).apply(ByteBufCodecs.list()), Blocks::states,
				ByteBufCodecs.byteArray(MAX_BYTES), Blocks::cells,
				Blocks::new);

		@Override
		public Type<? extends CustomPacketPayload> type() {
			return ID;
		}

		/** The states by height, depth and width. Empty when there is nothing to show. */
		public short[] unpack() {
			long total = (long) size.getX() * size.getY() * size.getZ();
			if (cells.length == 0 || total <= 0 || total > MAX_CELLS) {
				return new short[0];
			}
			byte[] raw = new byte[(int) total * 2];
			Inflater inflater = new Inflater();
			try {
				inflater.setInput(cells);
				int read = 0;
				while (read < raw.length) {
					int count = inflater.inflate(raw, read, raw.length - read);
					if (count <= 0) {
						return new short[0];
					}
					read += count;
				}
			} catch (DataFormatException e) {
				return new short[0];
			} finally {
				inflater.end();
			}
			short[] result = new short[(int) total];
			for (int i = 0; i < result.length; i++) {
				result[i] = (short) ((raw[i * 2] & 0xff) << 8 | raw[i * 2 + 1] & 0xff);
			}
			return result;
		}
	}

	/** Null when the player doesn't hold anything that builds it. */
	static @org.jspecify.annotations.Nullable Blocks create(ServerPlayer player, Identifier id) {
		StructurePlan main = player.getMainHandItem().get(AWComponents.STRUCTURE_PLAN);
		if (main == null || !main.id().equals(id)) {
			return null;
		}
		StructureData data = StructureLibrary.get(id);
		if (data == null) {
			return null;
		}
		return of(data);
	}

	public static Blocks of(StructureData data) {
		Vec3i size = data.header().size();
		long total = (long) size.getX() * size.getY() * size.getZ();
		Blocks nothing = new Blocks(data.header().id(), size, List.of(), new byte[0]);
		if (total > MAX_CELLS) {
			return nothing;
		}
		Deflater deflater = new Deflater(Deflater.BEST_SPEED);
		ByteArrayOutputStream packed = new ByteArrayOutputStream();
		byte[] row = new byte[size.getX() * 2];
		byte[] buffer = new byte[8192];
		try {
			for (int y = 0; y < size.getY(); y++) {
				for (int z = 0; z < size.getZ(); z++) {
					for (int x = 0; x < size.getX(); x++) {
						int index = data.paletteIndex(x, y, z);
						row[x * 2] = (byte) (index >> 8);
						row[x * 2 + 1] = (byte) index;
					}
					deflater.setInput(row);
					while (!deflater.needsInput()) {
						packed.write(buffer, 0, deflater.deflate(buffer));
					}
				}
			}
			deflater.finish();
			while (!deflater.finished()) {
				packed.write(buffer, 0, deflater.deflate(buffer));
			}
		} finally {
			deflater.end();
		}
		return packed.size() > MAX_BYTES ? nothing : new Blocks(data.header().id(), size, data.palette().stream().map(StructureData.Entry::state).toList(), packed.toByteArray());
	}
}
