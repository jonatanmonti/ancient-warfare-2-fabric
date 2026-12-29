package io.github.steaf23.ancientwarfare.automation.chunkloader;

import io.github.steaf23.ancientwarfare.core.menu.BlockEntityScreenData;
import io.github.steaf23.ancientwarfare.core.menu.ExtendedContainerMenu;
import io.github.steaf23.ancientwarfare.core.menu.sync.DataApplier;
import io.github.steaf23.ancientwarfare.core.registry.AWContainerMenus;
import io.github.steaf23.ancientwarfare.core.util.ChunkLoaders;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import org.jspecify.annotations.Nullable;

import java.util.HashSet;
import java.util.Set;

/** A map of the chunks around a chunk loader, every number is a row of it. */
public class ChunkLoaderMenu extends ExtendedContainerMenu {

	private static final int RADIUS = 4;
	public static final int MAP_SIZE = 2 * RADIUS + 1;

	private final BlockPos pos;
	private final @Nullable DeluxeChunkLoaderBlockEntity loader;
	private final ContainerData rows;

	// Client ctor
	public ChunkLoaderMenu(int containerId, Inventory playerInv, BlockEntityScreenData screenData) {
		this(containerId, playerInv, screenData.getPos(), null);
	}

	public ChunkLoaderMenu(int containerId, Inventory playerInv, DeluxeChunkLoaderBlockEntity loader) {
		this(containerId, playerInv, loader.getBlockPos(), loader);
	}

	private ChunkLoaderMenu(int containerId, Inventory playerInv, BlockPos pos, @Nullable DeluxeChunkLoaderBlockEntity loader) {
		super(AWContainerMenus.CHUNK_LOADER, containerId, playerInv);
		this.pos = pos;
		this.loader = loader;
		this.rows = loader == null ? new SimpleContainerData(MAP_SIZE) : new ContainerData() {
			@Override
			public int get(int row) {
				Set<ChunkPos> chunks = ChunkLoaders.get((ServerLevel) loader.getLevel()).of(pos);
				int bits = 0;
				for (int column = 0; column < MAP_SIZE; column++) {
					bits |= chunks.contains(getChunk(column, row)) ? 1 << column : 0;
				}
				return bits;
			}

			@Override
			public void set(int row, int value) {
			}

			@Override
			public int getCount() {
				return MAP_SIZE;
			}
		};
		addDataSlots(rows);
	}

	public ChunkPos getChunk(int column, int row) {
		ChunkPos center = ChunkPos.containing(pos);
		return new ChunkPos(center.x() + column - RADIUS, center.z() + row - RADIUS);
	}

	/** The chunk of the block itself, that always stays loaded. */
	public boolean isCenter(int column, int row) {
		return column == RADIUS && row == RADIUS;
	}

	public boolean isLoaded(int column, int row) {
		return (rows.get(row) & 1 << column) != 0;
	}

	/** @param id the number of the chunk on the map. */
	@Override
	public boolean clickMenuButton(Player player, int id) {
		int column = id % MAP_SIZE;
		int row = id / MAP_SIZE;
		if (id < 0 || row >= MAP_SIZE || isCenter(column, row) || !(player.level() instanceof ServerLevel level)) {
			return false;
		}
		Set<ChunkPos> chunks = new HashSet<>(ChunkLoaders.get(level).of(pos));
		if (!chunks.remove(getChunk(column, row))) {
			chunks.add(getChunk(column, row));
		}
		ChunkLoaders.set(level, pos, chunks);
		return true;
	}

	@Override
	public @Nullable DataApplier<?, ?> getDataApplier(String key) {
		return null;
	}

	@Override
	public ItemStack quickMoveStack(Player player, int index) {
		return ItemStack.EMPTY;
	}

	@Override
	public boolean stillValid(Player player) {
		return loader == null || Container.stillValidBlockEntity(loader, player);
	}
}
