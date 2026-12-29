package io.github.steaf23.ancientwarfare.structure.template;

import net.minecraft.core.Vec3i;
import net.minecraft.nbt.ByteArrayTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

/**
 * The blocks and entities of a structure. Every block is one or two bytes that point to the palette, and layers made of
 * a single block take up no space. The first entry of the palette is always air.
 */
public class StructureData {
	private final StructureHeader header;
	private final List<Entry> palette;
	private final byte[][] layers;
	private final boolean wide;
	private final List<PlacedEntity> entities;

	public record Entry(BlockState state, @Nullable CompoundTag data) {
		public static final Entry AIR = new Entry(Blocks.AIR.defaultBlockState(), null);
	}

	/** The position is relative to the first block of the structure. */
	public record PlacedEntity(double x, double y, double z, CompoundTag data) {
	}

	public StructureData(StructureHeader header, List<Entry> palette, int[] blocks, List<PlacedEntity> entities) {
		this.header = header;
		this.palette = List.copyOf(palette);
		this.entities = List.copyOf(entities);
		this.wide = palette.size() > 256;
		Vec3i size = header.size();
		int area = size.getX() * size.getZ();
		this.layers = new byte[size.getY()][];
		for (int y = 0; y < layers.length; y++) {
			layers[y] = packLayer(blocks, y * area, area);
		}
	}

	private StructureData(StructureHeader header, List<Entry> palette, byte[][] layers, boolean wide, List<PlacedEntity> entities) {
		this.header = header;
		this.palette = palette;
		this.layers = layers;
		this.wide = wide;
		this.entities = entities;
	}

	private byte[] packLayer(int[] blocks, int start, int area) {
		boolean uniform = true;
		for (int i = 1; i < area && uniform; i++) {
			uniform = blocks[start + i] == blocks[start];
		}
		int cells = uniform ? 1 : area;
		byte[] layer = new byte[wide ? cells * 2 : cells];
		for (int i = 0; i < cells; i++) {
			if (wide) {
				layer[i * 2] = (byte) (blocks[start + i] >> 8);
				layer[i * 2 + 1] = (byte) blocks[start + i];
			} else {
				layer[i] = (byte) blocks[start + i];
			}
		}
		return layer;
	}

	public StructureHeader header() {
		return header;
	}

	public List<Entry> palette() {
		return palette;
	}

	public List<PlacedEntity> entities() {
		return entities;
	}

	public int paletteIndex(int x, int y, int z) {
		byte[] layer = layers[y];
		int cell = layer.length == (wide ? 2 : 1) ? 0 : z * header.size().getX() + x;
		return wide ? (layer[cell * 2] & 0xff) << 8 | layer[cell * 2 + 1] & 0xff : layer[cell] & 0xff;
	}

	public Entry get(int x, int y, int z) {
		return palette.get(paletteIndex(x, y, z));
	}

	/** Bytes this takes up in memory, more or less. */
	public long memorySize() {
		long total = 0;
		for (byte[] layer : layers) {
			total += layer.length;
		}
		return total + palette.size() * 200L;
	}

	public CompoundTag save() {
		CompoundTag tag = new CompoundTag();
		tag.store("header", StructureHeader.CODEC, header);
		tag.putBoolean("wide", wide);
		ListTag states = new ListTag();
		for (Entry entry : palette) {
			CompoundTag entryTag = new CompoundTag();
			entryTag.store("state", BlockState.CODEC, entry.state());
			if (entry.data() != null) {
				entryTag.put("data", entry.data());
			}
			states.add(entryTag);
		}
		tag.put("palette", states);
		ListTag layerList = new ListTag();
		for (byte[] layer : layers) {
			layerList.add(new ByteArrayTag(layer));
		}
		tag.put("layers", layerList);
		ListTag entityList = new ListTag();
		for (PlacedEntity entity : entities) {
			CompoundTag entityTag = new CompoundTag();
			entityTag.putDouble("x", entity.x());
			entityTag.putDouble("y", entity.y());
			entityTag.putDouble("z", entity.z());
			entityTag.put("data", entity.data());
			entityList.add(entityTag);
		}
		tag.put("entities", entityList);
		return tag;
	}

	public static StructureData load(CompoundTag tag) {
		StructureHeader header = tag.read("header", StructureHeader.CODEC).orElseThrow();
		List<Entry> palette = new ArrayList<>();
		for (Tag entry : tag.getListOrEmpty("palette")) {
			CompoundTag entryTag = entry.asCompound().orElseThrow();
			// Blocks of a mod that is not there any more turn into air.
			BlockState state = BlockState.CODEC.parse(NbtOps.INSTANCE, entryTag.get("state")).result().orElse(Blocks.AIR.defaultBlockState());
			palette.add(new Entry(state, state.isAir() ? null : entryTag.getCompound("data").orElse(null)));
		}
		ListTag layerList = tag.getListOrEmpty("layers");
		byte[][] layers = new byte[layerList.size()][];
		for (int i = 0; i < layers.length; i++) {
			layers[i] = layerList.get(i).asByteArray().orElseThrow();
		}
		List<PlacedEntity> entities = new ArrayList<>();
		for (Tag entity : tag.getListOrEmpty("entities")) {
			CompoundTag entityTag = entity.asCompound().orElseThrow();
			entities.add(new PlacedEntity(entityTag.getDoubleOr("x", 0), entityTag.getDoubleOr("y", 0), entityTag.getDoubleOr("z", 0), entityTag.getCompoundOrEmpty("data")));
		}
		return new StructureData(header, palette, layers, tag.getBooleanOr("wide", false), entities);
	}
}
