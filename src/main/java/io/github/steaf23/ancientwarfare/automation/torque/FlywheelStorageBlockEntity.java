package io.github.steaf23.ancientwarfare.automation.torque;

import net.minecraft.core.HolderGetter;
import io.github.steaf23.ancientwarfare.core.registry.AWBlockEntities;
import net.minecraft.core.BlockPos;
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
 * A part of a flywheel, which is one or three blocks wide. The lowest block in the middle keeps the energy of all of them.
 */
public class FlywheelStorageBlockEntity extends BlockEntity implements MultiblockBlock.Part {

	private static final int SYNC_TIME = 5;
	private static final int POWER_EVENT = 0;

	private @Nullable BlockPos controllerPos;
	private int width = 1;
	private int height = 1;
	private double energy = 0;

	/** How full it is, in percents. */
	private int power = 0;
	private final Spin spin = new Spin();

	public FlywheelStorageBlockEntity(BlockPos pos, BlockState state) {
		super(AWBlockEntities.FLYWHEEL_STORAGE, pos, state);
	}

	public TorqueTier getTier() {
		return MultiblockBlock.getTier(getBlockState());
	}

	/** The block that has all the energy, if the flywheel is complete. */
	public @Nullable FlywheelStorageBlockEntity getController() {
		return level != null && controllerPos != null && level.isLoaded(controllerPos) && level.getBlockEntity(controllerPos) instanceof FlywheelStorageBlockEntity storage ? storage : null;
	}

	public boolean isController() {
		return getBlockPos().equals(controllerPos);
	}

	/** Whether it is a part of a flywheel that works. */
	public boolean isFormed() {
		return controllerPos != null;
	}

	public int getWidth() {
		return width;
	}

	public int getHeight() {
		return height;
	}

	public double getEnergy() {
		return energy;
	}

	public void setEnergy(double energy) {
		this.energy = Math.clamp(energy, 0, getMaxEnergy());
	}

	public double getMaxEnergy() {
		return width * width * height * getTier().maxStorage();
	}

	public float getRotation(float partialTick) {
		return spin.get(partialTick);
	}

	@Override
	public void formMultiblock(ServerLevel level) {
		Multiblock found = Multiblock.find(level, getBlockPos());
		boolean valid = found.isBox() && found.sizeX() == found.sizeZ() && (found.sizeX() == 1 || found.sizeX() == 3);
		BlockPos center = found.min().offset(found.sizeX() / 2, 0, found.sizeZ() / 2);
		double total = 0;
		for (BlockPos pos : found.blocks()) {
			if (level.getBlockEntity(pos) instanceof FlywheelStorageBlockEntity part) {
				total += part.energy;
				if (valid) {
					part.energy = 0;
				}
				part.controllerPos = valid ? center : null;
				part.width = valid ? found.sizeX() : 1;
				part.height = valid ? found.sizeY() : 1;
			}
		}
		if (valid && level.getBlockEntity(center) instanceof FlywheelStorageBlockEntity controller) {
			controller.setEnergy(total);
		}
		for (BlockPos pos : found.blocks()) {
			if (level.getBlockEntity(pos) instanceof FlywheelStorageBlockEntity part) {
				part.setChanged();
				level.sendBlockUpdated(pos, part.getBlockState(), part.getBlockState(), Block.UPDATE_ALL);
			}
		}
	}

	@Override
	public void tick(Level level) {
		if (!isController()) {
			return;
		}
		if (level.isClientSide()) {
			spin.tick(power);
			return;
		}
		energy -= energy * (1 - getTier().efficiency()) * 0.1;
		if (energy > 0) {
			level.blockEntityChanged(getBlockPos());
		}
		int current = (int) (energy / getMaxEnergy() * 100);
		if (level.getGameTime() % SYNC_TIME == 0 && current != power) {
			power = current;
			level.blockEvent(getBlockPos(), getBlockState().getBlock(), POWER_EVENT, power);
		}
	}

	@Override
	public boolean triggerEvent(int id, int value) {
		if (id == POWER_EVENT) {
			power = value;
			return true;
		}
		return super.triggerEvent(id, value);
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
		controllerPos = input.read("controller", BlockPos.CODEC).orElse(null);
		width = input.getIntOr("width", 1);
		height = input.getIntOr("height", 1);
		energy = input.getDoubleOr("energy", 0);
		power = input.getIntOr("power", 0);
	}

	@Override
	protected void saveAdditional(@NonNull ValueOutput output) {
		super.saveAdditional(output);
		output.storeNullable("controller", BlockPos.CODEC, controllerPos);
		output.putInt("width", width);
		output.putInt("height", height);
		output.putDouble("energy", energy);
		output.putInt("power", power);
	}
}
