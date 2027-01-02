package io.github.steaf23.ancientwarfare.structure.scanner;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.core.HolderGetter;
import io.github.steaf23.ancientwarfare.core.registry.AWBlockEntities;
import io.github.steaf23.ancientwarfare.core.registry.AWComponents;
import io.github.steaf23.ancientwarfare.structure.builder.StructurePlan;
import io.github.steaf23.ancientwarfare.structure.item.CornerSelection;
import io.github.steaf23.ancientwarfare.structure.template.StructureData;
import io.github.steaf23.ancientwarfare.structure.template.StructureHeader;
import io.github.steaf23.ancientwarfare.structure.template.StructureLibrary;
import io.github.steaf23.ancientwarfare.structure.template.StructurePlacer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.Vec3i;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

import java.util.List;

public class ScannerBlockEntity extends BlockEntity {
	private ItemStack scanner = ItemStack.EMPTY;
	private boolean showsBox = true;

	public ScannerBlockEntity(BlockPos pos, BlockState state) {
		super(AWBlockEntities.SCANNER, pos, state);
	}

	public ItemStack scanner() {
		return scanner;
	}

	public boolean showsBox() {
		return showsBox;
	}

	public void setShowsBox(boolean showsBox) {
		this.showsBox = showsBox;
		update();
	}

	public void setScanner(ItemStack scanner) {
		this.scanner = scanner;
		update();
	}

	/** Has to be called when the scanner was changed. */
	void update() {
		setChanged();
		if (level instanceof ServerLevel serverLevel) {
			ScannerTracker.track(serverLevel, this);
			BlockState state = getBlockState().setValue(ScannerBlock.READY, StructureScannerItem.isReady(scanner));
			level.setBlock(getBlockPos(), state, Block.UPDATE_ALL);
			level.sendBlockUpdated(getBlockPos(), state, state, Block.UPDATE_CLIENTS);
		}
	}

	/** Saves what is scanned again, with the name and the settings that it has. */
	boolean export(ServerPlayer player, boolean reload) {
		ScanSettings settings = scanner.getOrDefault(AWComponents.SCAN_SETTINGS, ScanSettings.DEFAULT);
		StructureHeader saved = reload ? StructureLibrary.header(StructureLibrary.scannedId(settings.name())) : null;
		if (saved != null) {
			settings = new ScanSettings(settings.name(), saved.rules());
			scanner.set(AWComponents.SCAN_SETTINGS, settings);
			update();
		}
		BoundingBox box = bounds();
		if (box != null) {
			// It can be far away from every player.
			for (int x = box.minX() >> 4; x <= box.maxX() >> 4; x++) {
				for (int z = box.minZ() >> 4; z <= box.maxZ() >> 4; z++) {
					level.getChunk(x, z);
				}
			}
		}
		return StructureScannerItem.save(player, scanner, settings);
	}

	/** What is scanned, or null while the scanner isn't ready. */
	public @Nullable BoundingBox bounds() {
		List<BlockPos> corners = CornerSelection.corners(scanner);
		return corners.size() < 2 ? null : BoundingBox.fromCorners(corners.getFirst(), corners.get(1));
	}

	/**
	 * Puts a saved structure back where it was scanned. When it has another size than what the scanner marked, it goes
	 * behind this block.
	 */
	public boolean restore(ServerLevel level, String name) {
		StructureHeader header = find(name);
		StructureData data = header == null ? null : StructureLibrary.get(header.id());
		if (data == null) {
			return false;
		}
		StructurePlan plan = StructurePlan.of(header);
		StructurePlan.Place place = scanner.get(AWComponents.MARKED_PLACE);
		if (place == null || !plan.bounds(place.pos(), place.facing()).equals(bounds())) {
			var facing = getBlockState().getValue(ScannerBlock.FACING).getOpposite();
			place = new StructurePlan.Place(plan.originInFrontOf(getBlockPos(), facing), facing);
		}
		StructurePlacer placer = new StructurePlacer(data, place.pos(), place.rotation());
		BoundingBox box = placer.bounds();
		if (box.isInside(getBlockPos())) {
			return false;
		}
		AABB area = AABB.of(box);
		level.getEntitiesOfClass(Entity.class, area, entity -> !(entity instanceof Player)).forEach(Entity::discard);
		for (BlockPos pos : BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ())) {
			if (!level.getBlockState(pos).isAir()) {
				level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE | Block.UPDATE_SUPPRESS_DROPS);
			}
		}
		placer.place(level, box);
		level.getEntitiesOfClass(ItemEntity.class, area).forEach(Entity::discard);
		scanner.set(AWComponents.SELECTED_CORNERS, List.of(new BlockPos(box.minX(), box.minY(), box.minZ()), new BlockPos(box.maxX(), box.maxY(), box.maxZ())));
		scanner.set(AWComponents.MARKED_PLACE, place);
		scanner.set(AWComponents.SCAN_SETTINGS, new ScanSettings(header.name(), header.rules()));
		update();
		return true;
	}

	/** One that was scanned, or else any that is called like that. */
	private static @Nullable StructureHeader find(String name) {
		StructureHeader scanned = StructureLibrary.header(StructureLibrary.scannedId(name));
		return scanned != null ? scanned : StructureLibrary.all().stream().filter(header -> header.name().equalsIgnoreCase(name.trim())).findFirst().orElse(null);
	}

	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		super.preRemoveSideEffects(pos, state);
		if (level instanceof ServerLevel serverLevel) {
			ScannerTracker.forget(serverLevel, this);
			Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), scanner);
			scanner = ItemStack.EMPTY;
		}
	}

	@Override
	protected void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		scanner = input.read("scanner", ItemStack.OPTIONAL_CODEC).orElse(ItemStack.EMPTY);
		showsBox = input.getBooleanOr("shows_box", true);
	}

	@Override
	protected void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		output.store("scanner", ItemStack.OPTIONAL_CODEC, scanner);
		output.putBoolean("shows_box", showsBox);
	}

	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
		return saveWithoutMetadata(registries);
	}

	@Override
	public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}
}
