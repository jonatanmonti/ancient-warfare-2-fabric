package io.github.steaf23.ancientwarfare.automation.torque;

import net.minecraft.core.HolderGetter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;

/**
 * Passes on torque, or makes it.
 */
public abstract class TorqueBlockEntity extends BlockEntity implements TorqueTile {

	private static final int SYNC_TIME = 5;
	private static final int POWER_EVENT = 0;

	/** How much the output is used, in percents. This is all that clients know about the energy. */
	private int power = 0;
	private final Spin spin = new Spin();

	private double lastEnergy = 0;
	private double torqueIn = 0;
	private double torqueLoss = 0;
	private double torqueOut = 0;

	protected TorqueBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	public Direction getFacing() {
		return getBlockState().getValue(TorqueBlock.FACING);
	}

	public TorqueTier getTier() {
		return TorqueBlock.getTier(getBlockState());
	}

	public VoxelShape getShape() {
		return Shapes.block();
	}

	protected abstract double getTotalEnergy();

	/** Wears away some of the energy, and returns how much. */
	protected abstract double loseEnergy();

	/** Gives energy to the neighbors, and returns how much. */
	protected abstract double sendEnergy(ServerLevel level);

	/** Everything else that happens on the server, such as making energy. */
	protected void update(ServerLevel level) {
	}

	/** How fast the output should turn, in percents. */
	protected abstract int calculatePower();

	protected double getTorqueOut() {
		return torqueOut;
	}

	public void tick(Level level) {
		if (level instanceof ServerLevel serverLevel) {
			serverTick(serverLevel);
		} else {
			clientTick();
		}
	}

	private void serverTick(ServerLevel level) {
		torqueIn = getTotalEnergy() - lastEnergy;
		torqueLoss = loseEnergy();
		torqueOut = sendEnergy(level);
		lastEnergy = getTotalEnergy();
		update(level);
		if (lastEnergy > 0) {
			level.blockEntityChanged(getBlockPos());
		}
		if ((level.getGameTime() + getBlockPos().asLong()) % SYNC_TIME == 0) {
			syncPower(level);
		}
	}

	protected void syncPower(ServerLevel level) {
		int current = calculatePower();
		if (current != power) {
			power = current;
			sendEvent(POWER_EVENT, power);
		}
	}

	protected void sendEvent(int id, int value) {
		if (level != null) {
			level.blockEvent(getBlockPos(), getBlockState().getBlock(), id, value);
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

	protected void clientTick() {
		spin.tick(power);
	}

	protected Spin getSpin() {
		return spin;
	}

	public int getPower() {
		return power;
	}

	/** Pushes as much as possible to the neighbor on this side, and returns how much it took. */
	protected double push(ServerLevel level, Direction side, TorqueCell cell) {
		TorqueTile neighbor = getNeighbor(side);
		if (neighbor == null) {
			BlockPos pos = getBlockPos().relative(side);
			return level.isLoaded(pos) ? cell.drain(ForeignEnergy.push(level, pos, side.getOpposite(), cell.getMaxOutput())) : 0;
		}
		if (!neighbor.canInputTorque(side.getOpposite())) {
			return 0;
		}
		double amount = Math.min(cell.getMaxOutput(), neighbor.getMaxTorqueInput(side.getOpposite()));
		return amount <= 0 ? 0 : cell.drain(neighbor.addTorque(side.getOpposite(), amount));
	}

	protected @Nullable TorqueTile getNeighbor(Direction side) {
		BlockPos pos = getBlockPos().relative(side);
		return level != null && level.isLoaded(pos) && level.getBlockEntity(pos) instanceof TorqueTile tile ? tile : null;
	}

	/** How far whatever turns on the other side of this side is turned, when it is connected to this. */
	public float getInputRotation(Direction side, float partialTick) {
		TorqueTile neighbor = getNeighbor(side);
		return neighbor != null && neighbor.canOutputTorque(side.getOpposite()) && neighbor.turnsWithNeighbor(side.getOpposite())
				? neighbor.getRotation(side.getOpposite(), partialTick) : getRotation(side, partialTick);
	}

	@Override
	public boolean canOutputTorque(Direction side) {
		return side == getFacing();
	}

	@Override
	public boolean turnsWithNeighbor(Direction side) {
		return true;
	}

	@Override
	public float getRotation(Direction side, float partialTick) {
		return spin.get(partialTick);
	}

	public Component getStatus() {
		return Component.translatable("gui.ancientwarfare.torque.status", format(getTotalEnergy()), format(torqueIn), format(torqueOut), format(torqueLoss));
	}

	private static String format(double value) {
		return String.format("%.2f", value);
	}

	/** Shows a change that clients should know about. */
	protected void sync() {
		setChanged();
		if (level != null && !level.isClientSide()) {
			level.sendBlockUpdated(getBlockPos(), getBlockState(), getBlockState(), Block.UPDATE_ALL);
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
		power = input.getIntOr("power", 0);
	}

	@Override
	protected void saveAdditional(@NonNull ValueOutput output) {
		super.saveAdditional(output);
		output.putInt("power", power);
	}
}
