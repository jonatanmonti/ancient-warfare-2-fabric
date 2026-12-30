package io.github.steaf23.ancientwarfare.automation.torque;

import net.minecraft.core.HolderGetter;
import io.github.steaf23.ancientwarfare.core.registry.AWBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

/**
 * A part of the sails of a windmill: a square of one block thick, with an odd size from 5 to 17.
 */
public class WindmillBladeBlockEntity extends BlockEntity implements MultiblockBlock.Part {

	private static final int MIN_SIZE = 5;
	private static final int MAX_SIZE = 17;
	private static final int SPEED = 6;

	private @Nullable BlockPos centerPos;
	private int size = 0;
	private Direction direction = Direction.NORTH;
	private final Spin spin = new Spin();

	public WindmillBladeBlockEntity(BlockPos pos, BlockState state) {
		super(AWBlockEntities.WINDMILL_BLADE, pos, state);
	}

	public boolean isFormed() {
		return centerPos != null;
	}

	public boolean isCenter() {
		return getBlockPos().equals(centerPos);
	}

	public int getSize() {
		return size;
	}

	public Direction getDirection() {
		return direction;
	}

	public float getRotation(float partialTick) {
		return spin.get(partialTick);
	}

	@Override
	public void formMultiblock(ServerLevel level) {
		Multiblock found = Multiblock.find(level, getBlockPos());
		int height = found.sizeY();
		boolean alongX = found.sizeZ() == 1 && found.sizeX() == height;
		boolean alongZ = found.sizeX() == 1 && found.sizeZ() == height;
		boolean valid = height >= MIN_SIZE && height <= MAX_SIZE && height % 2 == 1 && (alongX || alongZ) && found.isBox();
		BlockPos center = found.min().offset(found.sizeX() / 2, height / 2, found.sizeZ() / 2);
		for (BlockPos pos : found.blocks()) {
			if (level.getBlockEntity(pos) instanceof WindmillBladeBlockEntity part) {
				part.centerPos = valid ? center : null;
				part.size = valid ? height : 0;
				part.direction = alongX ? Direction.NORTH : Direction.WEST;
				part.setChanged();
				level.sendBlockUpdated(pos, part.getBlockState(), part.getBlockState(), Block.UPDATE_ALL);
			}
		}
	}

	@Override
	public void tick(Level level) {
		if (level.isClientSide() && isCenter()) {
			spin.turn(-SPEED);
		}
	}

	@Override
	public Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	public CompoundTag getUpdateTag(HolderGetter.Provider registries) {
		return saveCustomOnly(registries);
	}

	@Override
	protected void loadAdditional(@NonNull ValueInput input) {
		super.loadAdditional(input);
		centerPos = input.read("center", BlockPos.CODEC).orElse(null);
		size = input.getIntOr("size", 0);
		direction = input.read("direction", Direction.CODEC).orElse(Direction.NORTH);
	}

	@Override
	protected void saveAdditional(@NonNull ValueOutput output) {
		super.saveAdditional(output);
		output.storeNullable("center", BlockPos.CODEC, centerPos);
		output.putInt("size", size);
		output.store("direction", Direction.CODEC, direction);
	}
}
