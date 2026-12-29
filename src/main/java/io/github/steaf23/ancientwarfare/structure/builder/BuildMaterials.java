package io.github.steaf23.ancientwarfare.structure.builder;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.steaf23.ancientwarfare.core.registry.AWBlocks;
import io.github.steaf23.ancientwarfare.structure.template.StructureData;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.Vec3i;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FallingBlock;
import net.minecraft.world.level.block.FlowerPotBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.block.state.properties.SlabType;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** What players need to build a structure themselves. */
public final class BuildMaterials {

	/** Solid blocks go first, then what hangs from them, and liquids at the end. */
	public static final int PASSES = 3;

	private BuildMaterials() {
	}

	public record Material(Item item, int count) {
		public static final Codec<Material> CODEC = RecordCodecBuilder.create(i -> i.group(
				BuiltInRegistries.ITEM.byNameCodec().fieldOf("item").forGetter(Material::item),
				Codec.INT.fieldOf("count").forGetter(Material::count)
		).apply(i, Material::new));
		public static final StreamCodec<RegistryFriendlyByteBuf, Material> STREAM_CODEC = StreamCodec.composite(
				ByteBufCodecs.registry(Registries.ITEM), Material::item,
				ByteBufCodecs.VAR_INT, Material::count,
				Material::new);
	}

	/** Everything that is needed, the most used first. */
	public static List<Material> of(StructureData data) {
		int[] uses = new int[data.palette().size()];
		Vec3i size = data.header().size();
		for (int y = 0; y < size.getY(); y++) {
			for (int z = 0; z < size.getZ(); z++) {
				for (int x = 0; x < size.getX(); x++) {
					uses[data.paletteIndex(x, y, z)]++;
				}
			}
		}
		Map<Item, Integer> total = new LinkedHashMap<>();
		for (int i = 0; i < uses.length; i++) {
			int used = uses[i];
			if (used > 0) {
				for (Item item : items(data.palette().get(i).state())) {
					total.merge(item, used, Integer::sum);
				}
			}
		}
		return total.entrySet().stream()
				.map(entry -> new Material(entry.getKey(), entry.getValue()))
				.sorted(Comparator.comparingInt(Material::count).reversed())
				.toList();
	}

	/** Whether players can have this built. Spawners, for example, can only be found. */
	public static boolean canBuild(BlockState state) {
		if (state.isAir() || state.is(Blocks.SPAWNER) || state.is(AWBlocks.ADVANCED_SPAWNER) || state.is(AWBlocks.PROTECTION_FLAG)) {
			return false;
		}
		return isExtraPart(state) || !items(state).isEmpty();
	}

	public static int pass(BlockState state) {
		if (state.getBlock() instanceof LiquidBlock) {
			return 2;
		}
		return state.isCollisionShapeFullBlock(EmptyBlockGetter.INSTANCE, BlockPos.ZERO) && !(state.getBlock() instanceof FallingBlock) ? 0 : 1;
	}

	/** The part of something bigger that comes along with its first block. */
	private static boolean isExtraPart(BlockState state) {
		if (state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF)) {
			return state.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF) == DoubleBlockHalf.UPPER;
		}
		if (state.hasProperty(BlockStateProperties.BED_PART)) {
			return state.getValue(BlockStateProperties.BED_PART) == BedPart.HEAD;
		}
		for (Property<?> property : state.getProperties()) {
			if (property instanceof IntegerProperty part && property.getName().equals("part")) {
				return state.getValue(part) > 0;
			}
		}
		return state.is(Blocks.PISTON_HEAD);
	}

	private static List<Item> items(BlockState state) {
		if (state.isAir() || isExtraPart(state) || state.is(Blocks.SPAWNER) || state.is(AWBlocks.ADVANCED_SPAWNER) || state.is(AWBlocks.PROTECTION_FLAG)) {
			return List.of();
		}
		Block block = state.getBlock();
		if (block instanceof LiquidBlock) {
			// What flows comes from the sources.
			return state.getFluidState().isSource() ? List.of(state.is(Blocks.LAVA) ? Items.LAVA_BUCKET : Items.WATER_BUCKET) : List.of();
		}
		if (state.is(Blocks.FARMLAND) || state.is(Blocks.DIRT_PATH)) {
			return List.of(Items.DIRT);
		}
		if (block instanceof FlowerPotBlock pot && pot != Blocks.FLOWER_POT) {
			return List.of(Items.FLOWER_POT, pot.getPotted().asItem());
		}
		Item item = block.asItem();
		if (item == Items.AIR || block.defaultDestroyTime() < 0) {
			return List.of();
		}
		List<Item> items = new ArrayList<>(List.of(item));
		if (state.hasProperty(BlockStateProperties.SLAB_TYPE) && state.getValue(BlockStateProperties.SLAB_TYPE) == SlabType.DOUBLE) {
			items.add(item);
		}
		return items;
	}
}
